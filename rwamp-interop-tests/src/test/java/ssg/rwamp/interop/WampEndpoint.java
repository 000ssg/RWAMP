package ssg.rwamp.interop;

import ssg.legoflow.wamp.core.WampMessage;
import ssg.legoflow.wamp.core.WampSession;
import ssg.legoflow.wamp.core.realm.Realm;
import ssg.legoflow.wamp.core.router.WampRouter;
import ssg.rwamp.feature.rerouting.ReroutingDealer;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * One WAMP client endpoint of the in-process interop cell.
 *
 * <p>Wires a role-typed lego-flow client instance (constructed on
 * {@link #clientSide()}) to the RWAMP extended router the way the production
 * WebSocket adapter does: a per-session message loop that dispatches inbound
 * traffic to the realm's Broker/Dealer, the shared router for {@code wamp.*}
 * meta procedures, and the {@link ReroutingDealer} for CALLs carrying the
 * {@code reroute} option (the RWAMP cross-realm distributed path).
 *
 * <p>Session establishment mirrors the HELLO exchange: the endpoint's
 * creation calls {@link Realm#addSession} (WELCOME) and
 * {@link WampRouter#sessionJoined} (the {@code wamp.session.on_join} meta
 * event), so every endpoint counts toward {@code wamp.session.count}.
 */
final class WampEndpoint implements AutoCloseable {

    private final Realm realm;
    private final WampRouter router;
    private final ReroutingDealer reroutingDealer;
    private final InMemoryTransport clientSide;
    private final InMemoryTransport serverSide;
    private final long sessionId;
    private final WampMessage.Welcome welcome;
    private final Thread pumpThread;
    private final Thread dispatchThread;
    private final AtomicReference<Thread> rerouteWorker = new AtomicReference<>();
    private final AtomicReference<Consumer<WampMessage>> clientHandlerRef = new AtomicReference<>();
    private volatile boolean closed = false;

    WampEndpoint(Realm realm, WampRouter router, ReroutingDealer reroutingDealer,
                 Consumer<WampMessage> clientHandler) {
        this.realm = realm;
        this.router = router;
        this.reroutingDealer = reroutingDealer;

        var pair = InMemoryTransport.createPair();
        this.clientSide = pair[0];
        this.serverSide = pair[1];

        // HELLO equivalent: establish the session on the realm, then on the router
        this.welcome = realm.addSession(serverSide);
        this.sessionId = welcome.sessionId();
        var session = new WampSession();
        session.establish(sessionId, realm.getName());
        router.sessionJoined(session);

        if (clientHandler != null) {
            clientHandlerRef.set(clientHandler);
        }

        // Client-side pump: feed the role instance (or raw capture handler).
        // Idles until onClientMessage is wired (role instances need the
        // endpoint's client side before the handler can be constructed).
        this.pumpThread = Thread.startVirtualThread(() -> {
            while (clientSide.isOpen()) {
                var handler = clientHandlerRef.get();
                var msg = (handler == null) ? null : clientSide.poll(50, TimeUnit.MILLISECONDS);
                if (msg != null) {
                    handler.accept(msg);
                }
            }
        });

        // Server-side dispatch loop: the RWAMP endpoint for this session
        this.dispatchThread = Thread.startVirtualThread(() -> {
            while (serverSide.isOpen()) {
                var msg = serverSide.poll(50, TimeUnit.MILLISECONDS);
                if (msg != null) {
                    dispatch(msg);
                }
            }
        });
    }

    private void dispatch(WampMessage msg) {
        switch (msg) {
            case WampMessage.Register r ->
                    serverSide.send(realm.getDealer().handleRegister(r, serverSide));
            case WampMessage.Unregister u ->
                    serverSide.send(realm.getDealer().handleUnregister(u));
            case WampMessage.Yield y ->
                    realm.getDealer().handleYield(y);
            case WampMessage.Subscribe s ->
                    serverSide.send(realm.getBroker().handleSubscribe(s, serverSide, sessionId));
            case WampMessage.Unsubscribe u ->
                    serverSide.send(realm.getBroker().handleUnsubscribe(u));
            case WampMessage.Publish p ->
                    serverSide.send(realm.getBroker().handlePublish(p, serverSide, sessionId));
            case WampMessage.Call c -> {
                if (c.procedure().startsWith("wamp.")) {
                    // Meta procedures (built-in + RWAMP features) live on the shared router
                    router.route(c, serverSide, sessionId);
                } else if (reroutingDealer != null && hasRerouteOption(c)) {
                    // Cross-realm distributed path — blocks up to the forward budget,
                    // so it runs off the dispatch loop
                    var worker = Thread.startVirtualThread(() -> {
                        try {
                            reroutingDealer.handleCall(c, serverSide, sessionId);
                        } catch (RuntimeException ignored) {
                            // endpoint shutdown raced the forward — expected at close()
                        }
                    });
                    rerouteWorker.set(worker);
                } else {
                    realm.getDealer().handleCall(c, serverSide, sessionId);
                }
            }
            case WampMessage.Goodbye g ->
                    leave();
            default ->
                    { /* Cancel and other types are not exercised by the interop cell */ }
        }
    }

    private static boolean hasRerouteOption(WampMessage.Call call) {
        if (call.options() == null) return false;
        return call.options().get("reroute") instanceof Map<?, ?>;
    }

    private void leave() {
        realm.removeSession(sessionId);
        router.sessionLeft(sessionId);
    }

    /**
     * Wires the client-side handler AFTER the role instance is constructed
     * (the instance needs {@link #clientSide()} first). Set before driving
     * any role call — the pump idles until it is.
     */
    void onClientMessage(Consumer<WampMessage> handler) {
        clientHandlerRef.set(handler);
    }

    /** The transport a client role instance is constructed with. */
    InMemoryTransport clientSide() {
        return clientSide;
    }

    /** The server-side transport the tracker/features should reference for this session. */
    InMemoryTransport serverSide() {
        return serverSide;
    }

    long sessionId() {
        return sessionId;
    }

    WampMessage.Welcome welcome() {
        return welcome;
    }

    Realm realm() {
        return realm;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        clientSide.close();
        serverSide.close();
        var worker = rerouteWorker.get();
        if (worker != null) {
            try {
                worker.join(TimeUnit.SECONDS.toMillis(11));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        for (var thread : new Thread[]{pumpThread, dispatchThread}) {
            thread.interrupt();
            try {
                thread.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}

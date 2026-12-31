package ssg.rwamp.interop;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ssg.legoflow.wamp.core.WampMessage;
import ssg.legoflow.wamp.core.WampSerializer;

/**
 * WebSocket client for the crossbar interop cell.
 *
 * <p>Connects to a WAMP router (a crossbar instance) via WebSocket and
 * provides methods for session management, pub/sub, and RPC operations.
 *
 * <p>Local copy of lego-flow's interop WAMP client (the interop-helper
 * equivalent of the RWAMP InMemoryTransport invariant — interop helpers
 * live in each project's own test sources). Retains the load-tolerance
 * budgets and the attach-before-send listener order documented in
 * lego-flow's WampInteropTest (D-38 30 s scale; the stale-handler
 * dispatch race) — both are protocol-independent properties of this
 * single-handler-slot dispatch design.
 *
 * @since 0.2.0
 */
public class WampWebSocketClient {

    private static final Logger LOG = LoggerFactory.getLogger(WampWebSocketClient.class);
    private static final String WAMP_SUBPROTOCOL = "wamp.2.json";
    /** Positive-path wait budget — the 30 s load-tolerance policy scale. */
    static final long BUDGET_SECONDS = 30;

    private final String uri;
    private final String realm;
    private final WampSerializer serializer;
    private WebSocket webSocket;
    private long sessionId;
    private final AtomicReference<Consumer<WampMessage>> messageHandler = new AtomicReference<>();
    private final ConcurrentLinkedQueue<WampMessage> messageQueue = new ConcurrentLinkedQueue<>();
    private int nextRequestId = 1;

    public WampWebSocketClient(String uri, String realm, WampSerializer serializer) {
        this.uri = uri;
        this.realm = realm;
        this.serializer = serializer;
    }

    /**
     * Connects to the WAMP router and establishes a session (HELLO → WELCOME).
     *
     * <p>Budgets ride the 30 s positive-path scale (the handshake and the
     * WELCOME await are both receive-side waits that must outlast the
     * whole-JVM stall regime these jobs run under).
     *
     * @throws Exception if connection fails
     */
    public void connect() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        URI wsUri = URI.create(uri);

        CountDownLatch connectLatch = new CountDownLatch(1);

        CompletionStage<WebSocket> wsStage = client.newWebSocketBuilder()
                .subprotocols(WAMP_SUBPROTOCOL)
                .buildAsync(wsUri, new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket ws) {
                        WampWebSocketClient.this.webSocket = ws;
                        ws.request(1);
                        connectLatch.countDown();
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence text, boolean last) {
                        try {
                            WampMessage msg = serializer.deserialize(text.toString());
                            messageQueue.add(msg);
                            Consumer<WampMessage> handler = messageHandler.get();
                            if (handler != null) {
                                handler.accept(msg);
                            }
                        } catch (Exception e) {
                            LOG.error("Failed to deserialize WAMP message: {}", text, e);
                        }
                        ws.request(1);
                        return null;
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
                        return null;
                    }
                });

        webSocket = wsStage.toCompletableFuture().get(BUDGET_SECONDS, TimeUnit.SECONDS);

        // Send HELLO (all four advanced-profile roles — the client uses
        // every role across the cell)
        WampMessage.Hello hello = new WampMessage.Hello(realm, Map.of(), Map.of(
                "publisher", Map.of(),
                "subscriber", Map.of(),
                "caller", Map.of(),
                "callee", Map.of()
        ));
        // Await the HELLO write: connect() runs on the TEST thread (no
        // listener-thread deadlock — see send()), so a failed write fails
        // loudly here instead of surfacing later as a starved WELCOME latch.
        webSocket.sendText(serializer.serialize(hello), true)
                .toCompletableFuture().get(BUDGET_SECONDS, TimeUnit.SECONDS);

        // Wait for WELCOME — the handler is set BEFORE the write completed,
        // so the ack cannot be dispatched to a stale handler
        CountDownLatch welcomeLatch = new CountDownLatch(1);
        messageHandler.set(m -> {
            if (m instanceof WampMessage.Welcome) {
                sessionId = ((WampMessage.Welcome) m).sessionId();
                welcomeLatch.countDown();
            }
        });

        if (!welcomeLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)) {
            throw new Exception("Timed out waiting for WELCOME");
        }

        LOG.info("WAMP session established: uri={}, realm={}, sessionId={}", uri, realm, sessionId);
    }

    /**
     * Receives the next WAMP message non-blockingly.
     *
     * @return the next message, or null if none is queued
     */
    public WampMessage receive() {
        return messageQueue.poll();
    }

    public long sessionId() {
        return sessionId;
    }

    /**
     * Subscribes to a topic.
     */
    public void subscribe(String topic) {
        send(new WampMessage.Subscribe(nextRequestId++, Map.of(), topic));
    }

    /**
     * Unsubscribes from a topic.
     */
    public void unsubscribe(long subscriptionId) {
        send(new WampMessage.Unsubscribe(nextRequestId++, subscriptionId));
    }

    /**
     * Publishes an event to a topic.
     */
    public void publish(String topic, List<Object> args) {
        send(new WampMessage.Publish(nextRequestId++, Map.of(), topic, args));
    }

    /**
     * Calls a remote procedure.
     */
    public void call(long requestId, String procedure, List<Object> args) {
        send(new WampMessage.Call(requestId, Map.of(), procedure, args));
    }

    /**
     * Registers a procedure.
     */
    public void register(String procedure) {
        send(new WampMessage.Register(nextRequestId++, Map.of(), procedure));
    }

    /**
     * Unregisters a registration.
     */
    public void unregister(long registrationId) {
        send(new WampMessage.Unregister(nextRequestId++, registrationId));
    }

    /**
     * Sets the message handler for incoming messages. A SINGLE handler
     * slot (replaced in place) — attach it BEFORE sending the request
     * whose ack it must catch (the stale-handler dispatch race).
     */
    public void onMessage(Consumer<WampMessage> handler) {
        messageHandler.set(handler);
    }

    /**
     * Closes the WAMP session and the WebSocket.
     */
    public void close() {
        if (webSocket != null) {
            try {
                webSocket.sendText(serializer.serialize(new WampMessage.Goodbye(Map.of(), "wamp.error.goodbye")), true);
                webSocket.sendClose(1000, "Normal closure");
            } catch (Exception e) {
                LOG.warn("Error closing WebSocket", e);
            }
            webSocket = null;
        }
    }

    public void send(WampMessage msg) {
        if (webSocket == null) {
            throw new IllegalStateException("WebSocket not connected");
        }
        String json = serializer.serialize(msg);
        // Fire-and-forget — but the stage's failure is surfaced, not
        // discarded: a silent write failure would hide behind a starved
        // receive latch. Awaiting the stage here would DEADLOCK when send
        // runs on the JDK listener thread (YIELD sends from inside
        // onMessage — the listener thread is the only thread that
        // completes the write), so the surfacing is a non-blocking handler.
        try {
            webSocket.sendText(json, true)
                    .handle((v, ex) -> {
                        if (ex != null) {
                            LOG.error("Failed to send WAMP message: {}", json, ex);
                        }
                        return v;
                    });
        } catch (Exception e) {
            throw new RuntimeException("Failed to send WAMP message", e);
        }
    }
}

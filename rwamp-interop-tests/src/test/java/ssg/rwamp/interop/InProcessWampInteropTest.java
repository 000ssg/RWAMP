package ssg.rwamp.interop;

import ssg.legoflow.wamp.core.WampMessage;
import ssg.legoflow.wamp.core.realm.Realm;
import ssg.legoflow.wamp.core.realm.RealmManager;
import ssg.legoflow.wamp.core.role.Callee;
import ssg.legoflow.wamp.core.role.Caller;
import ssg.legoflow.wamp.core.role.Publisher;
import ssg.legoflow.wamp.core.role.Subscriber;
import ssg.legoflow.wamp.core.router.WampRouter;
import ssg.rwamp.feature.rerouting.ReroutingApi;
import ssg.rwamp.feature.rerouting.ReroutingDealer;
import ssg.rwamp.feature.session.SessionMetaApi;
import ssg.rwamp.feature.session.SessionTransportTracker;
import ssg.rwamp.feature.statistics.StatisticsApi;
import ssg.rwamp.feature.statistics.WampStatistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * In-process WAMP v2 interop cell: lego-flow WAMP role instances
 * (Caller / Callee / Publisher / Subscriber) against the RWAMP extended
 * router — multiple instances with different roles across two realms.
 *
 * <p>What this cell proves that the per-module unit tests do not: the
 * lego-flow client surface (the {@code wamp} role classes and the raw
 * WAMP v2 message wire contract) interops with the RWAMP-extended
 * router WITHOUT any RWAMP-specific client API — plain WAMP v2 traffic
 * works unchanged (baseline), the RWAMP meta-procedure surface
 * ({@code wamp.session.kill}, {@code wamp.statistics.get}) answers over
 * the same CALL/RESULT wire contract, and the RWAMP cross-realm
 * {@code reroute} option drives a real distributed call path across
 * realm boundaries (with realm isolation holding for calls without it).
 *
 * <p>Load-tolerance budgets: positive-path latches ride the 30 s policy
 * scale (the D-38 scale in lego-flow's test discipline); the class
 * backstop outlasts the sum of the budgets inside a test.
 *
 * @since 0.2.0
 */
@Tag("interop-inprocess")
@Timeout(value = 120, unit = TimeUnit.SECONDS)
class InProcessWampInteropTest {

    private static final long BUDGET_SECONDS = 30;

    private RealmManager realmManager;
    private Realm realm1;
    private Realm realm2;
    private WampRouter router;
    private ReroutingDealer reroutingDealer;
    private SessionTransportTracker tracker;
    private WampStatistics stats;
    private final List<WampEndpoint> endpoints = new ArrayList<>();

    @BeforeEach
    void setUp() {
        realmManager = new RealmManager();
        realm1 = realmManager.createRealm("realm1");
        realm2 = realmManager.createRealm("realm2");

        router = new WampRouter();
        tracker = new SessionTransportTracker();
        stats = new WampStatistics();
        // The RWAMP feature surface under interop: session lifecycle,
        // statistics, and the cross-realm reroute resolver
        SessionMetaApi.register(router, tracker);
        StatisticsApi.register(router, stats);
        ReroutingApi.register(router, realmManager);
        reroutingDealer = new ReroutingDealer(realmManager);
    }

    @AfterEach
    void tearDown() {
        for (var endpoint : endpoints) {
            endpoint.close();
        }
        endpoints.clear();
    }

    private WampEndpoint endpoint(Realm realm) {
        var e = new WampEndpoint(realm, router, reroutingDealer, null);
        endpoints.add(e);
        return e;
    }

    private WampEndpoint endpoint(Realm realm, Consumer<WampMessage> clientHandler) {
        var e = new WampEndpoint(realm, router, reroutingDealer, clientHandler);
        endpoints.add(e);
        return e;
    }

    // ── Baseline WAMP v2 ────────────────────────────────────────────────

    @Test
    void sessionEstablishment_perRealm() {
        var e1 = endpoint(realm1, m -> { });
        var e2 = endpoint(realm2, m -> { });

        assertThat(e1.welcome().sessionId()).isEqualTo(e1.sessionId());
        assertThat(e2.welcome().sessionId()).isEqualTo(e2.sessionId());
        assertThat(realm1.getSessionCount()).isEqualTo(1);
        assertThat(realm2.getSessionCount()).isEqualTo(1);
        // Session IDs are unique WITHIN a realm (each Realm keeps its own
        // counter); the shared router's meta session view is a single
        // session space and is verified in the single-realm meta tests
        // below (metaProcedure_sessionCount) — not across realms.
    }

    @Test
    void rpcWithinRealm_multiRoleInstances() throws Exception {
        // Callee instance on realm1 (instance first — it needs the
        // endpoint's client side — then the pump handler, then the call)
        var calleeEndpoint = endpoint(realm1);
        var callee = new Callee(calleeEndpoint.clientSide());
        var registered = new CountDownLatch(1);
        calleeEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Registered reg) {
                callee.handleRegistered(reg);
                registered.countDown();
            } else if (m instanceof WampMessage.Invocation inv) {
                callee.handleInvocation(inv);
            }
        });
        callee.register("com.example.add", args -> {
            long a = ((Number) args.get(0)).longValue();
            long b = ((Number) args.get(1)).longValue();
            return List.of(a + b);
        });
        assertThat(registered.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // Caller instance on the same realm
        var callerEndpoint = endpoint(realm1);
        var caller = new Caller(callerEndpoint.clientSide());
        callerEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Result r) {
                caller.handleResult(r);
            } else if (m instanceof WampMessage.Error e) {
                caller.handleError(e);
            }
        });
        var result = caller.call("com.example.add", List.of(10, 20)).get(BUDGET_SECONDS, TimeUnit.SECONDS);
        assertThat(result.args()).containsExactly(30L);
    }

    @Test
    void pubsubWithinRealm() throws Exception {
        var subscriberEndpoint = endpoint(realm1);
        var subscriber = new Subscriber(subscriberEndpoint.clientSide());
        var subscribed = new CountDownLatch(1);
        var eventLatch = new CountDownLatch(1);
        var eventRef = new AtomicReference<WampMessage.Publish>();
        subscriberEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Subscribed s) {
                subscriber.handleSubscribed(s);
                subscribed.countDown();
            } else {
                subscriber.handleEventMessage(m);
            }
        });
        subscriber.onEvent(p -> {
            eventRef.set(p);
            eventLatch.countDown();
        });
        subscriber.subscribe("test.topic");
        assertThat(subscribed.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // Publisher instance on the same realm
        var publisherEndpoint = endpoint(realm1, m -> { });
        new Publisher(publisherEndpoint.clientSide()).publish("test.topic", List.of("world", 99));

        assertThat(eventLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        assertThat(eventRef.get().args()).containsExactly("world", 99);
    }

    // ── Distributed execution (cross-realm) ─────────────────────────────

    @Test
    void crossRealmReroute_forwardsCallAndReturnsResult() throws Exception {
        // Callee instance on realm2 — the target of the distributed call
        var calleeEndpoint = endpoint(realm2);
        var callee = new Callee(calleeEndpoint.clientSide());
        var registered = new CountDownLatch(1);
        calleeEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Registered reg) {
                callee.handleRegistered(reg);
                registered.countDown();
            } else if (m instanceof WampMessage.Invocation inv) {
                callee.handleInvocation(inv);
            }
        });
        callee.register("com.example.multiply", args -> {
            long a = ((Number) args.get(0)).longValue();
            long b = ((Number) args.get(1)).longValue();
            return List.of(a * b);
        });
        assertThat(registered.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // Caller instance on realm1 calls with the reroute option — the
        // lego-flow Caller API has no options parameter, so the option
        // travels as a raw CALL (the wire contract is the point)
        var resultLatch = new CountDownLatch(1);
        var resultRef = new AtomicReference<WampMessage.Result>();
        var callerEndpoint = endpoint(realm1, m -> {
            if (m instanceof WampMessage.Result r) {
                resultRef.set(r);
                resultLatch.countDown();
            }
        });
        var reroute = new LinkedHashMap<String, Object>();
        reroute.put("realm", "realm2");
        reroute.put("procedure", "com.example.multiply");
        var options = new LinkedHashMap<String, Object>();
        options.put("reroute", reroute);
        callerEndpoint.clientSide().send(new WampMessage.Call(
                77, options, "com.example.distribute", List.of(6, 7)));

        assertThat(resultLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        // The RESULT returns to the realm1 caller carrying the ORIGINAL request ID
        assertThat(resultRef.get().requestId()).isEqualTo(77);
        assertThat(resultRef.get().args()).containsExactly(42L);
    }

    @Test
    void realmIsolation_callWithoutRerouteOption_failsWithNoSuchProcedure() throws Exception {
        // The procedure exists on realm2 only
        var calleeEndpoint = endpoint(realm2);
        var callee = new Callee(calleeEndpoint.clientSide());
        var registered = new CountDownLatch(1);
        calleeEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Registered reg) {
                callee.handleRegistered(reg);
                registered.countDown();
            } else if (m instanceof WampMessage.Invocation inv) {
                callee.handleInvocation(inv);
            }
        });
        callee.register("com.example.multiply", args -> List.of(1));
        assertThat(registered.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // A realm1 caller with the SAME procedure URI and no reroute option
        var callerEndpoint = endpoint(realm1);
        var caller = new Caller(callerEndpoint.clientSide());
        callerEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Result r) {
                caller.handleResult(r);
            } else if (m instanceof WampMessage.Error e) {
                caller.handleError(e);
            }
        });
        var future = caller.call("com.example.multiply", List.of(2, 3));

        assertThatThrownBy(() -> future.get(BUDGET_SECONDS, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(RuntimeException.class)
                .cause()
                .hasMessageContaining("no_such_procedure");
    }

    // ── RWAMP meta-procedure surface over the WAMP v2 wire ──────────────

    @Test
    void metaProcedure_sessionCount_reportsActiveSessions() throws Exception {
        // Single-realm topology: the shared router's meta session view is a
        // single session space (session IDs are per-realm), so the router
        // meta surface is verified within one realm
        var e1 = endpoint(realm1, m -> { });
        var e2 = endpoint(realm1, m -> { });

        // A meta client queries the router's built-in meta procedure
        var metaEndpoint = endpoint(realm1);
        var metaCaller = new Caller(metaEndpoint.clientSide());
        metaEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Result r) {
                metaCaller.handleResult(r);
            } else if (m instanceof WampMessage.Error e) {
                metaCaller.handleError(e);
            }
        });
        var result = metaCaller.call("wamp.session.count", List.of())
                .get(BUDGET_SECONDS, TimeUnit.SECONDS);

        // Three endpoints are active (e1, e2, the meta client itself)
        assertThat(((Number) result.args().getFirst()).intValue()).isEqualTo(3);
    }

    @Test
    void metaProcedure_statisticsGet_returnsSnapshot() throws Exception {
        endpoint(realm1, m -> { }); // an active session on the realm

        var resultLatch = new CountDownLatch(1);
        var resultRef = new AtomicReference<WampMessage.Result>();
        var metaEndpoint = endpoint(realm1, m -> {
            if (m instanceof WampMessage.Result r) {
                resultRef.set(r);
                resultLatch.countDown();
            }
        });
        // wamp.statistics.get with the realm-scoped query option
        metaEndpoint.clientSide().send(new WampMessage.Call(
                88, Map.of("realm", "realm1"), "wamp.statistics.get", List.of()));

        assertThat(resultLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        assertThat(resultRef.get().requestId()).isEqualTo(88);
        // The single argument is the counter snapshot map for the realm group
        var snapshot = resultRef.get().args().getFirst();
        assertThat(snapshot).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        var map = (Map<String, Object>) snapshot;
        assertThat(map).containsKeys("calls", "results", "errors", "publishes", "events");
    }

    @Test
    void sessionKill_deliversGoodbye_untracksSession_publishesOnLeave() throws Exception {
        // The target session, tracked the way the application wires it
        var goodbyeLatch = new CountDownLatch(1);
        var goodbyeRef = new AtomicReference<WampMessage.Goodbye>();
        var target = endpoint(realm1, m -> {
            if (m instanceof WampMessage.Goodbye g) {
                goodbyeRef.set(g);
                goodbyeLatch.countDown();
            }
        });
        tracker.track(target.sessionId(), target.serverSide());

        // A meta client kills the target session
        var killReceipt = new AtomicReference<WampMessage.Result>();
        var killLatch = new CountDownLatch(1);
        var killerEndpoint = endpoint(realm1);
        var killer = new Caller(killerEndpoint.clientSide());
        killerEndpoint.onClientMessage(m -> {
            if (m instanceof WampMessage.Result r) {
                killReceipt.set(r);
                killLatch.countDown();
            }
        });
        killer.call("wamp.session.kill", List.of(target.sessionId()));
        assertThat(killLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // Kill receipt on the CALL/RESULT wire contract
        var receipt = (Map<?, ?>) killReceipt.get().args().getFirst();
        assertThat(receipt.get("session")).isEqualTo(target.sessionId());

        // The target session was GOODBYEd and untracked
        assertThat(goodbyeLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        assertThat(goodbyeRef.get().details()).containsEntry("session", target.sessionId());
        assertThat(tracker.getTransport(target.sessionId())).isEmpty();

        // The application-side leave handling publishes wamp.session.on_leave
        var eventRef = new AtomicReference<WampMessage.Event>();
        var metaPair = InMemoryTransport.createPair();
        router.getBroker().handleSubscribe(
                new WampMessage.Subscribe(1, Map.of(), "wamp.session.on_leave"),
                metaPair[0], 999L);
        router.sessionLeft(target.sessionId());

        var deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(BUDGET_SECONDS);
        while (eventRef.get() == null && System.currentTimeMillis() < deadline) {
            var msg = metaPair[1].poll(100, TimeUnit.MILLISECONDS);
            if (msg instanceof WampMessage.Event e) {
                eventRef.set(e);
            }
        }
        assertThat(eventRef.get()).isNotNull();
        assertThat(eventRef.get().args().getFirst()).isEqualTo(target.sessionId());
    }
}

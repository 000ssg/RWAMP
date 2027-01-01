package ssg.rwamp.interop;

import ssg.legoflow.wamp.core.WampMessage;
import ssg.legoflow.wamp.core.WampMessageType;
import ssg.legoflow.wamp.core.WampSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * WAMP interop tests against TWO crossbar router instances — distributed
 * execution with different roles per instance.
 *
 * <p>Topology: two separate crossbar processes, each hosting a distinct
 * realm (instance 1 = {@code realm1} on port 8081, instance 2 =
 * {@code realm2} on port 8082 — {@code docker-compose.wamp.yml}). Clients
 * with the WAMP roles (caller / callee / publisher / subscriber) attach
 * per instance; the isolation test proves the instances are independent
 * routers (no shared registration or event space) — the distributed
 * topology is real, not shared state. Cross-instance procedure forwarding
 * is NOT part of WAMP v2 (there is no inter-router fabric); the RWAMP
 * cross-realm {@code reroute} path that provides it is verified in the
 * in-process cell (see {@code doc/COMPATIBILITY.md}).
 *
 * <p>Requires: {@code docker compose -f rwamp-interop-tests/docker-compose.wamp.yml up -d}
 *
 * <p>Load-tolerance budgets (the D-38 30 s policy scale): every
 * positive-path receive latch (SUBSCRIBED / REGISTERED / RESULT / EVENT /
 * ERROR) rides 30 s — a hang detector that must outlast the whole-JVM
 * dispatch regime these jobs run under. The class backstop (@Timeout)
 * outlasts the worst-case sum of latch budgets inside a test (the
 * isolation test: six connects + four 30 s latches + the 5 s quiet
 * window ≈ 215 s).
 *
 * <p>Listener attachment order: every request/ack pair attaches its
 * listener BEFORE sending the request — the client dispatches each
 * received message to a SINGLE handler slot, and connect() leaves its
 * WELCOME handler in the slot, so an ack arriving in the gap between the
 * request write and the onMessage call is dispatched to the stale
 * handler and the latch starves its full budget for nothing (the
 * stale-handler dispatch race documented in lego-flow's WampInteropTest,
 * CI 141947879704).
 *
 * <p>The YIELD-not-RESULT discipline: the callee answers an INVOCATION
 * with a YIELD carrying the INVOCATION's own request ID — the DEALER maps
 * it back to the CALL's request ID in the RESULT (crossbar enforces this:
 * router.py raises ProtocolError on an inbound Result and aborts the
 * session).
 *
 * @since 0.2.0
 */
@Tag("interop-wamp")
@Timeout(value = 240, unit = TimeUnit.SECONDS)
class CrossbarWampInteropTest {

    private static final Logger LOG = LoggerFactory.getLogger(CrossbarWampInteropTest.class);
    private static final long BUDGET_SECONDS = 30;
    /** Quiet window for the negative isolation assertion (fail-fast contract). */
    private static final long QUIET_WINDOW_SECONDS = 5;

    private final String host = System.getProperty("interop.wamp.host", "localhost");
    private final String uri1 = "ws://" + host + ":" + System.getProperty("interop.wamp.port", "8081") + "/ws";
    private final String uri2 = "ws://" + host + ":" + System.getProperty("interop.wamp2.port", "8082") + "/ws";
    private static final String REALM1 = "realm1";
    private static final String REALM2 = "realm2";

    private WampSerializer serializer;

    @BeforeEach
    void setUp() {
        serializer = new WampSerializer();
    }

    private WampMessage.Welcome connectAndWelcome(String uri, String realm) throws Exception {
        var client = new WampWebSocketClient(uri, realm, serializer);
        client.connect();
        WampMessage msg = client.receive();
        assertThat(msg).as("first message on %s is WELCOME", uri).isInstanceOf(WampMessage.Welcome.class);
        var welcome = (WampMessage.Welcome) msg;
        assertThat(welcome.sessionId()).as("session ID on %s", uri).isGreaterThan(0);
        assertThat(welcome.details().get("realm")).as("realm on %s", uri).isEqualTo(realm);
        LOG.info("Connected to {}: session {} in realm {}", uri, welcome.sessionId(), realm);
        return welcome;
    }

    // ── Session establishment (both instances) ──────────────────────────

    @Test
    void sessionEstablishment_bothInstances() throws Exception {
        var welcome1 = connectAndWelcome(uri1, REALM1);
        var welcome2 = connectAndWelcome(uri2, REALM2);
        // Distinct sessions on distinct router processes
        assertThat(welcome1.sessionId()).isGreaterThan(0);
        assertThat(welcome2.sessionId()).isGreaterThan(0);
    }

    // ── Pub/sub (one role pair per instance) ─────────────────────────────

    @Test
    void pubsub_roundTrip_instance1() throws Exception {
        pubsubRoundTrip(uri1, REALM1);
    }

    @Test
    void pubsub_roundTrip_instance2() throws Exception {
        pubsubRoundTrip(uri2, REALM2);
    }

    private void pubsubRoundTrip(String uri, String realm) throws Exception {
        var subscriber = new WampWebSocketClient(uri, realm, serializer);
        subscriber.connect();
        assertThat(subscriber.receive()).isInstanceOf(WampMessage.Welcome.class);

        var subscribeLatch = new CountDownLatch(1);
        var subAckRef = new AtomicReference<WampMessage>();
        // Listener attached BEFORE the request (stale-handler dispatch race)
        subscriber.onMessage(m -> {
            if (m.type() == WampMessageType.SUBSCRIBED) {
                subAckRef.set(m);
                subscribeLatch.countDown();
            }
        });
        subscriber.subscribe("test.topic");
        assertThat(subscribeLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        assertThat(subAckRef.get()).isNotNull();

        var publisher = new WampWebSocketClient(uri, realm, serializer);
        publisher.connect();
        assertThat(publisher.receive()).isInstanceOf(WampMessage.Welcome.class);

        var eventLatch = new CountDownLatch(1);
        var eventRef = new AtomicReference<WampMessage>();
        subscriber.onMessage(m -> {
            if (m.type() == WampMessageType.EVENT) {
                eventRef.set(m);
                eventLatch.countDown();
            }
        });
        publisher.publish("test.topic", List.of("world", 99));
        assertThat(eventLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        var event = (WampMessage.Event) eventRef.get();
        assertThat(event.args()).containsExactly("world", 99);

        subscriber.unsubscribe(((WampMessage.Subscribed) subAckRef.get()).subscriptionId());
        subscriber.close();
        publisher.close();
    }

    // ── RPC (caller + callee role pair per instance) ─────────────────────

    @Test
    void rpcCall_roundTrip_instance1() throws Exception {
        rpcRoundTrip(uri1, REALM1);
    }

    @Test
    void rpcCall_roundTrip_instance2() throws Exception {
        rpcRoundTrip(uri2, REALM2);
    }

    private void rpcRoundTrip(String uri, String realm) throws Exception {
        var callee = new WampWebSocketClient(uri, realm, serializer);
        callee.connect();
        assertThat(callee.receive()).isInstanceOf(WampMessage.Welcome.class);

        var registerLatch = new CountDownLatch(1);
        var regAckRef = new AtomicReference<WampMessage>();
        // Listener attached BEFORE the request; the INVOCATION branch is
        // safe with the early attachment (an INVOCATION can only arrive
        // after the caller's CALL, which happens after this latch)
        callee.onMessage(m -> {
            if (m.type() == WampMessageType.REGISTERED) {
                regAckRef.set(m);
                registerLatch.countDown();
            } else if (m.type() == WampMessageType.INVOCATION) {
                WampMessage.Invocation inv = (WampMessage.Invocation) m;
                long sum = ((Number) inv.args().get(0)).longValue()
                         + ((Number) inv.args().get(1)).longValue();
                // YIELD (code 70), not RESULT (code 50) — see class javadoc
                callee.send(new WampMessage.Yield(inv.requestId(), java.util.Map.of(), List.of(sum)));
            }
        });
        callee.register("com.example.add");
        assertThat(registerLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();
        assertThat(regAckRef.get()).isNotNull();

        var caller = new WampWebSocketClient(uri, realm, serializer);
        caller.connect();
        assertThat(caller.receive()).isInstanceOf(WampMessage.Welcome.class);

        long callRequestId = 4242;
        var callLatch = new CountDownLatch(1);
        var resultRef = new AtomicReference<WampMessage>();
        caller.onMessage(m -> {
            if (m.type() == WampMessageType.RESULT && ((WampMessage.Result) m).requestId() == callRequestId) {
                resultRef.set(m);
                callLatch.countDown();
            }
        });
        caller.call(callRequestId, "com.example.add", List.of(10, 20));
        assertThat(callLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        var result = (WampMessage.Result) resultRef.get();
        assertThat(result.args()).containsExactly(30);

        callee.unregister(((WampMessage.Registered) regAckRef.get()).registrationId());
        callee.close();
        caller.close();
    }

    // ── Distributed isolation (the instances are independent routers) ───

    @Test
    void distributedIsolation_noSharedRegistration_orEventSpace() throws Exception {
        // Instance 1 hosts the procedure AND the subscriber
        var callee = new WampWebSocketClient(uri1, REALM1, serializer);
        callee.connect();
        assertThat(callee.receive()).isInstanceOf(WampMessage.Welcome.class);
        var registerLatch = new CountDownLatch(1);
        var regAckRef = new AtomicReference<WampMessage>();
        callee.onMessage(m -> {
            if (m.type() == WampMessageType.REGISTERED) {
                regAckRef.set(m);
                registerLatch.countDown();
            }
        });
        callee.register("com.example.add");
        assertThat(registerLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        // A caller on INSTANCE 2 with the same procedure URI — the
        // registration does not cross the instance boundary
        var caller = new WampWebSocketClient(uri2, REALM2, serializer);
        caller.connect();
        assertThat(caller.receive()).isInstanceOf(WampMessage.Welcome.class);
        var errorLatch = new CountDownLatch(1);
        var errorRef = new AtomicReference<WampMessage>();
        caller.onMessage(m -> {
            if (m.type() == WampMessageType.ERROR) {
                errorRef.set(m);
                errorLatch.countDown();
            }
        });
        caller.call(77, "com.example.add", List.of(1, 2));
        assertThat(errorLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS))
                .as("cross-instance CALL ends in an error, not a result").isTrue();
        // The pinned reference (crossbario/crossbar:latest = 21.1.1) sends the
        // no-such-procedure error URI in underscore form — the spec text's
        // camelCase wamp.error.noSuchProcedure is the same URI under the
        // spec's naming convention. The isolation claim is "ERROR, not
        // RESULT"; the exact URI spelling is the reference's detail.
        assertThat(((WampMessage.Error) errorRef.get()).error()).contains("no_such_procedure");
        caller.close();

        // Event space: a subscriber on instance 1 for "shared.topic" must
        // NOT receive a publish from instance 2 (quiet-window assertion)
        var subscriber = new WampWebSocketClient(uri1, REALM1, serializer);
        subscriber.connect();
        assertThat(subscriber.receive()).isInstanceOf(WampMessage.Welcome.class);
        var subscribeLatch = new CountDownLatch(1);
        var subAckRef = new AtomicReference<WampMessage>();
        subscriber.onMessage(m -> {
            if (m.type() == WampMessageType.SUBSCRIBED) {
                subAckRef.set(m);
                subscribeLatch.countDown();
            }
        });
        subscriber.subscribe("shared.topic");
        assertThat(subscribeLatch.await(BUDGET_SECONDS, TimeUnit.SECONDS)).isTrue();

        var publisher = new WampWebSocketClient(uri2, REALM2, serializer);
        publisher.connect();
        assertThat(publisher.receive()).isInstanceOf(WampMessage.Welcome.class);
        var eventLatch = new CountDownLatch(1);
        subscriber.onMessage(m -> {
            if (m.type() == WampMessageType.EVENT) {
                eventLatch.countDown();
            }
        });
        publisher.publish("shared.topic", List.of("cross-instance"));

        // Quiet window: no EVENT may arrive from the other instance
        assertThat(eventLatch.await(QUIET_WINDOW_SECONDS, TimeUnit.SECONDS))
                .as("no cross-instance event within the quiet window").isFalse();

        subscriber.unsubscribe(((WampMessage.Subscribed) subAckRef.get()).subscriptionId());
        subscriber.close();
        publisher.close();
        callee.close();
    }
}

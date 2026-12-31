package ssg.rwamp.interop;

import ssg.legoflow.wamp.core.WampMessage;
import ssg.legoflow.wamp.core.transport.WampTransport;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * In-memory WAMP transport for the in-process interop cell.
 * Creates a connected pair of transports using blocking queues.
 * Local copy (per the RWAMP InMemoryTransport invariant): lego-flow's
 * InMemoryTransport is in test sources and not available as a transitive
 * dependency. Adds {@link #poll(long, TimeUnit)} for pump-loop shutdown
 * (the session module copy has only the blocking receive).
 */
class InMemoryTransport implements WampTransport {

    private final BlockingQueue<WampMessage> sendQueue;
    private final BlockingQueue<WampMessage> receiveQueue;
    private volatile boolean open = true;

    private InMemoryTransport(BlockingQueue<WampMessage> sendQueue,
                              BlockingQueue<WampMessage> receiveQueue) {
        this.sendQueue = sendQueue;
        this.receiveQueue = receiveQueue;
    }

    /**
     * Creates a connected pair of in-memory transports.
     *
     * @return array of two connected transports: [side A, side B] —
     *         a message sent on A is received on B and vice versa
     */
    static InMemoryTransport[] createPair() {
        var q1 = new LinkedBlockingQueue<WampMessage>();
        var q2 = new LinkedBlockingQueue<WampMessage>();
        return new InMemoryTransport[]{
                new InMemoryTransport(q1, q2),
                new InMemoryTransport(q2, q1)
        };
    }

    @Override
    public void send(WampMessage msg) {
        if (!open) throw new IllegalStateException("Transport is closed");
        sendQueue.offer(msg);
    }

    @Override
    public WampMessage receive() {
        try {
            return receiveQueue.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for message", e);
        }
    }

    /**
     * Bounded non-blocking receive: returns null if no message arrived within
     * the timeout. Used by the pump loops so they can observe {@link #isOpen()}
     * and exit instead of blocking forever after a peer close.
     */
    WampMessage poll(long timeout, TimeUnit unit) {
        try {
            return receiveQueue.poll(timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    @Override
    public void close() {
        open = false;
    }

    @Override
    public boolean isOpen() {
        return open;
    }
}

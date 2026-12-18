package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;

import java.util.function.IntConsumer;

/**
 * A NabtoClientListener that re-arms itself: connection events and mDNS results.
 *
 * Ported from the C++ wrapper's ConnectionEventsListenerImpl and
 * MdnsResolverImpl (cpp_wrapper/nabto_client_impl.hpp): every event is a new
 * future on the listener, and the next one is started from the callback of the
 * previous one. Each future is a {@link NativeOp}, so its out parameter stays
 * reachable while it is pending.
 *
 * The listener ends when a future resolves with anything other than OK, normally
 * STOPPED after {@link #close}. Arming and closing are serialized, so a listener
 * is never armed after it is freed.
 */
public final class NativeListener implements AutoCloseable {
    public interface Init {
        /** Binds the new listener, e.g. nabto_client_connection_events_init_listener. Returns the error code. */
        int init(Pointer listener);
    }

    public interface Next {
        /** Starts the wait for the next event, e.g. nabto_client_listener_connection_event(listener, future, out). */
        void next(Pointer listener, Pointer future, Memory out);
    }

    public interface Handler {
        /** An event, on an SDK callback thread. out is only valid during the call. */
        void event(Memory out);

        /** The listener ended with this error code, normally STOPPED. Called once. */
        default void ended(int error) {}
    }

    private final NativeResource resource;
    private final int outSize;
    private final Next next;
    private final Handler handler;
    private boolean closed; // guarded by this

    /**
     * Creates the listener and starts waiting for the first event. Returns the error
     * of init through check, which throws if it is not OK; the listener is freed then.
     */
    public NativeListener(ClientHandle client, Init init, int outSize, Next next, Handler handler,
                          IntConsumer check) {
        this.resource = new NativeResource(client, NabtoNative.nabto_client_listener_new(client.get()),
                NabtoNative::nabto_client_listener_stop, NabtoNative::nabto_client_listener_free);
        this.outSize = outSize;
        this.next = next;
        this.handler = handler;
        int ec = init.init(resource.get());
        if (ec != NativeConstants.OK) {
            close();
            check.accept(ec);
            return;
        }
        arm();
    }

    private synchronized void arm() {
        if (closed) {
            return;
        }
        Memory out = new Memory(outSize);
        out.clear();
        NativeOp op = new NativeOp(resource.client(), out);
        next.next(resource.get(), op.future, out);
        op.start(ec -> resolved(ec, out));
    }

    private void resolved(int ec, Memory out) {
        if (ec == NativeConstants.OK) {
            try {
                handler.event(out);
            } finally {
                arm();
            }
        } else {
            handler.ended(ec);
        }
    }

    /** Stops the listener, which ends the pending wait with STOPPED, and frees it. Idempotent. */
    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            resource.close();
        }
    }
}

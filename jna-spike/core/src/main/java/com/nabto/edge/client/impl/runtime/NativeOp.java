package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;

/**
 * One asynchronous SDK operation: a NabtoClientFuture, the native memory the SDK
 * reads or writes until the future resolves, and a reference to the client.
 *
 * Usage: create the op, pass {@link #future} to the nabto_client_* function that
 * starts the operation, then call {@link #start}. Blocking calls then use
 * {@link #await}.
 *
 * While the op is pending it is reachable from {@link #pending}, so neither its
 * buffers nor anything its completion uses can be garbage-collected while the
 * SDK may still use them. The callback itself is static, see {@link Dispatcher}.
 *
 * Ported from FutureImpl and FutureBufferImpl in cpp_wrapper/nabto_client_impl.hpp:
 * a future is only freed once it is resolved; if the client is stopped before the
 * callback could be set and the future is unresolved, the op is leaked on purpose,
 * since the SDK can still write to its buffers.
 */
public final class NativeOp {
    public interface Completion {
        /** Called once, on an SDK thread, or on the caller's thread if the client is stopped. */
        void resolved(int error);
    }

    private static final ConcurrentHashMap<Long, NativeOp> pending = new ConcurrentHashMap<>();
    private static final Set<NativeOp> leaked = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final AtomicLong ids = new AtomicLong();

    private final long id = ids.incrementAndGet();
    private final ClientHandle client;
    public final Pointer future;
    private final Memory[] buffers;
    private final CountDownLatch done = new CountDownLatch(1);
    private volatile Completion completion;
    private volatile int result;

    /** Holds a client reference until the op ends. buffers are kept alive until then. */
    public NativeOp(ClientHandle client, Memory... buffers) {
        client.retain();
        this.client = client;
        this.buffers = buffers;
        this.future = NabtoNative.nabto_client_future_new(client.get());
        if (future == null) {
            client.release();
            throw new OutOfMemoryError("nabto_client_future_new failed");
        }
    }

    public Memory buffer(int i) {
        return buffers[i];
    }

    /** Call after the nabto_client_* function that took {@link #future}. */
    public NativeOp start(Completion completion) {
        this.completion = completion;
        pending.put(id, this);
        int ec = NabtoNative.nabto_client_future_set_callback2(future, Dispatcher.ON_RESOLVED, new Pointer(id));
        if (ec != NativeConstants.OK) {
            // The client is stopped, so the callback is never called.
            pending.remove(id);
            endAfterStop();
        }
        return this;
    }

    public NativeOp start() {
        return start(null);
    }

    /**
     * Waits for the op and returns its error code. On an SDK callback thread this
     * would deadlock, so it returns COULD_BLOCK, as nabto_client_future_wait does.
     */
    public int await() {
        if (Dispatcher.onCallbackThread()) {
            return NativeConstants.COULD_BLOCK;
        }
        boolean interrupted = false;
        while (true) {
            try {
                done.await();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
        return result;
    }

    static void complete(long id, int error) {
        NativeOp op = pending.remove(id);
        if (op == null) {
            return; // cannot happen: each id is armed once
        }
        op.finish(error, true);
    }

    private void endAfterStop() {
        int ec = NabtoNative.nabto_client_future_error_code(future);
        if (ec != NativeConstants.FUTURE_NOT_RESOLVED) {
            finish(ec, true);
        } else {
            leaked.add(this);
            finish(NativeConstants.STOPPED, false);
        }
    }

    private void finish(int error, boolean freeFuture) {
        result = error;
        try {
            Completion c = completion;
            if (c != null) {
                c.resolved(error);
            }
        } catch (Throwable t) {
            // An exception must not unwind into the SDK. The public API logs these.
            UncaughtCallbackExceptions.report(t);
        } finally {
            completion = null;
            if (freeFuture) {
                NabtoNative.nabto_client_future_free(future);
            }
            done.countDown();
            client.release();
        }
    }

    /** For tests. */
    public static int pendingCount() {
        return pending.size();
    }

    /** For tests. */
    public static int leakedCount() {
        return leaked.size();
    }
}

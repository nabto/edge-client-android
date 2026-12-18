package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;
import com.sun.jna.Pointer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Owns a NabtoClient. Ported from ClientHandle and ~ContextImpl in the SDK's
 * cpp_wrapper/nabto_client_impl.hpp.
 *
 * The owner (NabtoClient) holds one reference, and every native resource and
 * every pending operation holds one more, so the client is freed when the last of
 * them is released. Stopping is separate: the owner stops the client when it is
 * closed, which resolves all pending operations.
 *
 * stop2 and free2 fail with COULD_BLOCK on an SDK callback thread. The release
 * that ends a pending operation happens on exactly that thread, so both are then
 * done on a separate thread. One thread keeps stop before free.
 */
public final class ClientHandle {
    private static final AtomicLong ids = new AtomicLong();
    private static final ExecutorService offCallbackThread = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "nabto-stop");
        t.setDaemon(true);
        return t;
    });

    public final long id = ids.incrementAndGet();
    private final Pointer client;
    private final AtomicInteger references = new AtomicInteger(1);
    private final AtomicBoolean stopped = new AtomicBoolean();
    // True while a stop runs on offCallbackThread; a free must then queue behind it.
    private volatile boolean stopQueued;

    public ClientHandle() {
        client = NabtoNative.nabto_client_new();
        if (client == null) {
            throw new OutOfMemoryError("nabto_client_new failed");
        }
    }

    /** The client pointer. Only valid while the caller holds a reference. */
    public Pointer get() {
        return client;
    }

    public void retain() {
        while (true) {
            int n = references.get();
            if (n == 0) {
                throw new IllegalStateException("The client is freed");
            }
            if (references.compareAndSet(n, n + 1)) {
                return;
            }
        }
    }

    public void release() {
        int n = references.decrementAndGet();
        if (n == 0) {
            free();
        } else if (n < 0) {
            throw new IllegalStateException("ClientHandle released too many times");
        }
    }

    public boolean isStopped() {
        return stopped.get();
    }

    /** Stops the client. Pending operations resolve, normally with STOPPED. Idempotent. */
    public void stop() {
        if (!stopped.compareAndSet(false, true)) {
            return;
        }
        if (Dispatcher.onCallbackThread()
                || NabtoNative.nabto_client_stop2(client) == NativeConstants.COULD_BLOCK) {
            stopQueued = true;
            offCallbackThread.execute(() -> {
                NabtoNative.nabto_client_stop2(client);
                afterStop();
                stopQueued = false;
            });
        } else {
            afterStop();
        }
    }

    private void afterStop() {
        NativeLog.detach(this);
    }

    private void free() {
        if (stopQueued || Dispatcher.onCallbackThread()) {
            offCallbackThread.execute(this::freeNow);
        } else {
            freeNow();
        }
    }

    private void freeNow() {
        NativeLog.detach(this);
        if (NabtoNative.nabto_client_free2(client) == NativeConstants.COULD_BLOCK) {
            // A callback thread Dispatcher does not know about, such as the log callback.
            offCallbackThread.execute(this::freeNow);
        }
    }

    /** Waits until queued stop and free calls have run. For tests. */
    public static void drainForTests() throws Exception {
        offCallbackThread.submit(() -> {}).get();
    }
}

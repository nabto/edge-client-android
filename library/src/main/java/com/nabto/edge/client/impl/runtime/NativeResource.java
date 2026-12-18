package com.nabto.edge.client.impl.runtime;

import com.sun.jna.Pointer;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * A native object (connection, CoAP request, stream) and the functions that stop
 * and free it. Holds a client reference until it is closed.
 *
 * The impl classes register {@code resource::close} with CleanerService, so an
 * object the app never closes is freed after garbage collection. The cleanup
 * action captures only this resource, never the impl object.
 */
public final class NativeResource implements AutoCloseable {
    private final ClientHandle client;
    private final Pointer pointer;
    private final Consumer<Pointer> stop;
    private final Consumer<Pointer> free;
    private final AtomicBoolean closed = new AtomicBoolean();

    public NativeResource(ClientHandle client, Pointer pointer, Consumer<Pointer> stop, Consumer<Pointer> free) {
        if (pointer == null) {
            throw new OutOfMemoryError("allocation failed");
        }
        client.retain();
        this.client = client;
        this.pointer = pointer;
        this.stop = stop;
        this.free = free;
    }

    public Pointer get() {
        if (closed.get()) {
            throw new IllegalStateException("closed");
        }
        return pointer;
    }

    public ClientHandle client() {
        return client;
    }

    /**
     * Stops the object, which resolves its pending operations, then frees it.
     * Pending operations hold their own client reference.
     */
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            stop.accept(pointer);
            free.accept(pointer);
            client.release();
        }
    }
}

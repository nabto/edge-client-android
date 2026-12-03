package com.nabto.edge.client.impl;

import java.util.concurrent.atomic.AtomicLong;

/**
 * A handle from NabtoClientNative which is freed at most once. After it is freed get() returns 0,
 * which the native library rejects with INVALID_ARGUMENT instead of using a freed object.
 */
final class NativeHandle {
    interface Free {
        void free(long handle);
    }

    private final AtomicLong handle;
    private final Free free;

    NativeHandle(long handle, Free free) {
        this.handle = new AtomicLong(handle);
        this.free = free;
    }

    long get() {
        return handle.get();
    }

    void free() {
        long h = handle.getAndSet(0);
        if (h != 0) {
            free.free(h);
        }
    }
}

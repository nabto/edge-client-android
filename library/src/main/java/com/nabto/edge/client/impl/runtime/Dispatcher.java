package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.sun.jna.CallbackThreadInitializer;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

/**
 * The only future callback ever passed to nabto_client_future_set_callback2.
 *
 * It is a static final field, so it can never be garbage-collected while the SDK
 * holds it, and JNA creates one native trampoline for it. The data argument is
 * the id of the pending {@link NativeOp}.
 */
final class Dispatcher {
    private Dispatcher() {}

    private static final ThreadLocal<Boolean> inCallback = new ThreadLocal<>();

    static final class OnResolved implements NabtoNative.FutureCallback {
        @Override
        public void invoke(Pointer future, int error, Pointer data) {
            inCallback.set(Boolean.TRUE);
            try {
                NativeOp.complete(Pointer.nativeValue(data), error);
            } finally {
                inCallback.remove();
            }
        }
    }

    static final OnResolved ON_RESOLVED = new OnResolved();

    static {
        // Keep SDK threads attached to the VM between callbacks, as daemon threads.
        Native.setCallbackThreadInitializer(ON_RESOLVED,
                new CallbackThreadInitializer(true, false, "nabto-callback"));
    }

    /** True on an SDK callback thread, where blocking SDK calls fail with COULD_BLOCK. */
    static boolean onCallbackThread() {
        return inCallback.get() != null;
    }
}

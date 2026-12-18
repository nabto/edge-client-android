package com.nabto.edge.client.impl.runtime.fixture;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;

/** A failed SDK call. Phase 2 maps these to the public exception types. */
public class NativeError extends RuntimeException {
    public final int errorCode;

    public NativeError(int errorCode) {
        super(NabtoNative.nabto_client_error_get_string(errorCode) + ": "
                + NabtoNative.nabto_client_error_get_message(errorCode));
        this.errorCode = errorCode;
    }

    public String name() {
        return NabtoNative.nabto_client_error_get_string(errorCode);
    }

    public static void check(int ec) {
        if (ec != NativeConstants.OK) {
            throw new NativeError(ec);
        }
    }
}

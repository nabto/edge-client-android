package com.nabto.edge.client.impl;

import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Optional;
import com.nabto.edge.client.NabtoCallback;
import com.nabto.edge.client.NabtoRuntimeException;
import com.nabto.edge.client.jni.NativeCallback;
import com.nabto.edge.client.jni.NativeException;

public class Util {

    public static void logUnhandledCallbackException(Throwable t) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        Log.e("nabto", "Callback into application from SDK threw an exception (will not be propagated to Nabto Client SDK as this will cause crash):  " + sw);
    }

    static NabtoRuntimeException runtimeException(NativeException e) {
        NabtoRuntimeException r = new NabtoRuntimeException(e.getErrorCode());
        r.initCause(e);
        return r;
    }

    public static NativeCallback makeCallback(NabtoCallback<Void> callback) {
        // Most of the native callbacks used just pass through to a NabtoCallback like this
        return (errorCode, result) -> {
            try {
                callback.run(errorCode, Optional.empty());
            } catch (Throwable t) {
                logUnhandledCallbackException(t);
            }
        };
    }

    public static NativeCallback makeCallbackBuffer(NabtoCallback<byte[]> callback) {
        return (errorCode, result) -> {
            try {
                callback.run(errorCode, Optional.ofNullable((byte[]) result));
            } catch (Throwable t) {
                logUnhandledCallbackException(t);
            }
        };
    }
}

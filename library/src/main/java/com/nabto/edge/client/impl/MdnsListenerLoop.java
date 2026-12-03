package com.nabto.edge.client.impl;

import com.nabto.edge.client.MdnsResult;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeCallback;
import com.nabto.edge.client.jni.NativeException;
import com.nabto.edge.client.jni.NativeMdnsResult;

import java.util.function.Consumer;

/**
 * Waits for mDNS results on a listener until it is stopped and passes each result on.
 */
class MdnsListenerLoop implements NativeCallback {
    private final NativeHandle listener;
    private final Consumer<MdnsResult> onResult;

    MdnsListenerLoop(NativeHandle listener, Consumer<MdnsResult> onResult) {
        this.listener = listener;
        this.onResult = onResult;
    }

    void listen() {
        try {
            NabtoClientNative.mdnsListenerNext(listener.get(), this);
        } catch (NativeException e) {
            // The listener or the client is stopped, there are no more results.
        }
    }

    @Override
    public void onResult(int errorCode, Object result) {
        if (errorCode != NabtoClientNative.EC_OK) {
            // The listener is stopped, there are no more results.
            return;
        }
        try {
            onResult.accept(new MdnsResultImpl((NativeMdnsResult) result));
        } catch (Throwable t) {
            Util.logUnhandledCallbackException(t);
        }
        listen();
    }
}

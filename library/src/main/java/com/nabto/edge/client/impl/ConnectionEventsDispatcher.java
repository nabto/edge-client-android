package com.nabto.edge.client.impl;

import com.nabto.edge.client.ConnectionEventsCallback;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeCallback;
import com.nabto.edge.client.jni.NativeException;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Listens for the events of a connection for as long as the connection lives and passes them on
 * to the registered callbacks. It does not reference the ConnectionImpl, such that the pending
 * native wait does not keep the connection from being cleaned up.
 */
class ConnectionEventsDispatcher implements NativeCallback {
    private final NativeHandle listener;
    private final Set<ConnectionEventsCallback> callbacks = new CopyOnWriteArraySet<>();

    ConnectionEventsDispatcher(NativeHandle listener) {
        this.listener = listener;
    }

    void add(ConnectionEventsCallback callback) {
        callbacks.add(callback);
    }

    void remove(ConnectionEventsCallback callback) {
        callbacks.remove(callback);
    }

    void listen() {
        try {
            NabtoClientNative.connectionEventsListenerNext(listener.get(), this);
        } catch (NativeException e) {
            // The listener or the client is stopped, there are no more events.
        }
    }

    @Override
    public void onResult(int errorCode, Object result) {
        if (errorCode != NabtoClientNative.EC_OK) {
            // The listener is stopped, there are no more events.
            return;
        }
        int event = (Integer) result;
        for (ConnectionEventsCallback callback : callbacks) {
            try {
                callback.onEvent(event);
            } catch (Throwable t) {
                Util.logUnhandledCallbackException(t);
            }
        }
        listen();
    }
}

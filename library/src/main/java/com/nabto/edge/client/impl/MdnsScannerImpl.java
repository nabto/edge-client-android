package com.nabto.edge.client.impl;

import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import android.net.wifi.WifiManager;

import com.nabto.edge.client.MdnsResult;
import com.nabto.edge.client.MdnsScanner;
import com.nabto.edge.client.MdnsResultListener;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

public class MdnsScannerImpl implements MdnsScanner, AutoCloseable {
    // Keeps the client from being cleaned up while the scanner is in use.
    private final NabtoClientImpl clientImpl;
    private final NativeHandle client;
    private CleanerService.Cleanable listenerCleanable;
    private WifiManager.MulticastLock multicastLock;
    private WifiManager.WifiLock wifiLock;
    // Called from the SDK callback thread while the application may add or remove listeners.
    private final Set<MdnsResultListener> listeners = new CopyOnWriteArraySet<>();
    private String subtype;
    private boolean started = false;

    MdnsScannerImpl(NabtoClientImpl clientImpl, NativeHandle client, String subtype, WifiManager.MulticastLock multicastLock, WifiManager.WifiLock wifiLock) {
        this.clientImpl = clientImpl;
        this.client = client;
        this.multicastLock = multicastLock;
        this.wifiLock = wifiLock;
        this.subtype = subtype;
    }

    @Override
    public void start() {
        if (!started)
        {
            NativeHandle listener;
            try {
                listener = new NativeHandle(NabtoClientNative.mdnsListenerNew(client.get(), subtype), NabtoClientNative::listenerFree);
            } catch (NativeException e) {
                throw Util.runtimeException(e);
            }
            started = true;
            multicastLock.acquire();
            wifiLock.acquire();
            listenerCleanable = createAndRegisterCleanable(this, listener);
            new MdnsListenerLoop(listener, createResultHandler(listeners)).listen();
        }
    }

    @Override
    public void stop() {
        if (started)
        {
            started = false;
            multicastLock.release();
            wifiLock.release();
            listenerCleanable.clean();
            listenerCleanable = null;
        }
    }

    @Override
    public boolean isStarted() {
        return started;
    }

    @Override
    public void addMdnsResultReceiver(MdnsResultListener receiver) {
        listeners.add(receiver);
    }

    @Override
    public void removeMdnsResultReceiver(MdnsResultListener receiver) {
        listeners.remove(receiver);
    }

    @Override
    public void close() throws Exception {
        stop();
    }

    /// static helper to ensure no "this" is captured accidentally by the pending native wait
    private static java.util.function.Consumer<MdnsResult> createResultHandler(Set<MdnsResultListener> listeners) {
        return result -> {
            for (MdnsResultListener listener : listeners)
            {
                try {
                    listener.onChange(result);
                } catch(Throwable t) {
                    Util.logUnhandledCallbackException(t);
                }
            }
        };
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }
}

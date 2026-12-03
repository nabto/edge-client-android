package com.nabto.edge.client.impl;

import com.nabto.edge.client.MdnsResultListener;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

@Deprecated
public class MdnsResultScanner implements AutoCloseable {

    // Keeps the client from being cleaned up while the scanner is in use.
    private final NabtoClientImpl clientImpl;
    private final NativeHandle listener;
    private final CleanerService.Cleanable cleanable;

    MdnsResultScanner(NabtoClientImpl clientImpl, NativeHandle client, MdnsResultListener listener, String subtype)
    {
        this.clientImpl = clientImpl;
        try {
            this.listener = new NativeHandle(NabtoClientNative.mdnsListenerNew(client.get(), subtype), NabtoClientNative::listenerFree);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
        this.cleanable = createAndRegisterCleanable(this, this.listener);
        new MdnsListenerLoop(this.listener, listener::onChange).listen();
    }

    public void stop() {
        try {
            NabtoClientNative.listenerStop(listener.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void close() throws Exception {
        stop();
        this.cleanable.clean();
    }

    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }

}

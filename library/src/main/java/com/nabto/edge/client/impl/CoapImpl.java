package com.nabto.edge.client.impl;

import com.nabto.edge.client.NabtoCallback;
import com.nabto.edge.client.Coap;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

public class CoapImpl implements Coap, AutoCloseable {
    // Keeps the connection from being cleaned up while the request is in use.
    private final ConnectionImpl connection;
    private final NativeHandle coap;
    private final CleanerService.Cleanable cleanable;

    CoapImpl(ConnectionImpl connection, long coap) {
        this.connection = connection;
        this.coap = new NativeHandle(coap, NabtoClientNative::coapFree);
        this.cleanable = createAndRegisterCleanable(this, this.coap);
    }

    public void setRequestPayload(int contentFormat, byte[] payload)
    {
        try {
            NabtoClientNative.coapSetRequestPayload(coap.get(), contentFormat, payload);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void execute()
    {
        try {
            NabtoClientNative.coapExecute(coap.get(), null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void executeCallback(NabtoCallback callback)
    {
        try {
            NabtoClientNative.coapExecute(coap.get(), Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public int getResponseStatusCode()
    {
        try {
            return NabtoClientNative.coapGetResponseStatusCode(coap.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }

    }
    public int getResponseContentFormat()
    {
        try {
            return NabtoClientNative.coapGetResponseContentFormat(coap.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }

    }
    public byte[] getResponsePayload()
    {
        try {
            return NabtoClientNative.coapGetResponsePayload(coap.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }

    }

    @Override
    public void close() {
        cleanable.clean();
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }
}

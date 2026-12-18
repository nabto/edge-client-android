package com.nabto.edge.client.impl.runtime.fixture;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;
import com.nabto.edge.client.impl.runtime.NativeOp;
import com.nabto.edge.client.impl.runtime.NativeResource;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

public final class JnaCoap implements AutoCloseable {
    private final NativeResource resource;

    JnaCoap(JnaConnection connection, String method, String path) {
        resource = new NativeResource(connection.resource.client(),
                NabtoNative.nabto_client_coap_new(connection.resource.get(), method, path),
                NabtoNative::nabto_client_coap_stop, NabtoNative::nabto_client_coap_free);
    }

    public void setRequestPayload(int contentFormat, byte[] payload) {
        // The SDK copies the payload, so the memory only has to live during the call.
        Memory m = new Memory(Math.max(1, payload.length));
        m.write(0, payload, 0, payload.length);
        NativeError.check(NabtoNative.coapSetRequestPayload(resource.get(), contentFormat, m, payload.length));
    }

    public void execute() {
        NativeError.check(executeAsync(null).await());
    }

    public NativeOp executeAsync(NativeOp.Completion completion) {
        NativeOp op = new NativeOp(resource.client());
        NabtoNative.nabto_client_coap_execute(resource.get(), op.future);
        return op.start(completion);
    }

    public int responseStatusCode() {
        Memory out = new Memory(2);
        NativeError.check(NabtoNative.nabto_client_coap_get_response_status_code(resource.get(), out));
        return out.getShort(0) & 0xffff;
    }

    public int responseContentFormat() {
        Memory out = new Memory(2);
        int ec = NabtoNative.nabto_client_coap_get_response_content_format(resource.get(), out);
        if (ec == NativeConstants.NO_DATA) {
            return -1;
        }
        NativeError.check(ec);
        return out.getShort(0) & 0xffff;
    }

    /** The payload is owned by the CoAP object, so it is copied. */
    public byte[] responsePayload() {
        Memory payload = new Memory(Native.POINTER_SIZE);
        Memory length = new Memory(Native.SIZE_T_SIZE);
        int ec = NabtoNative.nabto_client_coap_get_response_payload(resource.get(), payload, length);
        if (ec == NativeConstants.NO_DATA) {
            return new byte[0];
        }
        NativeError.check(ec);
        Pointer p = payload.getPointer(0);
        return p.getByteArray(0, (int) NabtoNative.readSizeT(length));
    }

    @Override
    public void close() {
        resource.close();
    }
}

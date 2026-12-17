package com.nabto.edge.client.jnaspike;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.runtime.ClientHandle;
import com.nabto.edge.client.impl.runtime.NativeOp;
import com.nabto.edge.client.impl.runtime.NativeResource;

public final class JnaConnection implements AutoCloseable {
    final NativeResource resource;

    JnaConnection(ClientHandle client) {
        resource = new NativeResource(client, NabtoNative.nabto_client_connection_new(client.get()),
                NabtoNative::nabto_client_connection_stop, NabtoNative::nabto_client_connection_free);
    }

    public void setOptions(String json) {
        NativeError.check(NabtoNative.nabto_client_connection_set_options(resource.get(), json));
    }

    public void connect() {
        NativeError.check(connectAsync(null).await());
    }

    public NativeOp connectAsync(NativeOp.Completion completion) {
        NativeOp op = new NativeOp(resource.client());
        NabtoNative.nabto_client_connection_connect(resource.get(), op.future);
        return op.start(completion);
    }

    public int localChannelErrorCode() {
        return NabtoNative.nabto_client_connection_get_local_channel_error_code(resource.get());
    }

    public int remoteChannelErrorCode() {
        return NabtoNative.nabto_client_connection_get_remote_channel_error_code(resource.get());
    }

    public String deviceFingerprint() {
        return JnaClient.takeString(out -> NabtoNative.nabto_client_connection_get_device_fingerprint(resource.get(), out));
    }

    public JnaCoap createCoap(String method, String path) {
        return new JnaCoap(this, method, path);
    }

    public JnaStream createStream() {
        return new JnaStream(this);
    }

    /** Graceful close of the connection; returns the error code. */
    public int connectionClose() {
        NativeOp op = new NativeOp(resource.client());
        NabtoNative.nabto_client_connection_close(resource.get(), op.future);
        return op.start().await();
    }

    @Override
    public void close() {
        resource.close();
    }
}

package com.nabto.edge.client.impl.runtime.fixture;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.runtime.ClientHandle;
import com.nabto.edge.client.impl.runtime.NativeListener;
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

    public interface EventHandler {
        void event(int event);

        default void ended(int error) {}
    }

    /** Listens for connection events until the listener is closed. */
    public NativeListener connectionEvents(EventHandler handler) {
        return new NativeListener(resource.client(),
                listener -> NabtoNative.nabto_client_connection_events_init_listener(resource.get(), listener),
                4, NabtoNative::nabto_client_listener_connection_event,
                new NativeListener.Handler() {
                    @Override
                    public void event(com.sun.jna.Memory out) {
                        handler.event(out.getInt(0));
                    }

                    @Override
                    public void ended(int error) {
                        handler.ended(error);
                    }
                }, NativeError::check);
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

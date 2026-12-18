package com.nabto.edge.client.impl.runtime.fixture;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.runtime.ClientHandle;
import com.nabto.edge.client.impl.runtime.NativeListener;
import com.nabto.edge.client.impl.runtime.NativeLog;
import com.nabto.edge.client.impl.runtime.NativeStrings;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

import java.util.function.Consumer;

/**
 * The host tests' stand-in for NabtoClientImpl until phase 2 ports it: just enough API to connect, run CoAP
 * requests and streams, and log. Not the public API.
 */
public final class JnaClient implements AutoCloseable {
    private final ClientHandle handle = new ClientHandle();

    public static String version() {
        return NabtoNative.nabto_client_version();
    }

    public ClientHandle handle() {
        return handle;
    }

    public String createPrivateKey() {
        return takeString(out -> NabtoNative.nabto_client_create_private_key(handle.get(), out));
    }

    public void setLogSink(NativeLog.Sink sink, String level) {
        NativeLog.attach(handle, sink, level);
    }

    /** Binds the client's sockets to an Android Network, see Network.getNetworkHandle(). */
    public void setWifiNetworkHandle(long networkHandle) {
        NabtoNative.nabto_client_android_set_wifi_network_handle(handle.get(), networkHandle);
    }

    /** An mDNS result, copied; the native result is freed. */
    public static final class MdnsResult {
        public final String productId;
        public final String deviceId;
        public final String serviceInstanceName;
        public final String txtItems;
        public final int action;

        MdnsResult(Pointer r) {
            productId = NabtoNative.nabto_client_mdns_result_get_product_id(r);
            deviceId = NabtoNative.nabto_client_mdns_result_get_device_id(r);
            serviceInstanceName = NabtoNative.nabto_client_mdns_result_get_service_instance_name(r);
            txtItems = NabtoNative.nabto_client_mdns_result_get_txt_items(r);
            action = NabtoNative.nabto_client_mdns_result_get_action(r);
        }
    }

    /** Scans for devices with the subtype ("" for all) until the listener is closed. */
    public NativeListener mdnsResults(String subtype, Consumer<MdnsResult> handler) {
        return new NativeListener(handle,
                listener -> NabtoNative.nabto_client_mdns_resolver_init_listener(handle.get(), listener, subtype),
                Native.POINTER_SIZE, NabtoNative::nabto_client_listener_new_mdns_result,
                out -> {
                    Pointer r = out.getPointer(0);
                    try {
                        handler.accept(new MdnsResult(r));
                    } finally {
                        NabtoNative.nabto_client_mdns_result_free(r);
                    }
                }, NativeError::check);
    }

    public JnaConnection createConnection() {
        return new JnaConnection(handle);
    }

    /** Stops the client, which resolves every pending operation, and drops the owner's reference. */
    @Override
    public void close() {
        handle.stop();
        handle.release();
    }

    /** Calls a function with a char** out parameter, copies the string and frees it. */
    static String takeString(NativeStrings.Call f) {
        return NativeStrings.take(f, NativeError::check);
    }
}

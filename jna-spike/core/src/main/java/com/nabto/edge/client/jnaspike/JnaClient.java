package com.nabto.edge.client.jnaspike;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.runtime.ClientHandle;
import com.nabto.edge.client.impl.runtime.NativeLog;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

/**
 * The spike's stand-in for NabtoClientImpl: just enough API to connect, run CoAP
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

    public JnaConnection createConnection() {
        return new JnaConnection(handle);
    }

    /** Stops the client, which resolves every pending operation, and drops the owner's reference. */
    @Override
    public void close() {
        handle.stop();
        handle.release();
    }

    interface StringCall {
        int call(Pointer out);
    }

    /** Calls a function with a char** out parameter, copies the string and frees it. */
    static String takeString(StringCall f) {
        Memory out = new Memory(Native.POINTER_SIZE);
        out.setPointer(0, null);
        NativeError.check(f.call(out));
        Pointer s = out.getPointer(0);
        try {
            return s.getString(0, "UTF-8");
        } finally {
            NabtoNative.nabto_client_string_free(s);
        }
    }
}

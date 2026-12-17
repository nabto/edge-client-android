package com.nabto.edge.client.impl.jna;

import com.sun.jna.Callback;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.util.Collections;

/**
 * JNA direct mapping of the client SDK C API (nabto_client.h,
 * nabto_client_experimental.h, nabto_client_android.h).
 *
 * One method per C function, with no logic. Types:
 *  - opaque handles and buffers: Pointer
 *  - NabtoClientError, uint32_t: int
 *  - uint16_t: short
 *  - size_t: long on 64-bit ABIs and int on 32-bit ABIs. Functions taking a size_t
 *    have both bindings; callers use the helpers at the end of this class.
 *  - uint64_t: long
 *  - out parameters (char**, size_t*, uint16_t*): Pointer to memory owned by the caller
 *
 * The spike binds the subset needed for connect, CoAP, streams and logging.
 */
public final class NabtoNative {
    public static final NativeLibrary LIBRARY = NativeLibrary.getInstance("nabto_client",
            Collections.singletonMap(Library.OPTION_STRING_ENCODING, "UTF-8"));

    static {
        Native.register(NabtoNative.class, LIBRARY);
    }

    private NabtoNative() {}

    public interface FutureCallback extends Callback {
        void invoke(Pointer future, int error, Pointer data);
    }

    public interface LogCallback extends Callback {
        void invoke(Pointer message, Pointer data);
    }

    public static final boolean SIZE_T_IS_64 = Native.SIZE_T_SIZE == 8;

    // Client
    public static native Pointer nabto_client_new();
    public static native int nabto_client_free2(Pointer client);
    public static native int nabto_client_stop2(Pointer client);
    public static native String nabto_client_version();
    public static native int nabto_client_create_private_key(Pointer client, Pointer privateKey);
    public static native void nabto_client_string_free(Pointer string);
    public static native String nabto_client_error_get_string(int error);
    public static native String nabto_client_error_get_message(int error);
    public static native int nabto_client_set_log_callback(Pointer client, LogCallback callback, Pointer data);
    public static native int nabto_client_set_log_level(Pointer client, String level);
    public static native Pointer nabto_client_log_message_get_module(Pointer message);
    public static native void nabto_client_android_set_wifi_network_handle(Pointer client, long network);

    // Futures
    public static native Pointer nabto_client_future_new(Pointer client);
    public static native void nabto_client_future_free(Pointer future);
    public static native int nabto_client_future_set_callback2(Pointer future, FutureCallback callback, Pointer data);
    public static native int nabto_client_future_error_code(Pointer future);

    // Connections
    public static native Pointer nabto_client_connection_new(Pointer client);
    public static native void nabto_client_connection_free(Pointer connection);
    public static native void nabto_client_connection_stop(Pointer connection);
    public static native int nabto_client_connection_set_options(Pointer connection, String json);
    public static native void nabto_client_connection_connect(Pointer connection, Pointer future);
    public static native void nabto_client_connection_close(Pointer connection, Pointer future);
    public static native int nabto_client_connection_get_device_fingerprint(Pointer connection, Pointer fingerprint);
    public static native int nabto_client_connection_get_local_channel_error_code(Pointer connection);
    public static native int nabto_client_connection_get_remote_channel_error_code(Pointer connection);

    // CoAP
    public static native Pointer nabto_client_coap_new(Pointer connection, String method, String path);
    public static native void nabto_client_coap_free(Pointer coap);
    public static native void nabto_client_coap_stop(Pointer coap);
    public static native int nabto_client_coap_set_request_payload(Pointer coap, short contentFormat, Pointer payload, long payloadLength);
    public static native int nabto_client_coap_set_request_payload(Pointer coap, short contentFormat, Pointer payload, int payloadLength);
    public static native void nabto_client_coap_execute(Pointer coap, Pointer future);
    public static native int nabto_client_coap_get_response_status_code(Pointer coap, Pointer statusCode);
    public static native int nabto_client_coap_get_response_content_format(Pointer coap, Pointer contentFormat);
    public static native int nabto_client_coap_get_response_payload(Pointer coap, Pointer payload, Pointer payloadLength);

    // Streams
    public static native Pointer nabto_client_stream_new(Pointer connection);
    public static native void nabto_client_stream_free(Pointer stream);
    public static native void nabto_client_stream_stop(Pointer stream);
    public static native void nabto_client_stream_open(Pointer stream, Pointer future, int port);
    public static native void nabto_client_stream_read_all(Pointer stream, Pointer future, Pointer buffer, long bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_all(Pointer stream, Pointer future, Pointer buffer, int bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_some(Pointer stream, Pointer future, Pointer buffer, long bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_some(Pointer stream, Pointer future, Pointer buffer, int bufferLength, Pointer readLength);
    public static native void nabto_client_stream_write(Pointer stream, Pointer future, Pointer buffer, long bufferLength);
    public static native void nabto_client_stream_write(Pointer stream, Pointer future, Pointer buffer, int bufferLength);
    public static native void nabto_client_stream_close(Pointer stream, Pointer future);

    // size_t helpers. NativeLong would also have the width of size_t on every
    // Android ABI, but direct mapping converts it through reflection on each call.

    public static long readSizeT(Pointer p) {
        return SIZE_T_IS_64 ? p.getLong(0) : (p.getInt(0) & 0xffffffffL);
    }

    public static int coapSetRequestPayload(Pointer coap, int contentFormat, Pointer payload, int length) {
        return SIZE_T_IS_64
                ? nabto_client_coap_set_request_payload(coap, (short) contentFormat, payload, (long) length)
                : nabto_client_coap_set_request_payload(coap, (short) contentFormat, payload, length);
    }

    public static void streamReadAll(Pointer stream, Pointer future, Pointer buffer, int length, Pointer readLength) {
        if (SIZE_T_IS_64) {
            nabto_client_stream_read_all(stream, future, buffer, (long) length, readLength);
        } else {
            nabto_client_stream_read_all(stream, future, buffer, length, readLength);
        }
    }

    public static void streamReadSome(Pointer stream, Pointer future, Pointer buffer, int length, Pointer readLength) {
        if (SIZE_T_IS_64) {
            nabto_client_stream_read_some(stream, future, buffer, (long) length, readLength);
        } else {
            nabto_client_stream_read_some(stream, future, buffer, length, readLength);
        }
    }

    public static void streamWrite(Pointer stream, Pointer future, Pointer buffer, int length) {
        if (SIZE_T_IS_64) {
            nabto_client_stream_write(stream, future, buffer, (long) length);
        } else {
            nabto_client_stream_write(stream, future, buffer, length);
        }
    }
}

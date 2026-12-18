package com.nabto.edge.client.impl.jna;

import com.sun.jna.Callback;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.util.Collections;

/**
 * JNA direct mapping of the client SDK C API: every function libnabto_client.so
 * exports from nabto_client.h, nabto_client_experimental.h and
 * nabto_client_android.h, except the NABTO_CLIENT_*_value() functions, which
 * {@link NativeConstants} replaces by reading the data symbols.
 *
 * One method per C function, with no logic. Types:
 *  - opaque handles and buffers: Pointer
 *  - NabtoClientError, int, uint32_t and the enums: int
 *  - uint16_t: short
 *  - size_t: long on 64-bit ABIs and int on 32-bit ABIs. Functions taking a size_t
 *    have both bindings; callers use the helpers at the end of this class.
 *  - uint64_t: long
 *  - const char* arguments, and returned const char* owned by the SDK: String (UTF-8)
 *  - out parameters (char**, void**, size_t*, uint16_t*, enums): Pointer to memory
 *    owned by the caller. A returned char* must be freed with nabto_client_string_free.
 *
 * Functions the SDK deprecates are bound, for the parity check against the
 * library's exports, and marked @Deprecated.
 */
public final class NabtoNative {
    public static final NativeLibrary LIBRARY = NativeLibrary.getInstance("nabto_client",
            Collections.singletonMap(Library.OPTION_STRING_ENCODING, "UTF-8"));

    static {
        Native.register(NabtoNative.class, LIBRARY);
    }

    private NabtoNative() {}

    /** NabtoClientFutureCallback */
    public interface FutureCallback extends Callback {
        void invoke(Pointer future, int error, Pointer data);
    }

    /** NabtoClientLogCallback */
    public interface LogCallback extends Callback {
        void invoke(Pointer message, Pointer data);
    }

    public static final boolean SIZE_T_IS_64 = Native.SIZE_T_SIZE == 8;

    // Client
    public static native Pointer nabto_client_new();
    @Deprecated public static native void nabto_client_free(Pointer client);
    public static native int nabto_client_free2(Pointer client);
    @Deprecated public static native void nabto_client_stop(Pointer client);
    public static native int nabto_client_stop2(Pointer client);
    public static native int nabto_client_create_private_key(Pointer client, Pointer privateKey);
    public static native void nabto_client_string_free(Pointer string);
    public static native String nabto_client_error_get_message(int error);
    public static native String nabto_client_error_get_string(int error);
    public static native String nabto_client_version();
    public static native int nabto_client_set_log_callback(Pointer client, LogCallback callback, Pointer data);
    public static native int nabto_client_set_log_level(Pointer client, String level);

    // Connections
    public static native Pointer nabto_client_connection_new(Pointer client);
    public static native void nabto_client_connection_free(Pointer connection);
    public static native void nabto_client_connection_stop(Pointer connection);
    public static native int nabto_client_connection_set_options(Pointer connection, String json);
    public static native int nabto_client_connection_get_options(Pointer connection, Pointer json);
    public static native int nabto_client_connection_set_product_id(Pointer connection, String productId);
    public static native int nabto_client_connection_set_device_id(Pointer connection, String deviceId);
    public static native int nabto_client_connection_set_server_api_key(Pointer connection, String serverApiKey);
    public static native int nabto_client_connection_set_server_key(Pointer connection, String serverKey);
    public static native int nabto_client_connection_set_server_jwt_token(Pointer connection, String jwt);
    public static native int nabto_client_connection_set_server_connect_token(Pointer connection, String sct);
    public static native int nabto_client_connection_set_application_name(Pointer connection, String appName);
    public static native int nabto_client_connection_set_application_version(Pointer connection, String appVersion);
    public static native int nabto_client_connection_set_server_url(Pointer connection, String endpoint);
    public static native int nabto_client_connection_set_private_key(Pointer connection, String privateKey);
    public static native int nabto_client_connection_get_device_fingerprint(Pointer connection, Pointer fingerprint);
    @Deprecated public static native int nabto_client_connection_get_device_fingerprint_hex(Pointer connection, Pointer fingerprint);
    @Deprecated public static native int nabto_client_connection_get_device_fingerprint_full_hex(Pointer connection, Pointer fingerprint);
    public static native int nabto_client_connection_get_client_fingerprint(Pointer connection, Pointer fingerprint);
    @Deprecated public static native int nabto_client_connection_get_client_fingerprint_hex(Pointer connection, Pointer fingerprint);
    @Deprecated public static native int nabto_client_connection_get_client_fingerprint_full_hex(Pointer connection, Pointer fingerprint);
    public static native int nabto_client_connection_get_type(Pointer connection, Pointer type);
    public static native int nabto_client_connection_enable_direct_candidates(Pointer connection);
    public static native int nabto_client_connection_add_direct_candidate(Pointer connection, String hostname, short port);
    public static native int nabto_client_connection_end_of_direct_candidates(Pointer connection);
    public static native void nabto_client_connection_connect(Pointer connection, Pointer future);
    public static native void nabto_client_connection_close(Pointer connection, Pointer future);
    public static native int nabto_client_connection_get_local_channel_error_code(Pointer connection);
    public static native int nabto_client_connection_get_remote_channel_error_code(Pointer connection);
    public static native int nabto_client_connection_get_direct_candidates_channel_error_code(Pointer connection);
    @Deprecated public static native int nabto_client_connection_get_info(Pointer connection, Pointer json);
    public static native void nabto_client_connection_password_authenticate(Pointer connection, String username, String password, Pointer future);
    public static native int nabto_client_connection_events_init_listener(Pointer connection, Pointer listener);
    public static native void nabto_client_listener_connection_event(Pointer listener, Pointer future, Pointer event);

    // Streams
    public static native Pointer nabto_client_stream_new(Pointer connection);
    public static native void nabto_client_stream_free(Pointer stream);
    @Deprecated public static native void nabto_client_stream_abort(Pointer stream);
    public static native void nabto_client_stream_stop(Pointer stream);
    public static native void nabto_client_stream_open(Pointer stream, Pointer future, int port);
    public static native void nabto_client_stream_read_all(Pointer stream, Pointer future, Pointer buffer, long bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_all(Pointer stream, Pointer future, Pointer buffer, int bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_some(Pointer stream, Pointer future, Pointer buffer, long bufferLength, Pointer readLength);
    public static native void nabto_client_stream_read_some(Pointer stream, Pointer future, Pointer buffer, int bufferLength, Pointer readLength);
    public static native void nabto_client_stream_write(Pointer stream, Pointer future, Pointer buffer, long bufferLength);
    public static native void nabto_client_stream_write(Pointer stream, Pointer future, Pointer buffer, int bufferLength);
    public static native void nabto_client_stream_close(Pointer stream, Pointer future);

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

    // TCP tunnels
    public static native Pointer nabto_client_tcp_tunnel_new(Pointer connection);
    public static native void nabto_client_tcp_tunnel_free(Pointer tunnel);
    public static native void nabto_client_tcp_tunnel_stop(Pointer tunnel);
    public static native void nabto_client_tcp_tunnel_open(Pointer tunnel, Pointer future, String service, short localPort);
    public static native void nabto_client_tcp_tunnel_close(Pointer tunnel, Pointer future);
    public static native int nabto_client_tcp_tunnel_get_local_port(Pointer tunnel, Pointer localPort);

    // mDNS
    public static native int nabto_client_mdns_resolver_init_listener(Pointer client, Pointer listener, String subtype);
    public static native void nabto_client_listener_new_mdns_result(Pointer listener, Pointer future, Pointer mdnsResult);
    public static native void nabto_client_mdns_result_free(Pointer result);
    public static native String nabto_client_mdns_result_get_device_id(Pointer result);
    public static native String nabto_client_mdns_result_get_product_id(Pointer result);
    public static native String nabto_client_mdns_result_get_service_instance_name(Pointer result);
    public static native String nabto_client_mdns_result_get_txt_items(Pointer result);
    public static native int nabto_client_mdns_result_get_action(Pointer result);

    // Futures
    public static native Pointer nabto_client_future_new(Pointer client);
    public static native void nabto_client_future_free(Pointer future);
    @Deprecated public static native int nabto_client_future_ready(Pointer future);
    @Deprecated public static native void nabto_client_future_set_callback(Pointer future, FutureCallback callback, Pointer data);
    public static native int nabto_client_future_set_callback2(Pointer future, FutureCallback callback, Pointer data);
    public static native int nabto_client_future_wait(Pointer future);
    public static native int nabto_client_future_timed_wait(Pointer future, long durationMillis);
    public static native int nabto_client_future_error_code(Pointer future);

    // Listeners
    public static native Pointer nabto_client_listener_new(Pointer client);
    public static native void nabto_client_listener_free(Pointer listener);
    public static native void nabto_client_listener_stop(Pointer listener);

    // nabto_client_experimental.h
    public static native int nabto_client_connection_set_certificate(Pointer connection, String certificate);
    public static native int nabto_client_log_message_get_severity(Pointer message);
    public static native String nabto_client_log_message_get_severity_string(Pointer message);
    public static native String nabto_client_log_message_get_module(Pointer message);
    public static native String nabto_client_log_message_get_file(Pointer message);
    public static native int nabto_client_log_message_get_line(Pointer message);
    public static native String nabto_client_log_message_get_message(Pointer message);
    public static native Pointer nabto_client_udp_tunnel_new(Pointer connection);
    public static native void nabto_client_udp_tunnel_free(Pointer tunnel);
    public static native void nabto_client_udp_tunnel_stop(Pointer tunnel);
    public static native int nabto_client_udp_tunnel_set_fragment_threshold(Pointer tunnel, long bytes);
    public static native int nabto_client_udp_tunnel_set_fragment_threshold(Pointer tunnel, int bytes);
    public static native void nabto_client_udp_tunnel_open(Pointer tunnel, Pointer future, String service, short localPort);
    public static native void nabto_client_udp_tunnel_close(Pointer tunnel, Pointer future);
    public static native int nabto_client_udp_tunnel_get_local_port(Pointer tunnel, Pointer localPort);

    // nabto_client_android.h
    public static native void nabto_client_android_set_wifi_network_handle(Pointer client, long network);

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

    public static int udpTunnelSetFragmentThreshold(Pointer tunnel, int bytes) {
        return SIZE_T_IS_64
                ? nabto_client_udp_tunnel_set_fragment_threshold(tunnel, (long) bytes)
                : nabto_client_udp_tunnel_set_fragment_threshold(tunnel, bytes);
    }
}

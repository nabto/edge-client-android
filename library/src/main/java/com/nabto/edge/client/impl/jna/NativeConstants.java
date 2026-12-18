package com.nabto.edge.client.impl.jna;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Error codes and connection events, read from the data symbols the library
 * exports (extern const NabtoClientError NABTO_CLIENT_EC_*, and
 * NABTO_CLIENT_CONNECTION_EVENT_*), so no value is hardcoded.
 */
public final class NativeConstants {
    private NativeConstants() {}

    /** The NABTO_CLIENT_EC_* names this wrapper reads, without the prefix. */
    public static final List<String> ERROR_CODE_NAMES = Collections.unmodifiableList(Arrays.asList(
            "OK", "ABORTED", "BAD_RESPONSE", "BAD_REQUEST", "CLOSED", "DNS", "EOF", "FORBIDDEN",
            "FUTURE_NOT_RESOLVED", "INVALID_ARGUMENT", "INVALID_STATE", "NOT_CONNECTED", "NOT_FOUND",
            "NOT_IMPLEMENTED", "NO_CHANNELS", "NO_DATA", "OPERATION_IN_PROGRESS", "PARSE", "PORT_IN_USE",
            "STOPPED", "TIMEOUT", "UNKNOWN", "NONE", "NOT_ATTACHED", "TOKEN_REJECTED", "COULD_BLOCK",
            "UNAUTHORIZED", "TOO_MANY_REQUESTS", "UNKNOWN_PRODUCT_ID", "UNKNOWN_DEVICE_ID",
            "UNKNOWN_SERVER_KEY", "CONNECTION_REFUSED", "DEVICE_INTERNAL_ERROR", "PRIVILEGED_PORT",
            "CERTIFICATE_VERIFICATION_FAILED", "RESPONSE_TOO_LARGE", "INTERNAL_ERROR"));

    /** The NABTO_CLIENT_CONNECTION_EVENT_* names, without the prefix. */
    public static final List<String> CONNECTION_EVENT_NAMES = Collections.unmodifiableList(Arrays.asList(
            "CONNECTED", "CLOSED", "CHANNEL_CHANGED", "WAITING_FOR_ATTACH"));

    /** The value of NABTO_CLIENT_EC_name. Throws UnsatisfiedLinkError if the library has no such code. */
    public static int errorCode(String name) {
        return NabtoNative.LIBRARY.getGlobalVariableAddress("NABTO_CLIENT_EC_" + name).getInt(0);
    }

    /** The value of NABTO_CLIENT_CONNECTION_EVENT_name. */
    public static int connectionEvent(String name) {
        return NabtoNative.LIBRARY.getGlobalVariableAddress("NABTO_CLIENT_CONNECTION_EVENT_" + name).getInt(0);
    }

    // The codes the runtime and impl layers branch on.
    public static final int OK = errorCode("OK");
    public static final int STOPPED = errorCode("STOPPED");
    public static final int COULD_BLOCK = errorCode("COULD_BLOCK");
    public static final int FUTURE_NOT_RESOLVED = errorCode("FUTURE_NOT_RESOLVED");
    public static final int EOF = errorCode("EOF");
    public static final int NO_CHANNELS = errorCode("NO_CHANNELS");
    public static final int INVALID_STATE = errorCode("INVALID_STATE");
    public static final int NO_DATA = errorCode("NO_DATA");

    public static final int CONNECTION_EVENT_CONNECTED = connectionEvent("CONNECTED");
    public static final int CONNECTION_EVENT_CLOSED = connectionEvent("CLOSED");
    public static final int CONNECTION_EVENT_CHANNEL_CHANGED = connectionEvent("CHANNEL_CHANGED");
    public static final int CONNECTION_EVENT_WAITING_FOR_ATTACH = connectionEvent("WAITING_FOR_ATTACH");
}

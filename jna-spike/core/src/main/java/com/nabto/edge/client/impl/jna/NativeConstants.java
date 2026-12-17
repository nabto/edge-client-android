package com.nabto.edge.client.impl.jna;

/**
 * Error codes read from the data symbols the library exports
 * (extern const NabtoClientError NABTO_CLIENT_EC_*), so nothing is hardcoded.
 */
public final class NativeConstants {
    private NativeConstants() {}

    public static int errorCode(String name) {
        return NabtoNative.LIBRARY.getGlobalVariableAddress("NABTO_CLIENT_EC_" + name).getInt(0);
    }

    public static final int OK = errorCode("OK");
    public static final int STOPPED = errorCode("STOPPED");
    public static final int COULD_BLOCK = errorCode("COULD_BLOCK");
    public static final int FUTURE_NOT_RESOLVED = errorCode("FUTURE_NOT_RESOLVED");
    public static final int EOF = errorCode("EOF");
    public static final int NO_CHANNELS = errorCode("NO_CHANNELS");
    public static final int INVALID_STATE = errorCode("INVALID_STATE");
    public static final int NO_DATA = errorCode("NO_DATA");
}

package com.nabto.edge.client;

import com.nabto.edge.client.jni.NabtoClientNative;

/**
 * This class wraps Nabto Edge SDK error codes.
 */
public class ErrorCode {
    private final int errorCode;

    public ErrorCode(int errorCode) {
        this.errorCode = errorCode;
    }

    /**
     * Get error description
     *
     * @return String describing the error
     */
    public String getDescription() {
        return NabtoClientNative.errorGetMessage(errorCode);
    }

    /**
     * Get the name of the error.
     *
     * @return The error name
     */
    public String getName() {
        return NabtoClientNative.errorGetString(errorCode);
    }

    /**
     * Get the error code.
     *
     * The error code can be one on the values listed in ErrorCodes
     *
     * @return The error code
     */
    public int getErrorCode() {
        return errorCode;
    }
}

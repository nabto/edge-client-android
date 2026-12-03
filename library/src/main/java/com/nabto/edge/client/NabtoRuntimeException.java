package com.nabto.edge.client;

import com.nabto.edge.client.NabtoException;

/**
 * Base class for Nabto specific runtime exceptions.
 */
public class NabtoRuntimeException extends RuntimeException implements NabtoException {
    private final int errorCode;

    public NabtoRuntimeException(int errorCode) {
        super(new ErrorCode(errorCode).getDescription());
        this.errorCode = errorCode;
    }

    /**
     * Access the underlying Nabto Edge Client SDK error code.
     *
     * @return The underlying Nabto Edge Client SDK error code.
     */
    public ErrorCode getErrorCode() {
        return new ErrorCode(errorCode);
    }
}

package com.nabto.edge.client;

/**
 * Base class for Nabto specific checked exceptions.
 */
public class NabtoCheckedException extends Exception implements NabtoException {
    private final int errorCode;

    public NabtoCheckedException(int errorCode) {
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

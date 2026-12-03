package com.nabto.edge.client;

/**
 * This exception is thrown if EOF is reached.
 */
public class NabtoEOFException extends NabtoCheckedException {
    public NabtoEOFException(int errorCode) {
        super(errorCode);
    }
}

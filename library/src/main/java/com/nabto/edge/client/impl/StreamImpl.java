package com.nabto.edge.client.impl;

import com.nabto.edge.client.ErrorCodes;
import com.nabto.edge.client.NabtoEOFException;
import com.nabto.edge.client.NabtoCallback;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

public class StreamImpl implements com.nabto.edge.client.Stream {

    // Keeps the connection from being cleaned up while the stream is in use.
    private final ConnectionImpl connection;
    NativeHandle stream;
    private final CleanerService.Cleanable cleanable;

    StreamImpl(ConnectionImpl connection, long stream) {
        this.connection = connection;
        this.stream = new NativeHandle(stream, NabtoClientNative::streamFree);
        this.cleanable = createAndRegisterCleanable(this, this.stream);
    }

    public void open(int streamPort) {
        try {
            NabtoClientNative.streamOpen(stream.get(), streamPort, null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void openCallback(int streamPort, NabtoCallback callback) {
        try {
            NabtoClientNative.streamOpen(stream.get(), streamPort, Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public byte[] readSome() throws NabtoEOFException {
        try {
            return NabtoClientNative.streamReadSome(stream.get(), 1024, null);
        } catch (NativeException e) {
            if (e.getErrorCode() == ErrorCodes.END_OF_FILE) {
                throw eofException(e);
            } else {
                throw Util.runtimeException(e);
            }
        }
    }

    public void readSomeCallback(NabtoCallback<byte[]> callback) throws NabtoEOFException {
        try {
            NabtoClientNative.streamReadSome(stream.get(), 1024, Util.makeCallbackBuffer(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public byte[] readAll(int length) throws NabtoEOFException {
        try {
            return NabtoClientNative.streamReadAll(stream.get(), length, null);
        } catch (NativeException e) {
            if (e.getErrorCode() == ErrorCodes.END_OF_FILE) {
                throw eofException(e);
            } else {
                throw Util.runtimeException(e);
            }
        }
    }

    public void readAllCallback(int length, NabtoCallback<byte[]> callback) {
        try {
            NabtoClientNative.streamReadAll(stream.get(), length, Util.makeCallbackBuffer(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void write(byte[] bytes) {
        try {
            NabtoClientNative.streamWrite(stream.get(), bytes, null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void writeCallback(byte[] bytes, NabtoCallback callback) {
        try {
            NabtoClientNative.streamWrite(stream.get(), bytes, Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void streamClose() {
        try {
            NabtoClientNative.streamClose(stream.get(), null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    // @TODO: Perhaps we dont need a callback for this function? Like abort below, it could just be run without blocking or setting a callback
    public void streamCloseCallback(NabtoCallback callback) {
        try {
            NabtoClientNative.streamClose(stream.get(), Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void abort() {
        try {
            NabtoClientNative.streamAbort(stream.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void close() {
        cleanable.clean();
    }

    private static NabtoEOFException eofException(NativeException e) {
        NabtoEOFException eof = new NabtoEOFException(e.getErrorCode());
        eof.initCause(e);
        return eof;
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }
}

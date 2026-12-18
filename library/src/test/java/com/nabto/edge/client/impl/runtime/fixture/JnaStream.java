package com.nabto.edge.client.impl.runtime.fixture;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.runtime.NativeOp;
import com.nabto.edge.client.impl.runtime.NativeResource;
import com.sun.jna.Memory;
import com.sun.jna.Native;

public final class JnaStream implements AutoCloseable {
    private final NativeResource resource;

    JnaStream(JnaConnection connection) {
        resource = new NativeResource(connection.resource.client(),
                NabtoNative.nabto_client_stream_new(connection.resource.get()),
                NabtoNative::nabto_client_stream_stop, NabtoNative::nabto_client_stream_free);
    }

    public void open(int port) {
        NativeOp op = new NativeOp(resource.client());
        NabtoNative.nabto_client_stream_open(resource.get(), op.future, port);
        NativeError.check(op.start().await());
    }

    /** The data is copied into memory owned by the op, which the SDK reads until the write resolves. */
    public NativeOp writeAsync(byte[] data, NativeOp.Completion completion) {
        Memory buffer = new Memory(Math.max(1, data.length));
        buffer.write(0, data, 0, data.length);
        NativeOp op = new NativeOp(resource.client(), buffer);
        NabtoNative.streamWrite(resource.get(), op.future, buffer, data.length);
        return op.start(completion);
    }

    public void write(byte[] data) {
        NativeError.check(writeAsync(data, null).await());
    }

    /** Starts a read; the result is in {@link #result(NativeOp)} once the op resolves OK. */
    public NativeOp readSomeAsync(int max, NativeOp.Completion completion) {
        return read(max, false, completion);
    }

    public byte[] readSome(int max) {
        return readBlocking(max, false);
    }

    public byte[] readAll(int length) {
        return readBlocking(length, true);
    }

    /** Reads the data of a resolved read op. */
    public static byte[] result(NativeOp op) {
        Memory data = op.buffer(0);
        Memory length = op.buffer(1);
        return data.getByteArray(0, (int) NabtoNative.readSizeT(length));
    }

    private byte[] readBlocking(int length, boolean all) {
        NativeOp op = read(length, all, null);
        NativeError.check(op.await());
        return result(op);
    }

    private NativeOp read(int length, boolean all, NativeOp.Completion completion) {
        Memory data = new Memory(Math.max(1, length));
        Memory transferred = new Memory(Native.SIZE_T_SIZE);
        transferred.clear();
        NativeOp op = new NativeOp(resource.client(), data, transferred);
        if (all) {
            NabtoNative.streamReadAll(resource.get(), op.future, data, length, transferred);
        } else {
            NabtoNative.streamReadSome(resource.get(), op.future, data, length, transferred);
        }
        return op.start(completion);
    }

    /** Graceful close for writing; returns the error code. */
    public int streamClose() {
        NativeOp op = new NativeOp(resource.client());
        NabtoNative.nabto_client_stream_close(resource.get(), op.future);
        return op.start().await();
    }

    @Override
    public void close() {
        resource.close();
    }
}

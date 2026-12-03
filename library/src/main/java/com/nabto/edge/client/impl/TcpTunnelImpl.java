package com.nabto.edge.client.impl;

import com.nabto.edge.client.NabtoCallback;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

public class TcpTunnelImpl implements com.nabto.edge.client.TcpTunnel {

    // Keeps the connection from being cleaned up while the tunnel is in use.
    private final ConnectionImpl connection;
    NativeHandle tcpTunnel;
    private final CleanerService.Cleanable cleanable;

    TcpTunnelImpl(ConnectionImpl connection, long tcpTunnel) {
        this.connection = connection;
        this.tcpTunnel = new NativeHandle(tcpTunnel, NabtoClientNative::tunnelFree);
        this.cleanable = createAndRegisterCleanable(this, this.tcpTunnel);
    }

    public void open(String service, int localPort)
    {
        try {
            NabtoClientNative.tunnelOpen(tcpTunnel.get(), service, localPort, null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void openCallback(String service, int localPort, NabtoCallback callback)
    {
        try {
            NabtoClientNative.tunnelOpen(tcpTunnel.get(), service, localPort, Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void close() {
       cleanable.clean();
    }

    public void tunnelClose() {
        try {
            NabtoClientNative.tunnelClose(tcpTunnel.get(), null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void tunnelCloseCallback(NabtoCallback callback) {
        try {
            NabtoClientNative.tunnelClose(tcpTunnel.get(), Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public int getLocalPort() {
        try {
            return NabtoClientNative.tunnelGetLocalPort(tcpTunnel.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }

}

package com.nabto.edge.client.impl;

import android.net.wifi.WifiManager;

import com.nabto.edge.client.Connection;
import com.nabto.edge.client.Coap;
import com.nabto.edge.client.ConnectionEventsCallback;
import com.nabto.edge.client.ErrorCodes;
import com.nabto.edge.client.NabtoNoChannelsException;
import com.nabto.edge.client.Stream;
import com.nabto.edge.client.TcpTunnel;
import com.nabto.edge.client.NabtoCallback;
import com.nabto.edge.client.ErrorCode;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;


public class ConnectionImpl implements Connection, AutoCloseable {
    // Keeps the client from being cleaned up while the connection is in use.
    private final NabtoClientImpl client;
    NativeHandle connection;
    WifiManager.MulticastLock multicastLock;
    WifiManager.WifiLock wifiLock;

    private final ConnectionEventsDispatcher connectionEvents;

    private final CleanerService.Cleanable[] cleanables = new CleanerService.Cleanable[4];

    ConnectionImpl(NabtoClientImpl client, long connection, WifiManager.MulticastLock multicastLock, WifiManager.WifiLock wifiLock) {
        this.client = client;
        this.connection = new NativeHandle(connection, NabtoClientNative::connectionFree);
        this.multicastLock = multicastLock;
        this.wifiLock = wifiLock;
        this.multicastLock.acquire();
        this.wifiLock.acquire();
        this.cleanables[0] = createAndRegisterCleanable(this, this.connection);
        this.cleanables[2] = createAndRegisterCleanable(this, multicastLock);
        this.cleanables[3] = createAndRegisterCleanable(this, wifiLock);

        // Listen from the start such that no events are missed before a listener is added.
        NativeHandle listener;
        try {
            listener = new NativeHandle(NabtoClientNative.connectionEventsListenerNew(connection), NabtoClientNative::listenerFree);
        } catch (NativeException e) {
            close();
            throw Util.runtimeException(e);
        }
        this.cleanables[1] = createAndRegisterCleanable(this, listener);
        this.connectionEvents = new ConnectionEventsDispatcher(listener);
        this.connectionEvents.listen();
    }

    public void updateOptions(String json) {
        try {
            NabtoClientNative.connectionSetString(connection.get(), NabtoClientNative.CONNECTION_SET_OPTIONS, json);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public String getOptions() {
        return getString(NabtoClientNative.CONNECTION_GET_OPTIONS);
    }

    public String getDeviceFingerprint() {
        return getString(NabtoClientNative.CONNECTION_GET_DEVICE_FINGERPRINT);
    }

    public String getClientFingerprint() {
        return getString(NabtoClientNative.CONNECTION_GET_CLIENT_FINGERPRINT);
    }

    private String getString(int which) {
        try {
            return NabtoClientNative.connectionGetString(connection.get(), which);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public Type getType() {
        int type;
        try {
            type = NabtoClientNative.connectionGetType(connection.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
        if (type == NabtoClientNative.CONNECTION_TYPE_RELAY) {
            return Type.RELAY;
        }
        if (type == NabtoClientNative.CONNECTION_TYPE_DIRECT) {
            return Type.DIRECT;
        }
        throw new com.nabto.edge.client.NabtoRuntimeException(ErrorCodes.UNKNOWN);
    }

    /**
     * Enable the direct candidates feature for the connection.
     */
    public void enableDirectCandidates() {
        try {
            NabtoClientNative.connectionEnableDirectCandidates(connection.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    /**
     * Add a diect candidate.
     */
    public void addDirectCandidate(String host, int port) {
        try {
            NabtoClientNative.connectionAddDirectCandidate(connection.get(), host, port);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    /**
     * Mark the end of direct candidates,
     */
    public void endOfDirectCandidates() {
        try {
            NabtoClientNative.connectionEndOfDirectCandidates(connection.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }


    /**
     * Blocking close
     */
    @Override
    public void connectionClose() {
        try {
            NabtoClientNative.connectionClose(connection.get(), null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void connectionCloseCallback(NabtoCallback callback) {
        try {
            NabtoClientNative.connectionClose(connection.get(), Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void close() {
        for (CleanerService.Cleanable cleanable : cleanables) {
            if (cleanable != null) {
                cleanable.clean();
            }
        }
    }

    /**
     * Blocking connect
     */
    public void connect() {
        try {
            NabtoClientNative.connectionConnect(connection.get(), null);
        } catch (NativeException e) {
            if (e.getErrorCode() == ErrorCodes.NO_CHANNELS) {
                int localEc = getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_LOCAL);
                int remoteEc = getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_REMOTE);
                int directCandidatesEc = getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_DIRECT_CANDIDATES);

                throw new NabtoNoChannelsException(localEc, remoteEc, directCandidatesEc);

            } else {
                throw Util.runtimeException(e);
            }
        }
    }

    public void connectCallback(NabtoCallback callback) {
        try {
            NabtoClientNative.connectionConnect(connection.get(), Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    private int getChannelErrorCode(int which) {
        try {
            return NabtoClientNative.connectionGetChannelErrorCode(connection.get(), which);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public ErrorCode getLocalChannelErrorCode() {
        return new ErrorCode(getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_LOCAL));
    }

    public ErrorCode getRemoteChannelErrorCode() {
        return new ErrorCode(getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_REMOTE));
    }

    public ErrorCode getDirectCandidatesChannelErrorCode() {
        return new ErrorCode(getChannelErrorCode(NabtoClientNative.CONNECTION_CHANNEL_DIRECT_CANDIDATES));
    }

    public void passwordAuthenticate(String username, String password) {
        try {
            NabtoClientNative.connectionPasswordAuthenticate(connection.get(), username, password, null);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public void passwordAuthenticateCallback(String username, String password, NabtoCallback callback) {
        try {
            NabtoClientNative.connectionPasswordAuthenticate(connection.get(), username, password, Util.makeCallback(callback));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public Coap createCoap(String method, String path) {
        try {
            return new CoapImpl(this, NabtoClientNative.coapNew(connection.get(), method, path));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public Stream createStream() {
        try {
            return new StreamImpl(this, NabtoClientNative.streamNew(connection.get()));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public TcpTunnel createTcpTunnel() {
        try {
            return new TcpTunnelImpl(this, NabtoClientNative.tunnelNew(connection.get()));
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Override
    public void addConnectionEventsListener(ConnectionEventsCallback connectionEventsCallback)
    {
        connectionEvents.add(connectionEventsCallback);
    }

    @Override
    public void removeConnectionEventsListener(ConnectionEventsCallback connectionEventsCallback)
    {
        connectionEvents.remove(connectionEventsCallback);
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, WifiManager.MulticastLock lock) {
        return CleanerService.instance().register(o, () -> lock.release());
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, WifiManager.WifiLock lock) {
        return CleanerService.instance().register(o, () -> lock.release());
    }
}

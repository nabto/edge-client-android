package com.nabto.edge.client.impl;

import android.net.Network;

import android.content.Context;
import android.net.wifi.WifiManager;
import android.util.Log;

import com.nabto.edge.client.NabtoClient;
import com.nabto.edge.client.Connection;
import com.nabto.edge.client.MdnsResultListener;
import com.nabto.edge.client.MdnsScanner;
import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeException;

import java.util.HashMap;

public class NabtoClientImpl extends NabtoClient {
    private final NativeHandle client;
    private final CleanerService.Cleanable cleanable;

    private Logger logger = new Logger();
    private WifiMonitor wifiMonitor;
    /**
     * The multicast lock is needed else the application is not allowed to receive
     * multicast packets.
     */
    private WifiManager.MulticastLock multicastLock;

    /**
     * The wifi lock is needed else the application is not guaranteed to have wifi access in
     * some scenarios
     */
    private WifiManager.WifiLock wifiLock;

    private HashMap<MdnsResultListener, MdnsResultScanner> mdnsResultListeners;

    public NabtoClientImpl(Context androidContext) {
        this.client = new NativeHandle(NabtoClientNative.clientNew(), NabtoClientImpl::free);
        this.cleanable = createAndRegisterCleanable(this, this.client);

        try {
            NabtoClientNative.clientSetLogger(client.get(), logger);
        } catch(Exception e) {
            Log.e("nabto", "Could not set logger", e);
        }

        wifiMonitor = new WifiMonitor(this);
        wifiMonitor.init(androidContext);

        WifiManager wifiManager = (WifiManager) androidContext.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        this.multicastLock = wifiManager.createMulticastLock("nabto_client_sdk");
        this.multicastLock.setReferenceCounted(true);

        this.wifiLock = wifiManager.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "nabto_client_sdk");
        this.wifiLock.setReferenceCounted(true);

        this.mdnsResultListeners = new HashMap<MdnsResultListener, MdnsResultScanner>();
    }

    public void setLogLevel(String level) {
        try {
            NabtoClientNative.clientSetLogLevel(client.get(), level);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    public String createPrivateKey() {
        try {
            return NabtoClientNative.clientCreatePrivateKey(client.get());
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    void setWifiNetwork(Network network) {
        try {
            NabtoClientNative.clientSetAndroidWifiNetworkHandle(client.get(), network.getNetworkHandle());
        } catch (NativeException e) {
            Log.e("nabto", "Could not set WiFi network: " + e);
        }
    }

    @Override
    public Connection createConnection() {
        try {
            return new ConnectionImpl(this, NabtoClientNative.connectionNew(client.get()), multicastLock, wifiLock);
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    @Deprecated
    @Override
    public void addMdnsResultListener(MdnsResultListener listener)
    {
        addMdnsResultListener(listener, "");
    }

    @Deprecated
    @Override
    public void addMdnsResultListener(MdnsResultListener listener, String subtype)
    {
        MdnsResultScanner scanner = new MdnsResultScanner(this, client, listener, subtype);
        multicastLock.acquire();
        wifiLock.acquire();
        mdnsResultListeners.put(listener, scanner);
    }

    @Deprecated
    @Override
    public void removeMdnsResultListener(MdnsResultListener listener)
    {
        MdnsResultScanner scanner = mdnsResultListeners.get(listener);
        if (scanner != null) {
            scanner.stop();
        }
        multicastLock.release();
        wifiLock.release();
        mdnsResultListeners.remove(listener);
    }

    public MdnsScanner createMdnsScanner(String subtype)
    {
        return new MdnsScannerImpl(this, client, subtype, multicastLock, wifiLock);
    }

    public MdnsScanner createMdnsScanner()
    {
        return createMdnsScanner("");
    }

    @Override
    public String version() {
        return NabtoClientNative.version();
    }

    @Override
    public void close() {
        // do not cleanup multicast and wifi locks here to not mess with reference count: only
        // the deprecated mDNS functions acquire/release the locks in this class - it is up to
        // users of the deprecated API to manage these resources.
        try {
            cleanable.clean();
        } catch (NativeException e) {
            throw Util.runtimeException(e);
        }
    }

    private static void free(long handle) {
        try {
            NabtoClientNative.clientSetLogger(handle, null);
        } catch (Exception e) {
            Log.e("nabto", "Could not remove logger: " + e);
        }
        NabtoClientNative.clientFree(handle);
    }

    /// static helper to ensure no "this" is captured accidentally
    private static CleanerService.Cleanable createAndRegisterCleanable(Object o, NativeHandle nativeHandle) {
        return CleanerService.instance().register(o, nativeHandle::free);
    }

}

package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;

import org.junit.Assume;

/** The shared test devices from testdata/src/main/res/values/strings.xml. */
final class TestDevices {
    private TestDevices() {}

    static void assumeRemote() {
        Assume.assumeTrue("set -PnabtoRemoteTests=true", Boolean.getBoolean("nabto.remoteTests"));
    }

    /** CoAP device: GET /hello-world. */
    static JnaConnection coapDevice(JnaClient client) {
        JnaConnection c = client.createConnection();
        c.setOptions("{\"ProductId\":\"pr-fatqcwj9\",\"DeviceId\":\"de-avmqjaje\","
                + "\"ServerKey\":\"sk-5f3ab4bea7cc2585091539fb950084ce\",\"ServerConnectToken\":\"demosct\","
                + "\"PrivateKey\":" + quote(client.createPrivateKey()) + ",\"Local\":false,\"Remote\":true}");
        return c;
    }

    /** Stream echo device: port 42. */
    static JnaConnection streamDevice(JnaClient client) {
        JnaConnection c = client.createConnection();
        c.setOptions("{\"ProductId\":\"pr-fatqcwj9\",\"DeviceId\":\"de-bdsotcgm\","
                + "\"ServerConnectToken\":\"demosct\","
                + "\"PrivateKey\":" + quote(client.createPrivateKey()) + "}");
        return c;
    }

    /** A device which does not exist, on the local network only: connect fails after mDNS discovery. */
    static JnaConnection missingLocalDevice(JnaClient client) {
        JnaConnection c = client.createConnection();
        c.setOptions("{\"ProductId\":\"pr-12345678\",\"DeviceId\":\"de-12345678\","
                + "\"PrivateKey\":" + quote(client.createPrivateKey()) + ",\"Local\":true,\"Remote\":false}");
        return c;
    }

    static String quote(String s) {
        return "\"" + s.replace("\n", "\\n") + "\"";
    }
}

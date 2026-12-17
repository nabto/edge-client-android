package com.nabto.edge.client.jnaspike.app;

/** Connection options for the shared test devices (testdata/src/main/res/values/strings.xml). */
final class Devices {
    private Devices() {}

    static String coap(String privateKey) {
        return "{\"ProductId\":\"pr-fatqcwj9\",\"DeviceId\":\"de-avmqjaje\","
                + "\"ServerKey\":\"sk-5f3ab4bea7cc2585091539fb950084ce\",\"ServerConnectToken\":\"demosct\","
                + "\"PrivateKey\":" + quote(privateKey) + ",\"Local\":false,\"Remote\":true}";
    }

    static String stream(String privateKey) {
        return "{\"ProductId\":\"pr-fatqcwj9\",\"DeviceId\":\"de-bdsotcgm\",\"ServerConnectToken\":\"demosct\","
                + "\"PrivateKey\":" + quote(privateKey) + "}";
    }

    static String missingLocal(String privateKey) {
        return "{\"ProductId\":\"pr-12345678\",\"DeviceId\":\"de-12345678\","
                + "\"PrivateKey\":" + quote(privateKey) + ",\"Local\":true,\"Remote\":false}";
    }

    private static String quote(String s) {
        return "\"" + s.replace("\n", "\\n") + "\"";
    }
}

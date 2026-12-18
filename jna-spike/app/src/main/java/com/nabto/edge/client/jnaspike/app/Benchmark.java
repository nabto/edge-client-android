package com.nabto.edge.client.jnaspike.app;

import android.content.Context;
import android.os.Build;

import com.nabto.edge.client.Coap;
import com.nabto.edge.client.Connection;
import com.nabto.edge.client.NabtoClient;
import com.nabto.edge.client.Stream;
import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.jnaspike.JnaClient;
import com.nabto.edge.client.jnaspike.JnaCoap;
import com.nabto.edge.client.jnaspike.JnaConnection;
import com.nabto.edge.client.jnaspike.JnaStream;
import com.sun.jna.Pointer;

import java.util.Arrays;
import java.util.Locale;

/**
 * The same work through 3.3.0 (SWIG/JNI, "jni") and the spike (JNA, "jna"),
 * interleaved so network changes hit both alike. Numbers are only meaningful on
 * a real device; on an emulator they show that the benchmark runs.
 */
public final class Benchmark {
    private final Context context;
    private final SpikeChecks.Out out;

    public Benchmark(Context context, SpikeChecks.Out out) {
        this.context = context;
        this.out = out;
    }

    public void run() throws Exception {
        out.line("BENCH device: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
                + ", ABI " + Build.SUPPORTED_ABIS[0]);
        callOverhead();
        coapRoundTrip();
        streamThroughput();
        out.line("BENCH done");
    }

    /** A call with no work in the SDK: nabto_client_version() returning a string. */
    private void callOverhead() {
        int n = 50_000;
        // The int-only call needs a valid future: the SDK dereferences it, so NULL
        // crashes. An unresolved future just returns FUTURE_NOT_RESOLVED.
        Pointer rawClient = NabtoNative.nabto_client_new();
        Pointer future = NabtoNative.nabto_client_future_new(rawClient);
        try (NabtoClient jni = NabtoClient.create(context)) {
            double[] jniNs = new double[5];
            double[] jnaNs = new double[5];
            double[] jnaIntNs = new double[5];
            for (int round = 0; round < 5; round++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < n; i++) jni.version();
                long t1 = System.nanoTime();
                for (int i = 0; i < n; i++) NabtoNative.nabto_client_version();
                long t2 = System.nanoTime();
                for (int i = 0; i < n; i++) NabtoNative.nabto_client_future_error_code(future);
                long t3 = System.nanoTime();
                jniNs[round] = (t1 - t0) / (double) n;
                jnaNs[round] = (t2 - t1) / (double) n;
                jnaIntNs[round] = (t3 - t2) / (double) n;
            }
            out.line(String.format(Locale.ROOT, "BENCH call version() median: jni %.2f us, jna %.2f us (jna int-only call %.2f us)",
                    median(jniNs) / 1000, median(jnaNs) / 1000, median(jnaIntNs) / 1000));
        } finally {
            NabtoNative.nabto_client_future_free(future);
            NabtoNative.nabto_client_stop2(rawClient);
            NabtoNative.nabto_client_free2(rawClient);
        }
    }

    private void coapRoundTrip() {
        int blocks = 10;
        int perBlock = 10;
        double[] jniMs = new double[blocks * perBlock];
        double[] jnaMs = new double[blocks * perBlock];
        try (NabtoClient jniClient = NabtoClient.create(context);
             Connection jniConn = jniClient.createConnection();
             JnaClient jnaClient = new JnaClient();
             JnaConnection jnaConn = jnaClient.createConnection()) {
            jniConn.updateOptions(Devices.coap(jniClient.createPrivateKey()));
            jniConn.connect();
            jnaConn.setOptions(Devices.coap(jnaClient.createPrivateKey()));
            jnaConn.connect();
            int k = 0;
            for (int b = 0; b < blocks; b++) {
                for (int i = 0; i < perBlock; i++) {
                    long t0 = System.nanoTime();
                    try (Coap coap = jniConn.createCoap("GET", "/hello-world")) {
                        coap.execute();
                        coap.getResponsePayload();
                    }
                    long t1 = System.nanoTime();
                    try (JnaCoap coap = jnaConn.createCoap("GET", "/hello-world")) {
                        coap.execute();
                        coap.responsePayload();
                    }
                    long t2 = System.nanoTime();
                    jniMs[k] = (t1 - t0) / 1e6;
                    jnaMs[k] = (t2 - t1) / 1e6;
                    k++;
                }
            }
            jniConn.connectionClose();
            jnaConn.connectionClose();
        } catch (Exception e) {
            out.line("BENCH CoAP failed: " + e);
            return;
        }
        out.line(String.format(Locale.ROOT, "BENCH CoAP round trip (%d each) median/p90: jni %.2f/%.2f ms, jna %.2f/%.2f ms",
                jniMs.length, median(jniMs), pct(jniMs, 0.9), median(jnaMs), pct(jnaMs, 0.9)));
    }

    /** Echo through the stream test device: write a chunk, read it back, repeat. */
    private void streamThroughput() throws Exception {
        int chunk = 16 * 1024;
        int total = 4 * 1024 * 1024;
        byte[] data = new byte[chunk];
        double[] jniMBs = new double[3];
        double[] jnaMBs = new double[3];
        try (NabtoClient jniClient = NabtoClient.create(context);
             Connection jniConn = jniClient.createConnection();
             JnaClient jnaClient = new JnaClient();
             JnaConnection jnaConn = jnaClient.createConnection()) {
            jniConn.updateOptions(Devices.stream(jniClient.createPrivateKey()));
            jniConn.connect();
            jnaConn.setOptions(Devices.stream(jnaClient.createPrivateKey()));
            jnaConn.connect();
            for (int round = 0; round < 3; round++) {
                try (Stream s = jniConn.createStream()) {
                    s.open(42);
                    long t0 = System.nanoTime();
                    for (int sent = 0; sent < total; sent += chunk) {
                        s.write(data);
                        s.readAll(chunk);
                    }
                    jniMBs[round] = total / 1e6 / ((System.nanoTime() - t0) / 1e9);
                    s.streamClose();
                }
                try (JnaStream s = jnaConn.createStream()) {
                    s.open(42);
                    long t0 = System.nanoTime();
                    for (int sent = 0; sent < total; sent += chunk) {
                        s.write(data);
                        s.readAll(chunk);
                    }
                    jnaMBs[round] = total / 1e6 / ((System.nanoTime() - t0) / 1e9);
                    s.streamClose();
                }
            }
            jniConn.connectionClose();
            jnaConn.connectionClose();
        }
        out.line(String.format(Locale.ROOT, "BENCH stream echo %d MB in %d kB chunks, per round MB/s: jni %s, jna %s",
                total >> 20, chunk >> 10, fmt(jniMBs), fmt(jnaMBs)));
    }

    private static double median(double[] v) {
        return pct(v, 0.5);
    }

    private static double pct(double[] v, double p) {
        double[] s = v.clone();
        Arrays.sort(s);
        return s[Math.min(s.length - 1, (int) Math.floor(p * s.length))];
    }

    private static String fmt(double[] v) {
        StringBuilder b = new StringBuilder();
        for (double d : v) {
            if (b.length() > 0) b.append(" / ");
            b.append(String.format(Locale.ROOT, "%.2f", d));
        }
        return b.toString();
    }
}

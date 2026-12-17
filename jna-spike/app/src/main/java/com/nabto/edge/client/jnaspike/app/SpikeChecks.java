package com.nabto.edge.client.jnaspike.app;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.nabto.edge.client.impl.jna.NativeConstants;
import com.nabto.edge.client.impl.runtime.ClientHandle;
import com.nabto.edge.client.impl.runtime.NativeOp;
import com.nabto.edge.client.jnaspike.JnaClient;
import com.nabto.edge.client.jnaspike.JnaCoap;
import com.nabto.edge.client.jnaspike.JnaConnection;
import com.nabto.edge.client.jnaspike.JnaStream;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** The phase 0 checks, run on Android. Each prints PASS, FAIL or SKIP. */
public final class SpikeChecks {
    public interface Out {
        void line(String s);
    }

    private final Context context;
    private final Out out;
    private int failures;

    public SpikeChecks(Context context, Out out) {
        this.context = context;
        this.out = out;
    }

    interface Check {
        /** Returns null on success, a reason to skip, or throws. */
        String run() throws Exception;
    }

    /** Returns true if every check passed or was skipped. */
    public boolean runAll() {
        check("library loads, version", () -> {
            expect("5.16.1".equals(JnaClient.version()), "version " + JnaClient.version());
            return null;
        });
        check("error codes from data symbols", () -> {
            expect(NativeConstants.errorCode("BAD_REQUEST") == 9, "BAD_REQUEST");
            expect(NativeConstants.errorCode("CERTIFICATE_VERIFICATION_FAILED") == 33, "CERTIFICATE_VERIFICATION_FAILED");
            return null;
        });
        check("private key (char** out parameter)", () -> {
            try (JnaClient c = new JnaClient()) {
                expect(c.createPrivateKey().startsWith("-----BEGIN EC PRIVATE KEY-----"), "bad key");
            }
            return null;
        });
        check("log callback from SDK threads, with module", this::logs);
        check("callbacks run on nabto-callback threads", this::callbackThread);
        check("CoAP GET /hello-world (remote)", this::coap);
        check("stream echo 100 kB (remote)", this::stream);
        check("close client with connect pending", () -> {
            JnaClient client = new JnaClient();
            JnaConnection c = client.createConnection();
            c.setOptions(Devices.missingLocal(client.createPrivateKey()));
            NativeOp op = c.connectAsync(null);
            client.close();
            expect(op.await() == NativeConstants.STOPPED, "not STOPPED");
            c.close();
            return null;
        });
        check("close client from a callback", () -> {
            JnaClient client = new JnaClient();
            JnaConnection c = client.createConnection();
            c.setOptions(Devices.missingLocal(client.createPrivateKey()));
            CountDownLatch done = new CountDownLatch(1);
            AtomicInteger inner = new AtomicInteger(-1);
            c.connectAsync(ec -> {
                inner.set(c.connectAsync(null).await());
                c.close();
                client.close();
                done.countDown();
            });
            expect(done.await(30, TimeUnit.SECONDS), "timeout");
            expect(inner.get() == NativeConstants.COULD_BLOCK, "blocking call in callback gave " + inner.get());
            return null;
        });
        check("GC stress: 400 pending ops, forced GC", this::gcStress);
        check("Wi-Fi network binding", this::wifi);
        out.line(failures == 0 ? "JNA-SPIKE RESULT: PASS" : "JNA-SPIKE RESULT: FAIL (" + failures + ")");
        return failures == 0;
    }

    private void check(String name, Check c) {
        long t0 = System.nanoTime();
        try {
            String skip = c.run();
            long ms = (System.nanoTime() - t0) / 1_000_000;
            out.line((skip == null ? "PASS " : "SKIP ") + name + " (" + ms + " ms)" + (skip == null ? "" : ": " + skip));
        } catch (Throwable t) {
            failures++;
            out.line("FAIL " + name + ": " + t);
        }
    }

    private static void expect(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    private String logs() {
        AtomicInteger messages = new AtomicInteger();
        AtomicInteger withModule = new AtomicInteger();
        try (JnaClient client = new JnaClient()) {
            client.setLogSink((severity, module, file, line, message) -> {
                messages.incrementAndGet();
                if (module != null) withModule.incrementAndGet();
            }, "trace");
            try (JnaConnection c = client.createConnection()) {
                c.setOptions(Devices.missingLocal(client.createPrivateKey()));
                c.connectAsync(null).await();
            }
        }
        expect(messages.get() > 0, "no log messages");
        expect(withModule.get() > 0, "no module in any message");
        return null;
    }

    private String callbackThread() throws Exception {
        AtomicReference<String> name = new AtomicReference<>();
        try (JnaClient client = new JnaClient(); JnaConnection c = client.createConnection()) {
            c.setOptions(Devices.missingLocal(client.createPrivateKey()));
            CountDownLatch done = new CountDownLatch(1);
            c.connectAsync(ec -> {
                name.set(Thread.currentThread().getName() + (Thread.currentThread().isDaemon() ? " (daemon)" : ""));
                done.countDown();
            });
            expect(done.await(30, TimeUnit.SECONDS), "timeout");
        }
        expect(name.get().startsWith("nabto-callback"), "thread " + name.get());
        return null;
    }

    private String coap() {
        try (JnaClient client = new JnaClient(); JnaConnection c = client.createConnection()) {
            c.setOptions(Devices.coap(client.createPrivateKey()));
            c.connect();
            try (JnaCoap coap = c.createCoap("GET", "/hello-world")) {
                coap.execute();
                expect(coap.responseStatusCode() == 205, "status " + coap.responseStatusCode());
                expect("Hello world".equals(new String(coap.responsePayload(), StandardCharsets.UTF_8)), "payload");
            }
            c.connectionClose();
        }
        return null;
    }

    private String stream() {
        try (JnaClient client = new JnaClient(); JnaConnection c = client.createConnection()) {
            c.setOptions(Devices.stream(client.createPrivateKey()));
            c.connect();
            try (JnaStream s = c.createStream()) {
                s.open(42);
                byte[] data = new byte[100_000];
                new Random(1).nextBytes(data);
                s.write(data);
                expect(Arrays.equals(data, s.readAll(data.length)), "echo differs");
                s.streamClose();
            }
            c.connectionClose();
        }
        return null;
    }

    private String gcStress() throws Exception {
        int clients = 20;
        int ops = 20;
        CountDownLatch resolved = new CountDownLatch(clients * ops);
        JnaClient[] all = new JnaClient[clients];
        for (int i = 0; i < clients; i++) {
            all[i] = new JnaClient();
            String key = all[i].createPrivateKey();
            for (int j = 0; j < ops; j++) {
                JnaConnection c = all[i].createConnection();
                c.setOptions(Devices.missingLocal(key));
                byte[] garbage = new byte[64 * 1024];
                c.connectAsync(ec -> {
                    garbage[0] = 1;
                    c.close();
                    resolved.countDown();
                });
            }
            Runtime.getRuntime().gc();
        }
        for (int k = 0; k < 10; k++) {
            Runtime.getRuntime().gc();
            Thread.sleep(50);
        }
        for (int i = 0; i < clients; i += 2) {
            all[i].close();
            Runtime.getRuntime().gc();
        }
        expect(resolved.await(120, TimeUnit.SECONDS), "not all resolved");
        for (int i = 1; i < clients; i += 2) {
            all[i].close();
        }
        ClientHandle.drainForTests();
        expect(NativeOp.pendingCount() == 0, "pending " + NativeOp.pendingCount());
        return null;
    }

    private String wifi() {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        Network wifi = null;
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                wifi = n;
            }
        }
        if (wifi == null) {
            return "no Wi-Fi network";
        }
        try (JnaClient client = new JnaClient(); JnaConnection c = client.createConnection()) {
            client.setWifiNetworkHandle(wifi.getNetworkHandle());
            c.setOptions(Devices.coap(client.createPrivateKey()));
            c.connect();
            try (JnaCoap coap = c.createCoap("GET", "/hello-world")) {
                coap.execute();
                expect(coap.responseStatusCode() == 205, "status " + coap.responseStatusCode());
            }
        }
        return null;
    }
}

package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;
import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;
import com.nabto.edge.client.impl.runtime.fixture.NativeError;

import org.junit.After;
import org.junit.Assume;
import org.junit.Test;

import java.io.File;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** NativeListener: connection events and mDNS results. */
public class ListenerTest {
    @After
    public void noOpsLeftPending() throws Exception {
        LifetimeTest.awaitNoPendingOps();
    }

    @Test
    public void connectionEvents() throws Exception {
        TestDevices.assumeRemote();
        List<Integer> events = new CopyOnWriteArrayList<>();
        CountDownLatch connected = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        CountDownLatch ended = new CountDownLatch(1);
        int[] endedWith = {-1};
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.coapDevice(client)) {
            NativeListener listener = c.connectionEvents(new JnaConnection.EventHandler() {
                @Override
                public void event(int event) {
                    events.add(event);
                    if (event == NativeConstants.CONNECTION_EVENT_CONNECTED) connected.countDown();
                    if (event == NativeConstants.CONNECTION_EVENT_CLOSED) closed.countDown();
                }

                @Override
                public void ended(int error) {
                    endedWith[0] = error;
                    ended.countDown();
                }
            });
            c.connect();
            assertTrue(connected.await(30, TimeUnit.SECONDS));
            c.connectionClose();
            assertTrue(closed.await(30, TimeUnit.SECONDS));
            listener.close();
            assertTrue(ended.await(30, TimeUnit.SECONDS));
        }
        assertEquals(NativeConstants.STOPPED, endedWith[0]);
        assertEquals(NativeConstants.CONNECTION_EVENT_CONNECTED, (int) events.get(0));
    }

    @Test
    public void closeListenerFromItsHandler() throws Exception {
        TestDevices.assumeRemote();
        CountDownLatch ended = new CountDownLatch(1);
        List<Integer> events = new CopyOnWriteArrayList<>();
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.coapDevice(client)) {
            NativeListener[] listener = new NativeListener[1];
            listener[0] = c.connectionEvents(new JnaConnection.EventHandler() {
                @Override
                public void event(int event) {
                    events.add(event);
                    listener[0].close(); // re-arming after this must not touch the freed listener
                }

                @Override
                public void ended(int error) {
                    ended.countDown();
                }
            });
            c.connect();
            c.connectionClose();
            // Closed before arming again, so there is no pending wait to end.
            Thread.sleep(500);
            assertEquals(1, events.size());
            assertEquals(1, ended.getCount());
        }
    }

    @Test
    public void listenerEndsWhenTheClientIsClosed() throws Exception {
        JnaClient client = new JnaClient();
        JnaConnection c = TestDevices.missingLocalDevice(client);
        CountDownLatch ended = new CountDownLatch(1);
        int[] endedWith = {-1};
        NativeListener listener = c.connectionEvents(new JnaConnection.EventHandler() {
            @Override
            public void event(int event) {}

            @Override
            public void ended(int error) {
                endedWith[0] = error;
                ended.countDown();
            }
        });
        client.close();
        assertTrue(ended.await(30, TimeUnit.SECONDS));
        assertEquals(NativeConstants.STOPPED, endedWith[0]);
        listener.close();
        c.close();
    }

    @Test
    public void initFailureFreesTheListener() {
        try (JnaClient client = new JnaClient()) {
            NativeError e = assertThrows(NativeError.class, () -> new NativeListener(client.handle(),
                    listener -> NativeConstants.INVALID_STATE, 4,
                    NabtoNative::nabto_client_listener_connection_event,
                    out -> fail("no events"), NativeError::check));
            assertEquals(NativeConstants.INVALID_STATE, e.errorCode);
        }
        assertEquals(0, NativeOp.pendingCount());
    }

    @Test
    public void manyListenersSurviveGarbageCollection() throws Exception {
        int n = 200;
        CountDownLatch ended = new CountDownLatch(n);
        JnaClient client = new JnaClient();
        for (int i = 0; i < n; i++) {
            JnaConnection c = TestDevices.missingLocalDevice(client);
            byte[] garbage = new byte[16 * 1024];
            c.connectionEvents(new JnaConnection.EventHandler() {
                @Override
                public void event(int event) {
                    garbage[0] = 1;
                }

                @Override
                public void ended(int error) {
                    ended.countDown();
                }
            });
            // Neither the connection nor the listener is referenced from here on.
        }
        for (int k = 0; k < 10; k++) {
            System.gc();
            Thread.sleep(50);
        }
        client.close();
        assertTrue("not all listeners ended", ended.await(60, TimeUnit.SECONDS));
    }

    @Test
    public void mdnsFindsTheLocalTestDevice() throws Exception {
        File device = new File(System.getProperty("nabto.localTestDevice", ""), "simple_mdns_device");
        Assume.assumeTrue("needs local_test_device/simple_mdns_device (Linux x86_64)",
                device.canExecute() && System.getProperty("os.name").equals("Linux")
                        && System.getProperty("os.arch").equals("amd64"));
        Process p = new ProcessBuilder(device.getPath(), "pr-mdns", "de-mdns", "swift-test-subtype",
                "swift-txt-key", "swift-txt-val").redirectErrorStream(true).start();
        // The device stops when its stdin closes, so stdin is kept open until destroy().
        try (JnaClient client = new JnaClient()) {
            CountDownLatch found = new CountDownLatch(1);
            JnaClient.MdnsResult[] result = new JnaClient.MdnsResult[1];
            try (NativeListener ignored = client.mdnsResults("swift-test-subtype", r -> {
                if ("de-mdns".equals(r.deviceId)) {
                    result[0] = r;
                    found.countDown();
                }
            })) {
                assertTrue("device not found by mDNS", found.await(30, TimeUnit.SECONDS));
            }
            assertEquals("pr-mdns", result[0].productId);
            assertTrue(result[0].txtItems, result[0].txtItems.contains("swift-txt-key"));
        } finally {
            p.destroy();
            p.waitFor(10, TimeUnit.SECONDS);
        }
    }
}

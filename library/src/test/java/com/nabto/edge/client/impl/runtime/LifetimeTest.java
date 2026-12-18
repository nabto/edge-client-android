package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.jna.NativeConstants;
import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;

import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The lifetime rules of the C++ wrapper, ported to NativeOp and ClientHandle.
 * None of these need a device: they use a connect to a local device that does not
 * exist, which stays pending for a while and then fails.
 */
public class LifetimeTest {
    @After
    public void noOpsLeftPending() throws Exception {
        awaitNoPendingOps();
    }

    static void awaitNoPendingOps() throws Exception {
        ClientHandle.drainForTests();
        long deadline = System.currentTimeMillis() + 10_000;
        while (NativeOp.pendingCount() != 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(0, NativeOp.pendingCount());
    }

    @Test
    public void connectFailsWithNoChannels() {
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.missingLocalDevice(client)) {
            int ec = c.connectAsync(null).await();
            assertEquals(NativeConstants.NO_CHANNELS, ec);
            assertEquals("NABTO_CLIENT_EC_NOT_FOUND", new com.nabto.edge.client.impl.runtime.fixture.NativeError(c.localChannelErrorCode()).name());
        }
    }

    @Test
    public void closeClientWhileConnectIsPending() {
        JnaClient client = new JnaClient();
        JnaConnection c = TestDevices.missingLocalDevice(client);
        NativeOp op = c.connectAsync(null);
        client.close();
        assertEquals(NativeConstants.STOPPED, op.await());
        c.close();
    }

    @Test
    public void closeConnectionWhileConnectIsPending() {
        try (JnaClient client = new JnaClient()) {
            JnaConnection c = TestDevices.missingLocalDevice(client);
            NativeOp op = c.connectAsync(null);
            c.close();
            int ec = op.await();
            assertTrue("got " + ec, ec == NativeConstants.STOPPED || ec == NativeConstants.NO_CHANNELS);
        }
    }

    @Test
    public void objectsClosedAfterTheClient() {
        JnaClient client = new JnaClient();
        JnaConnection c = TestDevices.missingLocalDevice(client);
        client.close();
        // The connection holds the client, so it is still valid to free.
        c.close();
    }

    @Test
    public void closeClientFromCallback() throws Exception {
        JnaClient client = new JnaClient();
        JnaConnection c = TestDevices.missingLocalDevice(client);
        CountDownLatch closed = new CountDownLatch(1);
        c.connectAsync(ec -> {
            // stop2 and free2 would return COULD_BLOCK here; ClientHandle moves them to another thread.
            c.close();
            client.close();
            closed.countDown();
        });
        assertTrue(closed.await(30, TimeUnit.SECONDS));
    }

    @Test
    public void blockingCallFromCallbackReturnsCouldBlock() throws Exception {
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.missingLocalDevice(client)) {
            AtomicInteger inner = new AtomicInteger(-1);
            CountDownLatch done = new CountDownLatch(1);
            c.connectAsync(ec -> {
                inner.set(c.connectAsync(null).await());
                done.countDown();
            });
            assertTrue(done.await(30, TimeUnit.SECONDS));
            assertEquals(NativeConstants.COULD_BLOCK, inner.get());
        }
    }

    @Test
    public void operationStartedAfterStopEndsWithoutCallback() {
        JnaClient client = new JnaClient();
        JnaConnection c = TestDevices.missingLocalDevice(client);
        client.handle().stop();
        // set_callback2 fails; the future is resolved or leaked, never freed unresolved.
        int ec = c.connectAsync(null).await();
        assertNotEquals(NativeConstants.OK, ec);
        c.close();
        client.close();
    }

    @Test
    public void exceptionInCallbackIsReported() throws Exception {
        List<Throwable> reported = new ArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        UncaughtCallbackExceptions.setHandler(t -> {
            reported.add(t);
            done.countDown();
        });
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.missingLocalDevice(client)) {
            c.connectAsync(ec -> {
                throw new RuntimeException("from callback");
            });
            assertTrue(done.await(30, TimeUnit.SECONDS));
        } finally {
            UncaughtCallbackExceptions.setHandler(Throwable::printStackTrace);
        }
        assertEquals("from callback", reported.get(0).getMessage());
    }
}

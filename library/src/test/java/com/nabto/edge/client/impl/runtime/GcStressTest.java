package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Starts many operations, drops every Java reference to them and forces garbage
 * collection while they are pending. If a callback or buffer the SDK still uses
 * were collectable, this would crash the JVM with a native signal instead of
 * failing an assertion.
 */
public class GcStressTest {
    @Test
    public void pendingOperationsSurviveGarbageCollection() throws Exception {
        int clients = 20;
        int opsPerClient = 50;
        int total = clients * opsPerClient;
        CountDownLatch resolved = new CountDownLatch(total);
        AtomicInteger stopped = new AtomicInteger();
        JnaClient[] all = new JnaClient[clients];
        for (int i = 0; i < clients; i++) {
            JnaClient client = new JnaClient();
            all[i] = client;
            for (int j = 0; j < opsPerClient; j++) {
                JnaConnection c = TestDevices.missingLocalDevice(client);
                byte[] garbage = new byte[64 * 1024];
                c.connectAsync(ec -> {
                    garbage[0] = 1; // the completion keeps memory reachable
                    c.close();
                    resolved.countDown();
                });
            }
            System.gc();
        }
        for (int k = 0; k < 20; k++) {
            System.gc();
            Thread.sleep(50);
        }
        // Half the clients are closed with their operations pending.
        for (int i = 0; i < clients; i += 2) {
            all[i].close();
            all[i] = null;
            System.gc();
        }
        assertTrue("not all operations resolved", resolved.await(120, TimeUnit.SECONDS));
        for (int i = 1; i < clients; i += 2) {
            all[i].close();
        }
        ClientHandle.drainForTests();
        assertEquals(0, NativeOp.pendingCount());
    }
}

package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaCoap;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;
import com.nabto.edge.client.impl.runtime.fixture.JnaStream;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

/** Connect, CoAP and streams against the shared remote test devices. */
public class RemoteDeviceTest {
    @Before
    public void needsInternet() {
        TestDevices.assumeRemote();
    }

    @Test
    public void coapHelloWorld() {
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.coapDevice(client)) {
            c.connect();
            assertEquals(64, c.deviceFingerprint().length());
            try (JnaCoap coap = c.createCoap("GET", "/hello-world")) {
                coap.execute();
                assertEquals(205, coap.responseStatusCode());
                assertEquals(0, coap.responseContentFormat()); // text/plain
                assertEquals("Hello world", new String(coap.responsePayload(), StandardCharsets.UTF_8));
            }
            c.connectionClose();
        }
    }

    @Test
    public void streamEcho() {
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.streamDevice(client)) {
            c.connect();
            try (JnaStream s = c.createStream()) {
                s.open(42);
                byte[] data = new byte[100_000];
                new Random(1).nextBytes(data);
                s.write(data);
                assertArrayEquals(data, s.readAll(data.length));
                assertEquals(0, s.streamClose());
            }
            c.connectionClose();
        }
    }

    @Test
    public void streamClosedWithReadPending() {
        try (JnaClient client = new JnaClient(); JnaConnection c = TestDevices.streamDevice(client)) {
            c.connect();
            JnaStream s = c.createStream();
            s.open(42);
            NativeOp read = s.readSomeAsync(1024, null);
            s.close(); // stop and free with the read pending
            assertNotEquals(0, read.await());
        }
    }
}

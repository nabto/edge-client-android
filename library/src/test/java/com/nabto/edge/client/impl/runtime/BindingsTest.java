package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.jna.NativeConstants;
import com.nabto.edge.client.impl.runtime.fixture.JnaClient;
import com.nabto.edge.client.impl.runtime.fixture.JnaConnection;
import com.nabto.edge.client.impl.runtime.fixture.NativeError;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class BindingsTest {
    @Test
    public void version() {
        assertEquals("5.16.1", JnaClient.version());
    }

    @Test
    public void errorCodesFromDataSymbols() {
        // The four codes sc-5359 found missing on Android.
        assertEquals(9, NativeConstants.errorCode("BAD_REQUEST"));
        assertEquals(31, NativeConstants.errorCode("DEVICE_INTERNAL_ERROR"));
        assertEquals(32, NativeConstants.errorCode("PRIVILEGED_PORT"));
        assertEquals(33, NativeConstants.errorCode("CERTIFICATE_VERIFICATION_FAILED"));
        // Aliases in the SDK.
        assertEquals(NativeConstants.errorCode("DEVICE_INTERNAL_ERROR"), NativeConstants.errorCode("INTERNAL_ERROR"));
        assertEquals(NativeConstants.STOPPED, NativeConstants.errorCode("ABORTED"));
        assertEquals("NABTO_CLIENT_EC_NO_CHANNELS", new NativeError(NativeConstants.NO_CHANNELS).name());
    }

    @Test
    public void privateKeyThroughCharPointerPointer() {
        try (JnaClient client = new JnaClient()) {
            String key = client.createPrivateKey();
            assertTrue(key, key.startsWith("-----BEGIN EC PRIVATE KEY-----"));
        }
    }

    @Test
    public void invalidOptionsFail() {
        try (JnaClient client = new JnaClient(); JnaConnection c = client.createConnection()) {
            NativeError e = assertThrows(NativeError.class, () -> c.setOptions("{\"NoSuchOption\":1}"));
            assertEquals("NABTO_CLIENT_EC_INVALID_ARGUMENT", e.name());
        }
    }

    @Test
    public void logMessagesWithModule() {
        List<String> modules = new CopyOnWriteArrayList<>();
        List<String> messages = new CopyOnWriteArrayList<>();
        try (JnaClient client = new JnaClient()) {
            client.setLogSink((severity, module, file, line, message) -> {
                modules.add(String.valueOf(module));
                messages.add(message);
            }, "trace");
            try (JnaConnection c = TestDevices.missingLocalDevice(client)) {
                NativeError e = assertThrows(NativeError.class, c::connect);
                assertEquals(NativeConstants.NO_CHANNELS, e.errorCode);
            }
        }
        assertFalse(messages.isEmpty());
        assertTrue(modules.toString(), modules.stream().anyMatch(m -> !m.equals("null")));
    }
}

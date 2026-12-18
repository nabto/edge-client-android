package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.sun.jna.CallbackThreadInitializer;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Forwards SDK log messages to a {@link Sink} per client.
 *
 * Like {@link Dispatcher}, one static callback serves every client, with the
 * client id as data. The SDK calls it synchronously from its core, so a sink must
 * not call into the SDK.
 */
public final class NativeLog {
    private NativeLog() {}

    public interface Sink {
        /** severity: 0 error, 1 warn, 2 info, 3 debug, 4 trace. module and file can be null. */
        void log(int severity, String module, String file, int line, String message);
    }

    private static final ConcurrentHashMap<Long, Sink> sinks = new ConcurrentHashMap<>();

    // struct NabtoClientLogMessage { int severity; const char* severityString;
    //   const char* module; const char* file; int line; const char* message; }
    private static final int P = Native.POINTER_SIZE;
    private static final int SEVERITY = 0;
    private static final int MODULE = 2 * P;
    private static final int FILE = 3 * P;
    private static final int LINE = 4 * P;
    private static final int MESSAGE = ((4 * P + 4) + (P - 1)) / P * P;

    static final class OnLog implements NabtoNative.LogCallback {
        @Override
        public void invoke(Pointer message, Pointer data) {
            Sink sink = sinks.get(Pointer.nativeValue(data));
            if (sink == null) {
                return;
            }
            try {
                sink.log(message.getInt(SEVERITY), string(message, MODULE), string(message, FILE),
                        message.getInt(LINE), string(message, MESSAGE));
            } catch (Throwable t) {
                UncaughtCallbackExceptions.report(t);
            }
        }

        private static String string(Pointer struct, int offset) {
            Pointer p = struct.getPointer(offset);
            return p == null ? null : p.getString(0, "UTF-8");
        }
    }

    static final OnLog ON_LOG = new OnLog();

    static {
        Native.setCallbackThreadInitializer(ON_LOG, new CallbackThreadInitializer(true, false, "nabto-log"));
    }

    /** Sets the sink and log level ("error", "warn", "info", "debug", "trace"). */
    public static void attach(ClientHandle client, Sink sink, String level) {
        sinks.put(client.id, sink);
        NabtoNative.nabto_client_set_log_callback(client.get(), ON_LOG, new Pointer(client.id));
        NabtoNative.nabto_client_set_log_level(client.get(), level);
    }

    /** Unregisters the callback. Idempotent; must run before the client is freed. */
    static void detach(ClientHandle client) {
        if (sinks.remove(client.id) != null) {
            NabtoNative.nabto_client_set_log_callback(client.get(), null, null);
        }
    }
}

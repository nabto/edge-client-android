package com.nabto.edge.client.impl.runtime;

import java.util.function.Consumer;

/** Where exceptions thrown by completions and log sinks go. The public API logs them. */
public final class UncaughtCallbackExceptions {
    private UncaughtCallbackExceptions() {}

    private static volatile Consumer<Throwable> handler = Throwable::printStackTrace;

    public static void setHandler(Consumer<Throwable> h) {
        handler = h;
    }

    static void report(Throwable t) {
        try {
            handler.accept(t);
        } catch (Throwable ignored) {
        }
    }
}

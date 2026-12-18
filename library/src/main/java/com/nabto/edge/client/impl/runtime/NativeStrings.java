package com.nabto.edge.client.impl.runtime;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

import java.util.function.IntConsumer;

/** Strings the SDK returns through a char** out parameter. */
public final class NativeStrings {
    private NativeStrings() {}

    public interface Call {
        /** Calls the SDK function with out as its char** argument and returns its error code. */
        int call(Pointer out);
    }

    /**
     * Calls f, copies the string it returns and frees it with nabto_client_string_free.
     * The error code goes to check first, which throws if it is not OK.
     */
    public static String take(Call f, IntConsumer check) {
        Memory out = new Memory(Native.POINTER_SIZE);
        out.setPointer(0, null);
        check.accept(f.call(out));
        Pointer s = out.getPointer(0);
        if (s == null) {
            return null;
        }
        try {
            return s.getString(0, "UTF-8");
        } finally {
            NabtoNative.nabto_client_string_free(s);
        }
    }
}

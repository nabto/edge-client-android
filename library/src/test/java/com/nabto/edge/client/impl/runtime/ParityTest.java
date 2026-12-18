package com.nabto.edge.client.impl.runtime;

import static org.junit.Assert.*;

import com.nabto.edge.client.impl.jna.NabtoNative;
import com.nabto.edge.client.impl.jna.NativeConstants;

import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The bindings against the pinned release's headers: every function and constant
 * the headers declare is bound, and every binding exists in the library.
 * The NABTO_CLIENT_*_value() functions are not bound; NativeConstants reads the
 * data symbols instead.
 */
public class ParityTest {
    private static final String[] HEADERS = {
            "nabto_client.h", "nabto_client_experimental.h", "nabto_client_android.h"};

    private static String headers() throws IOException {
        Path dir = Paths.get(System.getProperty("nabto.sdkInclude"));
        StringBuilder all = new StringBuilder();
        for (String h : HEADERS) {
            all.append(new String(Files.readAllBytes(dir.resolve(h)), StandardCharsets.UTF_8)).append('\n');
        }
        // Drop comments, which mention function names in prose.
        return all.toString().replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\n]*", " ");
    }

    private static Set<String> matches(String text, String regex) {
        Set<String> out = new TreeSet<>();
        Matcher m = Pattern.compile(regex).matcher(text);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    private static Set<String> boundFunctions() {
        Set<String> out = new TreeSet<>();
        for (Method m : NabtoNative.class.getDeclaredMethods()) {
            if (Modifier.isNative(m.getModifiers())) {
                out.add(m.getName());
            }
        }
        return out;
    }

    @Test
    public void everyDeclaredFunctionIsBound() throws IOException {
        Set<String> declared = matches(headers(), "NABTO_CLIENT_API\\s+(nabto_client_\\w+)\\s*\\(");
        assertTrue("no functions found in the headers", declared.size() > 100);
        Set<String> missing = new TreeSet<>(declared);
        missing.removeAll(boundFunctions());
        assertEquals("declared in the headers but not bound in NabtoNative", new TreeSet<>(), missing);
        Set<String> extra = boundFunctions();
        extra.removeAll(declared);
        assertEquals("bound in NabtoNative but not declared in the headers", new TreeSet<>(), extra);
    }

    @Test
    public void everyBindingExistsInTheLibrary() {
        for (String name : boundFunctions()) {
            assertNotNull(name, NabtoNative.LIBRARY.getFunction(name));
        }
    }

    @Test
    public void everyDeclaredConstantIsRead() throws IOException {
        String h = headers();
        Set<String> errorCodes = matches(h, "extern const NabtoClientError\\s+NABTO_CLIENT_EC_(\\w+)\\s*;");
        assertEquals(new TreeSet<>(NativeConstants.ERROR_CODE_NAMES), errorCodes);
        Set<String> events = matches(h, "extern const NabtoClientConnectionEvent\\s+NABTO_CLIENT_CONNECTION_EVENT_(\\w+)\\s*;");
        assertEquals(new TreeSet<>(NativeConstants.CONNECTION_EVENT_NAMES), events);
        for (String name : NativeConstants.ERROR_CODE_NAMES) {
            NativeConstants.errorCode(name); // throws if the library does not export it
        }
        for (String name : NativeConstants.CONNECTION_EVENT_NAMES) {
            NativeConstants.connectionEvent(name);
        }
    }
}

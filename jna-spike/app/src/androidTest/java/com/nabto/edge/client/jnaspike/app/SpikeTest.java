package com.nabto.edge.client.jnaspike.app;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class SpikeTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final StringBuilder lines = new StringBuilder();

    private void line(String s) {
        Log.i("JnaSpike", s);
        lines.append(s).append('\n');
    }

    @Test
    public void checks() {
        assertTrue(lines.toString(), new SpikeChecks(context, this::line).runAll());
    }

    @Test
    public void benchmark() throws Exception {
        new Benchmark(context, this::line).run();
    }
}

package com.nabto.edge.client.jnaspike.app;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs the checks, then the benchmark unless started with --ez benchmark false.
 * Every line also goes to logcat with the tag JnaSpike.
 */
public class MainActivity extends Activity {
    private static final AtomicBoolean started = new AtomicBoolean();
    private TextView text;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        text = new TextView(this);
        text.setTextIsSelectable(true);
        text.setPadding(24, 24, 24, 24);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(text);
        setContentView(scroll);

        boolean benchmark = getIntent().getBooleanExtra("benchmark", true);
        SpikeChecks.Out out = line -> {
            Log.i("JnaSpike", line);
            runOnUiThread(() -> text.append(line + "\n"));
        };
        // Android can recreate the activity (for example on a configuration change
        // right after launch). The checks count pending operations process-wide,
        // so only the first instance runs them.
        if (!started.compareAndSet(false, true)) {
            text.setText("Already running, see logcat (tag JnaSpike).");
            return;
        }
        new Thread(() -> {
            new SpikeChecks(getApplicationContext(), out).runAll();
            if (benchmark) {
                try {
                    new Benchmark(getApplicationContext(), out).run();
                } catch (Throwable t) {
                    out.line("BENCH failed: " + t);
                }
            }
        }, "spike").start();
    }
}

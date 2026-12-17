package com.nabto.edge.client.jnaspike.app;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Runs the checks, then the benchmark unless started with --ez benchmark false.
 * Every line also goes to logcat with the tag JnaSpike.
 */
public class MainActivity extends Activity {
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

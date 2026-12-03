package com.nabto.edge.client.impl;

import android.util.Log;

import com.nabto.edge.client.jni.NabtoClientNative;
import com.nabto.edge.client.jni.NativeLogger;

class Logger implements NativeLogger {
    @Override
    public void log(int severity, String severityString, String module, String file, int line, String message) {
        if (severity == NabtoClientNative.LOG_SEVERITY_ERROR) {
            Log.e("nabto", message);
        } else if (severity == NabtoClientNative.LOG_SEVERITY_WARN) {
            Log.w("nabto", message);
        } else if (severity == NabtoClientNative.LOG_SEVERITY_INFO) {
            Log.i("nabto", message);
        } else if (severity == NabtoClientNative.LOG_SEVERITY_DEBUG) {
            Log.d("nabto", message);
        } else {
            Log.v("nabto", message);
        }
    }
}

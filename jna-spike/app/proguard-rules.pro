# Rules the JNA layer needs in a minified app. Phase 3 ships these as the
# library's consumer-rules.pro.

# JNA looks up its own classes, fields and methods from native code and by reflection.
-keep class com.sun.jna.** { *; }
-dontwarn java.awt.**
-dontwarn com.sun.jna.**

# Direct mapping: Native.register binds the native methods by name.
-keep class com.nabto.edge.client.impl.jna.NabtoNative { native <methods>; }
# Callback interfaces and their implementations: JNA finds the method by reflection.
-keep interface com.nabto.edge.client.impl.jna.NabtoNative$* { *; }
-keep class * implements com.sun.jna.Callback { *; }

# Baseline only, not a JNA rule: the published 3.3.0 ships no consumer rules,
# and its SWIG native code calls static methods of swig.NabtoClientJNI by name
# (director callbacks such as SwigDirector_Logger_log). Without this, R8 removes
# them and 3.3.0 fails with NoSuchMethodError as soon as a client is created.
-keep class com.nabto.edge.client.swig.** { *; }

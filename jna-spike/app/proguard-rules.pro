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

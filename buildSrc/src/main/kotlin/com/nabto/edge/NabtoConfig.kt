package com.nabto.edge

object NabtoConfig {
    const val compileSdk = 36
    const val buildToolsVersion = "36.0.0"
    const val minSdk = 28
    const val artifactGroup = "com.nabto.edge.client"
    const val testTargetSdk = compileSdk

    // The client SDK release the JNA spike binds to, and the SHA-256 of its
    // nabto-client-sdk-v<version>.zip release asset.
    const val clientSdkVersion = "5.16.1"
    const val clientSdkSha256 = "55cfc18a8604b8a508496fe2259e4226caa051eb4cbf242c019e341e58c9b801"
}

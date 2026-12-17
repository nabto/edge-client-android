plugins {
    `java-library`
}

// JNA bindings and the runtime that replaces the SDK's C++ wrapper. A plain Java
// module, so the host tests run on the JVM against the release's Linux library.
// Android gets JNA from the AAR (see :jna-spike:app), the JVM from the jar.

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    compileOnly(libs.jna)
    testImplementation(libs.jna)
    testImplementation(libs.junit)
}

val clientSdkRelease = rootProject.tasks.named<com.nabto.edge.ClientSdkRelease>("clientSdkRelease")

tasks.test {
    dependsOn(clientSdkRelease)
    val sdk = clientSdkRelease.flatMap { it.outputDir }
    doFirst {
        systemProperty("jna.library.path", sdk.get().dir("lib/linux-x86_64").asFile.absolutePath)
    }
    // Tests against the shared remote test devices need the internet.
    systemProperty("nabto.remoteTests", providers.gradleProperty("nabtoRemoteTests").getOrElse("true"))
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

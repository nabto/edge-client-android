import com.nabto.edge.NabtoConfig

plugins {
    alias(libs.plugins.android.application)
}

// Phase 0 test app: runs the JNA layer on Android (with R8 in the release build)
// and benchmarks it against the published 3.3.0 library, which uses SWIG/JNI.
// The two native libraries have different names, so both load in one process.

val clientSdkRelease = rootProject.tasks.named<com.nabto.edge.ClientSdkRelease>("clientSdkRelease")

android {
    namespace = "com.nabto.edge.client.jnaspike.app"
    compileSdk = NabtoConfig.compileSdk
    buildToolsVersion = NabtoConfig.buildToolsVersion

    defaultConfig {
        applicationId = "com.nabto.edge.client.jnaspike.app"
        minSdk = NabtoConfig.minSdk
        targetSdk = NabtoConfig.compileSdk
        versionCode = 1
        versionName = "0.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // proguard-rules.pro is what phase 3 ships as the library's consumer-rules.pro.
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    sourceSets["main"].jniLibs.srcDir(clientSdkRelease.flatMap { it.outputDir.dir("jniLibs") })

    packaging {
        jniLibs {
            // Keep the libraries uncompressed and page aligned in the APK.
            useLegacyPackaging = false
        }
    }
}

tasks.named("preBuild") {
    dependsOn(clientSdkRelease)
}

dependencies {
    implementation(project(":jna-spike:core"))
    implementation("net.java.dev.jna:jna:${libs.versions.jna.get()}@aar")
    // The baseline: 3.3.0 from Maven Central.
    implementation("com.nabto.edge.client:library:3.3.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
}

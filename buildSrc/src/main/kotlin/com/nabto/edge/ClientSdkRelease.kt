package com.nabto.edge

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Downloads the client SDK release bundle, checks its SHA-256 and extracts the
 * libraries and headers into [outputDir]:
 *
 *   outputDir/jniLibs/<abi>/libnabto_client.so   (the four Android ABIs)
 *   outputDir/lib/linux-x86_64/libnabto_client.so (for host tests)
 *   outputDir/include/nabto/\*.h
 *
 * The zip is cached in the Gradle user home, so it is downloaded once per version.
 * Set the Gradle property nabtoClientSdkZip to use a local copy instead.
 *
 * While nabto-client-sdk is a private repository, the download needs a token in
 * GH_TOKEN or GITHUB_TOKEN with read access to it.
 */
abstract class ClientSdkRelease : DefaultTask() {
    @get:Input
    abstract val version: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    @get:Optional
    abstract val localZip: Property<String>

    @get:Internal
    abstract val cacheDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val zip = localZip.orNull?.let { File(it) } ?: cachedZip()
        val actual = sha256Of(zip)
        if (actual != sha256.get()) {
            throw GradleException("SHA-256 of ${zip} is ${actual}, expected ${sha256.get()}")
        }
        val out = outputDir.get().asFile
        out.deleteRecursively()
        ZipFile(zip).use { z ->
            for (entry in z.entries()) {
                if (entry.isDirectory) continue
                val target = targetFor(entry.name) ?: continue
                val file = File(out, target)
                file.parentFile.mkdirs()
                z.getInputStream(entry).use { input -> file.outputStream().use { input.copyTo(it) } }
            }
        }
    }

    private fun targetFor(name: String): String? {
        val android = Regex("^lib/android-([^/]+)/(libnabto_client\\.so)$").find(name)
        if (android != null) {
            return "jniLibs/${android.groupValues[1]}/${android.groupValues[2]}"
        }
        if (name == "lib/linux-x86_64/libnabto_client.so" || name.startsWith("include/")) {
            return name
        }
        return null
    }

    private fun cachedZip(): File {
        val name = "nabto-client-sdk-v${version.get()}.zip"
        val file = File(cacheDir.get().asFile, name)
        if (file.exists() && sha256Of(file) == sha256.get()) {
            return file
        }
        file.parentFile.mkdirs()
        val tmp = File(file.parentFile, "$name.part")
        download(name, tmp)
        tmp.renameTo(file)
        return file
    }

    private fun download(name: String, target: File) {
        val tag = "v${version.get()}"
        val token = System.getenv("GH_TOKEN") ?: System.getenv("GITHUB_TOKEN")
        val connection = if (token == null) {
            open("https://github.com/nabto/nabto-client-sdk/releases/download/$tag/$name", null, null)
        } else {
            // Assets of a private repository are only reachable through the API.
            val release = open("https://api.github.com/repos/nabto/nabto-client-sdk/releases/tags/$tag",
                token, "application/vnd.github+json").inputStream.bufferedReader().readText()
            val assetUrl = Regex("\"url\"\\s*:\\s*\"([^\"]+/releases/assets/\\d+)\"[^{}]*?\"name\"\\s*:\\s*\"${Regex.escape(name)}\"")
                .find(release)?.groupValues?.get(1)
                ?: throw GradleException("Release $tag has no asset $name")
            open(assetUrl, token, "application/octet-stream")
        }
        connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
    }

    private fun open(url: String, token: String?, accept: String?): HttpURLConnection {
        var current = url
        // Follow redirects by hand, so the token is not sent to the storage host.
        for (i in 0 until 5) {
            val c = URI(current).toURL().openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            if (token != null && current.startsWith("https://api.github.com/")) {
                c.setRequestProperty("Authorization", "Bearer $token")
            }
            if (accept != null) c.setRequestProperty("Accept", accept)
            when (c.responseCode) {
                in 200..299 -> return c
                301, 302, 303, 307, 308 -> current = c.getHeaderField("Location")
                404 -> throw GradleException("GET $current failed: HTTP 404. While nabto-client-sdk is " +
                        "private, set GH_TOKEN (for example GH_TOKEN=\$(gh auth token)) or -PnabtoClientSdkZip=<path>")
                else -> throw GradleException("GET $current failed: HTTP ${c.responseCode}")
            }
        }
        throw GradleException("Too many redirects for $url")
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

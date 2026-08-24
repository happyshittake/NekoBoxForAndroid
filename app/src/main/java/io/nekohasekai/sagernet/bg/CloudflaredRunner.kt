package io.nekohasekai.sagernet.bg

import android.os.Build
import io.nekohasekai.sagernet.SagerNet
import io.nekohasekai.sagernet.ktx.Logs
import java.io.File

/**
 * Runs the embedded cloudflared binary as a local "access tcp" forwarder.
 *
 * For SSH profiles with [io.nekohasekai.sagernet.fmt.ssh.SSHBean.useCloudflareAccess]
 * enabled, the sing-box ssh outbound is pointed at 127.0.0.1:PORT (see
 * buildSingBoxOutboundSSHBean), and cloudflared carries that TCP stream through
 * Cloudflare Access to the real hostname — replacing the usual desktop
 * `ProxyCommand cloudflared access ssh --hostname %h` flow.
 */
object CloudflaredRunner {

    const val PORT_BASE = 13200
    private const val PORT_SPAN = 1000

    /** Deterministic local port for a given upstream, shared with SSHFmt. */
    fun portFor(hostname: String, port: Int): Int {
        return PORT_BASE + Math.floorMod("$hostname:$port".hashCode(), PORT_SPAN)
    }

    /** Absolute path of the extracted executable for the primary ABI. */
    fun executablePath(): String {
        val app = SagerNet.application
        val abi = Build.SUPPORTED_ABIS[0]
        val nativeDir = File(app.applicationInfo.nativeLibraryDir)
        // Files under executableSo/<abi>/ are packaged as jniLibs so Android
        // extracts them (with exec permission) into nativeLibraryDir as-is.
        return File(nativeDir, "libcloudflared-$abi.so").absolutePath
    }

    fun buildCommand(hostname: String, localPort: Int): List<String> {
        return listOf(
            executablePath(),
            "access", "tcp",
            "--hostname", hostname,
            "--url", "127.0.0.1:$localPort",
        )
    }

    /** Env so cloudflared keeps its state (token cache, certs) inside app storage. */
    fun buildEnv(): MutableMap<String, String> {
        val app = SagerNet.application
        val cfDir = File(app.filesDir, "cloudflared").apply { mkdirs() }
        return mutableMapOf(
            "HOME" to app.filesDir.absolutePath,
            "CLOUDFLARED_HOME" to cfDir.absolutePath,
            // Go's pure resolver can't read Android DNS; force TCP to a known
            // resolver so edge discovery doesn't depend on /etc/resolv.conf.
            "GODEBUG" to "netdns=go",
        )
    }

    fun isAvailable(): Boolean {
        return runCatching { File(executablePath()).canExecute() }
            .onFailure { Logs.w("cloudflared executable missing: ${it.message}") }
            .getOrDefault(false)
    }
}

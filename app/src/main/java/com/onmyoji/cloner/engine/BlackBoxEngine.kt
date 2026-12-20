package com.onmyoji.cloner.engine

import android.content.Context
import android.content.pm.PackageManager
import com.onmyoji.cloner.data.CloneEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

/** CloneEngine backed by the NewBlackbox virtualization core (Apache-2.0). */
class BlackBoxEngine : CloneEngine {

    override val isReady: Boolean = true

    private suspend fun <T> core(block: (BlackBoxCore) -> T): Result<T> =
        withContext(Dispatchers.IO) {
            runCatching {
                val c = BlackBoxCore.get()
                var tries = 0
                while (!c.areServicesAvailable() && tries < 20) {
                    delay(400)
                    tries++
                }
                check(c.areServicesAvailable()) { "Virtual services did not start" }
                block(c)
            }
        }

    override suspend fun install(entry: CloneEntry): Result<Unit> = core { c ->
        if (c.getUsers().none { it.id == entry.userId }) c.createUser(entry.userId)
        val r = c.installPackageAsUser(entry.pkg, entry.userId)
        check(r.success) { r.msg ?: "Install failed" }
    }

    override suspend fun launch(entry: CloneEntry): Result<Unit> = core { c ->
        check(c.launchApk(entry.pkg, entry.userId)) { "Cannot launch ${entry.pkg}" }
    }

    override suspend fun clearData(entry: CloneEntry): Result<Unit> = core { c ->
        c.stopPackage(entry.pkg, entry.userId)
        c.clearPackage(entry.pkg, entry.userId)
    }

    override suspend fun uninstall(entry: CloneEntry): Result<Unit> = core { c ->
        c.stopPackage(entry.pkg, entry.userId)
        c.uninstallPackageAsUser(entry.pkg, entry.userId)
    }

    override suspend fun diagnostics(entries: List<CloneEntry>): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        val gp = listOf(
            "com.google.android.gms", "com.google.android.gsf", "com.google.android.gsf.login",
            "com.android.vending"
        )
        runCatching {
            val c = BlackBoxCore.get()
            sb.append("services=").append(c.areServicesAvailable()).append(" hostGms=").append(c.isSupportGms).append('\n')
            val pm = BlackBoxCore.getPackageManager()
            gp.forEach { p ->
                val v = runCatching { pm.getPackageInfo(p, 0).versionName }.getOrNull()
                sb.append("host ").append(p).append(" = ").append(v ?: "MISSING").append('\n')
            }
            entries.forEach { e ->
                sb.append("slot user=").append(e.userId).append(' ').append(e.pkg).append(" installed=")
                    .append(runCatching { c.isInstalled(e.pkg, e.userId) }.getOrNull()).append(" google:")
                gp.forEach { p -> sb.append(' ').append(p.substringAfterLast('.')).append('=')
                    .append(runCatching { c.isInstalled(p, e.userId) }.getOrNull()) }
                sb.append('\n')
            }
        }.onFailure { sb.append("diagnostics error: ").append(it).append('\n') }
        sb.toString()
    }

    override val googleSupported: Boolean
        get() = runCatching { BlackBoxCore.get().isSupportGms }.getOrDefault(false)

    override suspend fun hasGoogle(entry: CloneEntry): Boolean =
        core { it.isInstallGms(entry.userId) }.getOrDefault(false)

    override suspend fun installGoogle(entry: CloneEntry): Result<Unit> {
        if (!googleSupported) return Result.failure(GoogleMissing())
        return core { c ->
            if (c.getUsers().none { it.id == entry.userId }) c.createUser(entry.userId)
            val r = c.installGms(entry.userId)
            check(r.success) { r.msg ?: "Google services install failed" }
        }
    }

    override suspend fun removeGoogle(entry: CloneEntry): Result<Unit> = core { c ->
        c.stopPackage("com.google.android.gms", entry.userId)
        check(c.uninstallGms(entry.userId)) { "Google services were not removed" }
    }

    companion object {
        /** Google apps, and any app that embeds Google Play Services (sign-in, maps, push). */
        fun needsGoogle(context: Context, pkg: String): Boolean {
            if (pkg.startsWith("com.google.android.") || pkg == "com.android.vending" ||
                pkg == "com.android.chrome" || pkg.startsWith("com.google.earth")
            ) return true
            return runCatching {
                val info = context.packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
                info.metaData?.containsKey("com.google.android.gms.version") == true
            }.getOrDefault(false)
        }

        /** Called from Application.attachBaseContext in every process. */
        fun attach(base: Context) {
            val core = BlackBoxCore.get()
            runCatching { core.closeCodeInit() }
            core.doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
                override fun isHideRoot(): Boolean = false
                override fun isEnableDaemonService(): Boolean = false
                override fun isUseVpnNetwork(): Boolean = false
                override fun isDisableFlagSecure(): Boolean = false
                override fun getLogSenderChatId(): String? = null
            })
        }

        fun create() {
            BlackBoxCore.get().doCreate()
        }
    }
}

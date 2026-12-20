package com.onmyoji.cloner

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onmyoji.cloner.data.CloneEntry
import com.onmyoji.cloner.data.CloneRepository
import com.onmyoji.cloner.engine.BlackBoxEngine
import com.onmyoji.cloner.engine.CloneEngine
import com.onmyoji.cloner.engine.EngineNotLinked
import com.onmyoji.cloner.engine.GoogleMissing
import com.onmyoji.cloner.engine.Engines
import com.onmyoji.cloner.ui.components.Ritual
import com.onmyoji.cloner.ui.components.RitualKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class Screen { Home, Pick, Mock }

data class AppInfo(val pkg: String, val label: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = CloneRepository(app)
    private val engine: CloneEngine = Engines.create(app)

    private val _entries = MutableStateFlow(repo.load())
    val entries: StateFlow<List<CloneEntry>> = _entries

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps

    private val _screen = MutableStateFlow(Screen.Home)
    val screen: StateFlow<Screen> = _screen

    private val _ritual = MutableStateFlow<Ritual?>(Ritual(RitualKind.Loading))
    val ritual: StateFlow<Ritual?> = _ritual

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val engineReady: Boolean get() = engine.isReady

    private val _googleSlots = MutableStateFlow<Set<String>>(emptySet())
    /** Ids of entries whose slot currently has Google services. */
    val googleSlots: StateFlow<Set<String>> = _googleSlots
    val googleSupported: Boolean get() = engine.googleSupported

    fun refreshGoogle() {
        viewModelScope.launch {
            _googleSlots.value = _entries.value.filter { engine.hasGoogle(it) }.map { it.id }.toSet()
        }
    }

    private var busy = false

    init {
        loadApps()
        refreshGoogle()
        runRitual(RitualKind.Loading) { }
    }

    private fun str(id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)

    private fun loadApps() {
        viewModelScope.launch(Dispatchers.Default) {
            val ctx = getApplication<Application>()
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(intent, 0)
                .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                .filter { it.pkg != ctx.packageName }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            _apps.value = list
        }
    }

    private fun runRitual(kind: RitualKind, work: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            _ritual.value = Ritual(kind)
            val start = SystemClock.elapsedRealtime()
            try {
                work()
            } finally {
                val rest = MIN_RITUAL_MS - (SystemClock.elapsedRealtime() - start)
                if (rest > 0) delay(rest)
                _ritual.value = Ritual(kind, done = true)
                delay(380)
                _ritual.value = null
                busy = false
            }
        }
    }

    private fun toast(text: String) {
        _message.value = text
        viewModelScope.launch {
            delay(2800)
            if (_message.value == text) _message.value = null
        }
    }

    fun openPick() { if (!busy) _screen.value = Screen.Pick }
    fun openMock() { if (!busy) _screen.value = Screen.Mock }
    fun goHome() { _screen.value = Screen.Home }
    fun isBusy() = busy

    fun addApp(app: AppInfo) {
        if (busy) return
        _screen.value = Screen.Home
        val existing = _entries.value.filter { it.pkg == app.pkg }
        val kind = if (existing.isEmpty()) RitualKind.Add else RitualKind.Clone
        createSlot(app.pkg, app.label, kind)
    }

    fun cloneAgain(entry: CloneEntry) {
        createSlot(entry.pkg, entry.label, RitualKind.Clone)
    }

    private fun createSlot(pkg: String, label: String, kind: RitualKind) {
        runRitual(kind) {
            val slot = (_entries.value.filter { it.pkg == pkg }.maxOfOrNull { it.slot } ?: -1) + 1
            val entry = CloneEntry(
                id = UUID.randomUUID().toString(),
                pkg = pkg,
                label = label,
                slot = slot,
                userId = withContext(Dispatchers.IO) { repo.nextUserId() },
                createdAt = System.currentTimeMillis()
            )
            val result = engine.install(entry)
            if (result.isSuccess && BlackBoxEngine.needsGoogle(getApplication(), pkg) && engine.googleSupported) {
                engine.installGoogle(entry).onFailure {
                    toast(str(R.string.msg_google_failed, it.message ?: ""))
                    delay(2900)
                }
            }
            val notLinked = result.exceptionOrNull() is EngineNotLinked
            if (result.isSuccess || notLinked) {
                val next = _entries.value + entry
                _entries.value = next
                withContext(Dispatchers.IO) { repo.save(next) }
                toast(
                    when {
                        notLinked -> str(R.string.msg_added_pending, entry.displayName)
                        kind == RitualKind.Clone -> str(R.string.msg_cloned, label)
                        else -> str(R.string.msg_added, entry.displayName)
                    }
                )
            } else {
                toast(str(R.string.msg_failed))
            }
        }
    }

    fun delete(entry: CloneEntry) {
        runRitual(RitualKind.Delete) {
            val result = engine.uninstall(entry)
            val notLinked = result.exceptionOrNull() is EngineNotLinked
            if (result.isSuccess || notLinked) {
                val next = _entries.value.filterNot { it.id == entry.id }
                _entries.value = next
                withContext(Dispatchers.IO) { repo.save(next) }
                toast(str(R.string.msg_deleted, entry.displayName))
            } else {
                toast(str(R.string.msg_failed))
            }
        }
    }

    fun clearData(entry: CloneEntry) {
        runRitual(RitualKind.Clear) {
            val result = engine.clearData(entry)
            toast(
                when {
                    result.isSuccess -> str(R.string.msg_cleared, entry.displayName)
                    result.exceptionOrNull() is EngineNotLinked -> str(R.string.msg_not_linked)
                    else -> str(R.string.msg_failed)
                }
            )
        }
    }

    /** Copies the app's own recent log to the clipboard so it can be pasted into a bug report. Stays on device. */
    fun copyLog() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val head = StringBuilder()
            head.append("Android ").append(android.os.Build.VERSION.SDK_INT).append(' ')
                .append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append(" abi=").append(android.os.Build.SUPPORTED_ABIS.joinToString(",")).append('\n')
            head.append(runCatching { engine.diagnostics(_entries.value) }.getOrDefault("")).append('\n')
            val crashes = runCatching {
                java.io.File(ctx.filesDir, "crash_logs").listFiles()
                    ?.sortedByDescending { it.lastModified() }?.take(2)
                    ?.joinToString("\n----\n") { it.name + "\n" + it.readText().takeLast(9_000) }
            }.getOrNull().orEmpty()
            val text = runCatching {
                val noise = listOf(
                    "ApplicationPackageManager", "BLASTBufferQueue", "BufferQueue", "libPerfCtl",
                    "OpenGLRenderer", "libMEOW", "ViewRootImpl", "TransactionThrottler"
                )
                val p = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "6000", "-v", "threadtime"))
                p.inputStream.bufferedReader().readLines()
                    .filter { l -> noise.none { l.contains(it) } }
                    .takeLast(350)
                    .joinToString("\n")
                    .takeLast(40_000)
            }.getOrDefault("")
            val report = head.toString() + "\n=== CRASH FILES ===\n" + crashes + "\n\n=== LOG ===\n" + text
            withContext(Dispatchers.Main) {
                val cm = getApplication<Application>().getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("log", report))
                toast(str(if (text.isEmpty()) R.string.msg_log_empty else R.string.msg_log_copied))
            }
        }
    }

    fun toggleGoogle(entry: CloneEntry) {
        val on = entry.id in _googleSlots.value
        runRitual(RitualKind.Add) {
            val result = if (on) engine.removeGoogle(entry) else engine.installGoogle(entry)
            toast(
                when {
                    result.isSuccess -> str(if (on) R.string.msg_google_off else R.string.msg_google_on, entry.displayName)
                    result.exceptionOrNull() is GoogleMissing -> str(R.string.msg_google_missing)
                    result.isFailure && result.exceptionOrNull() !is EngineNotLinked ->
                        str(R.string.msg_google_failed, result.exceptionOrNull()?.message ?: "")
                    result.exceptionOrNull() is EngineNotLinked -> str(R.string.msg_not_linked)
                    else -> str(R.string.msg_failed)
                }
            )
            _googleSlots.value = _entries.value.filter { engine.hasGoogle(it) }.map { it.id }.toSet()
        }
    }

    fun launch(entry: CloneEntry) {
        runRitual(RitualKind.Loading) {
            val result = engine.launch(entry)
            if (result.isFailure) {
                toast(
                    if (result.exceptionOrNull() is EngineNotLinked) str(R.string.msg_not_linked)
                    else str(R.string.msg_failed)
                )
            }
        }
    }

    companion object {
        private const val MIN_RITUAL_MS = 1900L
    }
}

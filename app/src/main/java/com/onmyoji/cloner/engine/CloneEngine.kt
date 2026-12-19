package com.onmyoji.cloner.engine

import android.content.Context
import com.onmyoji.cloner.data.CloneEntry

/**
 * Contract between the UI and whatever runs the cloned apps.
 *
 * Running another app in an isolated slot needs a virtualization core
 * (a library that hooks the framework services for the guest app). The UI
 * only talks to this interface, so a core can be linked by implementing it
 * and returning the implementation from [Engines.create].
 */
interface CloneEngine {
    val isReady: Boolean
    suspend fun install(entry: CloneEntry): Result<Unit>
    suspend fun launch(entry: CloneEntry): Result<Unit>
    suspend fun clearData(entry: CloneEntry): Result<Unit>
    suspend fun uninstall(entry: CloneEntry): Result<Unit>
}

class EngineNotLinked : Exception("No virtualization core is linked")

/** Default engine used until a real core is linked. Every call reports [EngineNotLinked]. */
class UnlinkedEngine : CloneEngine {
    override val isReady = false
    override suspend fun install(entry: CloneEntry) = Result.failure<Unit>(EngineNotLinked())
    override suspend fun launch(entry: CloneEntry) = Result.failure<Unit>(EngineNotLinked())
    override suspend fun clearData(entry: CloneEntry) = Result.failure<Unit>(EngineNotLinked())
    override suspend fun uninstall(entry: CloneEntry) = Result.failure<Unit>(EngineNotLinked())
}

object Engines {
    @Suppress("UNUSED_PARAMETER")
    fun create(context: Context): CloneEngine = UnlinkedEngine()
}

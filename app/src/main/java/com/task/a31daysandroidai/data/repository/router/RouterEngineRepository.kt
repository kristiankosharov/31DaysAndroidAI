package com.task.a31daysandroidai.data.repository.router

import com.task.a31daysandroidai.data.repository.harness.InferenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** The router's two engines. The device one holds a gigabyte, so it's prepared once and closed in the background. */
interface RouterEngineRepository {
    val device: InferenceEngine
    val cloud: InferenceEngine

    /** Day 12's file exists and the device engine is prepared. */
    val deviceReady: Boolean

    /** Loads the device model once; a second call does nothing. Returns the engine's name, backend included. */
    suspend fun prepareDevice(): String

    /** Frees the device model. Main-safe: it waits for a load in progress, off the caller's thread. */
    fun closeDevice()
}

class DefaultRouterEngineRepository(
    override val device: InferenceEngine,
    override val cloud: InferenceEngine,
    private val modelFile: File,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : RouterEngineRepository {

    // prepare and close never overlap, so a close can't run while the model is still loading.
    private val lock = Mutex()
    @Volatile private var prepared = false

    override val deviceReady: Boolean get() = prepared && modelFile.exists()

    override suspend fun prepareDevice(): String = lock.withLock {
        if (!prepared) {
            device.prepare()
            prepared = true
        }
        device.name
    }

    // Closes even when not marked prepared: a cancelled prepare may still have finished loading.
    override fun closeDevice() {
        scope.launch {
            lock.withLock {
                prepared = false
                device.close()
            }
        }
    }
}

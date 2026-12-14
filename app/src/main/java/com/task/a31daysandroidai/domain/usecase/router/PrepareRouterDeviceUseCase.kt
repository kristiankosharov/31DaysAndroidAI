package com.task.a31daysandroidai.domain.usecase.router

import com.task.a31daysandroidai.data.repository.router.RouterEngineRepository

/** Loads the router's on-device model once; returns the engine's name, backend included. */
class PrepareRouterDeviceUseCase(private val engines: RouterEngineRepository) {
    suspend operator fun invoke(): String = engines.prepareDevice()
}

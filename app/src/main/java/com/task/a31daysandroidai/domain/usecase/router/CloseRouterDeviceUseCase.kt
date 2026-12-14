package com.task.a31daysandroidai.domain.usecase.router

import com.task.a31daysandroidai.data.repository.router.RouterEngineRepository

/** Frees the router's on-device model, e.g. when the app goes to the background. */
class CloseRouterDeviceUseCase(private val engines: RouterEngineRepository) {
    operator fun invoke() = engines.closeDevice()
}

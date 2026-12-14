package com.task.a31daysandroidai.data.router

import android.os.PowerManager
import android.os.SystemClock
import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.harness.InferenceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** What the user wants. */
enum class Kind(val label: String) { SHORT("Short answer"), SUMMARY("Summary"), JSON("JSON") }

data class AiRequest(val kind: Kind, val prompt: String, val private: Boolean = false)

/** The network as the chat's status line shows it; [online] means validated internet. */
data class NetworkState(val online: Boolean, val metered: Boolean)

/** What's true right now; read fresh for every request. */
data class Conditions(
    val deviceReady: Boolean,
    val online: Boolean,
    val metered: Boolean,
    val powerSave: Boolean,
    val thermal: Int,
    val cloudPolicy: CloudPolicy,
)

/** The model the router runs on the phone: Day 12's download. */
val ROUTER_MODEL = GEMMA3_1B

/**
 * The only place the measurements live; change them when the numbers change, the router stays the same.
 * Gemma 3 1B's context is 4096 tokens (LiteRT-LM's own "… >= 4096 max number of tokens"): minus the 512-token reply
 * cap and the instruction, ~3500 are left for the prompt.
 * Day 13's table (docs/benchmarks/day13-emulator-wifi.csv) had the phone first to the first token on short answers
 * (451 vs 608 ms), but the cloud won every total time, so no task goes to the phone just for speed.
 */
data class RoutingRules(
    val deviceMaxInputTokens: Int = 3_500,
    val deviceWins: Set<Kind> = emptySet(),
)

fun cloudOk(req: AiRequest, c: Conditions): Boolean =
    !req.private && c.online && when (c.cloudPolicy) {
        CloudPolicy.NEVER -> false
        CloudPolicy.WIFI_ONLY -> !c.metered
        CloudPolicy.ALLOWED -> true
    }

/** ~4 characters per token. */
fun deviceOk(req: AiRequest, c: Conditions, rules: RoutingRules): Boolean =
    c.deviceReady && req.prompt.length / 4 <= rules.deviceMaxInputTokens

sealed interface Route {
    val why: String
    data class Device(override val why: String) : Route
    data class Cloud(override val why: String) : Route
    data class Blocked(override val why: String) : Route
}

/** Pure: no Android calls, no network. Read the when top to bottom: the first true line wins. */
fun route(req: AiRequest, c: Conditions, rules: RoutingRules): Route {
    val cloud = cloudOk(req, c)
    val device = deviceOk(req, c, rules)
    return when {
        !device && !cloud -> Route.Blocked(
            if (!c.deviceReady) "The on-device model isn't downloaded yet, and the cloud isn't available."
            else "Too long for the on-device model, and the cloud isn't available."
        )
        !cloud -> Route.Device(
            when {
                req.private -> "private, stays on this phone"
                !c.online -> "offline"
                else -> "cloud is off in settings"
            }
        )
        !device -> Route.Cloud(if (!c.deviceReady) "on-device model not ready" else "too long for on-device")
        c.thermal >= PowerManager.THERMAL_STATUS_SEVERE -> Route.Cloud("phone is hot")
        c.powerSave -> Route.Cloud("battery saver is on")
        req.kind in rules.deviceWins -> Route.Device("faster here for this task")
        else -> Route.Cloud("better in the cloud for this task")
    }
}

sealed interface Event {
    data class Source(val label: String) : Event
    data class Piece(val text: String) : Event
    /** The first engine failed: drop the text it gave so far. */
    data object Reset : Event
    data class Blocked(val why: String) : Event
}

/** One line of the route log. [route] is the engine tried first. */
data class Decision(val kind: Kind, val route: String, val why: String, val fellBack: Boolean, val totalMs: Long)

const val ON_DEVICE_LABEL = "On this phone"
const val CLOUD_LABEL = "Cloud"

fun label(engine: InferenceEngine, why: String) =
    (if (engine.where == Where.DEVICE) ON_DEVICE_LABEL else CLOUD_LABEL) + " · " + why

/**
 * Runs [route] on the Day 13 engines. If the first one fails, it clears its text ([Event.Reset]) and tries the other,
 * but only if the rules allowed that one for this request. Cancellation is re-thrown; [onDecision] is the route log.
 */
fun answer(
    req: AiRequest, c: Conditions, rules: RoutingRules,
    device: InferenceEngine, cloud: InferenceEngine,
    onDecision: (Decision) -> Unit,
    now: () -> Long = SystemClock::elapsedRealtime,
): Flow<Event> = flow {
    val start = now()
    val route = route(req, c, rules)
    if (route is Route.Blocked) {
        emit(Event.Blocked(route.why))
        return@flow
    }
    val (first, backup) =
        if (route is Route.Device) device to cloud.takeIf { cloudOk(req, c) }
        else cloud to device.takeIf { deviceOk(req, c, rules) }
    var fellBack = false
    emit(Event.Source(label(first, route.why)))
    try {
        first.generate(req.prompt).collect { emit(Event.Piece(it)) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (backup == null) throw e
        fellBack = true
        emit(Event.Reset)
        val failed = if (first.where == Where.DEVICE) "on-device failed" else "cloud failed"
        emit(Event.Source(label(backup, failed)))
        backup.generate(req.prompt).collect { emit(Event.Piece(it)) }
    }
    onDecision(Decision(req.kind, first.where.name, route.why, fellBack, now() - start))
}

/** The prompt each kind sends: the user's text plus what shape the answer should take. */
fun promptFor(kind: Kind, text: String): String = when (kind) {
    Kind.SHORT -> text
    Kind.SUMMARY -> "Summarise this in at most three sentences:\n\n$text"
    Kind.JSON -> "Reply with valid JSON only, no prose and no code fences.\n\n$text"
}

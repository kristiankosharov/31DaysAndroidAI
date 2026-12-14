package com.task.a31daysandroidai.ui.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.data.router.NetworkState
import com.task.a31daysandroidai.data.router.ON_DEVICE_LABEL
import com.task.a31daysandroidai.data.router.ROUTER_MODEL

/** The on-device engine, once the model is downloaded. */
sealed interface DeviceStatus {
    data object Off : DeviceStatus
    data object Loading : DeviceStatus
    data class Ready(val name: String) : DeviceStatus
    data class Failed(val reason: String) : DeviceStatus
}

/** One bubble. A reply keeps what was asked, so Retry can ask it again. */
data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val kind: Kind,
    val private: Boolean,
    /** Replies only: "On this phone · offline", "Cloud · cloud failed"… */
    val source: String? = null,
    val streaming: Boolean = false,
    val blocked: String? = null,
    val error: String? = null,
    /** Replies only: the user's text this reply answers. */
    val question: String = "",
) {
    val onDevice: Boolean get() = source?.startsWith(ON_DEVICE_LABEL) == true
    val stopped: Boolean get() = !fromUser && !streaming && text.isEmpty() && blocked == null && error == null
}

data class RouterUiState(
    val messages: List<ChatMessage> = emptyList(),
    val kind: Kind = Kind.SHORT,
    val text: String = "",
    val private: Boolean = false,
    val sending: Boolean = false,
    val policy: CloudPolicy = CloudPolicy.WIFI_ONLY,
    val downloadWifiOnly: Boolean = true,
    /** null until the first reading. */
    val network: NetworkState? = null,
    val modelState: ModelState = ModelState.NotDownloaded,
    val device: DeviceStatus = DeviceStatus.Off,
    /** Download was tapped with no connection; cleared when the connection is back or on the next try. */
    val downloadError: String? = null,
) {
    val canSend: Boolean get() = !sending && text.isNotBlank()

    val modelReady: Boolean get() = modelState == ModelState.Ready

    /** false only once the network has been read and it's offline. */
    val online: Boolean get() = network?.online != false

    /** A private chat can only be answered on this phone, so it needs the model downloaded and loaded. */
    val privateAvailable: Boolean get() = modelReady && device is DeviceStatus.Ready

    /**
     * Turning private on needs the model; turning it off is always allowed. A private switch stays on if the model
     * goes away: the next request is then blocked instead of quietly going to the cloud.
     */
    val canTogglePrivate: Boolean get() = !sending && (private || privateAvailable)

    /** Under the switch: what private means right now, or what it's waiting for. */
    val privateHint: String
        get() = when {
            privateAvailable -> if (private) "Answered only on this phone. Nothing is sent." else "Keep this chat on this phone."
            modelState is ModelState.Downloading || modelState == ModelState.Waiting || modelState == ModelState.Checking ->
                "Available once the model has downloaded."
            !modelReady -> "Download the on-device model to chat privately."
            device == DeviceStatus.Loading -> "Available once the model has loaded."
            device is DeviceStatus.Failed -> "Unavailable: the on-device model didn't load."
            else -> "Available once the model has loaded."
        }

    /** Downloading the model would help: it isn't there, and no download is running. */
    val canDownload: Boolean get() = modelState == ModelState.NotDownloaded || modelState is ModelState.Failed

    /** A looser cloud setting might help [message]; a private one never goes to the cloud anyway. */
    fun offerSettings(message: ChatMessage): Boolean = !message.private && policy != CloudPolicy.ALLOWED

    /** Where answers can come from right now, in one line. */
    val networkText: String
        get() {
            val net = network ?: return ""
            return when {
                !net.online -> "Offline · answers come from this phone"
                policy == CloudPolicy.NEVER -> "Online · the cloud is off in Settings"
                net.metered && policy == CloudPolicy.WIFI_ONLY -> "Mobile data · the cloud waits for Wi-Fi"
                net.metered -> "Mobile data · cloud allowed"
                else -> "Wi-Fi · cloud available"
            }
        }

    /** What the model card says; null once the model is loaded and nothing needs saying. */
    val modelText: String?
        get() = when (val s = modelState) {
            ModelState.NotDownloaded ->
                "Download ${ROUTER_MODEL.name} (${ROUTER_MODEL.sizeMb} MB) to answer offline and keep private chats on this phone."
            ModelState.Waiting -> when {
                network?.online == false -> "Waiting for a connection to download…"
                downloadWifiOnly && network?.metered == true -> "Waiting for Wi-Fi to download (Wi-Fi only is on in Settings)…"
                else -> "Starting the download…"
            }
            is ModelState.Downloading -> "Downloading ${ROUTER_MODEL.name}: ${s.doneMb} of ${s.totalMb} MB"
            ModelState.Checking -> "Checking the downloaded file…"
            is ModelState.Failed -> "The download failed: ${s.reason}"
            ModelState.Ready -> when (val d = device) {
                DeviceStatus.Loading -> "Loading ${ROUTER_MODEL.name} on this phone…"
                is DeviceStatus.Failed -> "${ROUTER_MODEL.name} didn't load: ${d.reason}. Answers come from the cloud."
                is DeviceStatus.Ready, DeviceStatus.Off -> null
            }
        }

    /** 0..1 while downloading, else null. */
    val downloadProgress: Float?
        get() = (modelState as? ModelState.Downloading)?.let { if (it.totalMb > 0) it.doneMb.toFloat() / it.totalMb else 0f }

    val canCancelDownload: Boolean
        get() = modelState == ModelState.Waiting || modelState is ModelState.Downloading
}

const val DOWNLOAD_OFFLINE_MESSAGE = "No internet connection. Connect to Wi-Fi or mobile data and tap Download again."

package com.task.a31daysandroidai.data.models

private const val MODEL_HOST = "https://pub-9115faaabd264d44be860afcd1854df1.r2.dev"

/** Where to download a model from, and what the finished file must be. */
data class ModelSpec(
    val name: String,
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val fileName: String,
) {
    val sizeMb: Long get() = sizeBytes / 1_000_000

    /** The unique WorkManager name, so each model has at most one download. */
    val workName: String get() = "model-download-$fileName"
}

/** Day 10's Gemma 3 1B. Both files are in a Cloudflare R2 bucket, which supports Range, so downloads resume. */
val GEMMA3_1B = ModelSpec(
    name = "Gemma 3 1B",
    url = "$MODEL_HOST/$LOCAL_MODEL_FILE_NAME",
    sha256 = "1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be",
    sizeBytes = 584_417_280L,
    fileName = LOCAL_MODEL_FILE_NAME,
)

/** Gemma 4 E2B: 4.4× the size, but passed 7 of 8 probes on Day 11's bench against Gemma 3's 4. */
val GEMMA4_E2B = ModelSpec(
    name = "Gemma 4 E2B",
    url = "$MODEL_HOST/gemma-4-E2B-it.litertlm",
    sha256 = "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c",
    sizeBytes = 2_588_147_712L,
    fileName = "gemma-4-E2B-it.litertlm",
)

/** The models the setup screen offers, smallest first. */
val MODELS = listOf(GEMMA3_1B, GEMMA4_E2B)

/** What the setup screen shows for one model. */
sealed interface ModelState {
    data object NotDownloaded : ModelState
    /** Enqueued: waiting for the network (Wi-Fi when Wi-Fi only is on) or for the next retry. */
    data object Waiting : ModelState
    data class Downloading(val doneMb: Long, val totalMb: Long) : ModelState
    /** Downloaded; hashing the file. */
    data object Checking : ModelState
    data object Ready : ModelState
    data class Failed(val reason: String) : ModelState
}

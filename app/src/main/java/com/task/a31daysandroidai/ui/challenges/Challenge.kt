package com.task.a31daysandroidai.ui.challenges

/** One finished day of #31DaysOfAndroidAI. Add a new entry here each day. */
enum class Challenge(
    val day: Int,
    val title: String,
    val description: String,
    val screen: ChallengeScreen,
) {
    CHAT(
        day = 1,
        title = "Hello, Gemini",
        description = "A simple chat screen with Gemini Flash.",
        screen = ChallengeScreen.CHAT,
    ),
    STREAMING(
        day = 2,
        title = "Stream the tokens",
        description = "Show the reply as it streams in and measure time to first token.",
        screen = ChallengeScreen.CHAT,
    ),
    SAMPLING(
        day = 3,
        title = "Control the randomness",
        description = "Play with temperature, top-K and top-P on a local word sampler.",
        screen = ChallengeScreen.SAMPLING,
    ),
    ROAST(
        day = 4,
        title = "Roast my code",
        description = "Persona and few-shot prompts in a shareable roast card.",
        screen = ChallengeScreen.ROAST,
    ),
    INTERVIEW(
        day = 5,
        title = "Mock interviewer",
        description = "Multi-turn chat with memory, a live token meter and a shareable scorecard.",
        screen = ChallengeScreen.INTERVIEW,
    ),
    QUIZ(
        day = 6,
        title = "AI Euro quiz",
        description = "A quiz show with AI-written questions, JSON schema output and checks on every answer.",
        screen = ChallengeScreen.QUIZ,
    ),
    DEVICE(
        day = 8,
        title = "Can my phone run AI?",
        description = "Read RAM, storage and chip, ask AICore about Gemini Nano and see which local models fit.",
        screen = ChallengeScreen.DEVICE,
    ),
    SUMMARY(
        day = 9,
        title = "Offline summariser",
        description = "Summarise on the phone with Gemini Nano, and fall back to the cloud only when allowed.",
        screen = ChallengeScreen.SUMMARY,
    ),
    LOCAL_CHAT(
        day = 10,
        title = "On-device chat",
        description = "Chat with Gemma on the phone through LiteRT-LM, GPU first, and time every reply.",
        screen = ChallengeScreen.LOCAL_CHAT,
    ),
    MODEL_BENCH(
        day = 11,
        title = "Model bench",
        description = "Bench two Gemma files side by side: size, memory, load time, probes passed and speed.",
        screen = ChallengeScreen.MODEL_BENCH,
    ),
    MODEL_SETUP(
        day = 12,
        title = "Download the model",
        description = "Download Gemma in the background with WorkManager: resumable, Wi-Fi only, hash-checked.",
        screen = ChallengeScreen.MODEL_SETUP,
    ),
    HARNESS(
        day = 13,
        title = "Device vs cloud harness",
        description = "Time the same tasks on Gemma and Gemini: first token, speed, total and errors, exported as CSV.",
        screen = ChallengeScreen.HARNESS,
    ),
    ROUTER(
        day = 14,
        title = "Hybrid router",
        description = "Send each request to the phone or the cloud by privacy, network, battery and heat, with a fallback and a route log.",
        screen = ChallengeScreen.ROUTER,
    ),
}

/** The screens a challenge can open; several days can share one. */
enum class ChallengeScreen { CHAT, SAMPLING, ROAST, INTERVIEW, QUIZ, DEVICE, SUMMARY, LOCAL_CHAT, MODEL_BENCH, MODEL_SETUP, HARNESS, ROUTER }

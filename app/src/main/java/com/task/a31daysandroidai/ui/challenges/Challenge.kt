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
}

/** The screens a challenge can open; several days can share one. */
enum class ChallengeScreen { CHAT, SAMPLING, ROAST, INTERVIEW }

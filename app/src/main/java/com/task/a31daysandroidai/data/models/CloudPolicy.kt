package com.task.a31daysandroidai.data.models

/** The app-wide "Use the cloud" setting: every Gemini call and the Day 14 router follow it. */
enum class CloudPolicy(val label: String, val description: String) {
    NEVER("Never", "Everything stays on this phone; features that need Gemini won't work."),
    WIFI_ONLY("Wi-Fi only", "Gemini only on an unmetered network, never on mobile data."),
    ALLOWED("Allowed", "Gemini on any network."),
}

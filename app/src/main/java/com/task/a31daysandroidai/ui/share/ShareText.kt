package com.task.a31daysandroidai.ui.share

import android.content.Context
import android.content.Intent

fun quizShareText(prize: String, topic: String) = """
    I reached $prize on my AI Euro quiz 💰
    Topic: $topic
    Can you beat me?
    #31DaysOfAndroidAI
""".trimIndent()

fun shareText(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}

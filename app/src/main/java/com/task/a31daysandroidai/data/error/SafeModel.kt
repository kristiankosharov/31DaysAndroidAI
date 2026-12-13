package com.task.a31daysandroidai.data.error

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions

/** Every model in the app: Firebase AI Logic (no API key in the app) with a 30-second timeout. */
fun safeModel(
    systemInstruction: Content? = null,
    generationConfig: GenerationConfig? = null,
    ai: FirebaseAI = Firebase.ai(backend = GenerativeBackend.googleAI()),
    modelName: String = MODEL_NAME,
): GenerativeModel = ai.generativeModel(
    modelName = modelName,
    generationConfig = generationConfig,
    systemInstruction = systemInstruction,
    requestOptions = RequestOptions(timeoutInMillis = 30_000),
)

const val MODEL_NAME = "gemini-3.5-flash-lite"

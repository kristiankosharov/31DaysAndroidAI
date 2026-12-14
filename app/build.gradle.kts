plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.task.a31daysandroidai"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.task.a31daysandroidai"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // AiLog uses BuildConfig.DEBUG
    }
    testOptions {
        // JVM unit tests have no real android.util.Log; let AiLog's calls be no-ops there.
        unitTests.isReturnDefaultValues = true
    }
}

// Unit-test coverage: ./gradlew :app:koverHtmlReportDebug (report) or :app:koverVerifyDebug (fails under 90%).
kover {
    reports {
        filters {
            excludes {
                // Compose UI, Activities and the theme: they need a device or Robolectric, not a JVM unit test.
                annotatedBy("androidx.compose.runtime.Composable", "androidx.compose.ui.tooling.preview.Preview")
                classes(
                    "*ComposableSingletons*", "*.ui.theme.*", "*.MainActivity*", "*.AndroidAIApp*",
                    "*.BuildConfig", "*.R", "*.R\$*",
                    // Colours, previews and share intents: UI glue with no logic of its own.
                    "*.ui.*.*ThemeKt", "*.ui.*.*PreviewsKt", "*.ui.share.*",
                    // Thin wrappers over SDKs that only run on a device (Firebase AI, LiteRT-LM, AICore, WorkManager,
                    // ActivityManager). Their logic is pulled out into tested functions; the fakes stand in for them.
                    "*.data.repository.chat.GeminiChatRepository*",
                    "*.data.repository.interview.GeminiInterviewRepository*",
                    "*.data.repository.quiz.GeminiQuizRepository*",
                    "*.data.repository.roast.GeminiRoastRepository*",
                    "*.data.repository.summary.GeminiSummaryRepository*",
                    "*.data.repository.summary.NanoSummaryRepository*",
                    "*.data.repository.device.AndroidDeviceRepository*",
                    "*.data.repository.localchat.LiteRtLlmRepository",
                    "*.data.repository.localchat.LiteRtLlmRepository\$*",
                    "*.data.repository.download.WorkManagerModelDownloadRepository",
                    "*.data.repository.download.ModelDownloadWorker",
                    "*.data.repository.download.ModelDownloadWorker\$*",
                    "*.data.repository.harness.CloudEngine",
                    "*.data.repository.harness.AndroidHarnessRepository",
                    "*.data.repository.router.AndroidConditionsRepository",
                    "*.data.repository.settings.DataStoreSettingsRepository",
                    "*.data.repository.settings.DataStoreSettingsRepositoryKt*",
                    "*.data.router.ReadConditionsKt",
                    "*.data.interview.Interview",
                    "*.data.error.SafeModelKt", "*.data.error.Connectivity",
                    // Wires the real repositories together: only meaningful on a device.
                    "*.di.AppModule",
                )
            }
        }
        verify {
            rule { minBound(90) }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-ai")
    implementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.firebase.appcheck.debug)

    // Day 8: ask AICore about Gemini Nano, and await its ListenableFuture.
    implementation(libs.mlkit.genai.summarization)
    implementation(libs.kotlinx.coroutines.guava)

    // Day 10: run a Gemma .litertlm model on the phone, GPU first.
    implementation(libs.litertlm.android)

    // Day 12: download the model in the background, resumable and Wi-Fi only.
    implementation(libs.androidx.work.runtime.ktx)

    // Day 14: the "Use the cloud" setting survives restarts.
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // The real org.json: android.jar's copy is a stub in JVM tests, so the quiz parser needs this one.
    testImplementation(libs.json)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
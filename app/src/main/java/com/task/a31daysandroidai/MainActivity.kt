package com.task.a31daysandroidai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.task.a31daysandroidai.ui.bench.ModelBenchScreen
import com.task.a31daysandroidai.ui.challenges.Challenge
import com.task.a31daysandroidai.ui.challenges.ChallengeListScreen
import com.task.a31daysandroidai.ui.challenges.ChallengeScreen
import com.task.a31daysandroidai.ui.chat.ChatScreen
import com.task.a31daysandroidai.ui.device.DeviceScreen
import com.task.a31daysandroidai.ui.harness.HarnessScreen
import com.task.a31daysandroidai.ui.interview.InterviewScreen
import com.task.a31daysandroidai.ui.localchat.LocalChatActions
import com.task.a31daysandroidai.ui.localchat.LocalChatScreen
import com.task.a31daysandroidai.ui.quiz.QuizScreen
import com.task.a31daysandroidai.ui.roast.RoastScreen
import com.task.a31daysandroidai.ui.router.RouterScreen
import com.task.a31daysandroidai.ui.sampling.SamplingScreen
import com.task.a31daysandroidai.ui.setup.ModelSetupScreen
import com.task.a31daysandroidai.ui.summary.SummaryScreen
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            _31DaysAndroidAITheme {
                // null = the challenge list; enums are saveable, so this survives rotation.
                var openChallenge by rememberSaveable { mutableStateOf<Challenge?>(null) }
                // The chat was opened from Day 12's setup, which has already loaded the model.
                var chatFromSetup by rememberSaveable { mutableStateOf(false) }
                BackHandler(enabled = openChallenge != null) { openChallenge = null }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {
                                val current = openChallenge
                                Text(if (current == null) stringResource(R.string.app_name) else "Day ${current.day} · ${current.title}")
                            },
                            navigationIcon = {
                                if (openChallenge != null) {
                                    IconButton(onClick = { openChallenge = null }) {
                                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                                    }
                                }
                            },
                            actions = {
                                if (openChallenge?.screen == ChallengeScreen.LOCAL_CHAT) LocalChatActions()
                            },
                        )
                    },
                ) { innerPadding ->
                    when (openChallenge?.screen) {
                        null -> ChallengeListScreen(
                            onChallengeClick = { openChallenge = it; chatFromSetup = false },
                            contentPadding = innerPadding,
                        )
                        ChallengeScreen.CHAT -> ChatScreen(contentPadding = innerPadding)
                        ChallengeScreen.SAMPLING -> SamplingScreen(contentPadding = innerPadding)
                        ChallengeScreen.ROAST -> RoastScreen(contentPadding = innerPadding)
                        ChallengeScreen.INTERVIEW -> InterviewScreen(contentPadding = innerPadding)
                        ChallengeScreen.QUIZ -> QuizScreen(contentPadding = innerPadding)
                        ChallengeScreen.DEVICE -> DeviceScreen(contentPadding = innerPadding)
                        ChallengeScreen.SUMMARY -> SummaryScreen(contentPadding = innerPadding)
                        ChallengeScreen.LOCAL_CHAT -> LocalChatScreen(contentPadding = innerPadding, autoLoad = chatFromSetup)
                        ChallengeScreen.MODEL_BENCH -> ModelBenchScreen(contentPadding = innerPadding)
                        ChallengeScreen.MODEL_SETUP -> ModelSetupScreen(
                            onOpenChat = { chatFromSetup = true; openChallenge = Challenge.LOCAL_CHAT },
                            contentPadding = innerPadding,
                        )
                        ChallengeScreen.HARNESS -> HarnessScreen(contentPadding = innerPadding)
                        ChallengeScreen.ROUTER -> RouterScreen(contentPadding = innerPadding)
                    }
                }
            }
        }
    }
}

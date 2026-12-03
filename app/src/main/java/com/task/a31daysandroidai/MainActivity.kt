package com.task.a31daysandroidai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.task.a31daysandroidai.ui.chat.ChatScreen
import com.task.a31daysandroidai.ui.sampling.SamplingScreen
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

private val tabs = listOf("Chat", "Sampling playground")

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            _31DaysAndroidAITheme {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        PrimaryTabRow(
                            selectedTabIndex = selectedTab,
                            modifier = Modifier.statusBarsPadding(),
                        ) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(title) },
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    when (selectedTab) {
                        0 -> ChatScreen(contentPadding = innerPadding)
                        else -> SamplingScreen(contentPadding = innerPadding)
                    }
                }
            }
        }
    }
}

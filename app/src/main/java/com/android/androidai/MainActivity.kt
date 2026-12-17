package com.android.androidai

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.android.androidai.ui.CanRunAiScreen
import com.android.androidai.ui.CanRunAiViewModel
import com.android.androidai.ui.ChatScreen
import com.android.androidai.ui.ChatViewModel
import com.android.androidai.ui.bench.ModelBenchScreen
import com.android.androidai.ui.bench.ModelBenchViewModel
import com.android.androidai.ui.crorepati.TriviaShowApp
import com.android.androidai.ui.crorepati.TriviaShowViewModel
import com.android.androidai.ui.harness.HarnessScreen
import com.android.androidai.ui.harness.HarnessViewModel
import com.android.androidai.ui.interview.MockInterviewerApp
import com.android.androidai.ui.ondevice.OnDeviceChatScreen
import com.android.androidai.ui.ondevice.OnDeviceChatViewModel
import com.android.androidai.ui.sampler.SamplerPlaygroundScreen
import com.android.androidai.ui.sampler.SamplerViewModel
import com.android.androidai.ui.summarizer.SummarizerScreen
import com.android.androidai.ui.summarizer.SummarizerViewModel
import com.android.androidai.ui.router.HybridRouterApp
import com.android.androidai.ui.router.HybridRouterViewModel
import com.android.androidai.ui.yaad.YaadApp
import com.android.androidai.ui.yaad.YaadViewModel
import com.android.androidai.ui.theme.AndroidAITheme

class MainActivity : ComponentActivity() {
    private val yaadViewModel: YaadViewModel by viewModels()
    private val hybridRouterViewModel: HybridRouterViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()
    private val canRunAiViewModel: CanRunAiViewModel by viewModels()
    private val samplerViewModel: SamplerViewModel by viewModels()
    private val triviaShowViewModel: TriviaShowViewModel by viewModels()
    private val summarizerViewModel: SummarizerViewModel by viewModels()
    private val onDeviceChatViewModel: OnDeviceChatViewModel by viewModels()
    private val modelBenchViewModel: ModelBenchViewModel by viewModels()
    private val harnessViewModel: HarnessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            AndroidAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppContent(
                        yaadViewModel = yaadViewModel,
                        hybridRouterViewModel = hybridRouterViewModel,
                        chatViewModel = chatViewModel,
                        canRunAiViewModel = canRunAiViewModel,
                        samplerViewModel = samplerViewModel,
                        triviaShowViewModel = triviaShowViewModel,
                        summarizerViewModel = summarizerViewModel,
                        onDeviceChatViewModel = onDeviceChatViewModel,
                        modelBenchViewModel = modelBenchViewModel,
                        harnessViewModel = harnessViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun MainAppContent(
    yaadViewModel: YaadViewModel,
    hybridRouterViewModel: HybridRouterViewModel,
    chatViewModel: ChatViewModel,
    canRunAiViewModel: CanRunAiViewModel,
    samplerViewModel: SamplerViewModel,
    triviaShowViewModel: TriviaShowViewModel,
    summarizerViewModel: SummarizerViewModel,
    onDeviceChatViewModel: OnDeviceChatViewModel,
    modelBenchViewModel: ModelBenchViewModel,
    harnessViewModel: HarnessViewModel
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Yaad (Vision)",
        "Hybrid Router",
        "Summariser",
        "AI Chat",
        "Can Run AI?",
        "Playground",
        "Interviewer",
        "Trivia Show",
        "On-Device Chat",
        "Model Bench",
        "Harness"
    )

    Scaffold(
        bottomBar = {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTabIndex) {
                0 -> YaadApp(viewModel = yaadViewModel)
                1 -> HybridRouterApp(viewModel = hybridRouterViewModel)
                2 -> SummarizerScreen(viewModel = summarizerViewModel)
                3 -> ChatScreen(viewModel = chatViewModel)
                4 -> CanRunAiScreen(viewModel = canRunAiViewModel)
                5 -> SamplerPlaygroundScreen(viewModel = samplerViewModel)
                6 -> MockInterviewerApp()
                7 -> TriviaShowApp(viewModel = triviaShowViewModel)
                8 -> OnDeviceChatScreen(viewModel = onDeviceChatViewModel)
                9 -> ModelBenchScreen(viewModel = modelBenchViewModel)
                10 -> HarnessScreen(viewModel = harnessViewModel)
            }
        }
    }
}

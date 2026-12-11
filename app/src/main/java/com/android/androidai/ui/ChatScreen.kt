package com.android.androidai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.androidai.Style
import com.android.androidai.data.model.ChatMessage
import com.android.androidai.data.model.ChatMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = Color(0xFF0D0D12),
        contentWindowInsets = WindowInsets.systemBars,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mode Selector Sub-Tabs at Top
            TabRow(
                selectedTabIndex = if (uiState.chatMode == ChatMode.NORMAL) 0 else 1,
                containerColor = Color(0xFF14141E),
                contentColor = Color(0xFFD8B4FE),
                indicator = { tabPositions ->
                    if (tabPositions.isNotEmpty()) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(
                                tabPositions[if (uiState.chatMode == ChatMode.NORMAL) 0 else 1]
                            ),
                            color = Color(0xFFD8B4FE)
                        )
                    }
                }
            ) {
                Tab(
                    selected = uiState.chatMode == ChatMode.NORMAL,
                    onClick = { viewModel.onChatModeSelected(ChatMode.NORMAL) },
                    text = {
                        Text(
                            text = "Normal Chat",
                            fontWeight = if (uiState.chatMode == ChatMode.NORMAL) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 15.sp,
                            color = if (uiState.chatMode == ChatMode.NORMAL) Color.White else Color(0xFF94A3B8)
                        )
                    }
                )
                Tab(
                    selected = uiState.chatMode == ChatMode.ROAST,
                    onClick = { viewModel.onChatModeSelected(ChatMode.ROAST) },
                    text = {
                        Text(
                            text = "Code Roast 🔥",
                            fontWeight = if (uiState.chatMode == ChatMode.ROAST) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 15.sp,
                            color = if (uiState.chatMode == ChatMode.ROAST) Color(0xFFD8B4FE) else Color(0xFF94A3B8)
                        )
                    }
                )
            }

            // Display active mode content
            when (uiState.chatMode) {
                ChatMode.NORMAL -> NormalChatSection(viewModel = viewModel, uiState = uiState)
                ChatMode.ROAST -> RoastCodeSection(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}

@Composable
fun NormalChatSection(
    viewModel: ChatViewModel,
    uiState: com.android.androidai.data.model.ChatUiState,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.normalMessages.size, uiState.isLoading, uiState.error) {
        val totalCount = uiState.normalMessages.size + (if (uiState.error != null) 1 else 0)
        if (totalCount > 0) {
            listState.animateScrollToItem(totalCount - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Normal Chat Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Gemini AI Chat",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Ask questions, generate ideas, or chat freely",
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            if (uiState.normalMessages.isNotEmpty()) {
                OutlinedButton(
                    onClick = { viewModel.clearNormalChat() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Message List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.normalMessages.isEmpty() && !uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Start a conversation with Gemini AI! 👋",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Type any prompt below to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(
                        items = uiState.normalMessages,
                        key = { message -> message.id }
                    ) { message ->
                        NormalChatMessageBubble(
                            message = message,
                            isLoading = uiState.isLoading && message.id == uiState.normalMessages.lastOrNull()?.id
                        )
                    }

                    if (uiState.error != null) {
                        item(key = "error_card") {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF450A0A),
                                    contentColor = Color(0xFFFCA5A5)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Error",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFCA5A5)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = uiState.error.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFCA5A5)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { viewModel.retry() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFDC2626),
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sticky Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.normalPrompt,
                onValueChange = { viewModel.onPromptChanged(it) },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Enter prompt...",
                        color = Color(0xFF64748B)
                    )
                },
                enabled = !uiState.isLoading,
                singleLine = false,
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFD8B4FE),
                    unfocusedBorderColor = Color(0xFF27273A),
                    focusedContainerColor = Color(0xFF14141E),
                    unfocusedContainerColor = Color(0xFF14141E),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            if (uiState.isLoading) {
                Button(
                    onClick = { viewModel.cancelStreaming() },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text(
                        text = "Cancel",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.sendPrompt() },
                    enabled = uiState.normalPrompt.isNotBlank(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD8B4FE),
                        contentColor = Color(0xFF1E1035),
                        disabledContainerColor = Color(0xFF222230),
                        disabledContentColor = Color(0xFF64748B)
                    ),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text(
                        text = "Send",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun NormalChatMessageBubble(
    message: ChatMessage,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (message.isUser) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF27273A),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp),
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "You",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD8B4FE)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    } else {
        val statsText = remember(message.tokenCount, message.ttftMs, message.totalTimeMs) {
            buildString {
                message.ttftMs?.let { ttft ->
                    append("TTFT: ${ttft} ms")
                }
                message.totalTimeMs?.let { total ->
                    if (isNotEmpty()) append(" • ")
                    val totalSeconds = String.format(java.util.Locale.US, "%.1f", total / 1000.0)
                    append("Total: ${totalSeconds} s")
                }
                message.tokenCount?.let { count ->
                    if (isNotEmpty()) append(" • ")
                    append("Tokens: $count")
                }
            }
        }

        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF14141E),
                contentColor = Color.White
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Gemini AI",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8B4FE)
                )

                if (statsText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statsText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF94A3B8)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (message.text.isEmpty() && isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFD8B4FE)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gemini is typing...",
                            fontSize = 14.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                } else {
                    Text(
                        text = if (message.text.isEmpty()) "[Request cancelled]" else message.text,
                        fontSize = 14.sp,
                        color = Color(0xFFF1F5F9)
                    )
                }
            }
        }
    }
}

@Composable
fun RoastCodeSection(
    viewModel: ChatViewModel,
    uiState: com.android.androidai.data.model.ChatUiState,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.roastMessages.size, uiState.isLoading) {
        if (uiState.roastMessages.isNotEmpty()) {
            listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Item: Title, Subtitle, Code Input Box, Chips, and Roast Button
        item(key = "input_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Roast my code",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Let AI review your Kotlin. Prepare yourself.",
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Input Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOUR KOTLIN CODE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCBD5E1),
                        letterSpacing = 0.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.loadVictimCode() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Sample", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD8B4FE))
                        }
                        OutlinedButton(
                            onClick = { viewModel.onPromptChanged("") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Code Input Box
                OutlinedTextField(
                    value = uiState.roastPrompt,
                    onValueChange = { viewModel.onPromptChanged(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = {
                        Text(
                            text = "fun myCode() {\n    val x = data!!\n}",
                            color = Color(0xFF64748B),
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    ),
                    enabled = !uiState.isLoading,
                    singleLine = false,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFD8B4FE),
                        unfocusedBorderColor = Color(0xFF27273A),
                        focusedContainerColor = Color(0xFF14141E),
                        unfocusedContainerColor = Color(0xFF14141E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Style Selector Chips
                Text(
                    text = "ROAST STYLE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chipLabels = mapOf(
                        Style.PLAIN to "Plain",
                        Style.PERSONA to "Persona",
                        Style.EXAMPLES to "Persona + examples"
                    )

                    Style.entries.forEach { style ->
                        FilterChip(
                            selected = uiState.selectedStyle == style,
                            onClick = { viewModel.onStyleSelected(style) },
                            label = {
                                Text(
                                    text = chipLabels[style] ?: style.name,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFD8B4FE),
                                selectedLabelColor = Color(0xFF1E1035),
                                containerColor = Color(0xFF1D1D2B),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Persona + examples is selected by default. It combines persona rules with few-shot examples.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Big Action Button
                if (uiState.isLoading) {
                    Button(
                        onClick = { viewModel.cancelStreaming() },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "Cancel Generation",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Button(
                        onClick = { viewModel.sendPrompt() },
                        enabled = uiState.roastPrompt.isNotBlank(),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD8B4FE),
                            contentColor = Color(0xFF1E1035),
                            disabledContainerColor = Color(0xFF222230),
                            disabledContentColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "Roast Me 🔥",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // Chat Results & Roast Cards Section
        itemsIndexed(
            items = uiState.roastMessages,
            key = { _, message -> message.id }
        ) { index, message ->
            val previousUserMessageText = if (!message.isUser) {
                uiState.roastMessages.take(index).lastOrNull { it.isUser }?.text ?: ""
            } else {
                ""
            }

            ChatMessageBubble(
                message = message,
                userCode = previousUserMessageText,
                isLoading = uiState.isLoading && message.id == uiState.roastMessages.lastOrNull()?.id
            )
        }

        // Error Display Item
        if (uiState.error != null) {
            item(key = "error_card") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF450A0A),
                        contentColor = Color(0xFFFCA5A5)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Error",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCA5A5)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.error ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFCA5A5)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.retry() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    userCode: String = "",
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (message.isUser) {
        // User input card rendered neatly
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF161622),
                contentColor = Color(0xFFE2E8F0)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Submitted Code",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.text,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFF1F5F9)
                )
            }
        }
    } else {
        if (message.text.isEmpty() && isLoading) {
            Card(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF161622)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFD8B4FE)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Roast Reviewer is analyzing your code...",
                        fontSize = 14.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        } else {
            val parsed = message.parsedRoast
            if (parsed != null) {
                RoastCard(
                    userCode = userCode,
                    rawResponseText = message.text,
                    parsed = parsed,
                    modifier = modifier
                )
            } else {
                RoastCard(
                    userCode = userCode,
                    rawResponseText = message.text,
                    modifier = modifier
                )
            }
        }
    }
}

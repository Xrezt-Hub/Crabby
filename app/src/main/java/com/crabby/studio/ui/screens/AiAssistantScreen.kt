package com.crabby.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.ai.CrabbyAiService
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }

    val session = state.activeChatSession
    val messages = session?.messages ?: emptyList()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
            .padding(top = 8.dp, bottom = 92.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrabbyMascot(
                    size = 42.dp,
                    mood = if (state.aiLoading) CrabbyMood.THINKING else CrabbyMood.CODING
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Crabby AI", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        text = if (state.settings.aiApiKey.isNotBlank()) "Connected (${state.settings.aiProvider})" else "Built-in Luau Engine",
                        color = palette.accentSoft,
                        fontSize = 11.sp
                    )
                }
            }
            Row {
                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(Icons.Rounded.History, contentDescription = "History", tint = palette.textSecondary)
                }
                IconButton(onClick = { viewModel.newChatSession() }) {
                    Icon(Icons.Rounded.AddComment, contentDescription = "New Chat", tint = palette.accentSoft)
                }
            }
        }

        // Quick Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val quickPrompts = listOf(
                "DataStore leaderstats",
                "TweenService Shop UI",
                "Sprint & Stamina script",
                "Coin collector script",
                "Debug nil error"
            )
            quickPrompts.forEach { qp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { viewModel.sendAiMessage(qp) }
                ) {
                    Text(qp, color = palette.accentSoft, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.isUser
                val codeBlock = remember(msg.text) { if (!isUser) CrabbyAiService.extractFirstLuaBlock(msg.text) else null }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = if (isUser) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlassStrong,
                        border = BorderStroke(1.dp, if (isUser) palette.accentPrimary.copy(alpha = 0.5f) else palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            if (!isUser && codeBlock != null) {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0D0A17))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = codeBlock,
                                        color = Color(0xFFD5BEFF),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgElevated,
                                        modifier = Modifier.clickable {
                                            clipboard.setText(AnnotatedString(codeBlock))
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy Code", color = palette.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accentPrimary.copy(alpha = 0.28f),
                                        modifier = Modifier.clickable {
                                            viewModel.insertCodeIntoStudio(codeBlock, "CrabbyAI_${System.currentTimeMillis() % 1000}")
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Code, contentDescription = "Insert", tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Insert into Studio", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.aiLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentSoft)
                        Text("Crabby is thinking...", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        // Regenerate + Input Composer
        if (messages.any { it.isUser } && !state.aiLoading) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.regenerateLastAiReply() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Regenerate", color = palette.textMuted, fontSize = 11.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask Crabby for Luau scripts or help...", fontSize = 13.sp) },
                shape = RoundedCornerShape(22.dp),
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = palette.accentPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        if (inputText.isNotBlank()) {
                            viewModel.sendAiMessage(inputText)
                            inputText = ""
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Send, contentDescription = "Send", tint = Color(0xFF140A29), modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversations", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    IconButton(onClick = {
                        viewModel.newChatSession()
                        showHistorySheet = false
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New", tint = palette.accentSoft)
                    }
                }
                state.chatSessions.forEach { chat ->
                    val active = chat.id == state.activeChatSessionId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) palette.accentPrimary.copy(alpha = 0.24f) else palette.surfaceGlass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectChatSession(chat.id)
                                showHistorySheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chat.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${chat.messages.size} messages", color = palette.textMuted, fontSize = 11.sp)
                            }
                            IconButton(onClick = { viewModel.deleteChatSession(chat.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete chat", tint = palette.coralHighlight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

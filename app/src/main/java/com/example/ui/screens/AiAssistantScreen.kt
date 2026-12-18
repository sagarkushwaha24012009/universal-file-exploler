package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiMode
import com.example.data.model.AiSession
import com.example.data.repository.ImageAspectOption
import com.example.data.repository.ImageSizeOption
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisLoadingCard
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ImageGenUiState
import java.util.Locale

@Composable
fun AiAssistantScreen(
    aiViewModel: AiViewModel,
    aiConsentGranted: Boolean,
    savedSessions: List<AiSession>,
    onGrantAiConsent: () -> Unit,
    onSaveSession: (String, String, String, String, String, Long) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    val mode by aiViewModel.selectedMode.collectAsStateWithLifecycle()
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val chatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val imageState by aiViewModel.imageState.collectAsStateWithLifecycle()
    val selectedAspect by aiViewModel.selectedAspect.collectAsStateWithLifecycle()
    val selectedSize by aiViewModel.selectedSize.collectAsStateWithLifecycle()
    val attachedName by aiViewModel.attachedFileName.collectAsStateWithLifecycle()

    var promptText by remember { mutableStateOf("") }
    var pendingPromptAfterConsent by remember { mutableStateOf<String?>(null) }
    var showConsentDialog by remember { mutableStateOf(false) }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text("Send content to Gemini AI?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "To summarize, explain, or inspect files with AI, File Studio sends only your prompt and the attached file snippet/image to Gemini via Firebase AI Logic. Local hashing, hex inspection, PDF viewing, and conversions always remain on-device."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showConsentDialog = false
                    onGrantAiConsent()
                    pendingPromptAfterConsent?.let { p ->
                        if (mode == AiMode.IMAGE_GEN) aiViewModel.generateImage(p)
                        else aiViewModel.sendPrompt(p)
                        pendingPromptAfterConsent = null
                    }
                }) { Text("Allow & Continue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConsentDialog = false
                    pendingPromptAfterConsent = null
                }) { Text("Keep Local") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        MemphisSectionHeader(
            title = "AI File Studio",
            subtitle = "Powered by Firebase AI Logic • Opt-in privacy",
            trailing = {
                if (messages.isNotEmpty() && mode != AiMode.IMAGE_GEN) {
                    IconButton(onClick = {
                        val lastUser = messages.lastOrNull { it.isUser }?.text.orEmpty()
                        val lastAi = messages.lastOrNull { !it.isUser }?.text.orEmpty()
                        onSaveSession(
                            lastUser.take(48).ifBlank { "AI Session" },
                            attachedName.orEmpty(),
                            mode.token,
                            lastUser,
                            lastAi,
                            messages.size.toLong()
                        )
                    }) {
                        Icon(Icons.Outlined.BookmarkAdd, "Save session to cloud", tint = tokens.ink)
                    }
                }
            }
        )
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AiMode.entries) { m ->
                MemphisChip(
                    label = m.label,
                    selected = mode == m,
                    onClick = { aiViewModel.setMode(m) },
                    selectedColor = if (m == AiMode.IMAGE_GEN) tokens.yellow else tokens.coral,
                    selectedTextColor = if (m == AiMode.IMAGE_GEN) tokens.ink else Color.White,
                    testTag = "ai_mode_${m.name.lowercase()}"
                )
            }
        }

        if (attachedName != null) {
            Spacer(Modifier.height(8.dp))
            MemphisCard(containerColor = tokens.tealSoft, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.AttachFile, null, tint = tokens.ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Attached: $attachedName", style = MaterialTheme.typography.labelMedium, color = tokens.ink)
                    }
                    IconButton(onClick = { aiViewModel.clearAttachment() }) {
                        Icon(Icons.Outlined.Close, "Remove attachment", tint = tokens.ink)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (mode == AiMode.IMAGE_GEN) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MemphisCard(containerColor = tokens.cardSurface) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImageAspectOption.entries.forEach { opt ->
                                    MemphisChip(opt.label, selectedAspect == opt, { aiViewModel.setAspect(opt) }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                                }
                            }
                            Text("Resolution", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImageSizeOption.entries.forEach { opt ->
                                    MemphisChip(opt.label, selectedSize == opt, { aiViewModel.setSize(opt) }, selectedColor = tokens.yellow, selectedTextColor = tokens.ink)
                                }
                            }
                            Text(
                                "Uses gemini-nano-banana-2.1 (may take 30-60s). Requires Blaze plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                }
                item {
                    when (val state = imageState) {
                        is ImageGenUiState.Idle -> {
                            MemphisCard(containerColor = tokens.yellowSoft) {
                                Text("Enter a prompt below to generate artwork or reference assets.", style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                            }
                        }
                        is ImageGenUiState.Loading -> {
                            MemphisLoadingCard("Generating image...", "This usually takes 30 to 60 seconds.")
                        }
                        is ImageGenUiState.Error -> {
                            MemphisErrorCard(message = state.message)
                        }
                        is ImageGenUiState.Success -> {
                            MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Image(
                                        bitmap = state.bitmap.asImageBitmap(),
                                        contentDescription = state.prompt,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(300.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(2.dp, tokens.borderColor, RoundedCornerShape(10.dp))
                                    )
                                    Text(state.prompt, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                if (messages.isEmpty() && chatState is AiChatUiState.Idle) {
                    item {
                        MemphisCard(containerColor = tokens.yellowSoft) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.AutoAwesome, null, tint = tokens.ink)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask about any file", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                }
                                Text(
                                    "Try Quick mode for rapid summaries, Deep Think for complex architecture/code audits, or open a file and tap 'Ask AI'.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.ink
                                )
                            }
                        }
                    }
                    if (savedSessions.isNotEmpty()) {
                        item { MemphisSectionHeader("Saved Cloud History (${savedSessions.size})") }
                        items(savedSessions, key = { it.id }) { sess ->
                            MemphisCard(containerColor = tokens.cardSurface, contentPadding = PaddingValues(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            MemphisBadge(sess.mode, tokens.tealSoft, monospace = true)
                                            Text(sess.title, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                        }
                                        Text(sess.lastResponse.take(140), style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                    }
                                    IconButton(onClick = { onDeleteSession(sess.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, "Delete session", tint = tokens.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    MemphisCard(
                        containerColor = if (msg.isUser) tokens.coralSoft else tokens.cardSurface,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemphisBadge(
                                    text = if (msg.isUser) "YOU" else "GEMINI",
                                    containerColor = if (msg.isUser) tokens.coral else tokens.teal,
                                    contentColor = if (msg.isUser) Color.White else tokens.ink,
                                    monospace = true
                                )
                                if (!msg.isUser) {
                                    IconButton(onClick = {
                                        tts.speak(msg.text.take(3500), TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                    }) {
                                        Icon(Icons.Outlined.VolumeUp, "Read aloud", tint = tokens.ink)
                                    }
                                }
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                        }
                    }
                }

                when (val s = chatState) {
                    is AiChatUiState.Loading -> item {
                        MemphisLoadingCard("Thinking...", "Streaming from Firebase AI Logic")
                    }
                    is AiChatUiState.Streaming -> item {
                        MemphisCard(containerColor = tokens.tealSoft) {
                            Text(s.partialText, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                        }
                    }
                    is AiChatUiState.Error -> item {
                        MemphisErrorCard(message = s.message)
                    }
                    is AiChatUiState.Idle -> {}
                }
            }
        }

        // Composer row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = {
                    Text(if (mode == AiMode.IMAGE_GEN) "Describe image to generate..." else "Ask AI about this file...")
                },
                maxLines = 3,
                modifier = Modifier.weight(1f)
            )
            MemphisCompactButton(
                text = if (mode == AiMode.IMAGE_GEN) "Gen" else "Send",
                onClick = {
                    val text = promptText.trim()
                    if (text.isEmpty()) return@MemphisCompactButton
                    promptText = ""
                    if (!aiConsentGranted) {
                        pendingPromptAfterConsent = text
                        showConsentDialog = true
                    } else if (mode == AiMode.IMAGE_GEN) {
                        aiViewModel.generateImage(text)
                    } else {
                        aiViewModel.sendPrompt(text)
                    }
                },
                containerColor = tokens.coral,
                contentColor = Color.White,
                icon = Icons.AutoMirrored.Outlined.Send,
                testTag = "ai_send_button"
            )
        }
    }
}

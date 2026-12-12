package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ValidatedUploadFile
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPersonality
import com.example.data.model.StudioMode
import com.example.ui.components.AdvancedChatToolsSheet
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.QuickToolsDock
import com.example.ui.components.StreamingAssistantBubble
import com.example.ui.components.TypingIndicatorBubble
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import com.example.ui.theme.StatusError
import com.example.voice.VoiceState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    activeConversationId: String?,
    activeMessages: List<ChatMessage>,
    activeMode: StudioMode,
    personality: ChatPersonality,
    chatFontSizeSp: Int,
    planLabel: String,
    quotaLabel: String,
    streamingReply: String?,
    isSendingChat: Boolean,
    chatError: String?,
    voiceState: VoiceState,
    partialTranscript: String,
    voiceError: String?,
    isOnline: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenGameCreator: () -> Unit,
    onOpenCodeHelper: (language: String?, action: String?) -> Unit,
    onOpenDocumentTool: (toolTitle: String?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenHistory: () -> Unit,
    onSelectPersonality: (ChatPersonality) -> Unit,
    onNewChat: () -> Unit,
    onClearConversation: () -> Unit,
    onDeleteConversation: (String) -> Unit,
    onBuildExportText: () -> String,
    onSendPrompt: (String, Bitmap?, ValidatedUploadFile?) -> Unit,
    onEditAndResend: (ChatMessage, String) -> Unit,
    onRegenerateLast: () -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onToggleChatFavorite: (ChatMessage) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onStartVoiceInput: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onDecodePickedPhoto: suspend (android.net.Uri) -> Result<Bitmap>,
    onValidateDoc: suspend (android.net.Uri) -> Result<ValidatedUploadFile>,
    onShowToast: (String) -> Unit,
    onDismissErrors: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var draftPrompt by rememberSaveable { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedDoc by remember { mutableStateOf<ValidatedUploadFile?>(null) }
    var showChatMenu by remember { mutableStateOf(false) }
    var showPersonalityDialog by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editingText by remember { mutableStateOf("") }

    val isEmptyChat = activeConversationId == null &&
        activeMessages.isEmpty() &&
        streamingReply == null &&
        !isSendingChat

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onDecodePickedPhoto(uri)
                    .onSuccess { bmp ->
                        attachedBitmap = bmp
                        attachedDoc = null
                    }
                    .onFailure { err ->
                        onShowToast(err.localizedMessage ?: "Failed to load image.")
                    }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onValidateDoc(uri)
                    .onSuccess { doc ->
                        attachedDoc = doc
                        attachedBitmap = null
                    }
                    .onFailure { err ->
                        onShowToast(err.localizedMessage ?: "Document validation failed.")
                    }
            }
        }
    }

    val exportConvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                val exported = onBuildExportText()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exported.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Conversation exported.")
            } catch (e: Exception) {
                onShowToast(e.localizedMessage ?: "Export failed.")
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeMessages.size, streamingReply, isSendingChat) {
        if (!isEmptyChat && activeMessages.isNotEmpty()) {
            listState.animateScrollToItem((activeMessages.size - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        // Cosmic ambient purple glow canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepViolet.copy(alpha = if (isEmptyChat) 0.34f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.36f),
                    radius = size.minDimension * 0.68f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.minDimension * 0.45f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // 1. CHAT HEADER
            Surface(
                color = DarkObsidian.copy(alpha = 0.88f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (isEmptyChat) onOpenDrawer() else onNewChat() },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag(if (isEmptyChat) "home_menu_button" else "chat_back_button")
                        ) {
                            Icon(
                                imageVector = if (isEmptyChat) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(
                                    id = if (isEmptyChat) R.string.menu_cd else R.string.back_cd
                                ),
                                tint = SilverText
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    1.5.dp,
                                    Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta)),
                                    CircleShape
                                )
                                .clickable(onClick = onOpenDrawer)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.dark_gpt_logo),
                                contentDescription = stringResource(id = R.string.logo_cd),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.ExtraBold)) {
                                            append("DARK ")
                                        }
                                        withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.ExtraBold)) {
                                            append("GPT")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        letterSpacing = 0.6.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified AI",
                                    tint = NeonViolet,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) Color(0xFF4ADE80) else StatusError)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${if (isOnline) "Online" else "Offline"} • $planLabel $quotaLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOnline) MutedSilver else StatusError,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HeaderCircleAction(
                            icon = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Upgrade Plus / Pro",
                            tint = Color(0xFFFFD54F),
                            onClick = onOpenUpgrade,
                            testTag = "home_upgrade_button"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        HeaderCircleAction(
                            icon = Icons.Rounded.Add,
                            contentDescription = "New Chat",
                            tint = CyberTeal,
                            onClick = onNewChat,
                            testTag = "home_new_chat_button"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        HeaderCircleAction(
                            icon = Icons.Rounded.Call,
                            contentDescription = "Voice Conversation",
                            tint = SilverText,
                            onClick = onOpenVoiceStudio,
                            testTag = "home_voice_call_button"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        HeaderCircleAction(
                            icon = Icons.Rounded.Videocam,
                            contentDescription = "AI Video Studio",
                            tint = SilverText,
                            onClick = onOpenVideoStudio,
                            testTag = "home_video_button"
                        )
                        Spacer(modifier = Modifier.width(4.dp))

                        Box {
                            HeaderCircleAction(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Chat Menu",
                                tint = SilverText,
                                onClick = { showChatMenu = true },
                                testTag = "home_chat_menu_button"
                            )
                            DropdownMenu(
                                expanded = showChatMenu,
                                onDismissRequest = { showChatMenu = false },
                                containerColor = DarkSurfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Chat", color = SilverText) },
                                    onClick = {
                                        showChatMenu = false
                                        onNewChat()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Chat History", color = SilverText) },
                                    onClick = {
                                        showChatMenu = false
                                        onOpenHistory()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Navigation Menu", color = SilverText) },
                                    onClick = {
                                        showChatMenu = false
                                        onOpenDrawer()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("AI Style: ${personality.label}", color = NeonViolet) },
                                    onClick = {
                                        showChatMenu = false
                                        showPersonalityDialog = true
                                    }
                                )
                                if (activeMessages.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Export Conversation", color = CyberTeal) },
                                        onClick = {
                                            showChatMenu = false
                                            try {
                                                exportConvLauncher.launch("darkgpt_chat_${System.currentTimeMillis()}.txt")
                                            } catch (_: Exception) {
                                                onShowToast("No file manager available to export chat.")
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear Conversation", color = StatusError) },
                                        onClick = {
                                            showChatMenu = false
                                            onClearConversation()
                                        }
                                    )
                                }
                                if (!activeConversationId.isNullOrBlank()) {
                                    DropdownMenuItem(
                                        text = { Text("Delete Conversation", color = StatusError) },
                                        onClick = {
                                            showChatMenu = false
                                            onDeleteConversation(activeConversationId)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Chat Settings", color = SilverText) },
                                    onClick = {
                                        showChatMenu = false
                                        onOpenSettings()
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = NeonViolet.copy(alpha = 0.35f), thickness = 1.dp)
                }
            }

            if (voiceState == VoiceState.SPEAKING) {
                Surface(
                    color = DeepViolet.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("DARK GPT is speaking…", style = MaterialTheme.typography.labelMedium, color = SilverText)
                        }
                        TextButton(onClick = onStopSpeaking) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop voice", tint = StatusError)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", color = StatusError)
                        }
                    }
                }
            }

            if (!chatError.isNullOrBlank() || !voiceError.isNullOrBlank()) {
                Surface(
                    color = StatusError.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = chatError ?: voiceError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissErrors) {
                            Text("Dismiss", color = SilverText)
                        }
                    }
                }
            }

            // 2. EMPTY CHAT SCREEN OR ACTIVE CONVERSATION
            if (isEmptyChat) {
                EmptyWelcomeScreen(
                    personalityLabel = personality.label,
                    onSelectSuggestedPrompt = { prompt ->
                        onSendPrompt(prompt, null, null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(activeMessages, key = { idx, item -> item.id.ifBlank { "msg_$idx" } }) { idx, message ->
                        val isLastModel = !message.isFromUser && idx == activeMessages.lastIndex
                        ChatMessageBubble(
                            message = message,
                            isLastModelMessage = isLastModel,
                            fontSizeSp = chatFontSizeSp,
                            onCopy = { copiedText ->
                                clipboard.setText(AnnotatedString(copiedText))
                                onShowToast("Copied to clipboard")
                            },
                            onEdit = {
                                editingMessage = message
                                editingText = message.text
                            },
                            onRegenerate = onRegenerateLast,
                            onDelete = { onDeleteMessage(message) },
                            onShare = {
                                try {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, message.text)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share DARK GPT message"))
                                } catch (_: Exception) {
                                    onShowToast("No app available to share message.")
                                }
                            },
                            onToggleFavorite = { onToggleChatFavorite(message) },
                            onSpeak = { onSpeakText(message.text) }
                        )
                    }

                    if (!streamingReply.isNullOrBlank()) {
                        item(key = "streaming_bubble") {
                            StreamingAssistantBubble(
                                text = streamingReply,
                                fontSizeSp = chatFontSizeSp,
                                onCopyCode = { code ->
                                    clipboard.setText(AnnotatedString(code))
                                    onShowToast("Code copied")
                                }
                            )
                        }
                    } else if (isSendingChat) {
                        item(key = "typing_indicator") {
                            TypingIndicatorBubble(personalityLabel = personality.label)
                        }
                    }
                }
            }

            // Voice recording indicator
            AnimatedVisibility(visible = voiceState == VoiceState.LISTENING) {
                VoiceRecordingIndicator(
                    transcript = partialTranscript,
                    onStop = onStopVoiceInput
                )
            }

            // Attachment preview chip
            if (attachedBitmap != null || attachedDoc != null) {
                Surface(
                    color = DarkSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (attachedBitmap != null && !attachedBitmap!!.isRecycled) {
                                Image(
                                    bitmap = attachedBitmap!!.asImageBitmap(),
                                    contentDescription = "Attached photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Image attached • Ask DARK GPT", style = MaterialTheme.typography.labelMedium, color = CyberTeal)
                            } else if (attachedDoc != null) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = CyberTeal)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${attachedDoc!!.displayName} (${attachedDoc!!.bytes.size / 1024} KB)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                attachedBitmap = null
                                attachedDoc = null
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = StatusError)
                        }
                    }
                }
            }

            // Quick Emoji Picker Bar
            AnimatedVisibility(visible = showEmojiBar) {
                EmojiQuickPickerBar(
                    onPickEmoji = { emoji -> draftPrompt += emoji }
                )
            }

            // 3. MESSAGE INPUT BOX
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            NeonViolet.copy(alpha = 0.75f),
                            PlasmaMagenta.copy(alpha = 0.55f),
                            NeonViolet.copy(alpha = 0.75f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = if (voiceState == VoiceState.LISTENING && partialTranscript.isNotBlank()) partialTranscript else draftPrompt,
                        onValueChange = { draftPrompt = it },
                        placeholder = {
                            Text(
                                text = if (voiceState == VoiceState.LISTENING) "Listening…" else stringResource(id = R.string.input_placeholder),
                                color = MutedSilver
                            )
                        },
                        singleLine = false,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = SilverText,
                            unfocusedTextColor = SilverText,
                            cursorColor = NeonViolet
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if ((draftPrompt.isNotBlank() || attachedBitmap != null || attachedDoc != null) && !isSendingChat) {
                                    onSendPrompt(draftPrompt, attachedBitmap, attachedDoc)
                                    draftPrompt = ""
                                    attachedBitmap = null
                                    attachedDoc = null
                                    showEmojiBar = false
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .testTag("chat_input_field")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showAttachMenu = true },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("chat_attachment_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.AttachFile,
                                        contentDescription = "Attachments",
                                        tint = SilverText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false },
                                    containerColor = DarkSurfaceElevated
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Upload Image", color = SilverText) },
                                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = NeonViolet) },
                                        onClick = {
                                            showAttachMenu = false
                                            try {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } catch (_: Exception) {
                                                onShowToast("Unable to open photo picker on this device.")
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Upload PDF / File", color = SilverText) },
                                        leadingIcon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CyberTeal) },
                                        onClick = {
                                            showAttachMenu = false
                                            try {
                                                docPicker.launch(arrayOf("application/pdf", "text/*"))
                                            } catch (_: Exception) {
                                                onShowToast("No document picker available on this device.")
                                            }
                                        }
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } catch (_: Exception) {
                                        onShowToast("Unable to open photo picker on this device.")
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("chat_attach_photo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = "Upload photo",
                                    tint = NeonViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        docPicker.launch(arrayOf("application/pdf", "text/*"))
                                    } catch (_: Exception) {
                                        onShowToast("No document picker available on this device.")
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("chat_attach_doc_button")
                            ) {
                                Icon(
                                    Icons.Rounded.UploadFile,
                                    contentDescription = "Upload file",
                                    tint = CyberTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = { showEmojiBar = !showEmojiBar },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("chat_emoji_button")
                            ) {
                                Icon(
                                    Icons.Rounded.SentimentSatisfiedAlt,
                                    contentDescription = "Emoji picker",
                                    tint = if (showEmojiBar) Color(0xFFFFD54F) else MutedSilver,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (voiceState == VoiceState.LISTENING) {
                                        onStopVoiceInput()
                                    } else {
                                        onStartVoiceInput { transcript ->
                                            onSendPrompt(transcript, attachedBitmap, attachedDoc)
                                            draftPrompt = ""
                                            attachedBitmap = null
                                            attachedDoc = null
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (voiceState == VoiceState.LISTENING) PlasmaMagenta.copy(alpha = 0.25f)
                                        else Color.Transparent
                                    )
                                    .testTag("chat_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (voiceState == VoiceState.LISTENING) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                    contentDescription = stringResource(id = R.string.mic_cd),
                                    tint = if (voiceState == VoiceState.LISTENING) PlasmaMagenta else NeonViolet
                                )
                            }

                            val canSend = (draftPrompt.isNotBlank() || attachedBitmap != null || attachedDoc != null) && !isSendingChat
                            IconButton(
                                onClick = {
                                    if (canSend) {
                                        onSendPrompt(draftPrompt, attachedBitmap, attachedDoc)
                                        draftPrompt = ""
                                        attachedBitmap = null
                                        attachedDoc = null
                                        showEmojiBar = false
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSend) {
                                            Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta))
                                        } else {
                                            Brush.linearGradient(listOf(DarkSurfaceElevated, DarkSurfaceElevated))
                                        }
                                    )
                                    .testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(id = R.string.send_cd),
                                    tint = if (canSend) Color.White else MutedSilver,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5-Card Bottom Quick Tools Dock (matches reference mockup)
            QuickToolsDock(
                onImageClick = onOpenImageStudio,
                onVideoClick = onOpenVideoStudio,
                onCodeClick = { onOpenCodeHelper("HTML/CSS/JS", "Generate Code") },
                onTranslateClick = { onOpenDocumentTool("Text Translator") },
                onMoreClick = { showToolsSheet = true }
            )
        }
    }

    if (showToolsSheet) {
        AdvancedChatToolsSheet(
            onDismiss = { showToolsSheet = false },
            onSelectTool = { toolId ->
                when (toolId) {
                    "image" -> onOpenImageStudio()
                    "video" -> onOpenVideoStudio()
                    "code" -> onOpenCodeHelper("Python", "Generate Code")
                    "game" -> onOpenGameCreator()
                    "website" -> onOpenCodeHelper("HTML/CSS/JS", "Build Website")
                    "document" -> onOpenDocumentTool("Notes Generator")
                    "pdf" -> onOpenDocumentTool("PDF Reader & Summarizer")
                    "translator" -> onOpenDocumentTool("Text Translator")
                    "voice" -> onOpenVoiceStudio()
                    "study" -> onOpenDocumentTool("Study Assistant")
                }
            }
        )
    }

    if (showPersonalityDialog) {
        AlertDialog(
            onDismissRequest = { showPersonalityDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            title = { Text("Select AI Style") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChatPersonality.entries.forEach { p ->
                        Surface(
                            color = if (p == personality) DeepViolet.copy(alpha = 0.35f) else DarkSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (p == personality) NeonViolet else DarkOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPersonality(p)
                                    showPersonalityDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = p.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (p == personality) NeonViolet else SilverText
                                )
                                Text(
                                    text = p.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPersonalityDialog = false }) {
                    Text("Close", color = NeonViolet)
                }
            }
        )
    }

    if (editingMessage != null) {
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = SilverText,
            title = { Text("Edit & Resend Prompt") },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = DarkOutline,
                        focusedTextColor = SilverText,
                        unfocusedTextColor = SilverText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = editingMessage
                        editingMessage = null
                        if (target != null && editingText.isNotBlank()) {
                            onEditAndResend(target, editingText)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color(0xFF150028))
                ) {
                    Text("Resend")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun HeaderCircleAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyWelcomeScreen(
    personalityLabel: String,
    onSelectSuggestedPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = remember {
        listOf(
            Triple("Explain AI Concepts", "Explain how generative AI models think in simple words", Icons.Rounded.AutoAwesome),
            Triple("Nepali & English", "Translate and write a polite bilingual greeting in Nepali and English", Icons.Rounded.Translate),
            Triple("Kotlin Compose UI", "Write a clean Jetpack Compose neon dark card component", Icons.Rounded.Code),
            Triple("Video Script Ideas", "Give me 3 viral short-form sci-fi video scripts", Icons.Rounded.MovieCreation)
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Glowing emblem matching mockup
        Box(
            modifier = Modifier
                .size(134.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta, CyberTeal)),
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.dark_gpt_logo),
                contentDescription = stringResource(id = R.string.logo_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.ExtraBold)) {
                    append("DARK ")
                }
                withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.ExtraBold)) {
                    append("GPT")
                }
            },
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 30.sp,
                letterSpacing = 1.2.sp
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Welcome to DARK GPT",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SilverText
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(0.82f)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = NeonViolet.copy(alpha = 0.45f))
            Text(
                text = "  ${stringResource(id = R.string.subtitle_assistant)}  ",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = NeonViolet.copy(alpha = 0.45f))
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Mode: $personalityLabel • Clean Conversation",
            style = MaterialTheme.typography.labelSmall,
            color = CyberTeal
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            suggestions.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (title, prompt, icon) ->
                        Surface(
                            color = DarkSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectSuggestedPrompt(prompt) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = NeonViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = SilverText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MutedSilver,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun VoiceRecordingIndicator(
    transcript: String,
    onStop: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "rec_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "rec_alpha"
    )

    Surface(
        color = PlasmaMagenta.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PlasmaMagenta.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(pulse)
                        .clip(CircleShape)
                        .background(PlasmaMagenta)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = transcript.ifBlank { "Recording voice… Speak clearly" },
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onStop) {
                Text("Stop", color = PlasmaMagenta)
            }
        }
    }
}

@Composable
private fun EmojiQuickPickerBar(onPickEmoji: (String) -> Unit) {
    val emojis = remember {
        listOf("👋", "🔥", "✨", "🚀", "💡", "❤️", "😂", "🤔", "💻", "🎮", "📸", "🎬", "📄", "🇳🇵", "👍", "🎉", "⚡", "👑")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        emojis.forEach { emoji ->
            Surface(
                color = DarkSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DarkOutline),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPickEmoji(emoji) }
            ) {
                Text(
                    text = emoji,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

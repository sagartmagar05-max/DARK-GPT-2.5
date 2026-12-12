package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiCreation
import com.example.data.model.ChatMessage
import com.example.data.model.ConversationSession
import com.example.ui.DarkGptViewModel
import com.example.ui.StreamState
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import com.example.ui.theme.StatusError
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ChatHistoryScreen(
    conversationsState: StreamState<List<ConversationSession>>,
    chatsState: StreamState<List<ChatMessage>>,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onTogglePin: (ConversationSession) -> Unit,
    onToggleFavorite: (ConversationSession) -> Unit,
    onDeleteConversation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var renamingConv by remember { mutableStateOf<ConversationSession?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deletingConv by remember { mutableStateOf<ConversationSession?>(null) }

    val rawConversations = (conversationsState as? StreamState.Success)?.data.orEmpty()
    val allChats = (chatsState as? StreamState.Success)?.data.orEmpty()

    val legacyMessages = remember(allChats) {
        allChats.filter { it.conversationId.isBlank() }
    }
    val combinedList = remember(rawConversations, legacyMessages) {
        if (legacyMessages.isEmpty()) {
            rawConversations
        } else {
            val latestLegacy = legacyMessages.last()
            rawConversations + ConversationSession(
                id = DarkGptViewModel.LEGACY_CONV_ID,
                title = "Previous Conversations",
                lastMessagePreview = latestLegacy.text.take(140),
                updatedAt = latestLegacy.createdAt
            )
        }
    }

    val filtered = remember(combinedList, allChats, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) {
            combinedList
        } else {
            combinedList.filter { conv ->
                conv.title.lowercase().contains(q) ||
                    conv.lastMessagePreview.lowercase().contains(q) ||
                    allChats.any { msg ->
                        val msgConvId = msg.conversationId.ifBlank { DarkGptViewModel.LEGACY_CONV_ID }
                        msgConvId == conv.id && msg.text.lowercase().contains(q)
                    }
            }
        }
    }

    val groupedSections = remember(filtered) { groupConversationsByDate(filtered) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = SilverText
                        )
                    }
                    Text(
                        text = "Chat History (${combinedList.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverText
                    )
                }

                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("history_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New chat",
                        tint = NeonViolet
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search conversations or messages…", color = MutedSilver) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonViolet) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedBorderColor = NeonViolet,
                    unfocusedBorderColor = DarkOutline,
                    focusedTextColor = SilverText,
                    unfocusedTextColor = SilverText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("history_search_input")
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (combinedList.isEmpty()) "No conversations saved yet. Start a new chat!" else "No matching conversations found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    groupedSections.forEach { (sectionLabel, convs) ->
                        item(key = "header_$sectionLabel") {
                            Text(
                                text = sectionLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sectionLabel == "Pinned") NeonViolet else CyberTeal,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(convs, key = { "conv_${it.id}" }) { conv ->
                            val isLegacy = conv.id == DarkGptViewModel.LEGACY_CONV_ID
                            ConversationCard(
                                conversation = conv,
                                isLegacy = isLegacy,
                                onOpen = { onOpenConversation(conv.id) },
                                onRename = {
                                    renamingConv = conv
                                    renameInput = conv.title
                                },
                                onTogglePin = { onTogglePin(conv) },
                                onToggleFavorite = { onToggleFavorite(conv) },
                                onDelete = { deletingConv = conv }
                            )
                        }
                    }
                }
            }
        }
    }

    if (renamingConv != null) {
        AlertDialog(
            onDismissRequest = { renamingConv = null },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = SilverText,
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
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
                        val target = renamingConv
                        renamingConv = null
                        if (target != null && renameInput.isNotBlank()) {
                            onRenameConversation(target.id, renameInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color(0xFF150028))
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingConv = null }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }

    if (deletingConv != null) {
        AlertDialog(
            onDismissRequest = { deletingConv = null },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Delete Conversation?") },
            text = { Text("Delete \"${deletingConv?.title}\" and all its messages permanently?") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = deletingConv
                        deletingConv = null
                        if (target != null) onDeleteConversation(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingConv = null }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun ConversationCard(
    conversation: ConversationSession,
    isLegacy: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val dateLabel = remember(conversation.updatedAt) {
        conversation.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "Today"
    }

    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (conversation.pinned) NeonViolet.copy(alpha = 0.65f) else DarkOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (conversation.pinned) Icons.Rounded.PushPin else Icons.Rounded.Forum,
                contentDescription = null,
                tint = if (conversation.pinned) NeonViolet else CyberTeal,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = conversation.title.ifBlank { "Untitled Chat" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SilverText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
                if (conversation.lastMessagePreview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = conversation.lastMessagePreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isLegacy) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (conversation.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite conversation",
                        tint = if (conversation.favorite) Color(0xFFFFD54F) else MutedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Conversation actions",
                            tint = SilverText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = DarkSurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open", color = SilverText) },
                            onClick = {
                                showMenu = false
                                onOpen()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename", color = SilverText) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conversation.pinned) "Unpin" else "Pin", color = NeonViolet) },
                            onClick = {
                                showMenu = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conversation.favorite) "Unfavorite" else "Favorite", color = CyberTeal) },
                            onClick = {
                                showMenu = false
                                onToggleFavorite()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = StatusError) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun groupConversationsByDate(
    list: List<ConversationSession>
): List<Pair<String, List<ConversationSession>>> {
    val pinned = list.filter { it.pinned }
    val unpinned = list.filter { !it.pinned }

    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val startOfToday = cal.timeInMillis
    val startOfYesterday = startOfToday - 86_400_000L
    val startOf7Days = startOfToday - (7L * 86_400_000L)

    val today = mutableListOf<ConversationSession>()
    val yesterday = mutableListOf<ConversationSession>()
    val last7Days = mutableListOf<ConversationSession>()
    val older = mutableListOf<ConversationSession>()

    for (conv in unpinned) {
        val ts = conv.updatedAt?.toDate()?.time ?: Date().time
        when {
            ts >= startOfToday -> today.add(conv)
            ts >= startOfYesterday -> yesterday.add(conv)
            ts >= startOf7Days -> last7Days.add(conv)
            else -> older.add(conv)
        }
    }

    return buildList {
        if (pinned.isNotEmpty()) add("Pinned" to pinned)
        if (today.isNotEmpty()) add("Today" to today)
        if (yesterday.isNotEmpty()) add("Yesterday" to yesterday)
        if (last7Days.isNotEmpty()) add("Previous 7 Days" to last7Days)
        if (older.isNotEmpty()) add("Older" to older)
    }
}

@Composable
fun FavoritesScreen(
    conversationsState: StreamState<List<ConversationSession>>,
    chatsState: StreamState<List<ChatMessage>>,
    creationsState: StreamState<List<AiCreation>>,
    onBack: () -> Unit,
    onOpenImage: (AiCreation) -> Unit,
    onOpenVideo: (AiCreation) -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val favConversations = (conversationsState as? StreamState.Success)?.data.orEmpty().filter { it.favorite }
    val favChats = (chatsState as? StreamState.Success)?.data.orEmpty().filter { it.favorite }
    val favCreations = (creationsState as? StreamState.Success)?.data.orEmpty().filter { it.favorite }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("favorites_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.titleLarge,
                    color = SilverText
                )
            }

            if (favConversations.isEmpty() && favChats.isEmpty() && favCreations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Star any conversation, AI reply, photo, video, code, or game to bookmark it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(favConversations, key = { "fc_${it.id}" }) { conv ->
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenConversation(conv.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = NeonViolet)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(conv.title, style = MaterialTheme.typography.titleSmall, color = SilverText)
                                    Text(
                                        conv.lastMessagePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD54F))
                            }
                        }
                    }

                    items(favCreations, key = { "c_${it.id}" }) { creation ->
                        val icon = when (creation.mediaType) {
                            "VIDEO" -> Icons.Rounded.MovieCreation
                            "CODE" -> Icons.Rounded.Code
                            "GAME" -> Icons.Rounded.SportsEsports
                            "DOC" -> Icons.Rounded.Description
                            else -> Icons.Rounded.Image
                        }
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, DarkOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (creation.mediaType) {
                                        "VIDEO" -> onOpenVideo(creation)
                                        "IMAGE" -> onOpenImage(creation)
                                        else -> onOpenChat()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (creation.mediaType == "VIDEO") PlasmaMagenta else NeonViolet
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(creation.title, style = MaterialTheme.typography.titleSmall, color = SilverText)
                                    Text(
                                        creation.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD54F))
                            }
                        }
                    }

                    items(favChats, key = { "m_${it.id}" }) { msg ->
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, DarkOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenConversation(msg.conversationId.ifBlank { DarkGptViewModel.LEGACY_CONV_ID })
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = CyberTeal)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD54F))
                            }
                        }
                    }
                }
            }
        }
    }
}

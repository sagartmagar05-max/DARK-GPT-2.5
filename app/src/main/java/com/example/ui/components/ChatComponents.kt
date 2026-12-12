package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.data.model.StudioMode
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
import java.text.SimpleDateFormat
import java.util.Locale

data class ChatToolDescriptor(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isLastModelMessage: Boolean,
    fontSizeSp: Int,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit
) {
    val isUser = message.isFromUser
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val timeLabel = remember(message.createdAt) {
        message.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "Now"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) DeepViolet.copy(alpha = 0.42f) else DarkSurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            border = BorderStroke(
                1.dp,
                if (isUser) NeonViolet.copy(alpha = 0.65f) else DarkOutline
            ),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isUser) "YOU • $timeLabel" else "DARK GPT • $timeLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (isUser) CyberTeal else NeonViolet
                    )
                    if (!isUser) {
                        Text(
                            text = StudioMode.fromRaw(message.mode).label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                MarkdownMessageContent(
                    rawText = message.text,
                    fontSizeSp = fontSizeSp,
                    onCopyCode = onCopy
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onCopy(message.text) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy message",
                            tint = MutedSilver,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share message",
                            tint = MutedSilver,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (isUser) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit message",
                                tint = CyberTeal,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else {
                        if (isLastModelMessage) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Regenerate response",
                                    tint = NeonViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(onClick = onSpeak, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.VolumeUp,
                                contentDescription = "Speak response",
                                tint = CyberTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = if (message.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Favorite message",
                                tint = if (message.favorite) Color(0xFFFFD54F) else MutedSilver,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete message",
                            tint = StatusError.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StreamingAssistantBubble(
    text: String,
    fontSizeSp: Int,
    onCopyCode: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = DarkSurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = 6.dp,
                bottomEnd = 20.dp
            ),
            border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Text(
                    text = "DARK GPT • Streaming",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CyberTeal
                )
                Spacer(modifier = Modifier.height(6.dp))
                MarkdownMessageContent(
                    rawText = text,
                    fontSizeSp = fontSizeSp,
                    onCopyCode = onCopyCode
                )
            }
        }
    }
}

@Composable
fun TypingIndicatorBubble(personalityLabel: String) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = DarkSurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NeonViolet,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = personalityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.width(2.dp))
                listOf(0, 1, 2).forEach { index ->
                    val dist = kotlin.math.abs(phase - index.toFloat()).coerceAtMost(1f)
                    val alpha = 1f - (dist * 0.65f)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alpha)
                            .clip(CircleShape)
                            .background(if (index == 1) CyberTeal else NeonViolet)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickToolsDock(
    onImageClick: () -> Unit,
    onVideoClick: () -> Unit,
    onCodeClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DockToolButton(
            icon = Icons.Rounded.Image,
            label = "Image",
            onClick = onImageClick,
            testTag = "dock_image_button",
            modifier = Modifier.weight(1f)
        )
        DockToolButton(
            icon = Icons.Rounded.MovieCreation,
            label = "Video",
            onClick = onVideoClick,
            testTag = "dock_video_button",
            modifier = Modifier.weight(1f)
        )
        DockToolButton(
            icon = Icons.Rounded.Code,
            label = "Code",
            onClick = onCodeClick,
            testTag = "dock_code_button",
            modifier = Modifier.weight(1f)
        )
        DockToolButton(
            icon = Icons.Rounded.Translate,
            label = "Translate",
            onClick = onTranslateClick,
            testTag = "dock_translate_button",
            modifier = Modifier.weight(1f)
        )
        DockToolButton(
            icon = Icons.Rounded.GridView,
            label = "More",
            onClick = onMoreClick,
            testTag = "dock_more_button",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DockToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DarkSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(NeonViolet.copy(alpha = 0.7f), DeepViolet.copy(alpha = 0.35f))
            )
        ),
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NeonViolet,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = SilverText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedChatToolsSheet(
    onDismiss: () -> Unit,
    onSelectTool: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tools = remember {
        listOf(
            ChatToolDescriptor("image", "AI Image Generator", "Art, edits & cutouts", Icons.Rounded.Image, NeonViolet),
            ChatToolDescriptor("video", "AI Video Generator", "Storyboards & reels", Icons.Rounded.MovieCreation, PlasmaMagenta),
            ChatToolDescriptor("code", "Code Assistant", "Python, Kotlin & JS", Icons.Rounded.Code, CyberTeal),
            ChatToolDescriptor("game", "Game Creator", "Playable HTML5 games", Icons.Rounded.SportsEsports, Color(0xFF4ADE80)),
            ChatToolDescriptor("website", "Website Creator", "HTML/CSS/JS live preview", Icons.Rounded.Language, Color(0xFF60A5FA)),
            ChatToolDescriptor("document", "Document Assistant", "Notes, letters & emails", Icons.Rounded.Description, NeonViolet),
            ChatToolDescriptor("pdf", "PDF Reader", "Upload & summarize PDFs", Icons.Rounded.PictureAsPdf, PlasmaMagenta),
            ChatToolDescriptor("translator", "Text Translator", "Nepali, English, Hindi & JP", Icons.Rounded.Translate, CyberTeal),
            ChatToolDescriptor("voice", "Voice Assistant", "Live voice conversation", Icons.Rounded.RecordVoiceOver, Color(0xFFFBBF24)),
            ChatToolDescriptor("study", "AI Study Assistant", "Flashcards & quizzes", Icons.Rounded.School, Color(0xFFA78BFA))
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkObsidian,
        contentColor = SilverText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "DARK GPT Tools",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = SilverText
            )
            Text(
                text = "Choose any AI studio or assistant module",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tools, key = { it.id }) { tool ->
                    Surface(
                        color = DarkSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tool.tint.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onDismiss()
                                onSelectTool(tool.id)
                            }
                            .testTag("sheet_tool_${tool.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkSurfaceBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.title,
                                    tint = tool.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SilverText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

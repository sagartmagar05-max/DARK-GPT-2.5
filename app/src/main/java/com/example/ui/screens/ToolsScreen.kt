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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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

private data class ToolTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ToolsScreen(
    onBack: () -> Unit,
    onOpenChatMode: (StudioMode, String?) -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenCodeHelper: () -> Unit,
    onOpenGameCreator: () -> Unit,
    onOpenDocumentTools: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onSpeakTtsSample: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTtsDialog by remember { mutableStateOf(false) }
    var ttsInput by remember {
        mutableStateOf("Hello! I am Dark GPT, your creative AI studio assistant.")
    }

    val tiles = listOf(
        ToolTile("chat", "AI Chat", "Multilingual & files", Icons.Rounded.SmartToy, NeonViolet),
        ToolTile("image", "Image\nGenerator", "Art, BG cut & enhance", Icons.Rounded.Image, PlasmaMagenta),
        ToolTile("video", "Video\nStudio", "Reels, scripts & SRT", Icons.Rounded.MovieCreation, Color(0xFFFF6EC7)),
        ToolTile("code", "Code\nHelper", "Web, Python & Android", Icons.Rounded.Code, CyberTeal),
        ToolTile("games", "Game\nCreator", "Playable HTML5 & 3D", Icons.Rounded.SportsEsports, Color(0xFF4FC3F7)),
        ToolTile("docs", "Document\nTools", "PDF, translate & study", Icons.Rounded.Description, Color(0xFF81C784)),
        ToolTile("voice", "Voice\nAssistant", "Live orb conversation", Icons.Rounded.RecordVoiceOver, NeonViolet),
        ToolTile("tts", "Text to\nSpeech", "Quick girl voice pad", Icons.Rounded.GraphicEq, PlasmaMagenta),
        ToolTile("ideas", "Get Ideas", "Brainstorm sparks", Icons.Rounded.Lightbulb, Color(0xFFFFD54F)),
        ToolTile("favorites", "Favorites", "Saved chats & art", Icons.Rounded.Favorite, Color(0xFFFF5C8D))
    )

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
                            .testTag("tools_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = SilverText
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.ExtraBold)) {
                                append("DARK ")
                            }
                            withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.ExtraBold)) {
                                append("GPT ")
                            }
                            withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.SemiBold)) {
                                append("Tools")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp)
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NeonViolet,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tiles, key = { it.id }) { tile ->
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, DarkOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .clickable {
                                when (tile.id) {
                                    "chat" -> onOpenChatMode(StudioMode.CHAT, null)
                                    "image" -> onOpenImageStudio()
                                    "video" -> onOpenVideoStudio()
                                    "code" -> onOpenCodeHelper()
                                    "games" -> onOpenGameCreator()
                                    "docs" -> onOpenDocumentTools()
                                    "voice" -> onOpenVoiceStudio()
                                    "tts" -> showTtsDialog = true
                                    "ideas" -> onOpenChatMode(
                                        StudioMode.IDEAS,
                                        "Give me 5 creative video, game, and app project ideas to build today."
                                    )
                                    "favorites" -> onOpenFavorites()
                                }
                            }
                            .testTag("tool_tile_${tile.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(DarkSurfaceBright, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tile.tint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SilverText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .background(
                        Brush.horizontalGradient(listOf(DeepViolet, NeonViolet)),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable(onClick = onOpenUpgrade)
                    .testTag("tools_upgrade_banner")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Upgrade to Plus or Pro",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Plus Rs 199 • Pro Rs 499 (30 Days • Scan QR)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }
    }

    if (showTtsDialog) {
        AlertDialog(
            onDismissRequest = { showTtsDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Text to Speech Studio") },
            text = {
                Column {
                    Text(
                        text = "Enter text in English, Nepali, Hindi or Japanese:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ttsInput,
                        onValueChange = { ttsInput = it },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = DarkOutline,
                            focusedTextColor = SilverText,
                            unfocusedTextColor = SilverText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSpeakTtsSample(ttsInput) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonViolet,
                        contentColor = Color(0xFF150028)
                    )
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Speak")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTtsDialog = false }) {
                    Text("Close", color = MutedSilver)
                }
            }
        )
    }
}

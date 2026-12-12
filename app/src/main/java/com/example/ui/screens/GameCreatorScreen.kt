package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.GameCreatorUiState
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GameCreatorScreen(
    gameState: GameCreatorUiState,
    onBack: () -> Unit,
    onRunGameCreator: (category: String, prompt: String, buildPlayableHtml: Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val modes = listOf(
        "Playable HTML5 Game" to true,
        "Game Concept & Lore" to false,
        "2D / 3D Project Guide" to false,
        "Characters & Maps" to false,
        "Game UI Generator" to false
    )
    val starterIdeas = listOf(
        "Neon Cyber Space Shooter",
        "Purple Snake Arcade",
        "Tap-to-Jump Endless Runner",
        "Memory Neon Match Puzzle"
    )

    var selectedModeIdx by rememberSaveable { mutableIntStateOf(0) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var showHtmlSource by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val selectedMode = modes[selectedModeIdx]

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val html = (gameState as? GameCreatorUiState.PlayableHtml)?.htmlCode ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Playable HTML5 game exported!")
            } catch (e: Exception) {
                onShowToast(e.localizedMessage ?: "Export failed.")
            }
        }
    }

    val exportTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val txt = (gameState as? GameCreatorUiState.DesignBlueprint)?.content ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(txt.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Game blueprint exported!")
            } catch (e: Exception) {
                onShowToast(e.localizedMessage ?: "Export failed.")
            }
        }
    }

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
                        .testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Column {
                    Text("AI Game Creator", style = MaterialTheme.typography.titleLarge, color = SilverText)
                    Text("Playable HTML5 prototypes, 2D/3D blueprints & UI", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEachIndexed { idx, (label, _) ->
                        val selected = idx == selectedModeIdx
                        FilterChip(
                            selected = selected,
                            onClick = { selectedModeIdx = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkSurfaceBright,
                                selectedLabelColor = NeonViolet,
                                containerColor = DarkSurface,
                                labelColor = MutedSilver
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DarkOutline,
                                selectedBorderColor = NeonViolet
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starterIdeas.forEach { idea ->
                        FilterChip(
                            selected = false,
                            onClick = { promptText = idea },
                            label = { Text(idea) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkSurfaceElevated,
                                labelColor = CyberTeal
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = CyberTeal.copy(alpha = 0.45f)
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            text = if (selectedMode.second) {
                                "Describe a touch-friendly HTML5 game to play right now…"
                            } else {
                                "Describe your 2D/3D world, mechanics, characters or UI…"
                            },
                            color = MutedSilver
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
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
                        .testTag("game_prompt_input")
                )

                Button(
                    onClick = {
                        showHtmlSource = false
                        onRunGameCreator(selectedMode.first, promptText, selectedMode.second)
                    },
                    enabled = gameState !is GameCreatorUiState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                    contentPadding = PaddingValues(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(DeepViolet, NeonViolet, PlasmaMagenta)))
                        .testTag("game_run_button")
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            gameState is GameCreatorUiState.Loading -> "Building Game…"
                            selectedMode.second -> "Build & Play HTML5 Game"
                            else -> "Generate ${selectedMode.first}"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                when (gameState) {
                    is GameCreatorUiState.Loading -> {
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = NeonViolet)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Crafting playable game & controls…", color = SilverText)
                            }
                        }
                    }

                    is GameCreatorUiState.Error -> {
                        Surface(
                            color = StatusError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(gameState.message, color = StatusError, modifier = Modifier.padding(14.dp))
                        }
                    }

                    is GameCreatorUiState.PlayableHtml -> {
                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = gameState.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CyberTeal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { showHtmlSource = !showHtmlSource }) {
                                            Icon(
                                                imageVector = if (showHtmlSource) Icons.Rounded.PlayArrow else Icons.Rounded.Code,
                                                contentDescription = null,
                                                tint = NeonViolet,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (showHtmlSource) "Play" else "Source", color = NeonViolet)
                                        }
                                        IconButton(onClick = { reloadNonce++ }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Restart game", tint = CyberTeal)
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(gameState.htmlCode))
                                            onShowToast("HTML copied")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HTML", tint = SilverText)
                                        }
                                        IconButton(onClick = {
                                            try {
                                                exportHtmlLauncher.launch("darkgpt_game_${System.currentTimeMillis()}.html")
                                            } catch (_: Exception) {
                                                onShowToast("No file manager available to export HTML.")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Export .html", tint = PlasmaMagenta)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                if (showHtmlSource) {
                                    Surface(
                                        color = DarkObsidian,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, DarkOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = gameState.htmlCode,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 18.sp
                                            ),
                                            color = SilverText,
                                            modifier = Modifier
                                                .horizontalScroll(rememberScrollState())
                                                .padding(12.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(420.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black)
                                    ) {
                                        val loadKey = gameState.htmlCode to reloadNonce
                                        AndroidView(
                                            factory = { ctx ->
                                                WebView(ctx).apply {
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    settings.allowFileAccess = false
                                                    settings.allowContentAccess = false
                                                    webViewClient = object : WebViewClient() {
                                                        override fun shouldOverrideUrlLoading(
                                                            view: WebView?,
                                                            request: WebResourceRequest?
                                                        ): Boolean = true
                                                    }
                                                    tag = loadKey
                                                    loadDataWithBaseURL(
                                                        "https://darkgpt.local/",
                                                        gameState.htmlCode,
                                                        "text/html",
                                                        "UTF-8",
                                                        null
                                                    )
                                                }
                                            },
                                            update = { webView ->
                                                if (webView.tag != loadKey) {
                                                    webView.tag = loadKey
                                                    webView.loadDataWithBaseURL(
                                                        "https://darkgpt.local/",
                                                        gameState.htmlCode,
                                                        "text/html",
                                                        "UTF-8",
                                                        null
                                                    )
                                                }
                                            },
                                            onRelease = { webView ->
                                                webView.stopLoading()
                                                webView.destroy()
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is GameCreatorUiState.DesignBlueprint -> {
                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, DarkOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(gameState.title, style = MaterialTheme.typography.titleSmall, color = NeonViolet)
                                    Row {
                                        IconButton(onClick = { onSpeakText(gameState.content.take(500)) }) {
                                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak", tint = CyberTeal)
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(gameState.content))
                                            onShowToast("Copied blueprint")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = SilverText)
                                        }
                                        IconButton(onClick = {
                                            try {
                                                exportTextLauncher.launch("darkgpt_game_design_${System.currentTimeMillis()}.txt")
                                            } catch (_: Exception) {
                                                onShowToast("No file manager available to export blueprint.")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Export .txt", tint = NeonViolet)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(gameState.content, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                            }
                        }
                    }

                    is GameCreatorUiState.Idle -> Unit
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

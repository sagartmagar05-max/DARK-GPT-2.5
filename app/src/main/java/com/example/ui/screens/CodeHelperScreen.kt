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
import com.example.ui.TextToolUiState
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
fun CodeHelperScreen(
    codeState: TextToolUiState,
    initialLanguage: String? = null,
    initialAction: String? = null,
    onBack: () -> Unit,
    onRunCodeAssistant: (language: String, actionLabel: String, prompt: String) -> Unit,
    onSpeakText: (String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val languages = listOf("HTML/CSS/JS", "Python", "Kotlin / Android", "JavaScript", "C++ / Unity")
    val actions = listOf("Generate Code", "Build Website", "Android Starter", "Explain Code", "Debug Error")

    var selectedLang by rememberSaveable { mutableStateOf(initialLanguage?.takeIf { it in languages } ?: languages.first()) }
    var selectedAction by rememberSaveable { mutableStateOf(initialAction?.takeIf { it in actions } ?: actions.first()) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var showHtmlPreview by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(initialLanguage, initialAction) {
        if (!initialLanguage.isNullOrBlank() && initialLanguage in languages) {
            selectedLang = initialLanguage
        }
        if (!initialAction.isNullOrBlank() && initialAction in actions) {
            selectedAction = initialAction
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = (codeState as? TextToolUiState.Success)?.content ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Code exported successfully.")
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
                        .testTag("code_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Column {
                    Text(
                        text = "AI Coding Assistant",
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverText
                    )
                    Text(
                        text = "Websites, Python, Android starters & debugging",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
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
                    languages.forEach { lang ->
                        val selected = selectedLang == lang
                        FilterChip(
                            selected = selected,
                            onClick = { selectedLang = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkSurfaceBright,
                                selectedLabelColor = CyberTeal,
                                containerColor = DarkSurface,
                                labelColor = MutedSilver
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DarkOutline,
                                selectedBorderColor = CyberTeal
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
                    actions.forEach { act ->
                        val selected = selectedAction == act
                        FilterChip(
                            selected = selected,
                            onClick = { selectedAction = act },
                            label = { Text(act) },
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

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            text = when (selectedAction) {
                                "Explain Code" -> "Paste code snippet you want explained…"
                                "Debug Error" -> "Paste your code and error stacktrace…"
                                "Build Website" -> "Describe the landing page or web app (HTML/CSS/JS)…"
                                "Android Starter" -> "Describe the Jetpack Compose Android app starter…"
                                else -> "Describe what to build in $selectedLang…"
                            },
                            color = MutedSilver
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = CyberTeal,
                        unfocusedBorderColor = DarkOutline,
                        focusedTextColor = SilverText,
                        unfocusedTextColor = SilverText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_prompt_input")
                )

                Button(
                    onClick = {
                        showHtmlPreview = false
                        onRunCodeAssistant(selectedLang, selectedAction, promptText)
                    },
                    enabled = codeState !is TextToolUiState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(DeepViolet, NeonViolet, CyberTeal)))
                        .testTag("code_run_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (codeState is TextToolUiState.Loading) "Writing Code…" else selectedAction,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                when (codeState) {
                    is TextToolUiState.Loading -> {
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CyberTeal)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Engineering $selectedLang solution…", color = SilverText)
                            }
                        }
                    }

                    is TextToolUiState.Error -> {
                        Surface(
                            color = StatusError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(codeState.message, color = StatusError, modifier = Modifier.padding(14.dp))
                        }
                    }

                    is TextToolUiState.Success -> {
                        val htmlPreviewSnippet = remember(codeState.content) {
                            extractHtmlDocument(codeState.content)
                        }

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
                                    Text(
                                        text = codeState.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CyberTeal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (htmlPreviewSnippet != null) {
                                            TextButton(onClick = { showHtmlPreview = !showHtmlPreview }) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = PlasmaMagenta,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (showHtmlPreview) "Code" else "Preview",
                                                    color = PlasmaMagenta
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onSpeakText(codeState.content.take(500)) }) {
                                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak", tint = CyberTeal)
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(codeState.content))
                                            onShowToast("Code copied to clipboard")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = SilverText)
                                        }
                                        IconButton(onClick = {
                                            val ext = when {
                                                selectedLang.contains("Python") -> "py"
                                                selectedLang.contains("Kotlin") -> "kt"
                                                htmlPreviewSnippet != null -> "html"
                                                else -> "txt"
                                            }
                                            try {
                                                exportLauncher.launch("darkgpt_code_${System.currentTimeMillis()}.$ext")
                                            } catch (_: Exception) {
                                                onShowToast("No file manager available to export code.")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Export file", tint = NeonViolet)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (showHtmlPreview && htmlPreviewSnippet != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(360.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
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
                                                    tag = htmlPreviewSnippet
                                                    loadDataWithBaseURL(
                                                        "https://darkgpt.local/",
                                                        htmlPreviewSnippet,
                                                        "text/html",
                                                        "UTF-8",
                                                        null
                                                    )
                                                }
                                            },
                                            update = { webView ->
                                                if (webView.tag != htmlPreviewSnippet) {
                                                    webView.tag = htmlPreviewSnippet
                                                    webView.loadDataWithBaseURL(
                                                        "https://darkgpt.local/",
                                                        htmlPreviewSnippet,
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
                                } else {
                                    Surface(
                                        color = DarkObsidian,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, DarkOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = codeState.content,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 19.sp
                                            ),
                                            color = SilverText,
                                            modifier = Modifier
                                                .horizontalScroll(rememberScrollState())
                                                .padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is TextToolUiState.Idle -> Unit
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun extractHtmlDocument(text: String): String? {
    val startIdx = text.indexOf("<!DOCTYPE html>", ignoreCase = true).takeIf { it >= 0 }
        ?: text.indexOf("<html", ignoreCase = true).takeIf { it >= 0 }
        ?: return null
    val endIdx = text.lastIndexOf("</html>", ignoreCase = true)
    return if (endIdx > startIdx) text.substring(startIdx, endIdx + 7) else text.substring(startIdx)
}

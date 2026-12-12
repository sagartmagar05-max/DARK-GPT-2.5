package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ValidatedUploadFile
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
import kotlinx.coroutines.launch

@Composable
fun DocumentToolsScreen(
    docToolsState: TextToolUiState,
    initialTool: String? = null,
    onBack: () -> Unit,
    onRunTool: (toolTitle: String, targetLang: String, prompt: String, doc: ValidatedUploadFile?) -> Unit,
    onValidateDoc: suspend (android.net.Uri) -> Result<ValidatedUploadFile>,
    onSpeakText: (String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val tools = listOf(
        "PDF Reader & Summarizer",
        "Text Translator",
        "Notes Generator",
        "Letter & Email Writer",
        "Study Assistant"
    )
    val languages = listOf("English", "Nepali", "Hindi", "Japanese")

    var selectedTool by rememberSaveable { mutableStateOf(initialTool?.takeIf { it in tools } ?: tools.first()) }
    var targetLang by rememberSaveable { mutableStateOf(languages.first()) }
    var inputPrompt by rememberSaveable { mutableStateOf("") }
    var attachedDoc by remember { mutableStateOf<ValidatedUploadFile?>(null) }

    androidx.compose.runtime.LaunchedEffect(initialTool) {
        if (!initialTool.isNullOrBlank() && initialTool in tools) {
            selectedTool = initialTool
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onValidateDoc(uri)
                res.onSuccess { attachedDoc = it }
                    .onFailure { onShowToast(it.localizedMessage ?: "Invalid file.") }
            }
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = (docToolsState as? TextToolUiState.Success)?.content ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Document exported successfully.")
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
                        .testTag("docs_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(id = R.string.back_cd), tint = SilverText)
                }
                Column {
                    Text("AI Document Tools", style = MaterialTheme.typography.titleLarge, color = SilverText)
                    Text("PDF summarizer, translator, notes, emails & study", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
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
                    tools.forEach { tool ->
                        val selected = selectedTool == tool
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTool = tool },
                            label = { Text(tool) },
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
                    languages.forEach { lang ->
                        val selected = targetLang == lang
                        FilterChip(
                            selected = selected,
                            onClick = { targetLang = lang },
                            label = { Text("Output: $lang") },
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

                OutlinedButton(
                    onClick = {
                        try {
                            docPicker.launch(arrayOf("application/pdf", "text/*"))
                        } catch (_: Exception) {
                            onShowToast("No document picker available on this device.")
                        }
                    },
                    border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("docs_attach_pdf_button")
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = CyberTeal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (attachedDoc == null) "Attach PDF or Text Document (Max 8 MB)" else "Attached: ${attachedDoc!!.displayName}",
                        color = CyberTeal
                    )
                    if (attachedDoc != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { attachedDoc = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = StatusError)
                        }
                    }
                }

                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    placeholder = {
                        Text(
                            text = when (selectedTool) {
                                "Text Translator" -> "Paste text to translate to $targetLang…"
                                "Letter & Email Writer" -> "Describe the email or formal letter you need…"
                                "Study Assistant" -> "Enter topic for flashcards, quiz, or explanation…"
                                "Notes Generator" -> "Paste lecture text or topic to turn into structured notes…"
                                else -> "Ask a question about the PDF or paste text to summarize…"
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
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = DarkOutline,
                        focusedTextColor = SilverText,
                        unfocusedTextColor = SilverText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("docs_prompt_input")
                )

                Button(
                    onClick = { onRunTool(selectedTool, targetLang, inputPrompt, attachedDoc) },
                    enabled = docToolsState !is TextToolUiState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                    contentPadding = PaddingValues(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(DeepViolet, NeonViolet, PlasmaMagenta)))
                        .testTag("docs_run_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (docToolsState is TextToolUiState.Loading) "Processing…" else "Run $selectedTool",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                when (docToolsState) {
                    is TextToolUiState.Loading -> {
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
                                Text("Analyzing document & generating output…", color = SilverText)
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
                            Text(docToolsState.message, color = StatusError, modifier = Modifier.padding(14.dp))
                        }
                    }

                    is TextToolUiState.Success -> {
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
                                    Text(docToolsState.title, style = MaterialTheme.typography.titleSmall, color = NeonViolet)
                                    Row {
                                        IconButton(onClick = { onSpeakText(docToolsState.content) }) {
                                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak", tint = CyberTeal)
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(docToolsState.content))
                                            onShowToast("Copied output")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = SilverText)
                                        }
                                        IconButton(onClick = {
                                            try {
                                                exportDocLauncher.launch("darkgpt_${System.currentTimeMillis()}.txt")
                                            } catch (_: Exception) {
                                                onShowToast("No file manager available to export file.")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Export .txt", tint = NeonViolet)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(docToolsState.content, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                            }
                        }
                    }

                    is TextToolUiState.Idle -> Unit
                }
            }
        }
    }
}

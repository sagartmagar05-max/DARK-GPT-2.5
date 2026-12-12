package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.CameraConfigProfile
import com.example.assistant.StudioAspectRatio
import com.example.data.model.AiCreation
import com.example.ui.StreamState
import com.example.ui.TextToolUiState
import com.example.ui.VideoGenUiState
import com.example.ui.components.CameraOpticsSelectorStrip
import com.example.ui.components.VfxColorGrade
import com.example.ui.components.VfxMotionPreset
import com.example.ui.components.VideoVfxCanvasLayer
import com.example.ui.components.VideoVfxConfig
import com.example.ui.components.VideoVfxMixerPanel
import com.example.ui.components.buildVfxColorFilter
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun VideoGeneratorScreen(
    videoGenState: VideoGenUiState,
    videoAssistState: TextToolUiState,
    creationsState: StreamState<List<AiCreation>>,
    cachedThumbnails: Map<String, Bitmap>,
    cameraProfiles: List<CameraConfigProfile>,
    selectedCameraProfile: CameraConfigProfile?,
    onSelectCameraProfile: (CameraConfigProfile?) -> Unit,
    onImportCameraXml: (Uri) -> Unit,
    onBack: () -> Unit,
    onGenerateVideo: (String, Int, StudioAspectRatio, Bitmap?) -> Unit,
    onGenerateVideoAssist: (helperType: String, prompt: String) -> Unit,
    onOpenSavedVideo: (AiCreation) -> Unit,
    onToggleFavorite: (AiCreation) -> Unit,
    onDeleteCreation: (AiCreation) -> Unit,
    onSpeakNarration: (String) -> Unit,
    onEnsureThumbnailLoaded: (AiCreation) -> Unit,
    onDecodePickedPhoto: suspend (Uri) -> Result<Bitmap>,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val studioModes = listOf(
        "AI Video Reel",
        "Video Script",
        "AI Subtitles",
        "Editing Assist",
        "Short-Form Ideas"
    )
    var activeStudioMode by rememberSaveable { mutableStateOf(studioModes.first()) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var sceneCount by rememberSaveable { mutableIntStateOf(3) }
    var selectedRatio by remember { mutableStateOf(StudioAspectRatio.PORTRAIT) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var vfxConfig by remember { mutableStateOf(VideoVfxConfig()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onDecodePickedPhoto(uri)
                    .onSuccess { referenceBitmap = it }
                    .onFailure { onShowToast(it.localizedMessage ?: "Failed to load reference image.") }
            }
        }
    }

    val exportAssistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val txt = (videoAssistState as? TextToolUiState.Success)?.content ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(txt.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Exported successfully!")
            } catch (e: Exception) {
                onShowToast(e.localizedMessage ?: "Export failed.")
            }
        }
    }

    val savedVideos = (creationsState as? StreamState.Success)?.data
        .orEmpty()
        .filter { it.mediaType == "VIDEO" }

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
                        .testTag("video_gen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Column {
                    Text(
                        text = "AI Video Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverText
                    )
                    Text(
                        text = "Text/Image-to-Video reels, scripts, subtitles & editing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                studioModes.forEach { tab ->
                    val selected = activeStudioMode == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeStudioMode = tab },
                        label = { Text(tab) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DarkSurfaceBright,
                            selectedLabelColor = PlasmaMagenta,
                            containerColor = DarkSurface,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DarkOutline,
                            selectedBorderColor = PlasmaMagenta
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (activeStudioMode == "AI Video Reel") {
                    item(key = "video_prompt_card") {
                        Column {
                            if (referenceBitmap != null && !referenceBitmap!!.isRecycled) {
                                Surface(
                                    color = DarkSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Image(
                                                bitmap = referenceBitmap!!.asImageBitmap(),
                                                contentDescription = "Image-to-video reference",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text("Image-to-Video Reference", style = MaterialTheme.typography.labelLarge, color = CyberTeal)
                                                Text("Scene 1 animates from this photo", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                                            }
                                        }
                                        IconButton(onClick = { referenceBitmap = null }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = StatusError)
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = {
                                    Text(
                                        text = if (referenceBitmap != null && !referenceBitmap!!.isRecycled) {
                                            "Describe camera motion and story for this image…"
                                        } else {
                                            stringResource(id = R.string.video_prompt_placeholder)
                                        },
                                        color = MutedSilver
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MovieCreation,
                                        contentDescription = null,
                                        tint = PlasmaMagenta
                                    )
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface,
                                    focusedBorderColor = PlasmaMagenta,
                                    unfocusedBorderColor = DarkOutline,
                                    focusedTextColor = SilverText,
                                    unfocusedTextColor = SilverText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_prompt_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } catch (_: Exception) {
                                            onShowToast("Unable to open photo picker on this device.")
                                        }
                                    },
                                    border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Image-to-Video", color = CyberTeal)
                                }

                                listOf(2, 3, 4).forEach { count ->
                                    val selected = sceneCount == count
                                    FilterChip(
                                        selected = selected,
                                        onClick = { sceneCount = count },
                                        label = { Text("$count Scenes") },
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
                                listOf(
                                    StudioAspectRatio.PORTRAIT,
                                    StudioAspectRatio.LANDSCAPE,
                                    StudioAspectRatio.SQUARE
                                ).forEach { ratio ->
                                    val selected = selectedRatio == ratio
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedRatio = ratio },
                                        label = { Text(ratio.label) },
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

                            if (cameraProfiles.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                CameraOpticsSelectorStrip(
                                    profiles = cameraProfiles,
                                    selectedProfile = selectedCameraProfile,
                                    onSelectProfile = onSelectCameraProfile,
                                    onImportXml = onImportCameraXml,
                                    onShowToast = onShowToast
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Live VFX & Effects Mixer while preparing or editing videos
                            VideoVfxMixerPanel(
                                vfxConfig = vfxConfig,
                                onChangeConfig = { vfxConfig = it },
                                initiallyExpanded = true
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onGenerateVideo(promptText, sceneCount, selectedRatio, referenceBitmap) },
                                enabled = videoGenState !is VideoGenUiState.Generating,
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
                                    .background(
                                        Brush.horizontalGradient(listOf(DeepViolet, PlasmaMagenta, NeonViolet))
                                    )
                                    .testTag("video_generate_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            videoGenState is VideoGenUiState.Generating -> "Creating AI Video…"
                                            referenceBitmap != null -> "Animate Image + VFX (${vfxConfig.activeEffectCount})"
                                            else -> "Create Video Reel (${vfxConfig.activeEffectCount} VFX)"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    when (videoGenState) {
                        is VideoGenUiState.Generating -> {
                            item(key = "video_generating") {
                                Surface(
                                    color = DarkSurface,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, PlasmaMagenta.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Text(
                                            text = videoGenState.stageLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SilverText
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LinearProgressIndicator(
                                            progress = { videoGenState.progress },
                                            color = PlasmaMagenta,
                                            trackColor = DarkSurfaceBright,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Synthesizing scene keyframes and captions…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSilver
                                        )
                                    }
                                }
                            }
                        }

                        is VideoGenUiState.Error -> {
                            item(key = "video_error") {
                                Surface(
                                    color = StatusError.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = videoGenState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StatusError,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        is VideoGenUiState.Success -> {
                            item(key = "video_player_${videoGenState.creationId}") {
                                AiReelPlayerCard(
                                    video = videoGenState,
                                    vfxConfig = vfxConfig,
                                    cameraProfile = selectedCameraProfile,
                                    onUpdateVfx = { vfxConfig = it },
                                    onSpeakNarration = onSpeakNarration
                                )
                            }
                        }

                        is VideoGenUiState.Idle -> Unit
                    }

                    item(key = "saved_videos_header") {
                        Text(
                            text = if (savedVideos.isEmpty()) "Your AI Video Reels" else "Saved AI Videos (${savedVideos.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MutedSilver
                        )
                    }

                    if (savedVideos.isEmpty()) {
                        item(key = "empty_videos") {
                            Surface(
                                color = DarkSurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, DarkOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Describe any scene or pick a reference photo above. Dark GPT scripts the storyboard, generates scenes, and plays back with voiceover.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(savedVideos, key = { it.id.ifBlank { it.localFileName } }) { creation ->
                            val thumbKey = "${creation.localFileName}/scene_1.png"
                            LaunchedEffect(thumbKey) {
                                onEnsureThumbnailLoaded(creation)
                            }
                            val thumb = cachedThumbnails[thumbKey]

                            Surface(
                                color = DarkSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, DarkOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSavedVideo(creation) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(DarkSurfaceBright),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb.asImageBitmap(),
                                                contentDescription = creation.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = PlasmaMagenta)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = creation.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SilverText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${creation.sceneCount} scenes • ${creation.aspectRatio}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberTeal
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(creation) }) {
                                        Icon(
                                            imageVector = if (creation.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Favorite video",
                                            tint = if (creation.favorite) Color(0xFFFFD54F) else MutedSilver
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCreation(creation) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete video", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Video Script / AI Subtitles / Editing Assist / Short-Form Ideas
                    item(key = "video_assist_panel") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = {
                                    Text(
                                        text = when (activeStudioMode) {
                                            "AI Subtitles" -> "Paste dialogue or describe scenes to generate timestamped SRT subtitles…"
                                            "Editing Assist" -> "Describe your footage, pacing goal, transitions & music mood…"
                                            "Short-Form Ideas" -> "Enter your niche (e.g., AI tech, travel, gaming) for Reels/Shorts ideas…"
                                            else -> "Describe your video topic, length, and target audience…"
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
                                    .testTag("video_assist_input")
                            )

                            Button(
                                onClick = { onGenerateVideoAssist(activeStudioMode, promptText) },
                                enabled = videoAssistState !is TextToolUiState.Loading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                                contentPadding = PaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.horizontalGradient(listOf(DeepViolet, NeonViolet, CyberTeal)))
                                    .testTag("video_assist_run_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (videoAssistState is TextToolUiState.Loading) "Generating…" else "Generate $activeStudioMode",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            when (videoAssistState) {
                                is TextToolUiState.Loading -> {
                                    Surface(
                                        color = DarkSurface,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = NeonViolet)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("Writing $activeStudioMode…", color = SilverText)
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
                                        Text(videoAssistState.message, color = StatusError, modifier = Modifier.padding(14.dp))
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
                                                Text(videoAssistState.title, style = MaterialTheme.typography.titleSmall, color = CyberTeal)
                                                Row {
                                                    IconButton(onClick = { onSpeakNarration(videoAssistState.content) }) {
                                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak", tint = CyberTeal)
                                                    }
                                                    IconButton(onClick = {
                                                        clipboard.setText(AnnotatedString(videoAssistState.content))
                                                        onShowToast("Copied to clipboard")
                                                    }) {
                                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = SilverText)
                                                    }
                                                    IconButton(onClick = {
                                                        try {
                                                            exportAssistLauncher.launch("darkgpt_video_${System.currentTimeMillis()}.txt")
                                                        } catch (_: Exception) {
                                                            onShowToast("No file manager available to export script.")
                                                        }
                                                    }) {
                                                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = NeonViolet)
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(videoAssistState.content, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                                        }
                                    }
                                }

                                is TextToolUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiReelPlayerCard(
    video: VideoGenUiState.Success,
    vfxConfig: VideoVfxConfig,
    cameraProfile: CameraConfigProfile?,
    onUpdateVfx: (VideoVfxConfig) -> Unit,
    onSpeakNarration: (String) -> Unit
) {
    var isPlaying by remember(video.creationId) { mutableStateOf(true) }
    var currentIndex by remember(video.creationId) { mutableIntStateOf(0) }
    var narrateEachScene by remember(video.creationId) { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "video_motion_vfx")
    val motionTick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reel_motion"
    )

    LaunchedEffect(isPlaying, video.creationId, video.frames.size) {
        if (video.frames.size <= 1) return@LaunchedEffect
        while (isPlaying) {
            delay(3600L)
            currentIndex = (currentIndex + 1) % video.frames.size
        }
    }

    LaunchedEffect(currentIndex, narrateEachScene) {
        if (narrateEachScene) {
            val line = video.narrations.getOrNull(currentIndex).orEmpty()
            if (line.isNotBlank()) onSpeakNarration(line)
        }
    }

    val safeIdx = currentIndex.coerceIn(0, (video.frames.size - 1).coerceAtLeast(0))
    val activeFilter = remember(vfxConfig.colorGrade, vfxConfig.intensity, cameraProfile?.id) {
        if (vfxConfig.colorGrade != VfxColorGrade.ORIGINAL) {
            buildVfxColorFilter(vfxConfig.colorGrade, vfxConfig.intensity)
        } else {
            cameraProfile?.toComposeColorFilter()
        }
    }

    val motionScale = if (!isPlaying) 1f else when (vfxConfig.motion) {
        VfxMotionPreset.KEN_BURNS -> 1f + 0.13f * motionTick
        VfxMotionPreset.NEON_PULSE -> 1.03f + 0.06f * kotlin.math.abs(sin(motionTick * 12f))
        VfxMotionPreset.CINEMA_PAN -> 1.12f
        VfxMotionPreset.GLITCH_SHAKE -> 1.06f
        VfxMotionPreset.HOLOGRAM -> 1.04f + 0.03f * sin(motionTick * 6f)
        VfxMotionPreset.STATIC -> 1f
    }
    val motionTx = if (!isPlaying) 0f else when (vfxConfig.motion) {
        VfxMotionPreset.CINEMA_PAN -> (motionTick - 0.5f) * 34f
        VfxMotionPreset.GLITCH_SHAKE -> sin(motionTick * 48f) * 9f * vfxConfig.intensity
        else -> 0f
    }
    val motionTy = if (!isPlaying) 0f else when (vfxConfig.motion) {
        VfxMotionPreset.HOLOGRAM -> sin(motionTick * 6f) * 10f
        VfxMotionPreset.GLITCH_SHAKE -> kotlin.math.cos(motionTick * 38f) * 5f * vfxConfig.intensity
        else -> 0f
    }
    val hologramAlpha = if (isPlaying && vfxConfig.motion == VfxMotionPreset.HOLOGRAM) {
        0.84f + 0.16f * kotlin.math.abs(sin(motionTick * 14f))
    } else 1f

    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PlasmaMagenta.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SilverText
            )
            Text(
                text = video.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkObsidian)
            ) {
                Crossfade(targetState = safeIdx, label = "scene_crossfade") { idx ->
                    val frame = video.frames.getOrNull(idx)
                    if (frame != null && !frame.isRecycled) {
                        Image(
                            bitmap = frame.asImageBitmap(),
                            contentDescription = video.captions.getOrNull(idx) ?: "Scene ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            colorFilter = activeFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(hologramAlpha)
                                .graphicsLayer {
                                    scaleX = motionScale
                                    scaleY = motionScale
                                    translationX = motionTx
                                    translationY = motionTy
                                }
                        )
                    }
                }

                // Multi-layer GPU/Canvas VFX overlay rendered live over video playback
                VideoVfxCanvasLayer(
                    config = vfxConfig,
                    isPlaying = isPlaying
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = DarkObsidian.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Scene ${safeIdx + 1}/${video.frames.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (vfxConfig.activeEffectCount > 0) {
                        Surface(
                            color = DeepViolet.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "VFX ${vfxConfig.activeEffectCount} ON",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                val caption = video.captions.getOrNull(safeIdx).orEmpty()
                if (caption.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, DarkObsidian.copy(alpha = 0.88f))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NeonViolet)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            tint = Color(0xFF150028)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            narrateEachScene = !narrateEachScene
                            if (narrateEachScene) {
                                val line = video.narrations.getOrNull(safeIdx).orEmpty()
                                if (line.isNotBlank()) onSpeakNarration(line)
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (narrateEachScene) CyberTeal.copy(alpha = 0.25f) else DarkSurfaceBright)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Toggle AI voiceover",
                            tint = if (narrateEachScene) CyberTeal else MutedSilver
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    video.frames.indices.forEach { idx ->
                        val active = idx == safeIdx
                        Box(
                            modifier = Modifier
                                .size(if (active) 24.dp else 10.dp, 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) PlasmaMagenta else DarkOutline)
                                .clickable { currentIndex = idx }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            VideoVfxMixerPanel(
                vfxConfig = vfxConfig,
                onChangeConfig = onUpdateVfx,
                initiallyExpanded = false
            )
        }
    }
}

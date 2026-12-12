package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.CameraConfigProfile
import com.example.assistant.StudioAspectRatio
import com.example.data.model.AiCreation
import com.example.data.model.ImageStylePreset
import com.example.ui.ImageGenUiState
import com.example.ui.StreamState
import com.example.ui.components.CameraOpticsSelectorStrip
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
fun ImageGeneratorScreen(
    imageGenState: ImageGenUiState,
    creationsState: StreamState<List<AiCreation>>,
    cachedThumbnails: Map<String, Bitmap>,
    cameraProfiles: List<CameraConfigProfile>,
    selectedCameraProfile: CameraConfigProfile?,
    onSelectCameraProfile: (CameraConfigProfile?) -> Unit,
    onImportCameraXml: (Uri) -> Unit,
    onBack: () -> Unit,
    onGenerateImage: (String, ImageStylePreset, StudioAspectRatio) -> Unit,
    onEditImage: (Bitmap, String, StudioAspectRatio) -> Unit,
    onRemoveBackground: (Bitmap, StudioAspectRatio) -> Unit,
    onEnhanceImage: (Bitmap, StudioAspectRatio) -> Unit,
    onSaveToGallery: (Bitmap, String) -> Unit,
    onOpenSavedImage: (AiCreation) -> Unit,
    onToggleFavorite: (AiCreation) -> Unit,
    onDeleteCreation: (AiCreation) -> Unit,
    onShareImage: (Bitmap, String) -> Unit,
    onEnsureThumbnailLoaded: (AiCreation) -> Unit,
    onDecodePickedPhoto: suspend (Uri) -> Result<Bitmap>,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var promptText by rememberSaveable { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(ImageStylePreset.NONE) }
    var selectedRatio by remember { mutableStateOf(StudioAspectRatio.SQUARE) }
    var pickedPhotoForEdit by remember { mutableStateOf<Bitmap?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onDecodePickedPhoto(uri)
                    .onSuccess { pickedPhotoForEdit = it }
                    .onFailure { onShowToast(it.localizedMessage ?: "Could not load photo.") }
            }
        }
    }

    val savedImages = (creationsState as? StreamState.Success)?.data
        .orEmpty()
        .filter { it.mediaType == "IMAGE" }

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
                            .testTag("image_gen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = SilverText
                        )
                    }
                    Text(
                        text = "Image Generator",
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverText
                    )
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
                        .size(48.dp)
                        .testTag("image_pick_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Pick photo to edit",
                        tint = NeonViolet
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
            ) {
                if (pickedPhotoForEdit != null && !pickedPhotoForEdit!!.isRecycled) {
                    Surface(
                        color = DarkSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        bitmap = pickedPhotoForEdit!!.asImageBitmap(),
                                        contentDescription = "Source photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Photo Editing Mode",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyberTeal
                                        )
                                        Text(
                                            text = "Edit, remove BG, or enhance clarity",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSilver
                                        )
                                    }
                                }
                                IconButton(onClick = { pickedPhotoForEdit = null }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear selected photo",
                                        tint = StatusError
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRemoveBackground(pickedPhotoForEdit!!, selectedRatio) },
                                    enabled = imageGenState !is ImageGenUiState.Loading,
                                    border = BorderStroke(1.dp, PlasmaMagenta),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = PlasmaMagenta, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Remove BG", color = PlasmaMagenta)
                                }
                                OutlinedButton(
                                    onClick = { onEnhanceImage(pickedPhotoForEdit!!, selectedRatio) },
                                    enabled = imageGenState !is ImageGenUiState.Loading,
                                    border = BorderStroke(1.dp, CyberTeal),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Enhance", color = CyberTeal)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            text = if (pickedPhotoForEdit != null) {
                                "Describe edit (e.g., Cyberpunk neon portrait)…"
                            } else {
                                stringResource(id = R.string.image_prompt_placeholder)
                            },
                            color = MutedSilver
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NeonViolet
                        )
                    },
                    maxLines = 3,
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
                        .testTag("image_prompt_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Style chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageStylePreset.entries.forEach { style ->
                        val selected = selectedStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = { selectedStyle = style },
                            label = { Text(style.label) },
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

                // Aspect ratio chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioAspectRatio.entries.forEach { ratio ->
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
                    Spacer(modifier = Modifier.height(6.dp))
                    CameraOpticsSelectorStrip(
                        profiles = cameraProfiles,
                        selectedProfile = selectedCameraProfile,
                        onSelectProfile = onSelectCameraProfile,
                        onImportXml = onImportCameraXml,
                        onShowToast = onShowToast
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val ref = pickedPhotoForEdit
                        if (ref != null) {
                            onEditImage(ref, promptText, selectedRatio)
                        } else {
                            onGenerateImage(promptText, selectedStyle, selectedRatio)
                        }
                    },
                    enabled = imageGenState !is ImageGenUiState.Loading,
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
                            Brush.horizontalGradient(listOf(DeepViolet, NeonViolet, PlasmaMagenta))
                        )
                        .testTag("image_generate_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (pickedPhotoForEdit != null) Icons.Rounded.AutoFixHigh else Icons.Rounded.AutoAwesome,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                imageGenState is ImageGenUiState.Loading -> "Generating…"
                                pickedPhotoForEdit != null -> "Transform Photo"
                                else -> "Generate (${selectedStyle.label})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (imageGenState) {
                is ImageGenUiState.Loading -> {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = NeonViolet)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = imageGenState.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilverText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Powered by Dark GPT Vision Studio",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                is ImageGenUiState.Error -> {
                    Surface(
                        color = StatusError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = imageGenState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusError,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                is ImageGenUiState.Success -> {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (!imageGenState.bitmap.isRecycled) {
                                Image(
                                    bitmap = imageGenState.bitmap.asImageBitmap(),
                                    contentDescription = imageGenState.prompt,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = imageGenState.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { pickedPhotoForEdit = imageGenState.bitmap },
                                    border = BorderStroke(1.dp, NeonViolet),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Remix", color = NeonViolet)
                                }
                                OutlinedButton(
                                    onClick = { onRemoveBackground(imageGenState.bitmap, selectedRatio) },
                                    border = BorderStroke(1.dp, PlasmaMagenta),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = PlasmaMagenta, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cut BG", color = PlasmaMagenta)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onEnhanceImage(imageGenState.bitmap, selectedRatio) },
                                    border = BorderStroke(1.dp, CyberTeal),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Enhance", color = CyberTeal)
                                }
                                OutlinedButton(
                                    onClick = { onSaveToGallery(imageGenState.bitmap, imageGenState.creationId) },
                                    border = BorderStroke(1.dp, NeonViolet),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save", color = NeonViolet)
                                }
                                OutlinedButton(
                                    onClick = { onShareImage(imageGenState.bitmap, imageGenState.prompt) },
                                    border = BorderStroke(1.dp, CyberTeal),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share", color = CyberTeal)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                is ImageGenUiState.Idle -> Unit
            }

            Text(
                text = if (savedImages.isEmpty()) "Your Generated Gallery" else "Recent Creations (${savedImages.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MutedSilver,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (savedImages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Pick a style (Realistic, Anime, 3D, Cinematic) and tap Generate to create ultra-detailed AI art.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(savedImages, key = { it.id.ifBlank { it.localFileName } }) { creation ->
                        LaunchedEffect(creation.localFileName) {
                            onEnsureThumbnailLoaded(creation)
                        }
                        val bmp = cachedThumbnails[creation.localFileName]
                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, DarkOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.1f)
                                .clickable { onOpenSavedImage(creation) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = creation.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.dp,
                                            color = NeonViolet
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { onToggleFavorite(creation) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (creation.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Favorite creation",
                                            tint = if (creation.favorite) Color(0xFFFFD54F) else Color.White
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCreation(creation) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete creation",
                                            tint = Color.White
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(DarkObsidian.copy(alpha = 0.72f))
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = creation.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverText,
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
    }
}

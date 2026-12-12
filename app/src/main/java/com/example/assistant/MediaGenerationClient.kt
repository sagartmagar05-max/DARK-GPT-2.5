package com.example.assistant

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.MediaStorage
import com.example.data.model.ImageStylePreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val MEDIA_TAG = "MediaGenClient"
private const val PRIMARY_IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val FALLBACK_IMAGE_MODEL = "gemini-3-pro-image"
private const val PRIMARY_IMAGE_TIMEOUT_MS = 45_000L
private const val FALLBACK_IMAGE_TIMEOUT_MS = 60_000L

enum class StudioAspectRatio(val label: String, val ratioKey: String) {
    SQUARE("1:1 Square", "1:1"),
    LANDSCAPE("16:9 Wide", "16:9"),
    PORTRAIT("9:16 Reel", "9:16"),
    CLASSIC("4:3 Classic", "4:3"),
    POSTER("3:4 Poster", "3:4")
}

class MediaGenerationClient {

    private fun buildImageModel(modelName: String, aspectRatioKey: String): GenerativeModel {
        val sdkAspect = when (aspectRatioKey) {
            "16:9" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            "4:3" -> AspectRatio.LANDSCAPE_4x3
            "3:4" -> AspectRatio.PORTRAIT_3x4
            else -> null
        }
        val config = if (sdkAspect == null) {
            generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        } else {
            generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(sdkAspect)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config
        )
    }

    private fun extractBitmapOrThrow(response: GenerateContentResponse, modelName: String): Bitmap {
        val candidate = response.candidates.firstOrNull()
        val imagePart = candidate?.content?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        if (imagePart?.image != null) {
            return imagePart.image
        }
        val textNote = candidate?.content?.parts
            ?.filterIsInstance<TextPart>()
            ?.firstOrNull()
            ?.text
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val reason = candidate?.finishReason?.name
        val detail = textNote ?: reason?.let { "Model finish reason: $it" } ?: "No image returned by $modelName."
        throw IllegalStateException(detail)
    }

    private suspend fun executeWithImageFallback(
        aspectRatioKey: String,
        call: suspend (GenerativeModel, String) -> GenerateContentResponse
    ): Bitmap {
        try {
            return withTimeout(PRIMARY_IMAGE_TIMEOUT_MS) {
                val model = buildImageModel(PRIMARY_IMAGE_MODEL, aspectRatioKey)
                val response = call(model, PRIMARY_IMAGE_MODEL)
                extractBitmapOrThrow(response, PRIMARY_IMAGE_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(MEDIA_TAG, "Primary image model timed out; trying $FALLBACK_IMAGE_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientGeminiFailure(e)) {
                throw e
            }
            Log.w(MEDIA_TAG, "Primary image model transient error; trying $FALLBACK_IMAGE_MODEL", e)
        }

        return try {
            withTimeout(FALLBACK_IMAGE_TIMEOUT_MS) {
                val fallbackModel = buildImageModel(FALLBACK_IMAGE_MODEL, aspectRatioKey)
                val response = call(fallbackModel, FALLBACK_IMAGE_MODEL)
                extractBitmapOrThrow(response, FALLBACK_IMAGE_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Image generation timed out. Please try again with a stable connection.", e)
        } catch (e: QuotaExceededException) {
            throw IllegalStateException("Image generation quota exceeded. Please try again shortly.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(MEDIA_TAG, "Image fallback failed", e)
            throw e
        }
    }

    private fun applyCameraProfilePass(raw: Bitmap, cameraProfile: CameraConfigProfile?): Bitmap {
        if (cameraProfile == null) return raw
        val graded = cameraProfile.applyOpticalColorPass(raw)
        if (graded !== raw && !raw.isRecycled) {
            raw.recycle()
        }
        return graded
    }

    suspend fun generateImage(
        prompt: String,
        style: ImageStylePreset = ImageStylePreset.NONE,
        aspectRatioKey: String = "1:1",
        cameraProfile: CameraConfigProfile? = null
    ): Bitmap {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotBlank()) { "Please enter an image prompt first." }
        val segments = buildList {
            add(cleanPrompt)
            if (style.promptSuffix.isNotBlank()) add(style.promptSuffix)
            if (cameraProfile != null) add(cameraProfile.aiPromptDirective())
        }
        val finalPrompt = segments.joinToString(", ")
        val generated = executeWithImageFallback(aspectRatioKey) { model, _ ->
            model.generateContent(finalPrompt)
        }
        return applyCameraProfilePass(generated, cameraProfile)
    }

    suspend fun editImage(
        inputBitmap: Bitmap,
        editInstruction: String,
        aspectRatioKey: String = "1:1",
        cameraProfile: CameraConfigProfile? = null
    ): Bitmap {
        val cleanInstruction = editInstruction.trim()
        require(cleanInstruction.isNotBlank()) { "Please describe how to edit this photo." }
        val finalInstruction = if (cameraProfile != null) {
            "$cleanInstruction. Optical quality profile (${cameraProfile.displayName}): ${cameraProfile.aiPromptDirective()}."
        } else {
            cleanInstruction
        }
        val scaledBitmap = MediaStorage.scaleDownSafely(inputBitmap, maxDimension = 1024)
        val edited = executeWithImageFallback(aspectRatioKey) { model, _ ->
            model.generateContent(
                content {
                    image(scaledBitmap)
                    text(finalInstruction)
                }
            )
        }
        return applyCameraProfilePass(edited, cameraProfile)
    }

    suspend fun removeBackground(inputBitmap: Bitmap, aspectRatioKey: String = "1:1"): Bitmap {
        return editImage(
            inputBitmap = inputBitmap,
            editInstruction = "Isolate the main foreground subject accurately and remove the entire background, placing the crisp subject on a clean, pure solid white cutout backdrop with no clutter or shadows.",
            aspectRatioKey = aspectRatioKey
        )
    }

    suspend fun enhanceImage(
        inputBitmap: Bitmap,
        aspectRatioKey: String = "1:1",
        cameraProfile: CameraConfigProfile? = null
    ): Bitmap {
        val basePrompt = if (cameraProfile != null) {
            "Enhance image resolution, optical sharpness, multi-frame HDR dynamic lighting, shadow depth, and color clarity using the ${cameraProfile.displayName} camera profile (${cameraProfile.aiPromptDirective()}) while keeping every subject detail faithful to the original photo."
        } else {
            "Enhance image resolution, sharpness, dynamic lighting, and vivid color clarity while keeping every subject detail faithful to the original photo."
        }
        return editImage(
            inputBitmap = inputBitmap,
            editInstruction = basePrompt,
            aspectRatioKey = aspectRatioKey,
            cameraProfile = cameraProfile
        )
    }

    suspend fun generateVideoSceneFrames(
        scenes: List<VideoSceneSpec>,
        aspectRatioKey: String,
        referenceBitmap: Bitmap? = null,
        cameraProfile: CameraConfigProfile? = null,
        onSceneCompleted: (completedCount: Int, totalCount: Int) -> Unit
    ): List<Bitmap> {
        val total = scenes.size
        val frames = ArrayList<Bitmap>(total)
        val safeReference = referenceBitmap?.let { MediaStorage.scaleDownSafely(it, maxDimension = 1024) }
        val profileSuffix = cameraProfile?.let { " Camera optics (${it.displayName}): ${it.aiPromptDirective()}." }.orEmpty()
        scenes.forEachIndexed { index, scene ->
            val styledPrompt = "${scene.visualPrompt}. Cinematic film frame, high detail, consistent character & lighting.$profileSuffix"
            val frame = if (safeReference != null) {
                editImage(
                    inputBitmap = safeReference,
                    editInstruction = "Animate this reference image into Scene ${index + 1} of $total: $styledPrompt Preserve subject identity while introducing dynamic cinematic motion and camera framing.",
                    aspectRatioKey = aspectRatioKey,
                    cameraProfile = cameraProfile
                )
            } else {
                generateImage(
                    prompt = styledPrompt,
                    style = ImageStylePreset.CINEMATIC,
                    aspectRatioKey = aspectRatioKey,
                    cameraProfile = cameraProfile
                )
            }
            frames.add(frame)
            onSceneCompleted(index + 1, total)
        }
        return frames
    }
}

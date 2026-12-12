package com.example.assistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ColorFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory

private const val CAM_TAG = "CameraConfigProfiles"
private const val ASSET_DIR = "camera_configs"
private const val CUSTOM_DIR = "custom_camera_configs"
private const val MAX_XML_BYTES = 2 * 1024 * 1024 // 2 MB cap for safety on 3GB RAM devices

data class CameraConfigProfile(
    val id: String,
    val displayName: String,
    val fileName: String,
    val deviceLabel: String,
    val authorTag: String,
    val jpgQuality: Int,
    val hdrFrames: Int,
    val sabreSuperRes: Boolean,
    val saturationGain: Float,
    val redGain: Float,
    val greenGain: Float,
    val blueGain: Float,
    val curveDarks: Int,
    val curveWhites: Int,
    val toneCurvePreset: Int,
    val colorTransformId: Int,
    val isTemplate: Boolean,
    val isCustomImported: Boolean = false,
    val notice: String = ""
) {
    val summaryBadge: String
        get() = buildList {
            if (fileName.contains("8K", ignoreCase = true)) add("8K Ultra Detail")
            else if (fileName.contains("4K", ignoreCase = true)) add("4K HDR")
            else if (hdrFrames > 0) add("HDRx$hdrFrames")
            add("Q$jpgQuality")
            if (sabreSuperRes) add("Sabre SR")
            if (curveDarks != 0 || curveWhites != 0) add("ToneCurve")
        }.joinToString(" • ")

    /**
     * Converts parsed GCam/LMC XML sensor & color-curve parameters into an AI rendering directive
     * for image generation, photo quality enhancement, and AI video keyframes.
     */
    fun aiPromptDirective(): String {
        val parts = mutableListOf<String>()
        if (fileName.contains("8K", ignoreCase = true)) {
            parts += "ultra-high-definition 8K HDR photography mastering, razor-sharp micro-contrast, deep dynamic range"
        } else if (fileName.contains("4K", ignoreCase = true)) {
            parts += "4K HDR multi-frame optical clarity, crisp textures, clean shadow recovery"
        } else {
            val hdrNote = if (hdrFrames >= 15) {
                "multi-frame HDR+ ($hdrFrames-frame computational burst dynamic range, clean low-light denoise)"
            } else {
                "balanced HDR+ dynamic range with clean shadow recovery"
            }
            parts += hdrNote
        }

        if (sabreSuperRes) {
            parts += "Sabre multi-frame super-resolution sharpness without oversharpening artifacts"
        }

        if (curveDarks <= -15 || curveWhites >= 10) {
            parts += "filmic tone-curve depth (rich shadow blacks, smooth highlight roll-off)"
        }

        val warmOrCool = when {
            redGain < 0.94f && blueGain >= 0.98f -> "cool-neutral true-to-life white balance"
            redGain >= 1.0f && blueGain < 0.95f -> "warm golden cinema color science"
            saturationGain > 1.01f -> "vivid calibrated natural color saturation"
            else -> "flagship optical color calibration ($displayName profile)"
        }
        parts += warmOrCool
        if (jpgQuality >= 97) {
            parts += "lossless-grade fine detail preservation"
        }
        return parts.joinToString(", ")
    }

    /**
     * Builds an Android ColorMatrix derived from the XML's RGB CCT gains, saturation,
     * and shadow/highlight tone-curve offsets.
     */
    fun toAndroidColorMatrixValues(): FloatArray {
        val is8k = fileName.contains("8K", ignoreCase = true)
        val is4k = fileName.contains("4K", ignoreCase = true)

        val sat = when {
            is8k -> 1.12f
            is4k -> 1.08f
            else -> (saturationGain * (if (toneCurvePreset >= 40) 1.05f else 1.02f)).coerceIn(0.85f, 1.25f)
        }

        val satMatrix = ColorMatrix().apply { setSaturation(sat) }

        val darkLift = (-curveDarks).coerceIn(0, 30) / 30f
        val whiteBoost = curveWhites.coerceIn(0, 30) / 30f
        val contrast = when {
            is8k -> 1.10f
            is4k -> 1.07f
            else -> (1.0f + darkLift * 0.08f + whiteBoost * 0.05f).coerceIn(1.0f, 1.16f)
        }
        val brightnessShift = ((whiteBoost * 6f) - (darkLift * 7f)).coerceIn(-10f, 10f)

        val r = redGain.coerceIn(0.82f, 1.18f) * contrast
        val g = greenGain.coerceIn(0.82f, 1.18f) * contrast
        val b = blueGain.coerceIn(0.82f, 1.18f) * contrast

        val gradeMatrix = ColorMatrix(
            floatArrayOf(
                r, 0f, 0f, 0f, brightnessShift,
                0f, g, 0f, 0f, brightnessShift,
                0f, 0f, b, 0f, brightnessShift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(gradeMatrix)
        return satMatrix.array
    }

    fun toComposeColorFilter(): ColorFilter {
        return ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(toAndroidColorMatrixValues()))
    }

    /**
     * Applies the parsed XML optical color/contrast LUT pass to an output bitmap safely.
     */
    fun applyOpticalColorPass(source: Bitmap): Bitmap {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return source
        return try {
            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix(toAndroidColorMatrixValues()))
            }
            canvas.drawBitmap(source, 0f, 0f, paint)
            out
        } catch (oom: OutOfMemoryError) {
            Log.w(CAM_TAG, "Skipped post-pass color matrix due to low memory", oom)
            source
        } catch (e: Exception) {
            Log.w(CAM_TAG, "Optical color pass skipped", e)
            source
        }
    }
}

object CameraConfigParser {

    fun parseXmlStream(
        fileName: String,
        input: InputStream,
        isCustomImported: Boolean = false
    ): CameraConfigProfile {
        val values = HashMap<String, String>(64)
        val factory = SAXParserFactory.newInstance().apply {
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val parser = factory.newSAXParser()
        parser.parse(
            input,
            object : DefaultHandler() {
                private var currentKey: String? = null
                private var currentTag: String? = null
                private val textBuffer = StringBuilder()

                override fun startElement(
                    uri: String?,
                    localName: String?,
                    qName: String?,
                    attributes: Attributes?
                ) {
                    currentTag = qName ?: localName
                    val nameAttr = attributes?.getValue("name")
                    val valAttr = attributes?.getValue("value")
                    if (!nameAttr.isNullOrBlank()) {
                        if (valAttr != null) {
                            values[nameAttr] = valAttr
                            currentKey = null
                        } else {
                            currentKey = nameAttr
                            textBuffer.setLength(0)
                        }
                    } else {
                        currentKey = null
                    }
                }

                override fun characters(ch: CharArray?, start: Int, length: Int) {
                    if (currentKey != null && ch != null && length > 0) {
                        textBuffer.append(ch, start, length)
                    }
                }

                override fun endElement(uri: String?, localName: String?, qName: String?) {
                    val key = currentKey
                    if (key != null && (qName == currentTag || localName == currentTag)) {
                        values[key] = textBuffer.toString().trim()
                    }
                    currentKey = null
                    textBuffer.setLength(0)
                }
            }
        )

        val baseId = fileName.removeSuffix(".xml")
        val profileNameFromXml = values["PROFILE_NAME"]?.trim().orEmpty()
        val notice = values["NOTICE"]?.trim().orEmpty()
        val isTemplate = notice.isNotBlank() || profileNameFromXml.isNotBlank()

        val displayName = profileNameFromXml.ifBlank { friendlyDisplayName(baseId) }
        val deviceInfo = listOfNotNull(
            values["info_model_key"]?.takeIf { it.isNotBlank() },
            values["info_device_key"]?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" / ")

        val author = values["pref_signtext_key"]?.trim().orEmpty()
        val qjpg = values["pref_qjpg_key"]?.toIntOrNull()?.coerceIn(75, 100)
            ?: if (baseId.contains("8K", true) || baseId.contains("4K", true)) 100 else 97
        val hdrFrames = values["pref_frames_hdr_key"]?.toIntOrNull()?.coerceIn(0, 45)
            ?: if (baseId.contains("8K", true)) 27 else if (baseId.contains("4K", true)) 15 else 12
        val sabre = values["pref_sabre_key_main"] == "1" || isTemplate

        return CameraConfigProfile(
            id = baseId,
            displayName = displayName,
            fileName = fileName,
            deviceLabel = deviceInfo.ifBlank { if (isTemplate) "LMC 8.4 HDR Template" else "LMC / GCam Optics" },
            authorTag = author,
            jpgQuality = qjpg,
            hdrFrames = hdrFrames,
            sabreSuperRes = sabre,
            saturationGain = values["pref_satCCT_key"]?.toFloatOrNull() ?: 1.0f,
            redGain = values["pref_satCCT_R_key"]?.toFloatOrNull() ?: 1.0f,
            greenGain = values["pref_satCCT_G_key"]?.toFloatOrNull() ?: 1.0f,
            blueGain = values["pref_satCCT_B_key"]?.toFloatOrNull() ?: 1.0f,
            curveDarks = values["lib_curve_darks_key"]?.toIntOrNull() ?: 0,
            curveWhites = values["lib_curve_whites_key"]?.toIntOrNull() ?: 0,
            toneCurvePreset = values["pref_tonecurve_preset_key"]?.toIntOrNull() ?: 0,
            colorTransformId = values["pref_color_transform_key"]?.toIntOrNull() ?: 0,
            isTemplate = isTemplate,
            isCustomImported = isCustomImported,
            notice = notice
        )
    }

    private fun friendlyDisplayName(rawBase: String): String = when (rawBase) {
        "Mi12Ultra" -> "Mi 12 Ultra"
        "OP9-RemodArcide-v4.3" -> "OP9 Arcide v4.3"
        "S20FE_LMC13_ArcLib13.08" -> "S20 FE ArcLib"
        "A72_basic_04.08v1_d" -> "A72 Arcide Basic"
        "10TPro_test3-15" -> "Mi 10T Pro"
        "m10tp_Lmc_r13_pk" -> "Mi 10T Pro PK"
        "MN10_1-7CFN" -> "Mi Note 10 CFN"
        "Mi8_LMC_R13_colorka" -> "Mi 8 Colorka"
        "Mi8_LMC_R13_HGB" -> "Mi 8 HGB"
        "RN9S_sun" -> "RN9S Sun"
        "Str47_ultimate" -> "Str47 Ultimate"
        "Str47_RN7" -> "Str47 RN7"
        "LMC8_4K_HDR_TEMPLATE" -> "LMC 8 4K HDR"
        "LMC8_8K_HDR_TEMPLATE" -> "LMC 8 8K HDR"
        else -> rawBase.replace('_', ' ').replace('-', ' ').take(28)
    }
}

class CameraConfigProfileManager(private val context: Context) {

    suspend fun loadAllProfiles(): List<CameraConfigProfile> = withContext(Dispatchers.IO) {
        val loaded = mutableListOf<CameraConfigProfile>()

        // 1. Bundled APK camera tuning profiles
        val assetNames = runCatching {
            context.assets.list(ASSET_DIR)?.filter { it.endsWith(".xml", ignoreCase = true) }.orEmpty()
        }.getOrElse { emptyList() }

        assetNames.sorted().forEach { name ->
            runCatching {
                context.assets.open("$ASSET_DIR/$name").use { stream ->
                    loaded += CameraConfigParser.parseXmlStream(name, stream, isCustomImported = false)
                }
            }.onFailure { e ->
                Log.w(CAM_TAG, "Failed to parse bundled XML $name", e)
            }
        }

        // 2. User-imported custom XML configs persisted locally
        val customDir = File(context.filesDir, CUSTOM_DIR)
        if (customDir.exists()) {
            customDir.listFiles { f -> f.isFile && f.extension.equals("xml", ignoreCase = true) }
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    runCatching {
                        file.inputStream().use { stream ->
                            loaded += CameraConfigParser.parseXmlStream(file.name, stream, isCustomImported = true)
                        }
                    }.onFailure { e ->
                        Log.w(CAM_TAG, "Failed to parse custom XML ${file.name}", e)
                    }
                }
        }

        // Prioritize popular flagship presets first
        val preferredOrder = listOf(
            "Mi12Ultra",
            "OP9-RemodArcide-v4.3",
            "LMC8_4K_HDR_TEMPLATE",
            "LMC8_8K_HDR_TEMPLATE",
            "S20FE_LMC13_ArcLib13.08",
            "A72_basic_04.08v1_d",
            "10TPro_test3-15",
            "m10tp_Lmc_r13_pk"
        )
        loaded.sortedWith(
            compareBy<CameraConfigProfile> { !it.isCustomImported }
                .thenBy {
                    val idx = preferredOrder.indexOf(it.id)
                    if (idx >= 0) idx else 100
                }
                .thenBy { it.displayName }
        )
    }

    suspend fun importCustomXml(uri: Uri): Result<CameraConfigProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    require(total <= MAX_XML_BYTES) { "XML config file is too large (max 2 MB)." }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: error("Unable to open selected XML file.")

            val rawName = resolveDisplayFileName(uri)
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".xml", ignoreCase = true)) it else "$it.xml" }
                .take(48)

            val parsed = CameraConfigParser.parseXmlStream(
                fileName = rawName,
                input = ByteArrayInputStream(rawBytes),
                isCustomImported = true
            )

            val customDir = File(context.filesDir, CUSTOM_DIR).apply { mkdirs() }
            File(customDir, rawName).writeBytes(rawBytes)
            parsed
        }
    }

    private fun resolveDisplayFileName(uri: Uri): String {
        val last = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        return last?.takeIf { it.isNotBlank() } ?: "custom_cam_${System.currentTimeMillis()}.xml"
    }
}

package com.example.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.roundToInt

@Serializable
data class CanvasDimensions(
    val isCustom: Boolean = false,
    val ratioWidth: Int = 1,
    val ratioHeight: Int = 1,
    val exportWidth: Int = 1080,
    val exportHeight: Int = 1080
) {
    val label: String
        get() = "$ratioWidth:$ratioHeight"

    val ratioFloat: Float
        get() = ratioWidth.coerceAtLeast(1).toFloat() / ratioHeight.coerceAtLeast(1).toFloat()

    val pixelLabel: String
        get() = "${exportWidth}x${exportHeight}"

    companion object {
        val SQUARE_1_1 = CanvasDimensions(
            isCustom = false,
            ratioWidth = 1,
            ratioHeight = 1,
            exportWidth = 1080,
            exportHeight = 1080
        )

        val LANDSCAPE_16_9 = CanvasDimensions(
            isCustom = false,
            ratioWidth = 16,
            ratioHeight = 9,
            exportWidth = 1920,
            exportHeight = 1080
        )

        val PORTRAIT_9_16 = CanvasDimensions(
            isCustom = false,
            ratioWidth = 9,
            ratioHeight = 16,
            exportWidth = 1080,
            exportHeight = 1920
        )

        fun fromRatioInput(raw: String): CanvasDimensions? {
            val parts = raw.trim()
                .replace('/', ':')
                .replace('x', ':')
                .replace('X', ':')
                .split(':')
                .mapNotNull { it.trim().toFloatOrNull() }
            if (parts.size != 2) return null
            val rwRaw = parts[0]
            val rhRaw = parts[1]
            if (rwRaw <= 0f || rhRaw <= 0f) return null

            val scaleToInt = if (rwRaw % 1f != 0f || rhRaw % 1f != 0f) 100f else 1f
            val intW = (rwRaw * scaleToInt).roundToInt().coerceAtLeast(1)
            val intH = (rhRaw * scaleToInt).roundToInt().coerceAtLeast(1)
            val divisor = gcd(intW, intH)
            val rw = (intW / divisor).coerceAtLeast(1)
            val rh = (intH / divisor).coerceAtLeast(1)

            val (expW, expH) = computeExportPixelsFromRatio(rw, rh)
            return CanvasDimensions(
                isCustom = !(rw == 1 && rh == 1),
                ratioWidth = rw,
                ratioHeight = rh,
                exportWidth = expW,
                exportHeight = expH
            )
        }

        fun fromPixelInput(raw: String): CanvasDimensions? {
            val parts = raw.trim()
                .split(Regex("[xX×*,\\s]+"))
                .mapNotNull { it.trim().toIntOrNull() }
            if (parts.size != 2) return null
            val w = parts[0].coerceIn(64, 4096)
            val h = parts[1].coerceIn(64, 4096)
            if (parts[0] <= 0 || parts[1] <= 0) return null

            val divisor = gcd(w, h)
            val rw = (w / divisor).coerceAtLeast(1)
            val rh = (h / divisor).coerceAtLeast(1)
            return CanvasDimensions(
                isCustom = !(rw == 1 && rh == 1 && w == 1080 && h == 1080),
                ratioWidth = rw,
                ratioHeight = rh,
                exportWidth = w,
                exportHeight = h
            )
        }

        fun computeExportPixelsFromRatio(rw: Int, rh: Int): Pair<Int, Int> {
            val baseShort = 1080
            val ratio = rw.toDouble() / rh.toDouble()
            val (w, h) = if (rw >= rh) {
                (baseShort * ratio).roundToInt() to baseShort
            } else {
                baseShort to (baseShort / ratio).roundToInt()
            }
            val maxDim = 4096
            return if (w > maxDim || h > maxDim) {
                val scale = maxDim.toDouble() / maxOf(w, h)
                (w * scale).roundToInt().coerceAtLeast(64) to (h * scale).roundToInt().coerceAtLeast(64)
            } else {
                w.coerceAtLeast(64) to h.coerceAtLeast(64)
            }
        }

        private fun gcd(a: Int, b: Int): Int {
            var x = kotlin.math.abs(a)
            var y = kotlin.math.abs(b)
            while (y != 0) {
                val t = x % y
                x = y
                y = t
            }
            return x.coerceAtLeast(1)
        }
    }
}

@Serializable
enum class EmojiSourceMode(val label: String) {
    SYSTEM("System"),
    APPLICATION("Application")
}

enum class HorizontalAlignOption(val label: String) {
    LEFT("Align Left"),
    CENTER("Align Center"),
    RIGHT("Align Right")
}

enum class TextCaseMode {
    LOWERCASE,
    UPPERCASE,
    TITLE_CASE;

    fun next(): TextCaseMode = when (this) {
        LOWERCASE -> UPPERCASE
        UPPERCASE -> TITLE_CASE
        TITLE_CASE -> LOWERCASE
    }
}

object TextCaseTransformer {
    fun apply(text: String, mode: TextCaseMode): String {
        return when (mode) {
            TextCaseMode.LOWERCASE -> text.lowercase()
            TextCaseMode.UPPERCASE -> text.uppercase()
            TextCaseMode.TITLE_CASE -> toTitleCaseWords(text)
        }
    }

    private fun toTitleCaseWords(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        var capitalizeNext = true
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (Character.isLetter(cp)) {
                val mapped = if (capitalizeNext) {
                    Character.toTitleCase(cp)
                } else {
                    Character.toLowerCase(cp)
                }
                sb.appendCodePoint(mapped)
                capitalizeNext = false
            } else {
                sb.appendCodePoint(cp)
                if (Character.isWhitespace(cp) || cp == '-'.code || cp == '/'.code || cp == '_'.code) {
                    capitalizeNext = true
                } else if (!Character.isDigit(cp) && cp != '\''.code && cp != '\u2019'.code) {
                    capitalizeNext = true
                }
            }
            i += charCount
        }
        return sb.toString()
    }
}

@Serializable
data class ImageAdjustments(
    val exposure: Float = 0f,     // -1f..1f
    val contrast: Float = 0f,     // -1f..1f
    val saturation: Float = 0f,   // -1f..1f
    val hue: Float = 0f,          // -180f..180f
    val vibrance: Float = 0f,     // -1f..1f
    val sharpness: Float = 0f,    // 0f..1f
    val vignette: Float = 0f,     // 0f..1f
    val brightness: Float = 0f,   // -1f..1f
    val warmth: Float = 0f        // -1f..1f
) {
    fun isIdentity(): Boolean {
        return exposure == 0f &&
            contrast == 0f &&
            saturation == 0f &&
            hue == 0f &&
            vibrance == 0f &&
            sharpness == 0f &&
            vignette == 0f &&
            brightness == 0f &&
            warmth == 0f
    }
}

@Serializable
data class ImageCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    fun isFull(): Boolean = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f

    fun normalized(): ImageCropRect {
        val l = left.coerceIn(0f, 0.85f)
        val t = top.coerceIn(0f, 0.85f)
        val r = right.coerceIn((l + 0.15f).coerceAtMost(1f), 1f)
        val b = bottom.coerceIn((t + 0.15f).coerceAtMost(1f), 1f)
        return ImageCropRect(l, t, r, b)
    }
}

@Serializable
enum class ImageCropShape {
    RECTANGLE,
    CIRCLE
}

@Serializable
data class Layer3DTransform(
    val positionZ: Float = 0f,
    val rotationXDeg: Float = 0f,
    val rotationYDeg: Float = 0f,
    val skewXDeg: Float = 0f,
    val skewYDeg: Float = 0f
) {
    fun isIdentity(): Boolean =
        positionZ == 0f && rotationXDeg == 0f && rotationYDeg == 0f && skewXDeg == 0f && skewYDeg == 0f
}

@Serializable
data class PuppetPinPoint(
    val id: String = UUID.randomUUID().toString(),
    val anchorX: Float,
    val anchorY: Float,
    val dx: Float = 0f,
    val dy: Float = 0f
)

@Serializable
data class CornerPinOffsets(
    val tlDx: Float = 0f,
    val tlDy: Float = 0f,
    val trDx: Float = 0f,
    val trDy: Float = 0f,
    val brDx: Float = 0f,
    val brDy: Float = 0f,
    val blDx: Float = 0f,
    val blDy: Float = 0f,
    val puppetPins: List<PuppetPinPoint> = emptyList()
) {
    fun hasCornerOffsets(): Boolean =
        tlDx != 0f || tlDy != 0f || trDx != 0f || trDy != 0f ||
            brDx != 0f || brDy != 0f || blDx != 0f || blDy != 0f

    fun isIdentity(): Boolean = !hasCornerOffsets() && puppetPins.isEmpty()
}

@Serializable
enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    ADD("Add"),
    DIFFERENCE("Difference")
}

@Serializable
enum class LayerAccentMode(val label: String) {
    NONE("None"),
    OUTLINE("Outline"),
    REVERSE_OUTLINE("Reverse Outline"),
    BACKGROUND("Background"),
    REVERSE_BACKGROUND("Reverse Background"),
    SHADOW("Shadow")
}

@Serializable
data class LayerAccentStyle(
    val mode: LayerAccentMode = LayerAccentMode.NONE,
    val outlineWidth: Float = 4f,
    val accentColorArgb: Long = 0xFF000000L,
    val bgCornerRadius: Float = 16f,
    val bgPadding: Float = 14f,
    val shadowBlur: Float = 12f,
    val shadowDistance: Float = 10f
) {
    fun isEnabled(): Boolean = mode != LayerAccentMode.NONE
}

@Serializable
enum class TextStylePreset(val id: String, val label: String) {
    NONE("none", "None"),
    HARD_SHADOW("hard_shadow", "Hard Shadow"),
    FISHEYE("fisheye", "Fisheye"),
    BLOCK_OFFSET("block_offset", "Block Offset"),
    SOFT_SHADOW("soft_shadow", "Soft Shadow"),
    SPARKLE("sparkle", "Sparkle"),
    ARCH("arch", "Arch"),
    NEON("neon", "Neon"),
    TRANSPARENT("transparent", "Transparent"),
    DIGITAL("digital", "Digital"),
    COLOR_OFFSET("color_offset", "Color Offset"),
    AURA("aura", "Aura"),
    RADIATE("radiate", "Radiate"),
    ANGLE("angle", "Angle"),
    HALO("halo", "Halo"),
    HEARTTHROB("heartthrob", "Heartthrob"),
    TV_GLITCH("tv_glitch", "TV Glitch"),
    CRT_SCREEN("crt_screen", "CRT Screen"),
    BALLOON("balloon", "Balloon"),
    CANDY_CHROME("candy_chrome", "Candy Chrome"),
    LIGHTSPEED("lightspeed", "Lightspeed"),
    BOLD_BLEED("bold_bleed", "Bold Bleed"),
    FUZZY("fuzzy", "Fuzzy"),
    REFRACT("refract", "Refract"),
    RETRO_SCREEN("retro_screen", "Retro Screen"),
    RETRO("retro", "Retro"),
    TOON("toon", "Toon"),
    STATIC("static", "Static"),
    CRINKLE("crinkle", "Crinkle"),
    DISTORTED("distorted", "Distorted"),
    MARBLED("marbled", "Marbled"),
    WHIRL("whirl", "Whirl"),
    GRADIENT("gradient", "Gradient"),
    STOP_MOTION("stop_motion", "Stop Motion"),
    BLUR("blur", "Blur"),
    WAVE("wave", "Wave"),
    GIDDY("giddy", "Giddy"),
    HALFTONE("halftone", "Halftone"),
    PIXEL("pixel", "Pixel"),
    PLASTIC("plastic", "Plastic"),
    ART_PROJECT("art_project", "Art Project"),
    RAINBOW("rainbow", "Rainbow"),
    CUBE("cube", "Cube"),
    ENGRAVED("engraved", "Engraved"),
    BLAZE("blaze", "Blaze"),
    BEVEL("bevel", "Bevel"),
    CHROME("chrome", "Chrome"),
    GLASS("glass", "Glass"),
    LIQUID_METAL("liquid_metal", "Liquid Metal"),
    CLASSIC_CHROM("classic_chrom", "Classic Chrom"),
    CHROMATIC("chromatic", "Chromatic"),
    KNOCKOUT_3D("3d_knockout", "3D Knockout"),
    FILM_SCHOOL("film_school", "Film School"),
    DOODLE("doodle", "Doodle"),
    KNOCKOUT("knockout", "Knockout"),
    PINCH("pinch", "Pinch"),
    SHIMMER("shimmer", "Shimmer"),
    GLOW("glow", "Glow"),
    BLACK_OFFSET("black_offset", "Black Offset"),
    TILT("tilt", "Tilt"),
    VARSITY("varsity", "Varsity"),
    OFFSET_3D("3d_offset", "3D Offset"),
    TWINKLE("twinkle", "Twinkle"),
    DREAMY("dreamy", "Dreamy");

    companion object {
        fun fromId(id: String?): TextStylePreset? =
            if (id.isNullOrBlank()) null else entries.firstOrNull { it.id == id }
    }
}

@Serializable
data class LayerEffectStyle(
    val strokeColorArgb: Long = 0xFFFFFFFFL,
    val strokeWidth: Float = 0f,
    val glowEnabled: Boolean = false,
    val glowColorArgb: Long = 0xFFFDFF57L,
    val glowSpread: Float = 26f,
    val glowSize: Float = 20f,
    val accent: LayerAccentStyle = LayerAccentStyle(),
    val preset: TextStylePreset = TextStylePreset.NONE
) {
    fun hasEffects(): Boolean =
        strokeWidth > 0.01f || glowEnabled || accent.isEnabled() || preset != TextStylePreset.NONE
}

@Serializable
data class LayerFillStyle(
    val fillColorArgb: Long? = null,
    val fillMediaUri: String? = null,
    val fillMediaOffsetX: Float = 0f,
    val fillMediaOffsetY: Float = 0f,
    val fillMediaScale: Float = 1f,
    val fillMediaRotationDeg: Float = 0f
) {
    fun hasFill(): Boolean = fillColorArgb != null || !fillMediaUri.isNullOrBlank()
}

@Serializable
data class BackgroundConfig(
    val checkerboardPreviewEnabled: Boolean = true,
    val checkerboardOpacity: Float = 1f
)

@Serializable
enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
sealed interface EditorLayer {
    val id: String
    val name: String
    val offsetXNorm: Float
    val offsetYNorm: Float
    val scale: Float
    val stretchX: Float
    val stretchY: Float
    val rotationDeg: Float
    val flipH: Boolean
    val flipV: Boolean
    val opacity: Float
    val visible: Boolean
    val locked: Boolean
    val transform3D: Layer3DTransform
    val cornerPin: CornerPinOffsets
    val crop: ImageCropRect
    val cropShape: ImageCropShape
    val liveCrop: ImageCropRect
    val blendMode: LayerBlendMode
    val fillStyle: LayerFillStyle
    val effectStyle: LayerEffectStyle

    fun withBaseTransform(
        offsetXNorm: Float = this.offsetXNorm,
        offsetYNorm: Float = this.offsetYNorm,
        scale: Float = this.scale,
        stretchX: Float = this.stretchX,
        stretchY: Float = this.stretchY,
        rotationDeg: Float = this.rotationDeg,
        flipH: Boolean = this.flipH,
        flipV: Boolean = this.flipV,
        opacity: Float = this.opacity,
        visible: Boolean = this.visible,
        locked: Boolean = this.locked
    ): EditorLayer

    fun withExtraTransforms(
        transform3D: Layer3DTransform = this.transform3D,
        cornerPin: CornerPinOffsets = this.cornerPin
    ): EditorLayer

    fun withUniversalCrop(
        crop: ImageCropRect = this.crop,
        cropShape: ImageCropShape = this.cropShape
    ): EditorLayer

    fun withLiveCrop(
        liveCrop: ImageCropRect = this.liveCrop
    ): EditorLayer

    fun withFilterStyle(
        blendMode: LayerBlendMode = this.blendMode,
        fillStyle: LayerFillStyle = this.fillStyle,
        effectStyle: LayerEffectStyle = this.effectStyle
    ): EditorLayer
}

@Serializable
@SerialName("image")
data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Photo",
    val uriString: String,
    val originalWidth: Int,
    val originalHeight: Int,
    val adjustments: ImageAdjustments = ImageAdjustments(),
    override val crop: ImageCropRect = ImageCropRect(),
    override val cropShape: ImageCropShape = ImageCropShape.RECTANGLE,
    val tintColorArgb: Long? = null,
    override val offsetXNorm: Float = 0f,
    override val offsetYNorm: Float = 0f,
    override val scale: Float = 1f,
    override val stretchX: Float = 1f,
    override val stretchY: Float = 1f,
    override val rotationDeg: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val transform3D: Layer3DTransform = Layer3DTransform(),
    override val cornerPin: CornerPinOffsets = CornerPinOffsets(),
    override val liveCrop: ImageCropRect = ImageCropRect(),
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val fillStyle: LayerFillStyle = LayerFillStyle(),
    override val effectStyle: LayerEffectStyle = LayerEffectStyle()
) : EditorLayer {
    override fun withBaseTransform(
        offsetXNorm: Float,
        offsetYNorm: Float,
        scale: Float,
        stretchX: Float,
        stretchY: Float,
        rotationDeg: Float,
        flipH: Boolean,
        flipV: Boolean,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ) = copy(
        offsetXNorm = offsetXNorm,
        offsetYNorm = offsetYNorm,
        scale = scale,
        stretchX = stretchX,
        stretchY = stretchY,
        rotationDeg = rotationDeg,
        flipH = flipH,
        flipV = flipV,
        opacity = opacity,
        visible = visible,
        locked = locked
    )

    override fun withExtraTransforms(
        transform3D: Layer3DTransform,
        cornerPin: CornerPinOffsets
    ) = copy(transform3D = transform3D, cornerPin = cornerPin)

    override fun withUniversalCrop(crop: ImageCropRect, cropShape: ImageCropShape) =
        copy(crop = crop, cropShape = cropShape)

    override fun withLiveCrop(liveCrop: ImageCropRect) =
        copy(liveCrop = liveCrop)

    override fun withFilterStyle(
        blendMode: LayerBlendMode,
        fillStyle: LayerFillStyle,
        effectStyle: LayerEffectStyle
    ) = copy(blendMode = blendMode, fillStyle = fillStyle, effectStyle = effectStyle)
}

@Serializable
@SerialName("text")
data class TextLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Text",
    val text: String = "New Text",
    val fontId: String = "bundled:Roboto.ttf",
    val fontSizeSp: Float = 36f,
    val colorArgb: Long = 0xFFFFFFFF,
    val strokeColorArgb: Long = 0xFF000000,
    val strokeWidth: Float = 0f,
    val glowEnabled: Boolean = false,
    val glowColorArgb: Long = 0xFFFDFF57,
    val glowSpread: Float = 26f,
    val glowSize: Float = 20f,
    val letterSpacing: Float = 0f,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val bgPillEnabled: Boolean = false,
    val bgPillColorArgb: Long = 0xAA161B26,
    val wrapWidthNorm: Float? = null,
    val accent: LayerAccentStyle = LayerAccentStyle(),
    val preset: TextStylePreset = TextStylePreset.NONE,
    override val offsetXNorm: Float = 0f,
    override val offsetYNorm: Float = 0f,
    override val scale: Float = 1f,
    override val stretchX: Float = 1f,
    override val stretchY: Float = 1f,
    override val rotationDeg: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val transform3D: Layer3DTransform = Layer3DTransform(),
    override val cornerPin: CornerPinOffsets = CornerPinOffsets(),
    override val crop: ImageCropRect = ImageCropRect(),
    override val cropShape: ImageCropShape = ImageCropShape.RECTANGLE,
    override val liveCrop: ImageCropRect = ImageCropRect(),
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val fillStyle: LayerFillStyle = LayerFillStyle()
) : EditorLayer {
    override val effectStyle: LayerEffectStyle
        get() = LayerEffectStyle(
            strokeColorArgb = strokeColorArgb,
            strokeWidth = strokeWidth,
            glowEnabled = glowEnabled,
            glowColorArgb = glowColorArgb,
            glowSpread = glowSpread,
            glowSize = glowSize,
            accent = accent,
            preset = preset
        )

    override fun withBaseTransform(
        offsetXNorm: Float,
        offsetYNorm: Float,
        scale: Float,
        stretchX: Float,
        stretchY: Float,
        rotationDeg: Float,
        flipH: Boolean,
        flipV: Boolean,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ) = copy(
        offsetXNorm = offsetXNorm,
        offsetYNorm = offsetYNorm,
        scale = scale,
        stretchX = stretchX,
        stretchY = stretchY,
        rotationDeg = rotationDeg,
        flipH = flipH,
        flipV = flipV,
        opacity = opacity,
        visible = visible,
        locked = locked
    )

    override fun withExtraTransforms(
        transform3D: Layer3DTransform,
        cornerPin: CornerPinOffsets
    ) = copy(transform3D = transform3D, cornerPin = cornerPin)

    override fun withUniversalCrop(crop: ImageCropRect, cropShape: ImageCropShape) =
        copy(crop = crop, cropShape = cropShape)

    override fun withLiveCrop(liveCrop: ImageCropRect) =
        copy(liveCrop = liveCrop)

    override fun withFilterStyle(
        blendMode: LayerBlendMode,
        fillStyle: LayerFillStyle,
        effectStyle: LayerEffectStyle
    ) = copy(
        blendMode = blendMode,
        fillStyle = fillStyle,
        strokeColorArgb = effectStyle.strokeColorArgb,
        strokeWidth = effectStyle.strokeWidth,
        glowEnabled = effectStyle.glowEnabled,
        glowColorArgb = effectStyle.glowColorArgb,
        glowSpread = effectStyle.glowSpread,
        glowSize = effectStyle.glowSize,
        accent = effectStyle.accent,
        preset = effectStyle.preset
    )

    fun withTextWrapWidth(wrapWidthNorm: Float?): TextLayer = copy(wrapWidthNorm = wrapWidthNorm)
}

@Serializable
@SerialName("group")
data class GroupLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Group",
    val children: List<EditorLayer> = emptyList(),
    val isExpanded: Boolean = false,
    override val offsetXNorm: Float = 0f,
    override val offsetYNorm: Float = 0f,
    override val scale: Float = 1f,
    override val stretchX: Float = 1f,
    override val stretchY: Float = 1f,
    override val rotationDeg: Float = 0f,
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    override val transform3D: Layer3DTransform = Layer3DTransform(),
    override val cornerPin: CornerPinOffsets = CornerPinOffsets(),
    override val crop: ImageCropRect = ImageCropRect(),
    override val cropShape: ImageCropShape = ImageCropShape.RECTANGLE,
    override val liveCrop: ImageCropRect = ImageCropRect(),
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val fillStyle: LayerFillStyle = LayerFillStyle(),
    override val effectStyle: LayerEffectStyle = LayerEffectStyle()
) : EditorLayer {
    override fun withBaseTransform(
        offsetXNorm: Float,
        offsetYNorm: Float,
        scale: Float,
        stretchX: Float,
        stretchY: Float,
        rotationDeg: Float,
        flipH: Boolean,
        flipV: Boolean,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ) = copy(
        offsetXNorm = offsetXNorm,
        offsetYNorm = offsetYNorm,
        scale = scale,
        stretchX = stretchX,
        stretchY = stretchY,
        rotationDeg = rotationDeg,
        flipH = flipH,
        flipV = flipV,
        opacity = opacity,
        visible = visible,
        locked = locked
    )

    override fun withExtraTransforms(
        transform3D: Layer3DTransform,
        cornerPin: CornerPinOffsets
    ) = copy(transform3D = transform3D, cornerPin = cornerPin)

    override fun withUniversalCrop(crop: ImageCropRect, cropShape: ImageCropShape) =
        copy(crop = crop, cropShape = cropShape)

    override fun withLiveCrop(liveCrop: ImageCropRect) =
        copy(liveCrop = liveCrop)

    override fun withFilterStyle(
        blendMode: LayerBlendMode,
        fillStyle: LayerFillStyle,
        effectStyle: LayerEffectStyle
    ) = copy(blendMode = blendMode, fillStyle = fillStyle, effectStyle = effectStyle)
}

enum class ExportImageFormat(val label: String, val ext: String, val mimeType: String) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg")
}

enum class ExportResolutionPreset(val label: String) {
    RES_4K("Default"),
    RES_2K("2K"),
    CUSTOM("Custom")
}

@Serializable
data class ProjectDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Project",
    val canvas: CanvasDimensions = CanvasDimensions.SQUARE_1_1,
    val background: BackgroundConfig = BackgroundConfig(),
    val layers: List<EditorLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val selectionOrder: List<String> = emptyList(),
    val emojiSourceMode: EmojiSourceMode = EmojiSourceMode.SYSTEM,
    val appEmojiFontId: String? = null
) {
    val effectiveSelectionOrder: List<String>
        get() = if (selectionOrder.isNotEmpty()) selectionOrder else listOfNotNull(selectedLayerId)
}

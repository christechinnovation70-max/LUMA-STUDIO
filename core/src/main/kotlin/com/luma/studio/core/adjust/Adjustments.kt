package com.luma.studio.core.adjust

import kotlin.math.abs

/** The nine live adjustment sliders exposed by the editor. */
enum class AdjustmentType(val key: String, val label: String) {
    EXPOSURE("exposure", "Exposure"),
    BRIGHTNESS("brightness", "Brightness"),
    CONTRAST("contrast", "Contrast"),
    HIGHLIGHTS("highlights", "Highlights"),
    SHADOWS("shadows", "Shadows"),
    SATURATION("saturation", "Saturation"),
    WARMTH("warmth", "Warmth"),
    TINT("tint", "Tint"),
    SHARPNESS("sharpness", "Sharpness");

    companion object {
        fun fromKey(key: String): AdjustmentType? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Immutable snapshot of every pixel-level adjustment.
 *
 * Every slider is normalised to `[-1, 1]`; 0 means "no change". A value of 0
 * for all sliders plus [DEFAULT_FILTER_ID] is the identity edit and renders the
 * source image unchanged. Instances are cheap value objects and are compared
 * structurally, which is what makes undo/redo and change detection trivial.
 */
data class Adjustments(
    val exposure: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
    val filterId: String = DEFAULT_FILTER_ID,
) {

    /** Slider lookup used by the UI so it never needs a `when` per control. */
    operator fun get(type: AdjustmentType): Float = when (type) {
        AdjustmentType.EXPOSURE -> exposure
        AdjustmentType.BRIGHTNESS -> brightness
        AdjustmentType.CONTRAST -> contrast
        AdjustmentType.HIGHLIGHTS -> highlights
        AdjustmentType.SHADOWS -> shadows
        AdjustmentType.SATURATION -> saturation
        AdjustmentType.WARMTH -> warmth
        AdjustmentType.TINT -> tint
        AdjustmentType.SHARPNESS -> sharpness
    }

    /** Returns a copy with a single slider replaced (the slider is clamped). */
    fun with(type: AdjustmentType, value: Float): Adjustments = when (type) {
        AdjustmentType.EXPOSURE -> copy(exposure = clamp(value))
        AdjustmentType.BRIGHTNESS -> copy(brightness = clamp(value))
        AdjustmentType.CONTRAST -> copy(contrast = clamp(value))
        AdjustmentType.HIGHLIGHTS -> copy(highlights = clamp(value))
        AdjustmentType.SHADOWS -> copy(shadows = clamp(value))
        AdjustmentType.SATURATION -> copy(saturation = clamp(value))
        AdjustmentType.WARMTH -> copy(warmth = clamp(value))
        AdjustmentType.TINT -> copy(tint = clamp(value))
        AdjustmentType.SHARPNESS -> copy(sharpness = clamp(value))
    }

    fun withFilter(filterId: String): Adjustments = copy(filterId = filterId)

    /** True when applying these adjustments would not change a single pixel. */
    val isIdentity: Boolean
        get() = exposure == 0f &&
            brightness == 0f &&
            contrast == 0f &&
            highlights == 0f &&
            shadows == 0f &&
            saturation == 0f &&
            warmth == 0f &&
            tint == 0f &&
            sharpness == 0f &&
            filterId == DEFAULT_FILTER_ID

    /** Largest absolute slider value; handy for "has edits" checks and tests. */
    val magnitude: Float
        get() = maxOf(
            abs(exposure), abs(brightness), abs(contrast), abs(highlights), abs(shadows),
            abs(saturation), abs(warmth), abs(tint), abs(sharpness),
        )

    companion object {
        const val MIN = -1f
        const val MAX = 1f

        /** The id used by the "None" filter. */
        const val DEFAULT_FILTER_ID = "none"

        /** All-neutral adjustments (no filter). */
        val Neutral: Adjustments = Adjustments()

        fun clamp(value: Float): Float = value.coerceIn(MIN, MAX)

        /** All slider keys in display order. */
        val SLIDER_KEYS: List<String> = AdjustmentType.entries.map { it.key }
    }
}

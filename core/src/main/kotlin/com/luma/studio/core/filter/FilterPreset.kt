package com.luma.studio.core.filter

import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.color.ColorMatrix4

/**
 * A photographic look.
 *
 * A preset is *not* a flattened image: it is a small, reversible recipe of
 * tone offsets plus an optional colour grade. Applying a preset never destroys
 * the user's sliders, and picking "None" always returns to the original photo.
 *
 * @param tone  Base tone offsets. These are added to the user's slider values,
 *              so a preset and manual edits compose instead of overwriting.
 * @param matrix Optional extra colour grade applied before the tone offsets.
 */
data class FilterPreset(
    val id: String,
    val name: String,
    val tone: Adjustments = Adjustments.Neutral,
    val matrix: ColorMatrix4? = null,
) {
    val isNone: Boolean get() = id == FilterRepository.NONE_ID

    companion object {
        fun of(
            id: String,
            name: String,
            exposure: Float = 0f,
            brightness: Float = 0f,
            contrast: Float = 0f,
            highlights: Float = 0f,
            shadows: Float = 0f,
            saturation: Float = 0f,
            warmth: Float = 0f,
            tint: Float = 0f,
            matrix: ColorMatrix4? = null,
        ): FilterPreset = FilterPreset(
            id = id,
            name = name,
            tone = Adjustments(
                exposure = Adjustments.clamp(exposure),
                brightness = Adjustments.clamp(brightness),
                contrast = Adjustments.clamp(contrast),
                highlights = Adjustments.clamp(highlights),
                shadows = Adjustments.clamp(shadows),
                saturation = Adjustments.clamp(saturation),
                warmth = Adjustments.clamp(warmth),
                tint = Adjustments.clamp(tint),
            ),
            matrix = matrix,
        )
    }
}

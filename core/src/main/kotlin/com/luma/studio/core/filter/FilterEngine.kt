package com.luma.studio.core.filter

import com.luma.studio.core.adjust.Adjustments

/**
 * Combines a selected filter with the user's manual sliders.
 *
 * The rule is simple and predictable: the preset contributes a base grade, the
 * user's sliders are layered on top, and the result is clamped to the legal
 * slider range. Nothing is ever discarded, which is what keeps the editing
 * non-destructive.
 */
object FilterEngine {

    fun effectiveAdjustments(preset: FilterPreset, user: Adjustments): Adjustments {
        val base = preset.tone
        return Adjustments(
            exposure = Adjustments.clamp(base.exposure + user.exposure),
            brightness = Adjustments.clamp(base.brightness + user.brightness),
            contrast = Adjustments.clamp(base.contrast + user.contrast),
            highlights = Adjustments.clamp(base.highlights + user.highlights),
            shadows = Adjustments.clamp(base.shadows + user.shadows),
            saturation = Adjustments.clamp(base.saturation + user.saturation),
            warmth = Adjustments.clamp(base.warmth + user.warmth),
            tint = Adjustments.clamp(base.tint + user.tint),
            // Sharpness is a user-only control; presets do not touch it.
            sharpness = Adjustments.clamp(user.sharpness),
            filterId = user.filterId,
        )
    }

    /** The extra colour grade of a preset, or `null` when it has none. */
    fun grade(preset: FilterPreset): com.luma.studio.core.color.ColorMatrix4? = preset.matrix
}

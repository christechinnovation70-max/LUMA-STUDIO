package com.luma.studio.core.edit

import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.geometry.Geometry

/**
 * The complete, serialisable description of an edit.
 *
 * [EditState] is a value object. Undo/redo is a stack of these, so a user can
 * always go back to the exact previous look, and the whole recipe can be
 * encoded to a string with [EditRecipeCodec] and reloaded later. Because the
 * original bitmap is never modified, the same recipe can be re-rendered at any
 * resolution.
 */
data class EditState(
    val adjustments: Adjustments = Adjustments.Neutral,
    val geometry: Geometry = Geometry.NONE,
) {
    val isDefault: Boolean get() = adjustments.isIdentity && geometry.isIdentity

    /** True when any pixel or geometry change would be visible. */
    val hasEdits: Boolean get() = !isDefault

    /** Returns a copy with a single slider replaced. */
    fun withAdjustment(type: com.luma.studio.core.adjust.AdjustmentType, value: Float): EditState =
        copy(adjustments = adjustments.with(type, value))

    fun withFilter(filterId: String): EditState = copy(adjustments = adjustments.withFilter(filterId))

    companion object {
        val DEFAULT: EditState = EditState()
    }
}

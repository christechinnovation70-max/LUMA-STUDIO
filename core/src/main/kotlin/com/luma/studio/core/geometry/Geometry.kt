package com.luma.studio.core.geometry

/**
 * Everything that changes an image's geometry rather than its pixels.
 *
 * Geometry is applied in a fixed order by [Transform] so the result is
 * deterministic: crop -> straighten -> rotate -> flip.
 */
data class Geometry(
    val rotation: Rotation = Rotation.NONE,
    /** Counter-clockwise straightening in degrees, nominally -45..45. */
    val straighten: Float = 0f,
    val crop: CropRect = CropRect.FULL,
    val flipHorizontally: Boolean = false,
    val flipVertically: Boolean = false,
) {

    val isIdentity: Boolean
        get() = rotation == Rotation.NONE &&
            straighten == 0f &&
            crop == CropRect.FULL &&
            !flipHorizontally &&
            !flipVertically

    /** True when the crop is smaller than the full frame. */
    val isCropped: Boolean get() = crop.area < 0.999f

    fun withCrop(crop: CropRect): Geometry = copy(crop = crop)

    companion object {
        val NONE: Geometry = Geometry()

        /** Legal straighten range in degrees. */
        const val MAX_STRAIGHTEN = 45f

        fun clampStraighten(degrees: Float): Float = degrees.coerceIn(-MAX_STRAIGHTEN, MAX_STRAIGHTEN)
    }
}

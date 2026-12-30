package com.luma.studio.core.geometry

/**
 * 90-degree rotation steps.
 *
 * Only right angles are modelled: they are lossless (a pure pixel permutation),
 * so rotating never degrades quality or requires interpolation.
 */
enum class Rotation(val degrees: Int) {
    NONE(0),
    RIGHT(90),
    UPSIDE_DOWN(180),
    LEFT(270);

    /** Chains two rotations, normalising the result back into 0..350 degrees. */
    infix fun then(other: Rotation): Rotation = of(degrees + other.degrees)

    fun inverted(): Rotation = of(-degrees)

    val isMultiplier90: Boolean get() = true

    companion object {
        fun of(degrees: Int): Rotation {
            val normalized = ((degrees % 360) + 360) % 360
            return entries.firstOrNull { it.degrees == normalized } ?: NONE
        }
    }
}

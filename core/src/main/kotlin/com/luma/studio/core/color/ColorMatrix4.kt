package com.luma.studio.core.color

/**
 * A 4x5 affine colour matrix, stored with the same row-major layout as
 * [android.graphics.ColorMatrix]:
 *
 * ```
 * [ Rr Rg Rb Ra Roff ]   [ R ]     [ R' ]
 * [ Gr Gg Gb Ga Goff ]   [ G ]     [ G' ]
 * [ Br Bg Bb Ba Boff ] * [ B ]  =  [ B' ]
 * [ Ar Ag Ab Aa Aoff ]   [ A ]     [ A' ]
 *                         [ 1 ]
 * ```
 *
 * Keeping the layout identical to the platform type means the Android renderer
 * can hand the matrix straight to the GPU/RenderScript-free paint path, and the
 * pure-Kotlin engine can use the exact same math in unit tests.
 */
class ColorMatrix4(val values: FloatArray) {

    init {
        require(values.size == SIZE) { "ColorMatrix4 needs $SIZE values, got ${values.size}" }
    }

    /**
     * Returns a matrix that applies [other] first and then this matrix:
     * `result * p == this * (other * p)`.
     */
    operator fun times(other: ColorMatrix4): ColorMatrix4 {
        val a = toHomogeneous(values)
        val b = toHomogeneous(other.values)
        val out = Array(5) { FloatArray(5) }
        for (row in 0 until 5) {
            for (col in 0 until 5) {
                var sum = 0f
                for (k in 0 until 5) sum += a[row][k] * b[k][col]
                out[row][col] = sum
            }
        }
        return ColorMatrix4(fromHomogeneous(out))
    }

    /** Applies the matrix to a normalised (0..255) colour. */
    fun apply(r: Float, g: Float, b: Float, a: Float = 255f): FloatArray {
        val v = values
        return floatArrayOf(
            v[0] * r + v[1] * g + v[2] * b + v[3] * a + v[4],
            v[5] * r + v[6] * g + v[7] * b + v[8] * a + v[9],
            v[10] * r + v[11] * g + v[12] * b + v[13] * a + v[14],
            v[15] * r + v[16] * g + v[17] * b + v[18] * a + v[19],
        )
    }

    override fun equals(other: Any?): Boolean =
        other is ColorMatrix4 && values.contentEquals(other.values)

    override fun hashCode(): Int = values.contentHashCode()

    override fun toString(): String = values.joinToString(prefix = "[", postfix = "]") { "%.3f".format(it) }

    companion object {
        const val SIZE = 20

        val IDENTITY: ColorMatrix4 = ColorMatrix4(
            floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )

        /**
         * Saturation matrix. [scale] is a multiplier where 1 keeps saturation,
         * 0 is greyscale and >1 boosts it.
         */
        fun saturation(scale: Float): ColorMatrix4 {
            val s = scale.coerceAtLeast(0f)
            val r = 0.213f + 0.787f * s
            val g = 0.715f - 0.715f * s
            val b = 0.072f - 0.072f * s
            return ColorMatrix4(
                floatArrayOf(
                    r, g, b, 0f, 0f,
                    0.213f - 0.213f * s, 0.715f + 0.285f * s, 0.072f - 0.072f * s, 0f, 0f,
                    0.213f - 0.213f * s, 0.715f - 0.715f * s, 0.072f + 0.928f * s, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }

        /**
         * Warm/cool grade. Positive [warmth] pushes red up and blue down
         * (golden hour), negative does the opposite.
         */
        fun warmth(warmth: Float): ColorMatrix4 {
            val w = warmth.coerceIn(-1f, 1f)
            return ColorMatrix4(
                floatArrayOf(
                    1f + 0.06f * w, 0f, 0f, 0f, 22f * w,
                    0f, 1f + 0.015f * w, 0f, 0f, 0f,
                    0f, 0f, 1f - 0.06f * w, 0f, -22f * w,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }

        /**
         * Green/magenta tint. Positive [tint] adds magenta (less green),
         * negative adds green.
         */
        fun tint(tint: Float): ColorMatrix4 {
            val t = tint.coerceIn(-1f, 1f)
            return ColorMatrix4(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 8f * t,
                    0f, 1f, 0f, 0f, -20f * t,
                    0f, 0f, 1f, 0f, 8f * t,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }

        private fun toHomogeneous(m: FloatArray): Array<FloatArray> = arrayOf(
            floatArrayOf(m[0], m[1], m[2], m[3], m[4]),
            floatArrayOf(m[5], m[6], m[7], m[8], m[9]),
            floatArrayOf(m[10], m[11], m[12], m[13], m[14]),
            floatArrayOf(m[15], m[16], m[17], m[18], m[19]),
            floatArrayOf(0f, 0f, 0f, 0f, 1f),
        )

        private fun fromHomogeneous(m: Array<FloatArray>): FloatArray = floatArrayOf(
            m[0][0], m[0][1], m[0][2], m[0][3], m[0][4],
            m[1][0], m[1][1], m[1][2], m[1][3], m[1][4],
            m[2][0], m[2][1], m[2][2], m[2][3], m[2][4],
            m[3][0], m[3][1], m[3][2], m[3][3], m[3][4],
        )
    }
}

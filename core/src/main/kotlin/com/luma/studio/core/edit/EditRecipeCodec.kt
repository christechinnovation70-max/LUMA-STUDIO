package com.luma.studio.core.edit

import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.geometry.CropRect
import com.luma.studio.core.geometry.Geometry
import com.luma.studio.core.geometry.Rotation

/**
 * Text codec for [EditState].
 *
 * The recipe is the "non-destructive" part of the editor: it is tiny, human
 * readable, and can be stored next to an exported JPEG so the exact look can be
 * recreated later without ever touching the original photo.
 *
 * Format (one `key=value` per line, first line is the magic marker):
 * ```
 * LUMA1
 * filter=vivid
 * exposure=0.5000
 * ...
 * rotation=RIGHT
 * crop=0.0000,0.0000,1.0000,1.0000
 * ```
 */
object EditRecipeCodec {

    private const val MAGIC = "LUMA1"
    private const val SEPARATOR = ","
    private const val DECIMALS = 4

    fun encode(state: EditState): String {
        val a = state.adjustments
        val g = state.geometry
        return buildString {
            appendLine(MAGIC)
            appendLine("filter=${a.filterId}")
            appendLine("exposure=${format(a.exposure)}")
            appendLine("brightness=${format(a.brightness)}")
            appendLine("contrast=${format(a.contrast)}")
            appendLine("highlights=${format(a.highlights)}")
            appendLine("shadows=${format(a.shadows)}")
            appendLine("saturation=${format(a.saturation)}")
            appendLine("warmth=${format(a.warmth)}")
            appendLine("tint=${format(a.tint)}")
            appendLine("sharpness=${format(a.sharpness)}")
            appendLine("rotation=${g.rotation.name}")
            appendLine("straighten=${format(g.straighten)}")
            appendLine("flipH=${g.flipHorizontally}")
            appendLine("flipV=${g.flipVertically}")
            appendLine(
                "crop=${format(g.crop.left)}$SEPARATOR${format(g.crop.top)}$SEPARATOR" +
                    "${format(g.crop.right)}$SEPARATOR${format(g.crop.bottom)}",
            )
        }.trimEnd() + "\n"
    }

    fun decode(text: String): Result<EditState> = runCatching {
        val lines = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        require(lines.firstOrNull() == MAGIC) { "Not a Luma recipe (missing $MAGIC header)" }

        val fields = HashMap<String, String>(lines.size)
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf('=')
            require(idx > 0) { "Malformed line: ${lines[i]}" }
            fields[lines[i].substring(0, idx)] = lines[i].substring(idx + 1)
        }

        fun float(key: String, default: Float): Float =
            fields[key]?.toFloatOrNull() ?: default

        val adjustments = Adjustments(
            exposure = float("exposure", 0f),
            brightness = float("brightness", 0f),
            contrast = float("contrast", 0f),
            highlights = float("highlights", 0f),
            shadows = float("shadows", 0f),
            saturation = float("saturation", 0f),
            warmth = float("warmth", 0f),
            tint = float("tint", 0f),
            sharpness = float("sharpness", 0f),
            filterId = fields["filter"] ?: Adjustments.DEFAULT_FILTER_ID,
        )

        val crop = fields["crop"]?.let { parseCrop(it) } ?: CropRect.FULL
        val rotation = fields["rotation"]?.let { runCatching { Rotation.valueOf(it) }.getOrNull() }
            ?: Rotation.NONE

        EditState(
            adjustments = adjustments,
            geometry = Geometry(
                rotation = rotation,
                straighten = float("straighten", 0f),
                crop = crop,
                flipHorizontally = fields["flipH"]?.toBooleanStrictOrNull() ?: false,
                flipVertically = fields["flipV"]?.toBooleanStrictOrNull() ?: false,
            ),
        )
    }

    private fun parseCrop(value: String): CropRect? {
        val parts = value.split(SEPARATOR)
        if (parts.size != 4) return null
        val nums = parts.map { it.toFloatOrNull() ?: return null }
        return CropRect(nums[0], nums[1], nums[2], nums[3]).normalized().coerced()
    }

    private fun format(value: Float): String = String.format("%.${DECIMALS}f", value)
}

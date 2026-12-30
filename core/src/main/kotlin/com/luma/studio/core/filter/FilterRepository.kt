package com.luma.studio.core.filter

import com.luma.studio.core.adjust.Adjustments

/**
 * Catalogue of built-in looks.
 *
 * The list is ordered the way the filter strip presents it: "None" first, then
 * the colour looks, then the monochrome looks, then the subtle grades.
 */
object FilterRepository {

    const val NONE_ID: String = Adjustments.DEFAULT_FILTER_ID

    val NONE: FilterPreset = FilterPreset(id = NONE_ID, name = "None")

    val ALL: List<FilterPreset> = listOf(
        NONE,
        FilterPreset.of("vivid", "Vivid",
            exposure = 0.06f, contrast = 0.14f, highlights = -0.06f, saturation = 0.28f),
        FilterPreset.of("dramatic", "Dramatic",
            contrast = 0.34f, shadows = -0.32f, highlights = -0.16f, saturation = 0.06f),
        FilterPreset.of("mono", "Mono",
            contrast = 0.10f, saturation = -1f),
        FilterPreset.of("silvertone", "Silvertone",
            brightness = 0.05f, contrast = 0.08f, saturation = -1f),
        FilterPreset.of("noir", "Noir",
            brightness = -0.05f, contrast = 0.42f, saturation = -1f),
        FilterPreset.of("warm", "Warm",
            saturation = 0.06f, warmth = 0.45f),
        FilterPreset.of("cool", "Cool",
            saturation = 0.04f, warmth = -0.45f),
        FilterPreset.of("vivid-warm", "Vivid Warm",
            saturation = 0.30f, warmth = 0.30f),
        FilterPreset.of("vivid-cool", "Vivid Cool",
            saturation = 0.30f, warmth = -0.30f),
        FilterPreset.of("fade", "Fade",
            brightness = 0.08f, contrast = -0.20f, saturation = -0.15f),
        FilterPreset.of("golden", "Golden",
            exposure = 0.05f, saturation = 0.10f, warmth = 0.60f),
        FilterPreset.of("arctic", "Arctic",
            brightness = 0.10f, saturation = -0.10f, warmth = -0.55f),
        FilterPreset.of("mauve", "Mauve",
            contrast = 0.10f, saturation = -0.05f, tint = 0.35f),
        FilterPreset.of("ink", "Ink",
            contrast = 0.50f, saturation = -0.40f, shadows = -0.30f),
    )

    private val byId: Map<String, FilterPreset> = ALL.associateBy { it.id }

    /** Returns the preset for [id], falling back to [NONE] for unknown ids. */
    fun byId(id: String): FilterPreset = byId[id] ?: NONE

    /** True when [id] exists in the catalogue. */
    fun contains(id: String): Boolean = byId.containsKey(id)

    /** Presets without the leading "None", i.e. what the strip shows. */
    val selectable: List<FilterPreset> get() = ALL
}

package com.luma.studio.core.filter

import com.luma.studio.core.adjust.Adjustments
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("FilterRepository / FilterEngine")
class FilterRepositoryTest {

    @Test
    @DisplayName("every preset id is unique")
    fun uniqueIds() {
        val ids = FilterRepository.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "duplicate filter ids: $ids")
    }

    @Test
    @DisplayName("the catalogue starts with None")
    fun noneFirst() {
        assertEquals(FilterRepository.NONE_ID, FilterRepository.ALL.first().id)
    }

    @Test
    @DisplayName("unknown ids resolve to the None preset")
    fun fallback() {
        assertEquals(FilterRepository.NONE, FilterRepository.byId("nope"))
        assertTrue(FilterRepository.contains("mono"))
        assertTrue(!FilterRepository.contains("nope"))
    }

    @Test
    @DisplayName("the None preset contributes no tone")
    fun noneIsNeutral() {
        val effective = FilterEngine.effectiveAdjustments(
            FilterRepository.NONE,
            Adjustments(saturation = 0.4f),
        )
        assertEquals(0f, effective.exposure)
        assertEquals(0.4f, effective.saturation)
    }

    @Test
    @DisplayName("preset tone is added to the user sliders and clamped")
    fun compositionIsClamped() {
        val vivid = FilterRepository.byId("vivid")
        val effective = FilterEngine.effectiveAdjustments(vivid, Adjustments(saturation = 0.9f))
        assertEquals(Adjustments.clamp(vivid.tone.saturation + 0.9f), effective.saturation)
        assertTrue(effective.saturation <= Adjustments.MAX)
    }

    @Test
    @DisplayName("presets never inject sharpness")
    fun sharpnessStaysUserOwned() {
        for (preset in FilterRepository.ALL) {
            val effective = FilterEngine.effectiveAdjustments(preset, Adjustments(sharpness = 0.7f))
            assertEquals(0.7f, effective.sharpness, "preset ${preset.id} changed sharpness")
        }
    }

    @Test
    @DisplayName("the monochrome presets drive saturation to zero")
    fun monoPresetsAreZeroSaturation() {
        for (id in listOf("mono", "silvertone", "noir")) {
            val preset = FilterRepository.byId(id)
            val effective = FilterEngine.effectiveAdjustments(preset, Adjustments.Neutral)
            // A saturation delta of -1 drives the multiplier (1 + s) to zero.
            assertTrue(effective.saturation <= -0.99f, "$id should be fully desaturated")
        }
    }

    @Test
    @DisplayName("every preset has a display name")
    fun namesPresent() {
        for (preset in FilterRepository.ALL) {
            assertNotNull(preset.name)
            assertTrue(preset.name.isNotBlank())
        }
    }
}

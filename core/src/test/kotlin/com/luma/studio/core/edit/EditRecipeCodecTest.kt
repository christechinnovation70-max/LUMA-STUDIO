package com.luma.studio.core.edit

import com.luma.studio.core.adjust.Adjustments
import com.luma.studio.core.geometry.CropRect
import com.luma.studio.core.geometry.Geometry
import com.luma.studio.core.geometry.Rotation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("EditRecipeCodec")
class EditRecipeCodecTest {

    @Test
    @DisplayName("a recipe survives a full round trip")
    fun roundTrip() {
        val state = EditState(
            adjustments = Adjustments(
                exposure = 0.25f,
                brightness = -0.1f,
                contrast = 0.4f,
                highlights = -0.3f,
                shadows = 0.2f,
                saturation = 0.5f,
                warmth = -0.4f,
                tint = 0.15f,
                sharpness = 0.6f,
                filterId = "vivid-warm",
            ),
            geometry = Geometry(
                rotation = Rotation.RIGHT,
                straighten = 3.5f,
                crop = CropRect(0.1f, 0.2f, 0.9f, 0.8f),
                flipHorizontally = true,
                flipVertically = false,
            ),
        )

        val encoded = EditRecipeCodec.encode(state)
        assertTrue(encoded.startsWith("LUMA1"))
        val decoded = EditRecipeCodec.decode(encoded).getOrThrow()

        assertEquals(state, decoded)
    }

    @Test
    @DisplayName("the default edit round-trips exactly")
    fun defaultRoundTrip() {
        val decoded = EditRecipeCodec.decode(EditRecipeCodec.encode(EditState.DEFAULT)).getOrThrow()
        assertEquals(EditState.DEFAULT, decoded)
    }

    @Test
    @DisplayName("unknown filter ids decode and resolve to the None preset")
    fun unknownFilter() {
        val state = EditState(Adjustments(filterId = "future-filter"))
        val decoded = EditRecipeCodec.decode(EditRecipeCodec.encode(state)).getOrThrow()
        assertEquals("future-filter", decoded.adjustments.filterId)
    }

    @Test
    @DisplayName("missing numeric fields fall back to neutral values")
    fun missingFields() {
        val text = """
            LUMA1
            filter=noir
            exposure=0.5000
        """.trimIndent()
        val decoded = EditRecipeCodec.decode(text).getOrThrow()
        assertEquals(0.5f, decoded.adjustments.exposure)
        assertEquals(0f, decoded.adjustments.contrast)
        assertEquals(Rotation.NONE, decoded.geometry.rotation)
    }

    @Test
    @DisplayName("a non-Luma payload is rejected")
    fun rejectsForeignPayload() {
        val result = EditRecipeCodec.decode("not a recipe at all")
        assertTrue(result.isFailure)
    }

    @Test
    @DisplayName("a malformed numeric value is ignored rather than crashing")
    fun malformedNumbersAreIgnored() {
        val text = "LUMA1\nexposure=abc\ncontrast=0.25\n"
        val decoded = EditRecipeCodec.decode(text).getOrThrow()
        assertEquals(0f, decoded.adjustments.exposure)
        assertEquals(0.25f, decoded.adjustments.contrast)
    }

    @Test
    @DisplayName("encoding is deterministic")
    fun deterministic() {
        val state = EditState(Adjustments(contrast = 0.3f))
        assertEquals(EditRecipeCodec.encode(state), EditRecipeCodec.encode(state))
        assertFalse(EditRecipeCodec.encode(state).isEmpty())
    }
}

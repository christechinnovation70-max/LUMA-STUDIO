package com.luma.studio.core.adjust

import com.luma.studio.core.TestImages
import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.edit.EditState
import com.luma.studio.core.filter.FilterRepository
import com.luma.studio.core.image.GaussianBlur
import com.luma.studio.core.image.PixelImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("AdjustmentPipeline")
class AdjustmentPipelineTest {

    @Test
    @DisplayName("a default edit is bit-exact")
    fun identityIsExact() {
        val source = TestImages.ramp(16, 4)
        val rendered = AdjustmentPipeline.render(source, EditState.DEFAULT)
        assertEquals(source, rendered)
    }

    @Test
    @DisplayName("exposure raises the mean luminance")
    fun exposure() {
        val source = TestImages.grey(128)
        val up = AdjustmentPipeline.render(source, EditState(Adjustments(exposure = 0.5f)))
        assertTrue(TestImages.meanLuma(up) > TestImages.meanLuma(source) + 10f)

        val down = AdjustmentPipeline.render(source, EditState(Adjustments(exposure = -0.5f)))
        assertTrue(TestImages.meanLuma(down) < TestImages.meanLuma(source) - 10f)
    }

    @Test
    @DisplayName("brightness raises and lowers the mean luminance")
    fun brightness() {
        val source = TestImages.grey(128)
        val up = AdjustmentPipeline.render(source, EditState(Adjustments(brightness = 0.5f)))
        val down = AdjustmentPipeline.render(source, EditState(Adjustments(brightness = -0.5f)))
        assertTrue(TestImages.meanLuma(up) > 128f)
        assertTrue(TestImages.meanLuma(down) < 128f)
    }

    @Test
    @DisplayName("contrast widens the spread of a ramp")
    fun contrast() {
        val source = TestImages.ramp(16, 2)
        val rendered = AdjustmentPipeline.render(source, EditState(Adjustments(contrast = 1f)))
        val spread = ColorMath.luminance(
            ColorMath.red(rendered.pixels.last()),
            ColorMath.green(rendered.pixels.last()),
            ColorMath.blue(rendered.pixels.last()),
        ) - ColorMath.luminance(
            ColorMath.red(rendered.pixels.first()),
            ColorMath.green(rendered.pixels.first()),
            ColorMath.blue(rendered.pixels.first()),
        )
        assertTrue(spread > 200f, "full contrast should push the ramp to black/white, spread was $spread")
    }

    @Test
    @DisplayName("negative highlights recover a clipped white")
    fun highlights() {
        val white = TestImages.grey(255)
        val recovered = AdjustmentPipeline.render(white, EditState(Adjustments(highlights = -1f)))
        val luma = TestImages.meanLuma(recovered)
        assertTrue(luma < 160f, "highlights -1 should pull white down substantially, was $luma")

        val black = TestImages.grey(0)
        val blackRendered = AdjustmentPipeline.render(black, EditState(Adjustments(highlights = -1f)))
        assertEquals(0f, TestImages.meanLuma(blackRendered), 1f, "highlights must not affect black")
    }

    @Test
    @DisplayName("positive shadows lift a crushed black")
    fun shadows() {
        val black = TestImages.grey(0)
        val lifted = AdjustmentPipeline.render(black, EditState(Adjustments(shadows = 1f)))
        val luma = TestImages.meanLuma(lifted)
        assertTrue(luma > 90f, "shadows +1 should lift black, was $luma")

        val white = TestImages.grey(255)
        val whiteRendered = AdjustmentPipeline.render(white, EditState(Adjustments(shadows = 1f)))
        assertEquals(255f, TestImages.meanLuma(whiteRendered), 1f, "shadows must not affect white")
    }

    @Test
    @DisplayName("saturation leaves grey untouched and intensifies colour")
    fun saturation() {
        val grey = TestImages.grey(128)
        val greyRendered = AdjustmentPipeline.render(grey, EditState(Adjustments(saturation = 1f)))
        assertEquals(128f, TestImages.meanLuma(greyRendered), 1f, "grey must stay grey")

        val red = TestImages.pixel(200, 40, 40)
        val boosted = AdjustmentPipeline.render(red, EditState(Adjustments(saturation = 1f)))
        val redness = TestImages.meanRed(boosted) - TestImages.meanBlue(boosted)
        assertTrue(redness > 150f, "saturation should increase the red/blue gap, was $redness")
    }

    @Test
    @DisplayName("warmth pushes red up and blue down")
    fun warmth() {
        val grey = TestImages.grey(128)
        val warm = AdjustmentPipeline.render(grey, EditState(Adjustments(warmth = 1f)))
        assertTrue(TestImages.meanRed(warm) > 140f, "red should rise, was ${TestImages.meanRed(warm)}")
        assertTrue(TestImages.meanBlue(warm) < 115f, "blue should fall, was ${TestImages.meanBlue(warm)}")

        val cool = AdjustmentPipeline.render(grey, EditState(Adjustments(warmth = -1f)))
        assertTrue(TestImages.meanBlue(cool) > TestImages.meanRed(cool))
    }

    @Test
    @DisplayName("tint moves the green/magenta axis")
    fun tint() {
        val grey = TestImages.grey(128)
        val magenta = AdjustmentPipeline.render(grey, EditState(Adjustments(tint = 1f)))
        assertTrue(TestImages.meanGreen(magenta) < 110f, "magenta tint should reduce green")
        assertTrue(TestImages.meanRed(magenta) > TestImages.meanGreen(magenta))

        val green = AdjustmentPipeline.render(grey, EditState(Adjustments(tint = -1f)))
        assertTrue(TestImages.meanGreen(green) > TestImages.meanRed(green))
    }

    @Test
    @DisplayName("sharpness leaves flat areas alone but increases edge contrast")
    fun sharpness() {
        val flat = TestImages.grey(128)
        val flatRendered = AdjustmentPipeline.render(flat, EditState(Adjustments(sharpness = 1f)))
        assertEquals(128f, TestImages.meanLuma(flatRendered), 1f, "flat grey must stay flat")

        val edge = TestImages.softEdge(24, 8, transition = 8)
        val sharpened = AdjustmentPipeline.render(edge, EditState(Adjustments(sharpness = 1f)))

        // Compare the strongest horizontal neighbour difference with the source.
        fun maxHorizontalStep(image: PixelImage): Float {
            var max = 0f
            for (y in 0 until image.height) {
                for (x in 1 until image.width) {
                    val a = image.pixels[y * image.width + x - 1]
                    val b = image.pixels[y * image.width + x]
                    val d = kotlin.math.abs(ColorMath.red(a) - ColorMath.red(b)).toFloat()
                    if (d > max) max = d
                }
            }
            return max
        }

        assertTrue(
            maxHorizontalStep(sharpened) > maxHorizontalStep(edge),
            "sharpening should create overshoot at the edge",
        )
    }

    @Test
    @DisplayName("negative sharpness softens the image")
    fun softening() {
        val edge = TestImages.stepEdge(16, 8)
        val softened = AdjustmentPipeline.render(edge, EditState(Adjustments(sharpness = -1f)))
        assertTrue(
            GaussianBlur.meanAbsoluteDifference(edge, softened) > 0.5f,
            "softening should visibly change the edge",
        )
    }

    @Test
    @DisplayName("a monochrome filter removes colour")
    fun filterMono() {
        val red = TestImages.pixel(220, 30, 30)
        val state = EditState(Adjustments(filterId = "mono"))
        val rendered = AdjustmentPipeline.render(red, state)
        val r = TestImages.meanRed(rendered)
        val g = TestImages.meanGreen(rendered)
        val b = TestImages.meanBlue(rendered)
        assertEquals(r, g, 1f, "mono filter should equalise channels")
        assertEquals(g, b, 1f, "mono filter should equalise channels")
    }

    @Test
    @DisplayName("a filter composes with manual sliders instead of replacing them")
    fun filterComposesWithSliders() {
        // A saturated source is required: saturation cannot change a grey pixel.
        val source = TestImages.pixel(200, 60, 60)
        val withFilter = EditState(Adjustments(filterId = "vivid"))
        val withFilterAndSlider = EditState(Adjustments(filterId = "vivid", saturation = 0.5f))

        val a = AdjustmentPipeline.render(source, withFilter)
        val b = AdjustmentPipeline.render(source, withFilterAndSlider)
        assertTrue(a != b, "adding a slider on top of a filter should change the result")
    }

    @Test
    @DisplayName("an unknown filter id falls back to no filter")
    fun unknownFilterFallsBack() {
        val source = TestImages.grey(128)
        val unknown = AdjustmentPipeline.render(source, EditState(Adjustments(filterId = "does-not-exist")))
        val none = AdjustmentPipeline.render(source, EditState(Adjustments(filterId = FilterRepository.NONE_ID)))
        assertEquals(none, unknown)
    }

    @Test
    @DisplayName("alpha is preserved through the whole pipeline")
    fun alphaPreserved() {
        val source = PixelImage.solid(3, 3, ColorMath.argb(128, 200, 100, 50))
        val rendered = AdjustmentPipeline.render(source, EditState(Adjustments(contrast = 0.5f)))
        for (i in rendered.pixels.indices) {
            assertEquals(128, ColorMath.alpha(rendered.pixels[i]))
        }
    }
}

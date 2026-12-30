package com.luma.studio.core.geometry

import com.luma.studio.core.color.ColorMath
import com.luma.studio.core.image.PixelImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Transform geometry")
class TransformTest {

    @Test
    @DisplayName("a default geometry returns the image unchanged")
    fun identity() {
        val source = PixelImage.solid(4, 4, ColorMath.argb(255, 10, 20, 30))
        val out = Transform.apply(source, Geometry.NONE)
        assertEquals(source, out)
        assertTrue(out !== source, "render must not alias the source buffer")
    }

    @Test
    @DisplayName("crop honours normalised coordinates")
    fun crop() {
        // 8x8 ramp so each column has a known value.
        val source = PixelImage.create(8, 8)
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                source.pixels[y * 8 + x] = ColorMath.argb(255, x * 30, 0, 0)
            }
        }

        val cropped = Transform.crop(source, CropRect(0.25f, 0f, 0.75f, 1f))
        assertEquals(4, cropped.width)
        assertEquals(8, cropped.height)
        assertEquals(ColorMath.red(source.pixels[2]), ColorMath.red(cropped.pixels[0]))
        assertEquals(ColorMath.red(source.pixels[5]), ColorMath.red(cropped.pixels[3]))
    }

    @Test
    @DisplayName("a crop that covers the whole frame is a no-op")
    fun fullCropIsNoOp() {
        val source = PixelImage.solid(5, 5, 0xFF112233.toInt())
        val out = Transform.crop(source, CropRect.FULL)
        assertEquals(source, out)
    }

    @Test
    @DisplayName("rotation by 90 degrees swaps dimensions and moves pixels correctly")
    fun rotateRight() {
        // 2x3 image: (0,0)=red, (1,2)=blue
        val source = PixelImage.create(2, 3)
        source.pixels[0] = ColorMath.argb(255, 255, 0, 0)
        source.pixels[2 * 3 - 1] = ColorMath.argb(255, 0, 0, 255)

        val out = Transform.rotate(source, Rotation.RIGHT)
        assertEquals(3, out.width)
        assertEquals(2, out.height)
        // old (0,0) -> new (2,0)
        assertEquals(255, ColorMath.red(out.pixels[0 * 3 + 2]))
        // old (1,2) -> new (0,1)
        assertEquals(255, ColorMath.blue(out.pixels[1 * 3 + 0]))
    }

    @Test
    @DisplayName("four quarter turns return the original image")
    fun rotateCycle() {
        val source = PixelImage.create(3, 5)
        for (i in source.pixels.indices) {
            source.pixels[i] = ColorMath.argb(255, i % 256, (i * 3) % 256, (i * 7) % 256)
        }
        var rotated = source
        repeat(4) { rotated = Transform.rotate(rotated, Rotation.RIGHT) }
        assertEquals(source, rotated)
    }

    @Test
    @DisplayName("rotation by 180 degrees inverts both axes")
    fun rotateUpsideDown() {
        val source = PixelImage.create(2, 2)
        source.pixels[0] = ColorMath.argb(255, 255, 0, 0)
        source.pixels[3] = ColorMath.argb(255, 0, 0, 255)
        val out = Transform.rotate(source, Rotation.UPSIDE_DOWN)
        assertEquals(255, ColorMath.red(out.pixels[3]))
        assertEquals(255, ColorMath.blue(out.pixels[0]))
    }

    @Test
    @DisplayName("straighten by zero degrees is a no-op")
    fun straightenZero() {
        val source = PixelImage.solid(7, 5, 0xFF808080.toInt())
        val out = Transform.straighten(source, 0f)
        assertEquals(source, out)
    }

    @Test
    @DisplayName("straighten expands the canvas to fit the rotated image")
    fun straightenExpandsCanvas() {
        val source = PixelImage.solid(10, 10, 0xFFFFFFFF.toInt())
        val out = Transform.straighten(source, 45f)
        val expected = kotlin.math.round(kotlin.math.sqrt(2.0) * 10).toInt()
        assertEquals(expected, out.width)
        assertEquals(expected, out.height)
    }

    @Test
    @DisplayName("straighten keeps a solid colour solid")
    fun straightenPreservesFlatColour() {
        val source = PixelImage.solid(8, 6, ColorMath.argb(255, 90, 140, 200))
        val out = Transform.straighten(source, 12f)
        // Interior pixels must keep the original colour exactly.
        val center = out.pixels[(out.height / 2) * out.width + (out.width / 2)]
        assertEquals(90, ColorMath.red(center))
        assertEquals(140, ColorMath.green(center))
        assertEquals(200, ColorMath.blue(center))
    }

    @Test
    @DisplayName("straighten marks areas outside the source as transparent")
    fun straightenTransparentCorners() {
        val source = PixelImage.solid(6, 6, 0xFFFFFFFF.toInt())
        val out = Transform.straighten(source, 30f)
        assertEquals(0, ColorMath.alpha(out.pixels[0]), "corner should be empty")
    }

    @Test
    @DisplayName("flips mirror the requested axes")
    fun flip() {
        val source = PixelImage.create(2, 1)
        source.pixels[0] = ColorMath.argb(255, 255, 0, 0)
        source.pixels[1] = ColorMath.argb(255, 0, 0, 255)

        val horizontal = Transform.flip(source, horizontal = true, vertical = false)
        assertEquals(255, ColorMath.red(horizontal.pixels[1]))
        assertEquals(255, ColorMath.blue(horizontal.pixels[0]))

        val vertical = Transform.flip(source, horizontal = false, vertical = true)
        assertEquals(source, vertical, "vertical flip of a 1px-tall image is a no-op")
    }

    @Test
    @DisplayName("geometry applies crop before rotation")
    fun orderIsCropThenRotate() {
        val source = PixelImage.create(8, 4)
        for (y in 0 until 4) {
            for (x in 0 until 8) {
                source.pixels[y * 8 + x] = ColorMath.argb(255, x * 20, y * 20, 0)
            }
        }
        val geometry = Geometry(rotation = Rotation.RIGHT, crop = CropRect(0f, 0f, 1f, 0.5f))
        val out = Transform.apply(source, geometry)
        // Crop to 8x2 then rotate -> 2x8.
        assertEquals(2, out.width)
        assertEquals(8, out.height)
    }

    @Test
    @DisplayName("Rotation.of normalises arbitrary degrees")
    fun rotationNormalisation() {
        assertEquals(Rotation.NONE, Rotation.of(360))
        assertEquals(Rotation.RIGHT, Rotation.of(450))
        assertEquals(Rotation.LEFT, Rotation.of(-90))
        assertEquals(Rotation.UPSIDE_DOWN, Rotation.of(540))
        assertEquals(Rotation.NONE, Rotation.RIGHT then Rotation.of(270))
        assertEquals(Rotation.NONE, Rotation.RIGHT then Rotation.LEFT)
        assertEquals(Rotation.UPSIDE_DOWN, Rotation.RIGHT then Rotation.RIGHT)
    }

    @Test
    @DisplayName("CropRect.normalized fixes inverted edges and clamps to the unit square")
    fun cropRectHelpers() {
        val rect = CropRect(0.9f, 0.8f, 0.1f, 0.2f).normalized().coerced()
        assertEquals(0.1f, rect.left, 1e-6f)
        assertEquals(0.2f, rect.top, 1e-6f)
        assertEquals(0.9f, rect.right, 1e-6f)
        assertEquals(0.8f, rect.bottom, 1e-6f)
        assertTrue(rect.isValid)
    }
}

package com.explorermap.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MapColorMathTest {

    // Vanilla's grass, foliage and water colors on maps, and the four shades vanilla draws each in.
    private static final int GRASS = 0x7FB238, FOLIAGE = 0x007C00, WATER = 0x4040FF;
    private static final int[] SHADES = {180, 220, 255, 135};

    /** Vanilla's own formula for a shaded map color. */
    private static int vanillaShaded(int rgb, int shade) {
        int r = ((rgb >> 16) & 0xFF) * shade / 255;
        int g = ((rgb >> 8) & 0xFF) * shade / 255;
        int b = (rgb & 0xFF) * shade / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Test
    void everyShadeOfAMapColorIsRecognisedWithItsMultiplier() {
        for (int base : new int[] {GRASS, FOLIAGE, WATER}) {
            for (int shade : SHADES) {
                assertEquals(shade, MapColorMath.shadeOf(vanillaShaded(base, shade), base),
                        Integer.toHexString(base) + " at " + shade);
            }
        }
    }

    @Test
    void anotherColorIsNotMistakenForIt() {
        assertEquals(-1, MapColorMath.shadeOf(vanillaShaded(0xA7A7A7, 220), GRASS)); // stone
        assertEquals(-1, MapColorMath.shadeOf(vanillaShaded(WATER, 220), GRASS));
        assertEquals(-1, MapColorMath.shadeOf(0xFF000000, GRASS));
    }

    @Test
    void theAlphaOfThePixelDoesNotMatter() {
        assertEquals(220, MapColorMath.shadeOf(vanillaShaded(GRASS, 220) & 0x00FFFFFF, GRASS));
    }

    @Test
    void applyingAShadeIsWhatVanillaDoes() {
        for (int shade : SHADES) {
            assertEquals(vanillaShaded(0x336699, shade), MapColorMath.applyShade(0x336699, shade));
        }
    }

    @Test
    void aBiomeColorTakesOverTheShadeOfTheMapColorItReplaces() {
        // A swamp's murky green where the map showed grass in its dark shade comes out dark too.
        int shade = MapColorMath.shadeOf(vanillaShaded(GRASS, 135), GRASS);
        assertEquals(vanillaShaded(0x6A7039, 135), MapColorMath.applyShade(0x6A7039, shade));
    }

    @Test
    void blendingMovesTowardTheColorByTheAmount() {
        int from = 0xFF000000 | 100 << 16 | 100 << 8 | 100;
        assertEquals(from, MapColorMath.blend(from, 0xFFFFFF, 0f));
        assertEquals(0xFFFFFFFF, MapColorMath.blend(from, 0xFFFFFF, 1f));
        assertEquals(0xFF000000 | 128 << 16 | 128 << 8 | 128, MapColorMath.blend(from, 0xFFFFFF, 0.18f));
    }

    @Test
    void blendingClampsTheAmount() {
        assertEquals(0xFFFFFFFF, MapColorMath.blend(0xFF000000, 0xFFFFFF, 7f));
        assertEquals(0xFF000000, MapColorMath.blend(0xFF000000, 0xFFFFFF, -3f));
    }
}

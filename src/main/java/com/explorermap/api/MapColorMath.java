package com.explorermap.api;

/**
 * Arithmetic on map colors, which vanilla draws in four shades of each base color. Colors are ARGB, as the map
 * renderer has them. Plain Java, so it is unit tested.
 */
final class MapColorMath {

    // The brightness multipliers (out of 255) vanilla shades a map color with.
    private static final int[] SHADES = {180, 220, 255, 135};

    private MapColorMath() {}

    /**
     * Which shade of the base color (RGB) this pixel is, as the multiplier that makes it, or -1 if it is not that
     * color in any shade. Vanilla's shade of a channel is {@code channel * shade / 255}, rounded down.
     */
    static int shadeOf(int argb, int baseRgb) {
        for (int shade : SHADES) {
            if (((argb >> 16) & 0xFF) == channel(baseRgb >> 16, shade)
                    && ((argb >> 8) & 0xFF) == channel(baseRgb >> 8, shade)
                    && (argb & 0xFF) == channel(baseRgb, shade)) {
                return shade;
            }
        }
        return -1;
    }

    /** An (opaque) color in the given shade, the way vanilla shades a map color. */
    static int applyShade(int rgb, int shade) {
        return 0xFF000000 | channel(rgb >> 16, shade) << 16 | channel(rgb >> 8, shade) << 8 | channel(rgb, shade);
    }

    /** The map color moved toward {@code toRgb} by {@code amount} (0 leaves it as it is, 1 replaces it). */
    static int blend(int fromArgb, int toRgb, float amount) {
        float a = Math.max(0f, Math.min(1f, amount));
        int r = mix((fromArgb >> 16) & 0xFF, (toRgb >> 16) & 0xFF, a);
        int g = mix((fromArgb >> 8) & 0xFF, (toRgb >> 8) & 0xFF, a);
        int b = mix(fromArgb & 0xFF, toRgb & 0xFF, a);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int channel(int value, int shade) {
        return (value & 0xFF) * shade / 255;
    }

    private static int mix(int from, int to, float amount) {
        return Math.round(from + (to - from) * amount);
    }
}

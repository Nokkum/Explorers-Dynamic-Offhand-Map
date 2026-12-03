package com.explorermap.hud;

/**
 * The color each pixel of one map tile got from the biome colors other mods registered, kept so that a pixel is worked
 * out once and not at every rebuild of the tile. A result is tied to the map color it was worked out from: if vanilla
 * repaints the pixel, it is worked out again. Plain Java, so it is unit tested.
 */
final class BiomeColorCache {

    static final int PIXELS = 128 * 128;

    private final boolean[] resolved = new boolean[PIXELS];
    private final int[] input = new int[PIXELS];
    private final int[] result = new int[PIXELS];

    /** Whether the pixel's result is known for this map color. */
    boolean isCurrent(int index, int mapColor) {
        return resolved[index] && input[index] == mapColor;
    }

    int result(int index) {
        return result[index];
    }

    /** Remembers what the pixel came to for this map color, including when no biome changed it. */
    void store(int index, int mapColor, int resultColor) {
        resolved[index] = true;
        input[index] = mapColor;
        result[index] = resultColor;
    }
}

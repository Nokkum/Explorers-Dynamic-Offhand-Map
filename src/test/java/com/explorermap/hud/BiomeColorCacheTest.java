package com.explorermap.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiomeColorCacheTest {

    @Test
    void aPixelIsUnknownUntilItHasBeenWorkedOut() {
        BiomeColorCache cache = new BiomeColorCache();
        assertFalse(cache.isCurrent(0, 0xFF112233));
        assertFalse(cache.isCurrent(BiomeColorCache.PIXELS - 1, 0));
    }

    @Test
    void aStoredResultIsReusedForTheSameMapColor() {
        BiomeColorCache cache = new BiomeColorCache();
        cache.store(5, 0xFF112233, 0xFF445566);
        assertTrue(cache.isCurrent(5, 0xFF112233));
        assertEquals(0xFF445566, cache.result(5));
    }

    @Test
    void aPixelWhoseMapColorChangedIsWorkedOutAgain() {
        BiomeColorCache cache = new BiomeColorCache();
        cache.store(5, 0xFF112233, 0xFF445566);
        assertFalse(cache.isCurrent(5, 0xFF999999));
    }

    @Test
    void pixelsAreIndependent() {
        BiomeColorCache cache = new BiomeColorCache();
        cache.store(5, 0xFF112233, 0xFF445566);
        assertFalse(cache.isCurrent(6, 0xFF112233));
    }

    @Test
    void noChangeFromABiomeStillCountsAsWorkedOut() {
        // A biome nobody registered a color for leaves the pixel as it was; that is an answer too, and it must not be asked again.
        BiomeColorCache cache = new BiomeColorCache();
        cache.store(9, 0xFF0A0B0C, 0xFF0A0B0C);
        assertTrue(cache.isCurrent(9, 0xFF0A0B0C));
        assertEquals(0xFF0A0B0C, cache.result(9));
    }

    @Test
    void aMapColorOfZeroIsNotMistakenForAnUnknownPixel() {
        // Map color 0 (no color) is a real input; a fresh cache holds zeros, so "known" has to be tracked separately.
        BiomeColorCache cache = new BiomeColorCache();
        assertFalse(cache.isCurrent(3, 0));
        cache.store(3, 0, 0xFF010203);
        assertTrue(cache.isCurrent(3, 0));
    }
}

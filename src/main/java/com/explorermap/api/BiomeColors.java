package com.explorermap.api;

import com.explorermap.api.ExplorerMapApi.BiomeColorProvider;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.level.material.MapColor;

import java.util.OptionalInt;

/**
 * Ready-made {@link BiomeColorProvider}s, so the common cases need no code of their own:
 *
 * <pre>{@code
 * // Every biome of a mod looks the way its own grass, leaves and water are colored:
 * ExplorerMapApi.registerBiomeColorNamespace("mymod", BiomeColors.own());
 *
 * // One biome, a fixed color, tried before anything else:
 * ExplorerMapApi.registerBiomeColor(Identifier.fromNamespaceAndPath("mymod", "ash_waste"), 10,
 *         BiomeColors.blend(0x6B6B6B, 0.5f));
 * }</pre>
 *
 * <p>Providers that return empty leave the pixel to the next one, so these can be combined with
 * {@link #firstOf(BiomeColorProvider...)}.
 */
@Environment(EnvType.CLIENT)
public final class BiomeColors {

    private BiomeColors() {}

    /** This color (RGB) wherever the biome applies, whatever the map showed. */
    public static BiomeColorProvider fixed(int rgb) {
        int opaque = 0xFF000000 | rgb;
        return (world, pos, biome, vanilla) -> OptionalInt.of(opaque);
    }

    /** The map's color moved toward this one (RGB) by {@code amount}: 0 changes nothing, 1 replaces it. */
    public static BiomeColorProvider blend(int rgb, float amount) {
        return (world, pos, biome, vanilla) -> OptionalInt.of(MapColorMath.blend(vanilla, rgb, amount));
    }

    /**
     * Where the map shows grass, the biome's own grass color, shaded the way the map shaded the pixel. Stone, sand
     * and everything else that is not grass on the map is left alone.
     */
    public static BiomeColorProvider grass() {
        return (world, pos, biome, vanilla) ->
                recolor(vanilla, MapColor.GRASS.col, biome.value().getGrassColor(pos.getX(), pos.getZ()));
    }

    /** Where the map shows leaves, the biome's own foliage color, shaded the way the map shaded the pixel. */
    public static BiomeColorProvider foliage() {
        return (world, pos, biome, vanilla) -> recolor(vanilla, MapColor.FOLIAGE.col, biome.value().getFoliageColor());
    }

    /** Where the map shows water, the biome's own water color, shaded the way the map shaded the pixel (by depth). */
    public static BiomeColorProvider water() {
        return (world, pos, biome, vanilla) -> recolor(vanilla, MapColor.WATER.col, biome.value().getWaterColor());
    }

    /** The biome's own grass, foliage and water colors together. */
    public static BiomeColorProvider own() {
        return firstOf(grass(), foliage(), water());
    }

    /** Tries the providers in order, and the first that returns a color decides. */
    public static BiomeColorProvider firstOf(BiomeColorProvider... providers) {
        BiomeColorProvider[] chain = providers.clone();
        return (world, pos, biome, vanilla) -> {
            for (BiomeColorProvider provider : chain) {
                OptionalInt color = provider.color(world, pos, biome, vanilla);
                if (color.isPresent()) return color;
            }
            return OptionalInt.empty();
        };
    }

    private static OptionalInt recolor(int vanillaArgb, int mapBaseRgb, int biomeRgb) {
        int shade = MapColorMath.shadeOf(vanillaArgb, mapBaseRgb);
        return shade < 0 ? OptionalInt.empty() : OptionalInt.of(MapColorMath.applyShade(biomeRgb, shade));
    }
}

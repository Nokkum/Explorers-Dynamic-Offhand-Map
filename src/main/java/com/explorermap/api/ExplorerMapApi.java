package com.explorermap.api;

import com.explorermap.registry.ExplorerMapRegistry;
import com.explorermap.registry.PrioritizedRules;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Client-side hooks for other mods: biome colors and waypoint icons. See {@link BiomeColors} for ready-made biome
 * color providers, and {@link ExplorerMapStructureApi} (usable on a server too) for structures.
 */
@Environment(EnvType.CLIENT)
public final class ExplorerMapApi {

    /**
     * Decides the color of a map pixel in a biome, in place of the map's own color for it, or returns empty to leave
     * it to the next provider that applies (and finally to the map's own color).
     *
     * <p>The result is kept for each pixel of a map until that pixel's map color changes, a provider is registered, or
     * {@link #invalidateBiomeColors()} is called, so it should depend only on the arguments (and on settings that
     * call {@code invalidateBiomeColors()} when they change). It is asked only for pixels whose chunk is loaded on the
     * client, since only then is the biome known; other pixels keep their map color until their chunk loads.
     */
    @FunctionalInterface
    public interface BiomeColorProvider {
        OptionalInt color(ClientLevel world, BlockPos samplePos,
                          Holder<Biome> biome, int vanillaColor);
    }

    /** Which biomes a registration applies to. */
    private interface Scope {
        boolean matches(Identifier biomeId, Holder<Biome> biome);
    }

    // Narrower scopes are tried before wider ones of the same priority.
    private static final int NAMESPACE_SPECIFICITY = 0;
    private static final int TAG_SPECIFICITY = 1;
    private static final int EXACT_SPECIFICITY = 2;

    private static final PrioritizedRules<Scope, BiomeColorProvider> BIOME_COLORS = new PrioritizedRules<>();
    private static final AtomicLong GENERATION = new AtomicLong();

    private ExplorerMapApi() {}

    // ---- Biome colors. Every registration adds a provider; for a biome the ones that apply are tried best first
    // ---- (higher priority, then narrower scope, then registered later) until one returns a color. Priority is 0
    // ---- unless given. A mod that wants to override another's colors registers with a higher priority.

    /** For one biome. */
    public static void registerBiomeColor(Identifier biomeId, BiomeColorProvider provider) {
        registerBiomeColor(biomeId, 0, provider);
    }

    public static void registerBiomeColor(Identifier biomeId, int priority, BiomeColorProvider provider) {
        if (biomeId == null) throw new IllegalArgumentException("Biome id is required");
        add((id, biome) -> biomeId.equals(id), EXACT_SPECIFICITY, priority, provider);
    }

    /** For every biome in a biome tag, such as one a mod or a data pack lists its biomes in. */
    public static void registerBiomeColor(TagKey<Biome> tag, BiomeColorProvider provider) {
        registerBiomeColor(tag, 0, provider);
    }

    public static void registerBiomeColor(TagKey<Biome> tag, int priority, BiomeColorProvider provider) {
        if (tag == null) throw new IllegalArgumentException("Biome tag is required");
        add((id, biome) -> biome.is(tag), TAG_SPECIFICITY, priority, provider);
    }

    /** For every biome of a mod (or of vanilla, with {@code "minecraft"}). */
    public static void registerBiomeColorNamespace(String namespace, BiomeColorProvider provider) {
        registerBiomeColorNamespace(namespace, 0, provider);
    }

    public static void registerBiomeColorNamespace(String namespace, int priority, BiomeColorProvider provider) {
        if (namespace == null || namespace.isBlank()) throw new IllegalArgumentException("Namespace is required");
        add((id, biome) -> id != null && namespace.equals(id.getNamespace()), NAMESPACE_SPECIFICITY, priority, provider);
    }

    private static void add(Scope scope, int specificity, int priority, BiomeColorProvider provider) {
        if (provider == null) throw new IllegalArgumentException("Provider is required");
        BIOME_COLORS.add(scope, specificity, priority, provider);
        GENERATION.incrementAndGet();
    }

    public static void registerWaypointIcon(String iconId, Identifier texture) {
        ExplorerMapRegistry.register(iconId, texture);
    }

    /** Makes every map work its biome colors out again, for when what a provider returns has changed. */
    public static void invalidateBiomeColors() {
        GENERATION.incrementAndGet();
    }

    public static long generation() {
        return GENERATION.get();
    }

    public static boolean hasBiomeColors() {
        return !BIOME_COLORS.isEmpty();
    }

    /**
     * For coloring many pixels in a world: the providers that apply to a biome are worked out once per kind of biome
     * and not once per pixel, and biomes none applies to are skipped. Make one for a pass over a map and drop it
     * afterwards.
     */
    public static BiomeSampler sampler(ClientLevel world) {
        return new BiomeSampler(world);
    }

    /** One color at a time. Prefer {@link #sampler(ClientLevel)} when there are many, as there are on a map. */
    public static int colorFor(ClientLevel world, BlockPos samplePos, int vanillaColor) {
        if (BIOME_COLORS.isEmpty()) return vanillaColor;
        return sampler(world).colorFor(samplePos, vanillaColor);
    }

    public static final class BiomeSampler {

        private final ClientLevel world;
        // The providers that apply to each kind of biome, best first. Empty for a biome none applies to.
        private final Map<Biome, List<BiomeColorProvider>> chains = new IdentityHashMap<>();

        private BiomeSampler(ClientLevel world) {
            this.world = world;
        }

        public int colorFor(BlockPos samplePos, int vanillaColor) {
            Holder<Biome> biome = world.getBiome(samplePos);
            List<BiomeColorProvider> chain = chains.computeIfAbsent(biome.value(), kind -> chainFor(biome));
            for (BiomeColorProvider provider : chain) {
                OptionalInt color;
                try {
                    color = provider.color(world, samplePos, biome, vanillaColor);
                } catch (RuntimeException e) {
                    // The provider is another mod's code: if it fails, that biome keeps the colors it would have had.
                    com.explorermap.HookGuard.failed("biome color provider", e);
                    continue;
                }
                if (color != null && color.isPresent()) return color.getAsInt();
            }
            return vanillaColor;
        }

        private List<BiomeColorProvider> chainFor(Holder<Biome> biome) {
            Identifier id = world.registryAccess().lookupOrThrow(Registries.BIOME).getKey(biome.value());
            return BIOME_COLORS.matching(scope -> scope.matches(id, biome));
        }
    }
}

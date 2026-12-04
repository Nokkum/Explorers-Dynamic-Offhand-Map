package com.explorermap.config;

import com.explorermap.ExplorerMapMod;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

@Config(name = ExplorerMapMod.MOD_ID)
public class ExplorerMapConfig implements ConfigData {

    public static final int MIN_EXPANSION_TILES = 16;
    public static final int MAX_EXPANSION_TILES = 512;

    private static ExplorerMapConfig INSTANCE;

    public static void load() {
        AutoConfig.register(ExplorerMapConfig.class, GsonConfigSerializer::new);
        INSTANCE = AutoConfig.getConfigHolder(ExplorerMapConfig.class).getConfig();
    }

    public static ExplorerMapConfig get() {
        return INSTANCE != null ? INSTANCE : new ExplorerMapConfig();
    }

    public static void save() {
        if (INSTANCE != null)
            AutoConfig.getConfigHolder(ExplorerMapConfig.class).save();
    }

    @ConfigEntry.Gui.Tooltip
    public boolean showHud = true;

    @ConfigEntry.Gui.Tooltip
    public Corner corner = Corner.BOTTOM_RIGHT;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 60, max = 240)
    public int mapSize = 100;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 2, max = 32)
    public int padding = 8;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 20, max = 100)
    public int opacityPercent = 90;

    public float opacity() { return opacityPercent / 100f; }

    /** Keeps a hand-edited or out-of-range config file usable: values are clamped, not rejected. */
    @Override
    public void validatePostLoad() {
        mapSize = Math.max(60, Math.min(240, mapSize));
        padding = Math.max(2, Math.min(32, padding));
        opacityPercent = Math.max(20, Math.min(100, opacityPercent));
        discoveryTickInterval = Math.max(1, Math.min(20, discoveryTickInterval));
        rayCount = Math.max(8, Math.min(64, rayCount));
        maxExpansionTiles = expansionTileLimit();
        if (corner == null) corner = Corner.BOTTOM_RIGHT;
        if (gridSpacing == null) gridSpacing = GridSpacing.CHUNK;
    }

    @ConfigEntry.Gui.Tooltip
    public boolean hideWhenSneaking = false;

    @ConfigEntry.Gui.Tooltip
    public boolean hideInMenus = true;

    @ConfigEntry.Gui.Tooltip
    public boolean fogOfDiscovery = true;

    @ConfigEntry.Gui.Tooltip
    public boolean highlightRecentDiscoveries = true;

    @ConfigEntry.Gui.Tooltip
    public boolean fogOnHeldAndFramedMaps = true;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 20)
    public int discoveryTickInterval = 3;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 8, max = 64)
    public int rayCount = 32;

    @ConfigEntry.Gui.Tooltip
    public boolean showExpansionArrows = true;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = MIN_EXPANSION_TILES, max = MAX_EXPANSION_TILES)
    public int maxExpansionTiles = 256;

    public int expansionTileLimit() {
        return Math.max(MIN_EXPANSION_TILES, Math.min(MAX_EXPANSION_TILES, maxExpansionTiles));
    }

    @ConfigEntry.Gui.Tooltip
    public boolean showCompass = true;

    @ConfigEntry.Gui.Tooltip
    public boolean showCoordinates = true;

    @ConfigEntry.Gui.Tooltip
    public boolean showGridLines = false;

    @ConfigEntry.Gui.Tooltip
    public GridSpacing gridSpacing = GridSpacing.CHUNK;

    public enum GridSpacing {
        CHUNK, FOUR_CHUNKS
    }

    public enum Corner {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
    }
}

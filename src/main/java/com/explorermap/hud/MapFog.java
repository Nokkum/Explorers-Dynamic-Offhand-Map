package com.explorermap.hud;

import com.explorermap.config.ExplorerMapConfig;
import com.explorermap.data.ClientMapCache;
import com.explorermap.data.MapEntryData;
import com.explorermap.data.MapIdentity;
import com.explorermap.expansion.TileMapView;
import com.explorermap.network.RequestMapFogPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;

/**
 * Fog on the maps that vanilla draws: the ones in a hand, in an item frame or in a tooltip. They are drawn with the
 * same fogged texture as the minimap, so they only show what the player has discovered, and a map they have not been
 * told their discovery of is drawn fully fogged until the server answers.
 */
@Environment(EnvType.CLIENT)
public final class MapFog {

    private static final int REQUEST_INTERVAL_TICKS = 10;
    private static final long RETRY_MILLIS = 30_000L;
    private static final int SWEEP_INTERVAL_TICKS = 200;
    // A map's texture that has not been drawn for this long is dropped; drawing it again makes it anew.
    private static final long MAX_IDLE_NANOS = 60_000_000_000L;

    private static final FogRequestQueue<MapIdentity> QUEUE = new FogRequestQueue<>(System::currentTimeMillis, RETRY_MILLIS);
    private static int tickCounter;

    private MapFog() {}

    /**
     * The texture to draw a vanilla map with, or null to leave it as vanilla draws it: when the option is off, or
     * the server does not have the mod (and so cannot say what has been discovered).
     */
    public static Identifier textureFor(MapId mapId, MapItemSavedData data) {
        if (!ExplorerMapConfig.get().fogOnHeldAndFramedMaps) return null;
        if (!ClientPlayNetworking.canSend(RequestMapFogPayload.TYPE)) return null;

        MapIdentity identity = MapIdentity.of(data, mapId.id());
        if (!QUEUE.isKnown(identity)) QUEUE.need(identity);

        // Empty until the server's answer comes in, which draws the map fully fogged.
        MapEntryData entry = ClientMapCache.getOrCreate(identity);
        return TileTextureCache.getInstance().getOrUpdate(identity, TileMapView.of(data), entry);
    }

    /** The client has this map's discovery (the server sent it). */
    public static void markKnown(MapIdentity mapId) {
        QUEUE.markKnown(mapId);
    }

    public static void tick() {
        tickCounter++;
        if (tickCounter % REQUEST_INTERVAL_TICKS == 0) {
            List<MapIdentity> batch = QUEUE.drain(RequestMapFogPayload.MAX_IDS);
            if (!batch.isEmpty() && ClientPlayNetworking.canSend(RequestMapFogPayload.TYPE)) {
                ClientPlayNetworking.send(new RequestMapFogPayload(batch));
            }
        }
        if (tickCounter % SWEEP_INTERVAL_TICKS == 0) {
            TileTextureCache.getInstance().sweep(MAX_IDLE_NANOS);
        }
    }

    public static void reset() {
        QUEUE.reset();
        tickCounter = 0;
    }
}

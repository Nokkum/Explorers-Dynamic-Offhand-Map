package com.explorermap.network;

import com.explorermap.HookGuard;
import com.explorermap.data.MapIdentity;
import com.explorermap.registry.ExplorerMapRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A client that is drawing maps it holds no discovery of (one in an item frame, say, or in a hand it was not
 * synced for) asks for it, so the fog on them is the player's own. Only the player's own discovery is sent, and only
 * for maps that exist, so there is nothing here to learn about anyone else or to make the server store.
 */
public record RequestMapFogPayload(List<MapIdentity> mapIds) implements CustomPacketPayload {

    public static final int MAX_IDS = 16;
    // A client asks in batches every few ticks; anything faster than this is not a client doing its job.
    private static final int MIN_INTERVAL_TICKS = 4;

    public static final CustomPacketPayload.Type<RequestMapFogPayload> TYPE =
            new CustomPacketPayload.Type<>(ExplorerMapRegistry.id("request_map_fog"));

    public static final StreamCodec<FriendlyByteBuf, RequestMapFogPayload> CODEC =
            StreamCodec.composite(
                    MapIdentity.PACKET_CODEC.apply(ByteBufCodecs.list(MAX_IDS)), RequestMapFogPayload::mapIds,
                    RequestMapFogPayload::new
            );

    // Server thread only.
    private static final Map<UUID, Integer> LAST_REQUEST_TICK = new HashMap<>();

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) ->
                HookGuard.run("map fog request", () -> handleOnServer(context.server(), context.player(), payload)));
    }

    public static void forgetPlayer(UUID playerId) {
        LAST_REQUEST_TICK.remove(playerId);
    }

    private static void handleOnServer(MinecraftServer server, ServerPlayer player, RequestMapFogPayload payload) {
        int now = server.getTickCount();
        Integer last = LAST_REQUEST_TICK.put(player.getUUID(), now);
        // (A count that went backwards is from an earlier server, not a request that came too soon.)
        if (last != null && now >= last && now - last < MIN_INTERVAL_TICKS) return;

        for (MapIdentity mapId : payload.mapIds()) {
            // Reading a discovery makes the server keep an entry for the map, so only maps that exist get one.
            if (MapIdentity.resolveAndVerify(server, mapId) == null) continue;
            SyncDiscoveryPayload.sendTo(player, mapId);
        }
    }
}

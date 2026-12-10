package com.explorermap.mixin;

import com.explorermap.HookGuard;
import com.explorermap.hud.MapFog;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Every map vanilla draws (in a hand, an item frame, a tooltip) goes through here to get its texture. Swapping in the
// minimap's fogged texture for the map makes them all show only what the player has discovered.
@Mixin(MapRenderer.class)
public abstract class MapRendererMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void explorermap$fog(MapId mapId, MapItemSavedData mapData, MapRenderState renderState, CallbackInfo ci) {
        Identifier fogged = HookGuard.call("MapRenderer.extractRenderState", () -> MapFog.textureFor(mapId, mapData), null);
        if (fogged != null) renderState.texture = fogged;
    }
}

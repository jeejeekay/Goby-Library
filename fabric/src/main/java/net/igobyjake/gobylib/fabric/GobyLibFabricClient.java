package net.igobyjake.gobylib.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.igobyjake.gobylib.client.GobyClientHooks;
import net.igobyjake.gobylib.shine.PulloutShine;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;

/**
 * Fabric client entry: the pull-out shine property and the client tick (pull-out shine, echolocation, sneak cue).
 * The armor shine and the echolocation outline are mixins (gobylib.mixins.json).
 */
public class GobyLibFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RangeSelectItemModelProperties.ID_MAPPER.put(PulloutShine.ID, PulloutShine.MAP_CODEC);
        ClientTickEvents.END_CLIENT_TICK.register(GobyClientHooks::tick);
    }
}

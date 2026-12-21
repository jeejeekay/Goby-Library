package net.igobyjake.gobylib.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.igobyjake.gobylib.GobyHooks;
import net.igobyjake.gobylib.setbonus.SetBonuses;

/**
 * Fabric entry: hooks the shared code (common/, see GobyHooks) up to Fabric API's events, once for every mod that
 * uses the library. Blast protection is a mixin (mixin/LivingEntityMixin), as Fabric has no "incoming damage" event
 * that can change the amount.
 */
public class GobyLibFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // Deflect: returning false cancels the hit before any damage.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !GobyHooks.cancelIncoming(entity, source));

        // Zap and sonic counter: after the hit landed (not when a shield blocked it).
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (!blocked) GobyHooks.afterHurt(entity, source);
        });

        // Set-bonus effects, checked twice a second.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % SetBonuses.CHECK_TICKS == 0) {
                server.getPlayerList().getPlayers().forEach(GobyHooks::playerTick);
            }
        });
    }
}

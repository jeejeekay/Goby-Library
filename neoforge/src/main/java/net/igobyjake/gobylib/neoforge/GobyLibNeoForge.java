package net.igobyjake.gobylib.neoforge;

import net.igobyjake.gobylib.GobyHooks;
import net.igobyjake.gobylib.GobyLib;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * NeoForge entry: hooks the shared code (common/, see GobyHooks) up to NeoForge's events, once for every mod that
 * uses the library. The library registers nothing of its own except the gobylib:zap damage type (a data file).
 */
@Mod(GobyLib.MOD_ID)
public class GobyLibNeoForge {
    public GobyLibNeoForge() {
        NeoForge.EVENT_BUS.addListener(GobyLibNeoForge::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(GobyLibNeoForge::afterDamage);
        NeoForge.EVENT_BUS.addListener(GobyLibNeoForge::playerTick);
    }

    // Deflect cancels the hit; otherwise blast protection lowers it. Runs before armor is applied, like an enchantment.
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (GobyHooks.cancelIncoming(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(GobyHooks.modifyIncoming(event.getEntity(), event.getSource(), event.getAmount()));
    }

    // Zap and sonic counter: after the hit landed (not when a shield blocked all of it).
    private static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getOriginalDamage() > event.getBlockedDamage()) {
            GobyHooks.afterHurt(event.getEntity(), event.getSource());
        }
    }

    // Set-bonus effects, checked twice a second.
    private static void playerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity().tickCount % SetBonuses.CHECK_TICKS == 0) {
            GobyHooks.playerTick(event.getEntity());
        }
    }
}

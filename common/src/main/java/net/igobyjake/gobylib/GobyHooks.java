package net.igobyjake.gobylib;

import net.igobyjake.gobylib.ability.BlastProtection;
import net.igobyjake.gobylib.ability.Deflect;
import net.igobyjake.gobylib.ability.SonicCounter;
import net.igobyjake.gobylib.ability.Zap;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The server-side events each loader feeds in. Mods using the library don't call these; the library's own
 * NeoForge / Fabric entry class does, once, for every ability and set bonus.
 */
public final class GobyHooks {
    private GobyHooks() {}

    /** Before any damage: true = cancel the hit completely (deflect). */
    public static boolean cancelIncoming(LivingEntity victim, DamageSource source) {
        return Deflect.tryDeflect(victim, source);
    }

    /** As damage comes in, before armor: the new amount (blast protection). */
    public static float modifyIncoming(LivingEntity victim, DamageSource source, float amount) {
        return BlastProtection.modifyIncomingDamage(victim, source, amount);
    }

    /** After a hit landed (not when a shield blocked all of it): zap and sonic counter. */
    public static void afterHurt(LivingEntity victim, DamageSource source) {
        Zap.afterHurt(victim, source);
        SonicCounter.afterHurt(victim, source);
    }

    /** Each player, every {@link SetBonuses#CHECK_TICKS} ticks, on the server: set-bonus effects. */
    public static void playerTick(Player player) {
        SetBonuses.updatePlayer(player);
    }
}

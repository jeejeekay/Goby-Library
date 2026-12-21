package net.igobyjake.gobylib.ability;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.DoubleSupplier;

/**
 * Blast protection: explosions do less damage. Applied as the damage comes in, before armor, so it works on top of
 * (and independently from) the Blast Protection enchantment.
 * Wither Rose Gold's "Wither Rosey": reduction 0.5 (half damage).
 * <pre>
 *   BlastProtection.of(() -> cfg.blastProtection)
 * </pre>
 */
public final class BlastProtection implements Ability {
    private final DoubleSupplier reduction;

    private BlastProtection(DoubleSupplier reduction) {
        this.reduction = reduction;
    }

    /** @param reduction share of explosion damage taken away (0-1; 0.5 = half damage). */
    public static BlastProtection of(DoubleSupplier reduction) {
        return new BlastProtection(reduction);
    }

    /** Called by the loader as damage comes in; returns the (possibly reduced) amount. */
    public static float modifyIncomingDamage(LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0 || !source.is(DamageTypeTags.IS_EXPLOSION)) return amount;
        BlastProtection protection = Abilities.find(victim, BlastProtection.class);
        if (protection == null) return amount;
        double reduction = Math.max(0.0, Math.min(1.0, protection.reduction.getAsDouble()));
        return amount * (float) (1.0 - reduction);
    }
}

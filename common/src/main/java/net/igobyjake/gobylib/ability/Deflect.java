package net.igobyjake.gobylib.ability;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * Deflect: a hit that has an attacker (melee or projectile) sometimes does no damage at all. The chance goes up
 * while sneaking. Damage that bypasses invulnerability (/kill, the void) is never deflected.
 * Creaking Rose Gold's "Creaky": chance 0.25, sneak multiplier 2, the creaking's sway sound, resin particles,
 * and a quiet creaking freeze when you start sneaking.
 * <pre>
 *   Deflect.builder()
 *          .chance(() -> MyConfig.deflectChance)
 *          .sneakMultiplier(() -> MyConfig.sneakMultiplier)
 *          .sound(SoundEvents.CREAKING_SWAY)
 *          .particles(() -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RESIN_BLOCK.defaultBlockState()))
 *          .sneakCue(SoundEvents.CREAKING_FREEZE)
 *          .build();
 * </pre>
 * Everything but the chance is optional; without a sound or particles the hit is just quietly cancelled.
 */
public final class Deflect implements Ability {
    private final DoubleSupplier chance;
    private final DoubleSupplier sneakMultiplier;
    private final SoundEvent sound;
    private final Supplier<? extends ParticleOptions> particles;
    private final SoundEvent sneakCue;

    private Deflect(Builder b) {
        this.chance = b.chance;
        this.sneakMultiplier = b.sneakMultiplier;
        this.sound = b.sound;
        this.particles = b.particles;
        this.sneakCue = b.sneakCue;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The quiet sound played (only to you) when you start sneaking in a full set with this ability, or null. */
    public SoundEvent sneakCue() {
        return sneakCue;
    }

    /** Chance (0-1) for this victim right now, sneaking included. */
    public double chanceFor(LivingEntity victim) {
        return chance.getAsDouble() * (victim.isCrouching() ? sneakMultiplier.getAsDouble() : 1.0);
    }

    /**
     * Called by the loader before any damage is applied.
     * @return true if the hit should be cancelled.
     */
    public static boolean tryDeflect(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) return false;
        if (source.getEntity() == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Deflect deflect = Abilities.find(victim, Deflect.class);
        if (deflect == null || victim.getRandom().nextFloat() >= deflect.chanceFor(victim)) return false;
        if (deflect.sound != null) {
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), deflect.sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (deflect.particles != null) {
            level.sendParticles(deflect.particles.get(), victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(),
                    12, 0.3, 0.3, 0.3, 0.1);
        }
        return true;
    }

    public static final class Builder {
        private DoubleSupplier chance = () -> 0.25;
        private DoubleSupplier sneakMultiplier = () -> 1.0;
        private SoundEvent sound;
        private Supplier<? extends ParticleOptions> particles;
        private SoundEvent sneakCue;

        private Builder() {}

        /** Chance (0-1) that a hit is cancelled. Default 0.25. */
        public Builder chance(DoubleSupplier chance) {
            this.chance = chance;
            return this;
        }

        /** The chance is multiplied by this while sneaking. Default 1 (no change). */
        public Builder sneakMultiplier(DoubleSupplier multiplier) {
            this.sneakMultiplier = multiplier;
            return this;
        }

        /** Played at the victim when a hit is deflected. */
        public Builder sound(SoundEvent sound) {
            this.sound = sound;
            return this;
        }

        /** A puff of these particles at the victim when a hit is deflected (12 of them). */
        public Builder particles(Supplier<? extends ParticleOptions> particles) {
            this.particles = particles;
            return this;
        }

        /** Played quietly, only for you, when you start sneaking in a full set with this ability (so you know the chance went up). */
        public Builder sneakCue(SoundEvent sound) {
            this.sneakCue = sound;
            return this;
        }

        public Deflect build() {
            return new Deflect(this);
        }
    }
}

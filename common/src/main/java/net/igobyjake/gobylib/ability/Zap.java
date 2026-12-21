package net.igobyjake.gobylib.ability;

import net.igobyjake.gobylib.GobyLib;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.DoubleSupplier;

/**
 * Zap: whoever hits you in melee has a chance to take a shock back. The shock ignores armor and doesn't give the
 * attacker the usual half-second of hit immunity, so your own attacks still land. A line of sparkles arcs from
 * you to them, with electric sparks and a crackle.
 * Wither Rose Gold's "Wither Rosey": chance 0.5, damage 3, its own damage type witherrosegold:zap, sparkle 0xF5A9F0.
 * <pre>
 *   Zap.builder().chance(() -> cfg.zapChance).damage(() -> cfg.zapDamage).damageType(MyTags.ZAP).color(0xF5A9F0).build();
 * </pre>
 * The damage type should be in #minecraft:bypasses_armor and #minecraft:avoids_guardian_thorns (the second keeps two
 * wearers from zapping each other forever). The default, gobylib:zap, already is.
 */
public final class Zap implements Ability {
    /** The library's own zap damage type (data/gobylib/damage_type/zap.json). */
    public static final ResourceKey<DamageType> DEFAULT_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, GobyLib.id("zap"));

    private final DoubleSupplier chance;
    private final DoubleSupplier damage;
    private final ResourceKey<DamageType> damageType;
    private final DustParticleOptions sparkle;

    private Zap(Builder b) {
        this.chance = b.chance;
        this.damage = b.damage;
        this.damageType = b.damageType;
        this.sparkle = new DustParticleOptions(b.color, 0.8F);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Called by the loader after the victim actually took a hit. */
    public static void afterHurt(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) return;
        // Only direct melee hits from a living attacker; never react to thorns or zaps.
        Entity attacker = source.getEntity();
        if (!(attacker instanceof LivingEntity target) || attacker != source.getDirectEntity() || attacker == victim) return;
        if (source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)) return;
        Zap zap = Abilities.find(victim, Zap.class);
        if (zap == null || victim.getRandom().nextFloat() >= zap.chance.getAsDouble()) return;

        DamageSource shock = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(zap.damageType), victim);
        target.hurtServer(level, shock, (float) zap.damage.getAsDouble());
        clearHitCooldown(target);   // the zap doesn't make the attacker immune to the next real hit

        double sx = victim.getX(), sy = victim.getY(0.6), sz = victim.getZ();
        double dx = target.getX() - sx, dy = target.getY(0.5) - sy, dz = target.getZ() - sz;
        for (int i = 1; i <= 8; i++) {
            double f = i / 9.0;
            level.sendParticles(zap.sparkle, sx + dx * f, sy + dy * f + Math.sin(f * Math.PI) * 0.25, sz + dz * f, 1, 0.03, 0.03, 0.03, 0.0);
        }
        level.sendParticles(zap.sparkle, target.getX(), target.getY(0.5), target.getZ(),
                10, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(),
                14, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.15);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.3F, 1.9F);
    }

    // The field holding the "recently hurt" cooldown is called damageCooldownTime from 26.3 (invulnerableTime before).
    private static void clearHitCooldown(LivingEntity entity) {
        entity.damageCooldownTime = 0;
    }

    public static final class Builder {
        private DoubleSupplier chance = () -> 0.5;
        private DoubleSupplier damage = () -> 3.0;
        private ResourceKey<DamageType> damageType = DEFAULT_DAMAGE_TYPE;
        private int color = 0xF5A9F0;

        private Builder() {}

        /** Chance (0-1) that a melee attacker is zapped. Default 0.5. */
        public Builder chance(DoubleSupplier chance) {
            this.chance = chance;
            return this;
        }

        /** Damage of each zap (2 = one heart). Default 3. */
        public Builder damage(DoubleSupplier damage) {
            this.damage = damage;
            return this;
        }

        /** The damage type (death message etc.). Default gobylib:zap. */
        public Builder damageType(ResourceKey<DamageType> type) {
            this.damageType = type;
            return this;
        }

        /** RGB colour of the sparkles. Default light magenta 0xF5A9F0. */
        public Builder color(int rgb) {
            this.color = rgb;
            return this;
        }

        public Zap build() {
            return new Zap(this);
        }
    }
}

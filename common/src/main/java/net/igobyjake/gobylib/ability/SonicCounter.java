package net.igobyjake.gobylib.ability;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * Sonic counter: when something hurts you (in melee or from range, within 15 blocks), there's a chance you answer
 * with a small warden sonic boom: the warden's beam, sound and damage type (ignores armor and shields).
 * Deep Rose Gold's "Deepsight": chance 0.25, damage 6, cooldown 60 ticks.
 * <pre>
 *   SonicCounter.builder().chance(() -> cfg.chance).damage(() -> cfg.damage).cooldown(() -> cfg.cooldown).build();
 * </pre>
 */
public final class SonicCounter implements Ability {
    /** Like the warden: too far away and the boom doesn't reach. */
    public static final double MAX_RANGE = 15.0;
    private static final Map<LivingEntity, Long> LAST_BOOM = new WeakHashMap<>();

    private final DoubleSupplier chance;
    private final DoubleSupplier damage;
    private final IntSupplier cooldown;

    private SonicCounter(Builder b) {
        this.chance = b.chance;
        this.damage = b.damage;
        this.cooldown = b.cooldown;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Called by the loader after the victim actually took a hit. */
    public static void afterHurt(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) return;
        Entity attacker = source.getEntity();
        if (!(attacker instanceof LivingEntity target) || attacker == victim || !target.isAlive()) return;
        if (source.is(DamageTypes.SONIC_BOOM)) return;   // no ping-pong between two wearers
        if (victim.distanceTo(target) > MAX_RANGE) return;
        SonicCounter counter = Abilities.find(victim, SonicCounter.class);
        if (counter == null) return;
        long now = level.getGameTime();
        synchronized (LAST_BOOM) {
            Long last = LAST_BOOM.get(victim);
            if (last != null && now - last < counter.cooldown.getAsInt()) return;
            if (victim.getRandom().nextFloat() >= counter.chance.getAsDouble()) return;
            LAST_BOOM.put(victim, now);
        }
        boom(level, victim, target, (float) counter.damage.getAsDouble());
    }

    /** The warden's beam from one entity to another: particles every block, the sound, and the damage. */
    public static void boom(ServerLevel level, LivingEntity from, LivingEntity target, float damage) {
        Vec3 start = from.position().add(0.0, from.getBbHeight() * 0.6, 0.0);
        Vec3 line = target.getEyePosition().subtract(start);
        Vec3 dir = line.normalize();
        for (int i = 1; i < Math.floor(line.length()) + 3; i++) {
            Vec3 p = start.add(dir.scale(i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, from.getX(), from.getY(), from.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F, 1.2F);
        target.hurtServer(level, level.damageSources().sonicBoom(from), damage);
    }

    public static final class Builder {
        private DoubleSupplier chance = () -> 0.25;
        private DoubleSupplier damage = () -> 6.0;
        private IntSupplier cooldown = () -> 60;

        private Builder() {}

        /** Chance (0-1) that something hitting you gets a boom back. Default 0.25. */
        public Builder chance(DoubleSupplier chance) {
            this.chance = chance;
            return this;
        }

        /** Damage of the boom (2 = one heart). Default 6. */
        public Builder damage(DoubleSupplier damage) {
            this.damage = damage;
            return this;
        }

        /** Ticks between booms (20 = 1 second). Default 60. */
        public Builder cooldown(IntSupplier ticks) {
            this.cooldown = ticks;
            return this;
        }

        public SonicCounter build() {
            return new SonicCounter(this);
        }
    }
}

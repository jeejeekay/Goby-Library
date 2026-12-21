package net.igobyjake.gobylib.client;

import net.igobyjake.gobylib.ability.Abilities;
import net.igobyjake.gobylib.ability.Echolocation;
import net.igobyjake.gobylib.setbonus.SetBonus;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Client only: runs {@link Echolocation} for the local player (see that class for what it does). Moved here from
 * Deep Rose Gold Equipment's client/Echolocation; the settings now come from whichever Echolocation ability the
 * player has. The outline itself is drawn by mixin/EntityGlowMixin, which asks {@link #glowColor} for each entity.
 * Entities are tracked by object (weakly), never by network id: some client entities (e.g. ones only made for
 * rendering) have no id yet, and asking for it throws.
 */
public final class EcholocationClient {
    /** How fast the ring spreads (blocks per second). */
    public static final double RING_SPEED = 16.0;
    /** A ring of particles every this many ticks while it spreads, at most RING_POINTS around. */
    private static final int RING_EVERY_TICKS = 4;
    private static final int RING_POINTS = 32;
    /** Ticks a pulse / a noise takes to fade out for a close mob; far mobs fade faster. */
    private static final float PULSE_FADE_TICKS = 30.0F;
    private static final float NOISE_HOLD_TICKS = 20.0F;
    /** Outlines never go darker than this (0-1) while shown, and disappear below CUTOFF. */
    private static final float MIN_BRIGHTNESS = 0.35F;
    private static final float CUTOFF = 0.2F;

    private static final class Glow {
        float pulse;      // 1 when the ring passes, fades out
        float noise;      // 1 while making noise, fades out
        float proximity;  // 1 close by -> MIN_BRIGHTNESS at the edge of the range
    }

    private static final Map<Entity, Glow> GLOWS = new WeakHashMap<>();
    private static final Set<Entity> PULSED = Collections.newSetFromMap(new WeakHashMap<>());
    private static int beatTimer;
    private static double ringRadius = -1;
    private static int ringTicks;
    private static Vec3 ringCenter = Vec3.ZERO;
    /** Echolocation shared by a ridden, armored mount nearby (checked every 10 ticks), or null. */
    private static Echolocation mountShared;
    private static int mountCheck;

    private EcholocationClient() {}

    /**
     * A horse or nautilus in mount armor carrying echolocation, being ridden near this player (their own mount
     * counts). Everyone's game can see what a mount wears, so each nearby player works this out for themselves.
     */
    private static Echolocation riddenMountNearby(Minecraft mc, LocalPlayer player) {
        if (!SetBonuses.anyMountWith(Echolocation.class)) return null;
        double reach = 0;
        for (SetBonus bonus : SetBonuses.all()) {
            Echolocation e = bonus.hasMountArmor() ? Abilities.first(Abilities.boundTo(bonus.effectId()), Echolocation.class) : null;
            if (e != null) reach = Math.max(reach, e.mountShareRange());
        }
        if (reach <= 0) return null;
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach))) {
            if (!e.isVehicle()) continue;
            Echolocation shared = SetBonuses.mountAbility(e, Echolocation.class);
            if (shared != null && e.distanceTo(player) <= shared.mountShareRange()) return shared;
        }
        return null;
    }

    /** Every client tick. */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (beatTimer > 0 && !mc.isPaused()) beatTimer--;
        if (player == null || mc.level == null) mountShared = null;
        else if (--mountCheck <= 0) { mountCheck = 10; mountShared = riddenMountNearby(mc, player); }

        Echolocation own = player == null || mc.level == null ? null : Abilities.find(player, Echolocation.class);
        boolean mounted = mountShared != null && mountShared.enabled();
        Echolocation echo = own != null && own.enabled() ? own : mounted ? mountShared : null;
        boolean active = echo != null && (!echo.sneakOnly() || player.isShiftKeyDown() || mounted);
        if (!active) {
            if (!GLOWS.isEmpty()) GLOWS.clear();
            if (!PULSED.isEmpty()) PULSED.clear();
            ringRadius = -1;
            return;
        }
        if (mc.isPaused()) return;

        // Heartbeat (only while sneaking, or near a ridden armored mount): sound + a new ring.
        if ((player.isShiftKeyDown() || mounted) && beatTimer <= 0) {
            beatTimer = echo.heartbeatInterval();
            ringRadius = 0;
            ringTicks = 0;
            ringCenter = player.position();
            PULSED.clear();
            mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT,
                    SoundSource.PLAYERS, 0.6F, 1.0F, false);
        }

        double range = echo.range();
        double fullGlow = echo.fullGlow();
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range))) {
            if (e == player || e instanceof ArmorStand || !e.isAlive()) continue;
            double d = e.distanceTo(player);
            if (d > range) continue;
            Glow g = GLOWS.computeIfAbsent(e, k -> new Glow());
            g.proximity = proximity(d, range, fullGlow);
            double moved = Math.abs(e.getX() - e.xo) + Math.abs(e.getY() - e.yo) + Math.abs(e.getZ() - e.zo);
            boolean noisy = (moved > 0.01 && !e.isCrouching()) || e.isUsingItem();
            if (noisy) g.noise = 1.0F;
            if (ringRadius >= 0 && e.position().distanceTo(ringCenter) <= ringRadius && PULSED.add(e)) g.pulse = 1.0F;
        }
        // Fade: close mobs take the full time, ones at the edge of the range about a third of it.
        for (Glow g : GLOWS.values()) {
            g.pulse = Math.max(0.0F, g.pulse - 1.0F / (PULSE_FADE_TICKS * g.proximity));
            g.noise = Math.max(0.0F, g.noise - 1.0F / (NOISE_HOLD_TICKS * g.proximity));
        }
        GLOWS.entrySet().removeIf(entry -> {
            Entity e = entry.getKey();
            Glow g = entry.getValue();
            return e.isRemoved() || e.level() != mc.level || e.distanceTo(player) > range || (g.pulse <= 0 && g.noise <= 0);
        });

        // The ring: sculk sparks on a growing circle at foot height, a few blocks apart.
        if (ringRadius >= 0) {
            if (ringTicks++ % RING_EVERY_TICKS == 0 && ringRadius > 0.5) {
                int points = (int) Math.min(RING_POINTS, Math.ceil(2 * Math.PI * ringRadius / 2.5));
                double offset = ringTicks * 0.37;   // don't line the rings up
                for (int i = 0; i < points; i++) {
                    double a = 2 * Math.PI * i / points + offset;
                    mc.level.addParticle(ParticleTypes.SCULK_CHARGE_POP, ringCenter.x + Math.cos(a) * ringRadius,
                            ringCenter.y + 0.15, ringCenter.z + Math.sin(a) * ringRadius, 0.0, 0.02, 0.0);
                }
            }
            ringRadius += RING_SPEED / 20.0;
            if (ringRadius > range) ringRadius = -1;
        }
    }

    private static float proximity(double distance, double range, double fullGlow) {
        double full = Math.min(fullGlow, range);
        if (distance <= full) return 1.0F;
        double t = (distance - full) / Math.max(0.001, range - full);
        return (float) (1.0 - t * (1.0 - MIN_BRIGHTNESS));
    }

    /** -1 = no echolocation outline; otherwise an RGB grey/white for the outline. */
    public static int glowColor(Entity entity) {
        if (GLOWS.isEmpty()) return -1;
        Glow g = GLOWS.get(entity);
        if (g == null) return -1;
        float b = Math.max(g.pulse, g.noise) * g.proximity;
        if (b < CUTOFF) return -1;
        int v = Math.min(255, Math.round(255 * b));
        return v << 16 | v << 8 | v;
    }
}

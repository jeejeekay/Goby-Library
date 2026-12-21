package net.igobyjake.gobylib.ability;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * Echolocation (only you see it; worked out entirely on your own game, nothing is sent to the server):
 *  - while sneaking, every few seconds you hear the warden's heartbeat and a ring of sculk sparks spreads out from
 *    you; each mob outlines (through walls) for a moment when the ring reaches it;
 *  - mobs making noise (moving while not sneaking, or using an item like a bow) keep glowing while they do.
 * Outlines are white when close (within fullGlow) and fade to grey at the edge of the range; far ones fade out faster.
 * A ridden horse or nautilus in mount armor whose set carries echolocation shares it with every player within
 * mountShareRange, and keeps the heartbeat going all the time (mounts can't sneak).
 * Deep Rose Gold's "Deepsight" and "Deep Vision" use the defaults below.
 * <pre>
 *   Echolocation.builder().range(() -> cfg.range).sneakOnly(() -> cfg.sneakOnly).build();
 * </pre>
 * The client side is client/EcholocationClient; the outline is drawn by mixin/EntityGlowMixin.
 */
public final class Echolocation implements Ability {
    private final BooleanSupplier enabled;
    private final BooleanSupplier sneakOnly;
    private final DoubleSupplier range;
    private final DoubleSupplier fullGlow;
    private final IntSupplier heartbeatInterval;
    private final double mountShareRange;

    private Echolocation(Builder b) {
        this.enabled = b.enabled;
        this.sneakOnly = b.sneakOnly;
        this.range = b.range;
        this.fullGlow = b.fullGlow;
        this.heartbeatInterval = b.heartbeatInterval;
        this.mountShareRange = b.mountShareRange;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean enabled() { return enabled.getAsBoolean(); }
    /** Only sense mobs (noise included) while sneaking. */
    public boolean sneakOnly() { return sneakOnly.getAsBoolean(); }
    public double range() { return range.getAsDouble(); }
    public double fullGlow() { return fullGlow.getAsDouble(); }
    public int heartbeatInterval() { return Math.max(1, heartbeatInterval.getAsInt()); }
    public double mountShareRange() { return mountShareRange; }

    public static final class Builder {
        private BooleanSupplier enabled = () -> true;
        private BooleanSupplier sneakOnly = () -> false;
        private DoubleSupplier range = () -> 32.0;
        private DoubleSupplier fullGlow = () -> 8.0;
        private IntSupplier heartbeatInterval = () -> 100;
        private double mountShareRange = 16.0;

        private Builder() {}

        /** Switch it off without unbinding (e.g. a setting). Default on. */
        public Builder enabled(BooleanSupplier enabled) {
            this.enabled = enabled;
            return this;
        }

        /** Only sense mobs while sneaking (the heartbeat always needs sneaking). Default off. */
        public Builder sneakOnly(BooleanSupplier sneakOnly) {
            this.sneakOnly = sneakOnly;
            return this;
        }

        /** How far (blocks) you sense mobs. Default 32. */
        public Builder range(DoubleSupplier range) {
            this.range = range;
            return this;
        }

        /** Mobs this close (blocks) glow brightest; farther ones fade. Default 8. */
        public Builder fullGlow(DoubleSupplier blocks) {
            this.fullGlow = blocks;
            return this;
        }

        /** Ticks between heartbeats (20 = 1 second). Default 100. */
        public Builder heartbeatInterval(IntSupplier ticks) {
            this.heartbeatInterval = ticks;
            return this;
        }

        /** Players this close to a ridden mount in the set's mount armor share its echolocation. Default 16; 0 = never. */
        public Builder mountShareRange(double blocks) {
            this.mountShareRange = blocks;
            return this;
        }

        public Echolocation build() {
            return new Echolocation(this);
        }
    }
}

package net.igobyjake.gobylib.shine;

/**
 * How an animated armor layer steps through its frames. The frames are separate PNGs next to the layer's texture:
 * <code>&lt;name&gt;_0.png .. &lt;name&gt;_&lt;frames-1&gt;.png</code>, plus <code>&lt;name&gt;_&lt;frames&gt;.png</code> (usually
 * empty) shown during the rest of the cycle when the cycle is longer than the frames. All players' armor runs on the
 * same clock, so sets shine in step.
 *
 * @param frames  number of animation frames
 * @param frameMs how long each frame shows (milliseconds)
 * @param cycleMs how often the animation starts again; equal to frames * frameMs for a seamless loop
 */
public record ShineAnimation(int frames, long frameMs, long cycleMs) {
    /** The Rose Gold sister mods' shine wave: a band sweeps across over 2.4 s, once every 8 s (25 files, _24 empty). */
    public static final ShineAnimation SWEEP = new ShineAnimation(24, 100, 8000);
    /** Wither Rose Gold's twinkle: 16 frames of 150 ms, looping (16 files). */
    public static final ShineAnimation TWINKLE = loop(16, 150);

    public ShineAnimation {
        if (frames < 1 || frameMs < 1) throw new IllegalArgumentException("frames and frameMs must be at least 1");
        if (cycleMs < frames * frameMs) throw new IllegalArgumentException("cycleMs is shorter than the frames");
    }

    /** A seamless loop with no rest frame. */
    public static ShineAnimation loop(int frames, long frameMs) {
        return new ShineAnimation(frames, frameMs, frames * frameMs);
    }

    /** Is there a rest frame (number {@link #frames}) between runs? */
    public boolean hasRestFrame() {
        return cycleMs > frames * frameMs;
    }

    /** The frame to show at this time (milliseconds); {@link #frames} = the rest frame. */
    public int frameAt(long timeMs) {
        long t = Math.floorMod(timeMs, cycleMs);
        return t < frames * frameMs ? (int) (t / frameMs) : frames;
    }
}

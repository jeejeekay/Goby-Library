package net.igobyjake.gobylib.shine;

/**
 * A slowly shifting tint for worn armor: white (the texture as painted) -> colour A -> white -> colour B -> white,
 * once per period. The colours are multiplied into the texture, so they should be close to white (pale tints).
 *
 * @param periodMs one full cycle (milliseconds)
 * @param colorA   RGB at the first peak
 * @param colorB   RGB at the second peak
 */
public record ColorCycle(long periodMs, int colorA, int colorB) {
    /** Wither Rose Gold's crystal armor: white -> pink -> white -> violet over 8 s. */
    public static final ColorCycle WITHER_ROSE = new ColorCycle(8000, 0xFFD7ED, 0xF5D9FF);

    /** The ARGB layer colour multiplied by the tint at this time. 0 (fully transparent) stays 0, -1 = untinted white. */
    public int apply(int color, long timeMs) {
        if (color == 0) return color;
        double t = Math.floorMod(timeMs, periodMs) / (double) periodMs * Math.PI * 2;
        float a = (float) Math.max(0, Math.sin(t)), b = (float) Math.max(0, -Math.sin(t));
        int r = channel(16, a, b), g = channel(8, a, b), bl = channel(0, a, b);
        int base = color == -1 ? 0xFFFFFFFF : color;
        int alpha = base >>> 24;
        int rr = ((base >> 16) & 0xFF) * r / 255, gg = ((base >> 8) & 0xFF) * g / 255, bb = (base & 0xFF) * bl / 255;
        return alpha << 24 | rr << 16 | gg << 8 | bb;
    }

    private int channel(int shift, float a, float b) {
        int ca = (colorA >> shift) & 0xFF, cb = (colorB >> shift) & 0xFF;
        return (int) (255 - (255 - ca) * a - (255 - cb) * b);
    }
}

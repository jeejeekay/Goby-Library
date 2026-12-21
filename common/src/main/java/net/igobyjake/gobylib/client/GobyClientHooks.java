package net.igobyjake.gobylib.client;

import net.igobyjake.gobylib.shine.PulloutShine;
import net.minecraft.client.Minecraft;

/** Client only: what the loader's client entry class calls every client tick. */
public final class GobyClientHooks {
    private GobyClientHooks() {}

    public static void tick(Minecraft mc) {
        PulloutShine.tick(mc);
        EcholocationClient.tick(mc);
        SneakCue.tick(mc);
    }
}

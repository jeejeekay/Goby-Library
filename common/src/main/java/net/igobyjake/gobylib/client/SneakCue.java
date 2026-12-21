package net.igobyjake.gobylib.client;

import net.igobyjake.gobylib.ability.Abilities;
import net.igobyjake.gobylib.ability.Deflect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Client only: a quiet sound when you start sneaking while you have a {@link Deflect} with a sneak cue, so you know the
 * deflect chance just went up. Only you hear it. (Was Creaking Rose Gold's client/SneakCreak.)
 */
public final class SneakCue {
    private static boolean wasSneaking;

    private SneakCue() {}

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        boolean sneaking = player != null && mc.level != null && player.isShiftKeyDown();
        if (sneaking && !wasSneaking && !mc.isPaused()) {
            Deflect deflect = Abilities.find(player, Deflect.class);
            if (deflect != null && deflect.sneakCue() != null) {
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), deflect.sneakCue(),
                        SoundSource.PLAYERS, 0.25F, 1.1F, false);
            }
        }
        wasSneaking = sneaking;
    }
}

package net.igobyjake.gobylib.client;

import net.igobyjake.gobylib.ability.Abilities;
import net.igobyjake.gobylib.ability.Deflect;
import net.igobyjake.gobylib.setbonus.SetBonus;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Client only: a quiet sound when you start sneaking in a full set whose {@link Deflect} has a sneak cue, so you know
 * the deflect chance just went up. Only you hear it, and only with the full set on (not from a potion or a mount),
 * as Creaking Rose Gold's client/SneakCreak did.
 */
public final class SneakCue {
    private static boolean wasSneaking;

    private SneakCue() {}

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        boolean sneaking = player != null && mc.level != null && player.isShiftKeyDown();
        if (sneaking && !wasSneaking && !mc.isPaused()) {
            SoundEvent cue = fullSetCue(player);
            if (cue != null) {
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), cue, SoundSource.PLAYERS, 0.25F, 1.1F, false);
            }
        }
        wasSneaking = sneaking;
    }

    private static SoundEvent fullSetCue(LocalPlayer player) {
        for (SetBonus bonus : SetBonuses.all()) {
            if (!bonus.hasFullSet(player)) continue;
            Deflect deflect = Abilities.first(bonus.abilities(), Deflect.class);
            if (deflect != null && deflect.sneakCue() != null) return deflect.sneakCue();
        }
        return null;
    }
}

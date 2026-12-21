package net.igobyjake.gobylib.shine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.igobyjake.gobylib.GobyLib;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Client only: the tool pull-out shine, as an item model property any mod can use with no code at all.
 *
 * After you switch to an item (or a different item lands in your selected slot) and it has finished coming up into
 * view, the property <code>gobylib:pullout</code> counts frames 0, 1, 2... for a moment, otherwise it's -1. "Up" =
 * vanilla's raise has had time to run and the attack meter is full again (the hand stays lowered while it recharges,
 * so a slow axe shines later than a hoe). Only your own selected item plays it (hand and hotbar).
 *
 * In the item's model definition (assets/&lt;mod&gt;/items/&lt;item&gt;.json), wrap the model in a range_dispatch:
 * <pre>
 *   { "model": { "type": "minecraft:range_dispatch",
 *       "property": "gobylib:pullout",        // optional: "frames": 8, "frame_ms": 60 (the defaults)
 *       "entries": [ { "threshold": 0, "model": { ..frame 0.. } }, ... { "threshold": 7, "model": { ..frame 7.. } } ],
 *       "fallback": { ..the normal model.. } } }
 * </pre>
 * -1 is below every threshold, so the fallback (the normal model) shows when no shine is playing.
 * tools/pullout_frames.py makes the frame textures and models and wraps the definitions.
 */
public record PulloutShine(int frames, int frameMs) implements RangeSelectItemModelProperty {
    public static final Identifier ID = GobyLib.id("pullout");
    public static final MapCodec<PulloutShine> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 64).optionalFieldOf("frames", 8).forGetter(PulloutShine::frames),
            Codec.intRange(1, 10000).optionalFieldOf("frame_ms", 60).forGetter(PulloutShine::frameMs)
    ).apply(i, PulloutShine::new));

    private static int lastSlot = -1;
    private static Item lastItem;
    private static final int MIN_RAISE_TICKS = 6;   // vanilla lowers the old item and raises the new one over about 5 ticks
    private static final int MAX_WAIT_TICKS = 40;   // never wait longer than 2 s (e.g. very slow modded attack speeds)
    private static int waiting = -1;                // ticks since the switch while the item is still coming up; -1 = not waiting
    private static long shineAt = Long.MIN_VALUE / 2;

    /**
     * Every client tick: notices when the selected slot or the item in it changes, then starts the shine once the
     * item is up. Tracks the slot and the Item, not the stack object, so the server re-sending the slot doesn't
     * restart it.
     */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) { lastSlot = -1; lastItem = null; waiting = -1; return; }
        int slot = player.getInventory().getSelectedSlot();
        Item item = player.getInventory().getSelectedItem().getItem();
        if (slot != lastSlot || item != lastItem) {
            lastSlot = slot;
            lastItem = item;
            waiting = 0;
        }
        if (waiting >= 0 && ++waiting >= MIN_RAISE_TICKS
                && (player.getAttackStrengthScale(0.0F) >= 0.95F || waiting >= MAX_WAIT_TICKS)) {
            waiting = -1;
            shineAt = System.currentTimeMillis();
        }
    }

    @Override
    public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || stack != player.getInventory().getSelectedItem()) return -1;
        long t = System.currentTimeMillis() - shineAt;
        return t >= 0 && t < (long) frames * frameMs ? (float) (t / frameMs) : -1;
    }

    @Override
    public MapCodec<PulloutShine> type() {
        return MAP_CODEC;
    }
}

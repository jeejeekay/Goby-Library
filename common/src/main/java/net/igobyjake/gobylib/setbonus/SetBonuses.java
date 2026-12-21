package net.igobyjake.gobylib.setbonus;

import net.igobyjake.gobylib.ability.Abilities;
import net.igobyjake.gobylib.ability.Ability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Every registered {@link SetBonus}. The library keeps players' set-bonus effects up to date from here. */
public final class SetBonuses {
    /** How often (in ticks) players are checked for set-bonus effects. */
    public static final int CHECK_TICKS = 10;

    private static final List<SetBonus> ALL = new CopyOnWriteArrayList<>();

    private SetBonuses() {}

    public static SetBonus register(SetBonus bonus) {
        ALL.add(bonus);
        return bonus;
    }

    /** Takes a set bonus out again (mostly for tests). */
    public static void unregister(SetBonus bonus) {
        ALL.remove(bonus);
    }

    public static List<SetBonus> all() {
        return ALL;
    }

    /** Called by the loader for each player on the server every {@link #CHECK_TICKS} ticks. */
    public static void updatePlayer(Player player) {
        for (SetBonus bonus : ALL) bonus.update(player);
    }

    /** An ability of this type that a mount's own armor gives it (not its rider's), or null. */
    public static <A extends Ability> A mountAbility(LivingEntity mount, Class<A> type) {
        for (SetBonus bonus : ALL) {
            if (bonus.wearsMountArmor(mount)) {
                A found = Abilities.first(Abilities.boundTo(bonus.effectId()), type);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Does any set with mount armor carry this ability? Lets per-tick code skip mount checks entirely. */
    public static boolean anyMountWith(Class<? extends Ability> type) {
        for (SetBonus bonus : ALL) {
            if (bonus.hasMountArmor() && Abilities.first(Abilities.boundTo(bonus.effectId()), type) != null) return true;
        }
        return false;
    }
}

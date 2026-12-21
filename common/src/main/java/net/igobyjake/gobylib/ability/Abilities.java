package net.igobyjake.gobylib.ability;

import net.igobyjake.gobylib.setbonus.SetBonus;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which abilities each mob effect carries.
 *
 * A mod registers its effect as usual (any MobEffect works, the library doesn't need its own class) and then binds
 * abilities to the effect's id, once, during mod setup:
 * <pre>
 *   Abilities.bind(DEEP_VISION_ID, Echolocation.builder().range(() -> MyConfig.range).build());
 * </pre>
 * An entity "has" an ability while it has one of the effects it's bound to, or while it wears a
 * {@link SetBonus} that gives one of those effects (the armor counts even when the effect icon is switched off,
 * and for mobs, which never get the effect itself). So a set bonus and a potion can be the same effect.
 *
 * Several effects may carry the same kind of ability (e.g. two mods' echolocation); {@link #find} returns the first
 * one it meets: effects the entity has first, then set bonuses in the order they were registered.
 */
public final class Abilities {
    private static final Map<Identifier, List<Ability>> BINDINGS = new LinkedHashMap<>();
    /** BINDINGS by effect object, filled in once the effects are registered. null = needs (re)building. */
    private static volatile Map<MobEffect, List<Ability>> byEffect;

    private Abilities() {}

    /** Gives the effect with this id the abilities (adds to any it already has). Call during mod setup. */
    public static synchronized void bind(Identifier effectId, Ability... abilities) {
        List<Ability> list = new ArrayList<>(BINDINGS.getOrDefault(effectId, List.of()));
        Collections.addAll(list, abilities);
        BINDINGS.put(effectId, List.copyOf(list));
        byEffect = null;
    }

    /** The abilities bound to an effect id (empty if none). */
    public static synchronized List<Ability> boundTo(Identifier effectId) {
        return BINDINGS.getOrDefault(effectId, List.of());
    }

    /** The first ability of this type the entity has right now, or null. */
    public static <A extends Ability> A find(LivingEntity entity, Class<A> type) {
        Map<MobEffect, List<Ability>> map = resolved();
        if (!map.isEmpty()) {
            for (MobEffectInstance instance : entity.getActiveEffects()) {
                A found = first(map.get(instance.getEffect().value()), type);
                if (found != null) return found;
            }
        }
        for (SetBonus bonus : SetBonuses.all()) {
            if (bonus.isActive(entity)) {
                A found = first(boundTo(bonus.effectId()), type);
                if (found != null) return found;
            }
        }
        return null;
    }

    public static boolean has(LivingEntity entity, Class<? extends Ability> type) {
        return find(entity, type) != null;
    }

    /** The first ability of this type in the list, or null. */
    public static <A extends Ability> A first(List<Ability> abilities, Class<A> type) {
        if (abilities == null) return null;
        for (Ability ability : abilities) {
            if (type.isInstance(ability)) return type.cast(ability);
        }
        return null;
    }

    /** Is any ability of this type bound to any effect? Lets per-tick code skip all work when nothing uses it. */
    public static synchronized boolean anyBound(Class<? extends Ability> type) {
        for (List<Ability> list : BINDINGS.values()) {
            if (first(list, type) != null) return true;
        }
        return false;
    }

    private static Map<MobEffect, List<Ability>> resolved() {
        Map<MobEffect, List<Ability>> map = byEffect;
        if (map != null) return map;
        synchronized (Abilities.class) {
            if (byEffect != null) return byEffect;
            // Effects are registered at startup, before any world exists, so this is only ever worked out once
            // (again after a later bind). A bound id with no effect (its mod isn't installed) is just skipped.
            Map<MobEffect, List<Ability>> built = new IdentityHashMap<>();
            for (Map.Entry<Identifier, List<Ability>> entry : BINDINGS.entrySet()) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.getValue(entry.getKey());
                if (effect != null) built.put(effect, entry.getValue());
            }
            byEffect = built;
            return built;
        }
    }
}

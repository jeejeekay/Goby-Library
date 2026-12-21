package net.igobyjake.gobylib.gametest;

import net.igobyjake.gobylib.ability.Abilities;
import net.igobyjake.gobylib.ability.Ability;
import net.igobyjake.gobylib.ability.BlastProtection;
import net.igobyjake.gobylib.ability.Deflect;
import net.igobyjake.gobylib.ability.SonicCounter;
import net.igobyjake.gobylib.ability.Zap;
import net.igobyjake.gobylib.setbonus.SetBonus;
import net.igobyjake.gobylib.setbonus.SetBonuses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Automated in-game checks that the library's hooks really fire on this loader. The library has no effects of its
 * own, so each check binds an ability to a vanilla effect nobody uses in a test world (luck, unluck...), the way a mod
 * would bind one to its own effect. Vanilla-only, so this exact file runs on both Fabric and NeoForge; each loader
 * has a small class that hooks the methods up as GameTests.
 */
public final class GobyChecks {
    private GobyChecks() {}

    /** Marks the set-bonus check's effect, so it can tell the armor (not the effect) gave the ability. */
    private static final class Marker implements Ability {}

    private static Identifier vanilla(String name) {
        return Identifier.fromNamespaceAndPath("minecraft", name);
    }

    private static Holder<MobEffect> effect(String name) {
        return BuiltInRegistries.MOB_EFFECT.get(vanilla(name)).orElseThrow();
    }

    // Looked up by id: the EntityType constants differ between Minecraft versions.
    private static EntityType<?> entity(String name) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(vanilla(name));
    }

    /** A zombie that doesn't burn in daylight. */
    private static LivingEntity zombie(GameTestHelper h, int x, int z) {
        LivingEntity zombie = (LivingEntity) h.spawn(entity("zombie"), new BlockPos(x, 1, z));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    private static LivingEntity withEffect(LivingEntity entity, String name) {
        entity.addEffect(new MobEffectInstance(effect(name), 600));
        return entity;
    }

    /** Deflect at 100%: a hit from an attacker does nothing. */
    public static void deflect(GameTestHelper h) {
        Abilities.bind(vanilla("luck"), Deflect.builder().chance(() -> 1.0).build());
        LivingEntity victim = withEffect(zombie(h, 3, 3), "luck");
        LivingEntity attacker = zombie(h, 6, 3);
        victim.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(attacker), 4.0F);
        h.assertTrue(victim.getHealth() == victim.getMaxHealth(), "the hit should have been deflected");
        h.succeed();
    }

    /** Blast protection 0.5: an explosion does about half the damage it does to a zombie without it. */
    public static void blastProtection(GameTestHelper h) {
        Abilities.bind(vanilla("unluck"), BlastProtection.of(() -> 0.5));
        LivingEntity protectedOne = withEffect(zombie(h, 3, 3), "unluck");
        LivingEntity plain = zombie(h, 9, 9);
        protectedOne.hurtServer(h.getLevel(), h.getLevel().damageSources().explosion(null, null), 8.0F);
        plain.hurtServer(h.getLevel(), h.getLevel().damageSources().explosion(null, null), 8.0F);
        float lostProtected = protectedOne.getMaxHealth() - protectedOne.getHealth();
        float lostPlain = plain.getMaxHealth() - plain.getHealth();
        h.assertTrue(lostPlain > 0 && lostProtected > 0 && lostProtected < lostPlain * 0.75F,
                "blast protection should about halve explosion damage (took " + lostProtected + " vs " + lostPlain + ")");
        h.succeed();
    }

    /** Zap at 100%: the melee attacker takes damage (also checks the gobylib:zap damage type loaded). */
    public static void zap(GameTestHelper h) {
        Abilities.bind(vanilla("dolphins_grace"), Zap.builder().chance(() -> 1.0).build());
        LivingEntity victim = withEffect(zombie(h, 3, 3), "dolphins_grace");
        LivingEntity attacker = zombie(h, 5, 3);
        victim.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(attacker), 1.0F);
        h.assertTrue(attacker.getHealth() < attacker.getMaxHealth(), "the attacker wasn't zapped");
        h.succeed();
    }

    /** Sonic counter at 100% with no cooldown: the attacker is boomed. */
    public static void sonicCounter(GameTestHelper h) {
        Abilities.bind(vanilla("hero_of_the_village"), SonicCounter.builder().chance(() -> 1.0).cooldown(() -> 0).build());
        LivingEntity victim = withEffect(zombie(h, 3, 3), "hero_of_the_village");
        LivingEntity attacker = zombie(h, 6, 3);
        victim.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(attacker), 1.0F);
        h.assertTrue(attacker.getHealth() < attacker.getMaxHealth(), "the attacker wasn't hit by the sonic counter");
        h.succeed();
    }

    /**
     * A set bonus: the full set gives its label effect and taking a piece off removes it; the set's abilities come
     * from the armor (not from the label effect); mount armor gives the mount and its rider the bonus.
     */
    public static void setBonus(GameTestHelper h) {
        Identifier id = vanilla("conduit_power");
        Holder<MobEffect> effect = effect("conduit_power");
        SetBonus bonus = SetBonus.builder(id)
                .armor(stack -> stack.is(Items.GOLDEN_HELMET) || stack.is(Items.GOLDEN_CHESTPLATE)
                        || stack.is(Items.GOLDEN_LEGGINGS) || stack.is(Items.GOLDEN_BOOTS))
                .mountArmor(stack -> stack.is(Items.GOLDEN_HORSE_ARMOR))
                .abilities(new Marker())
                .register();
        try {
            LivingEntity zombie = zombie(h, 6, 6);
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
            zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
            zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
            h.assertTrue(Abilities.has(zombie, Marker.class), "the full set should give its abilities");
            bonus.update(zombie);
            h.assertTrue(zombie.hasEffect(effect), "the full set should give the label effect");
            zombie.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            h.assertFalse(Abilities.has(zombie, Marker.class), "no full set, no ability");
            bonus.update(zombie);
            h.assertFalse(zombie.hasEffect(effect), "the label effect should go away without the full set");

            zombie.addEffect(new MobEffectInstance(effect, 600));
            h.assertFalse(Abilities.has(zombie, Marker.class), "the label effect alone should give nothing");
            zombie.removeEffect(effect);

            LivingEntity horse = (LivingEntity) h.spawn(entity("horse"), new BlockPos(6, 1, 6));
            h.assertFalse(bonus.isActive(horse), "a bare horse shouldn't have the bonus");
            horse.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.GOLDEN_HORSE_ARMOR));
            h.assertTrue(bonus.isActive(horse), "horse armor should give the horse the bonus");
            h.assertFalse(bonus.isActive(zombie), "no full set and not riding: no bonus");
            zombie.startRiding(horse);
            h.assertTrue(bonus.isActive(zombie), "riding an armored horse should give the rider the bonus");
            h.assertTrue(Abilities.has(zombie, Marker.class), "the rider should have the set's abilities");
            horse.discard();
            zombie.discard();
        } finally {
            SetBonuses.unregister(bonus);
        }
        h.succeed();
    }
}

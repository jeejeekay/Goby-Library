package net.igobyjake.gobylib.setbonus;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * An armor set that gives an effect while worn. The set bonus IS that effect: whatever abilities are bound to the
 * effect (see {@link net.igobyjake.gobylib.ability.Abilities}) work while the set is worn, so a potion of the same
 * effect gives exactly the set bonus without the armor.
 * <pre>
 *   SetBonus.builder(DEEPSIGHT_ID)
 *           .armor(MyTags.ARMOR)                       // every piece in this tag, in the four armor slots
 *           .mountArmor(MyTags.MOUNT_ARMOR)            // optional: horse/nautilus armor gives the mount and its rider the bonus
 *           .showEffect(() -> MyConfig.setBonusEffect) // optional: the effect icon can be switched off; the bonus still works
 *           .register();
 * </pre>
 * While a player wears the set they get the effect (infinite, no particles), so it shows in the inventory and HUD;
 * the library checks every player twice a second. Mobs aren't given the effect, but their armor still counts.
 * Taking the set off only removes the infinite effect it gave; a potion's timed effect is left alone.
 */
public final class SetBonus {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Identifier effectId;
    private final Predicate<ItemStack> armor;
    private final EquipmentSlot[] slots;
    private final Predicate<ItemStack> mountArmor;
    private final BooleanSupplier showEffect;

    private SetBonus(Builder b) {
        this.effectId = b.effectId;
        this.armor = b.armor;
        this.slots = b.slots;
        this.mountArmor = b.mountArmor;
        this.showEffect = b.showEffect;
    }

    public static Builder builder(Identifier effectId) {
        return new Builder(effectId);
    }

    /** The effect this set gives (and whose abilities it has). */
    public Identifier effectId() {
        return effectId;
    }

    /** Every armor slot holds a piece of the set. */
    public boolean hasFullSet(LivingEntity entity) {
        if (armor == null) return false;
        for (EquipmentSlot slot : slots) {
            if (!armor.test(entity.getItemBySlot(slot))) return false;
        }
        return true;
    }

    /** A horse or nautilus wearing the set's mount armor (that one piece is its whole set). */
    public boolean wearsMountArmor(LivingEntity entity) {
        return mountArmor != null && mountArmor.test(entity.getItemBySlot(EquipmentSlot.BODY));
    }

    public boolean hasMountArmor() {
        return mountArmor != null;
    }

    /** The bonus is on: the full set, an armored mount, or someone riding an armored mount. */
    public boolean isActive(LivingEntity entity) {
        return hasFullSet(entity) || wearsMountArmor(entity)
                || (mountArmor != null && entity.getVehicle() instanceof LivingEntity mount && wearsMountArmor(mount));
    }

    /** Gives the effect while the set is worn, and takes it away when it isn't. The library calls this for players. */
    public void update(LivingEntity entity) {
        Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.get(effectId).orElse(null);
        if (effect == null) return;
        boolean wearing = showEffect.getAsBoolean() && isActive(entity);
        MobEffectInstance current = entity.getEffect(effect);
        if (wearing && current == null) {
            // Infinite, ambient, no particles, icon shown in the inventory and HUD.
            entity.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, true, false, true));
        } else if (!wearing && current != null && current.isInfiniteDuration() && current.isAmbient()) {
            entity.removeEffect(effect);
        }
    }

    public static final class Builder {
        private final Identifier effectId;
        private Predicate<ItemStack> armor;
        private EquipmentSlot[] slots = ARMOR_SLOTS;
        private Predicate<ItemStack> mountArmor;
        private BooleanSupplier showEffect = () -> true;

        private Builder(Identifier effectId) {
            this.effectId = Objects.requireNonNull(effectId);
        }

        /** The set's pieces: every armor slot must hold an item in this tag. */
        public Builder armor(TagKey<Item> tag) {
            return armor(stack -> stack.is(tag));
        }

        public Builder armor(Predicate<ItemStack> pieces) {
            this.armor = pieces;
            return this;
        }

        /** Which slots make the full set (default head, chest, legs and feet). */
        public Builder slots(EquipmentSlot... slots) {
            this.slots = slots.clone();
            return this;
        }

        /** Mount armor in this tag gives the mount, and whoever rides it, the bonus. */
        public Builder mountArmor(TagKey<Item> tag) {
            return mountArmor(stack -> stack.is(tag));
        }

        public Builder mountArmor(Predicate<ItemStack> pieces) {
            this.mountArmor = pieces;
            return this;
        }

        /** Whether players get the effect icon (e.g. a setting). The bonus works either way. */
        public Builder showEffect(BooleanSupplier show) {
            this.showEffect = show;
            return this;
        }

        public SetBonus build() {
            return new SetBonus(this);
        }

        /** Builds it and adds it to {@link SetBonuses}, so the library keeps the effect up to date. */
        public SetBonus register() {
            return SetBonuses.register(build());
        }
    }
}

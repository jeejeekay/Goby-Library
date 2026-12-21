package net.igobyjake.gobylib.neoforge;

import net.igobyjake.gobylib.GobyLib;
import net.igobyjake.gobylib.client.GobyClientHooks;
import net.igobyjake.gobylib.shine.ArmorShine;
import net.igobyjake.gobylib.shine.PulloutShine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * NeoForge client entry: the pull-out shine property, the client tick (pull-out shine, echolocation, sneak cue) and the
 * armor shine for every item a mod named in ArmorShine.forItems(...). The echolocation outline is a mixin
 * (gobylib.mixins.json).
 */
@Mod(value = GobyLib.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = GobyLib.MOD_ID, value = Dist.CLIENT)
public class GobyLibNeoForgeClient {
    public GobyLibNeoForgeClient() {
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        GobyClientHooks.tick(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void pulloutProperty(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(PulloutShine.ID, PulloutShine.MAP_CODEC);
    }

    // Mods call ArmorShine.forItems(...).register() while their client side is set up, before this event.
    @SubscribeEvent
    public static void armorShine(RegisterClientExtensionsEvent event) {
        IClientItemExtensions shine = new IClientItemExtensions() {
            @Override
            public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type, EquipmentClientInfo.Layer layer, Identifier _default) {
                return ArmorShine.texture(_default);
            }

            @Override
            public int getArmorLayerTintColor(ItemStack stack, EquipmentClientInfo.Layer layer, int layerIdx, int fallbackColor) {
                return ArmorShine.tint(stack, IClientItemExtensions.super.getArmorLayerTintColor(stack, layer, layerIdx, fallbackColor));
            }
        };
        // Each item once, even if several registrations name it (NeoForge allows one extension per item).
        Set<Item> items = new LinkedHashSet<>();
        for (ArmorShine.Spec spec : ArmorShine.specs()) {
            for (ItemLike item : spec.items()) items.add(item.asItem());
        }
        if (!items.isEmpty()) event.registerItem(shine, items.toArray(Item[]::new));
    }
}

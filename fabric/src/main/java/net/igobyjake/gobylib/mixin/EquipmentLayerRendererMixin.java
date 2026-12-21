package net.igobyjake.gobylib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.igobyjake.gobylib.shine.ArmorShine;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Client only (Fabric): the animated shine frame and the shifting tint of worn armor (see shine/ArmorShine).
 * NeoForge does the same through IClientItemExtensions. require = 0: if a Minecraft update moves these calls the
 * armor just stops animating instead of crashing the game.
 */
@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerRendererMixin {
    @ModifyArg(method = "renderLayers", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private Identifier gobylib$shineFrame(Identifier texture) {
        return ArmorShine.texture(texture);
    }

    // 26.3 only: armor with an enchantment glint is drawn with its own render type.
    @ModifyArg(method = "renderLayers", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private Identifier gobylib$shineFrameGlint(Identifier texture) {
        return ArmorShine.texture(texture);
    }

    @ModifyExpressionValue(method = "renderLayers", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;getColorForLayer(Lnet/minecraft/client/resources/model/EquipmentClientInfo$Layer;I)I"))
    private int gobylib$tint(int color, @Local(argsOnly = true) ItemStack stack) {
        return ArmorShine.tint(stack, color);
    }
}

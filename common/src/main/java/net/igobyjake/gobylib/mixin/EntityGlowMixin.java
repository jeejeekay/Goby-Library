package net.igobyjake.gobylib.mixin;

import net.igobyjake.gobylib.client.EcholocationClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client only (listed under "client" in gobylib.mixins.json, both loaders): draws the echolocation outlines.
 * Glowing uses vanilla's outline; its colour normally comes from the entity's team colour.
 * Only on the client's copy of entities, so other players and the server never see it.
 */
@Mixin(Entity.class)
public abstract class EntityGlowMixin {
    @Inject(method = "isCurrentlyGlowing", at = @At("RETURN"), cancellable = true)
    private void gobylib$echoGlow(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!cir.getReturnValueZ() && self.level().isClientSide() && EcholocationClient.glowColor(self) >= 0) cir.setReturnValue(true);
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void gobylib$echoColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide()) return;
        int color = EcholocationClient.glowColor(self);
        if (color >= 0) cir.setReturnValue(color);
    }
}

package com.radient.tensuraacadamia.mixin.client;

import com.radient.tensuraacadamia.ability.unique.quirks.EndeavorHellflameQuirk;
import io.github.manasmods.tensura.client.layer.player.AuraCoatRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AuraCoatRenderer.class, remap = false)
public abstract class AuraCoatMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, remap = false)
    private void tracadamia$flameOn(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (EndeavorHellflameQuirk.isFlameOn(entity)) {
            cir.setReturnValue(false);
        }
    }

}

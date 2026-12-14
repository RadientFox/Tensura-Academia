package com.radient.tensuraacadamia.mixin.client;

import com.radient.tensuraacadamia.client.LuminescenceClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class GlowLightMixin {

    @Inject(method = "getBlockLightLevel", at = @At("HEAD"), cancellable = true)
    private void tracadamia$glow(Entity entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (LuminescenceClient.isGlowing(entity)) {
            cir.setReturnValue(15);
        }
    }

}

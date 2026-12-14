package com.radient.tensuraacadamia.mixin;

import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameBurns;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class FlameDisplayMixin {

    @Inject(method = "displayFireAnimation", at = @At("HEAD"), cancellable = true)
    private void tracadamia$coloredFlame(CallbackInfoReturnable<Boolean> cir) {
        if (FlameBurns.isForced((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

}

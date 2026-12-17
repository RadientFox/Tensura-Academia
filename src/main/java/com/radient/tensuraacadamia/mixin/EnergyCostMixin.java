package com.radient.tensuraacadamia.mixin;

import com.radient.tensuraacadamia.ability.extra.cloning.QuirkCloningSkill;
import com.radient.tensuraacadamia.ability.unique.quirks.ViralCosmosQuirk;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Skills cost more MP and aura while a poison flower grows
@Mixin(value = EnergyHelper.class, remap = false)
public abstract class EnergyCostMixin {

    @Unique
    private static boolean tracadamia$multiplying;

    @Unique
    private static boolean tracadamia$cloning;

    @Inject(method = "isOutOfEnergy(Lnet/minecraft/world/entity/LivingEntity;DD)Z", at = @At("HEAD"), cancellable = true)
    private static void tracadamia$flowerCost(LivingEntity entity, double aura, double magicule, CallbackInfoReturnable<Boolean> callback) {
        double multiplier = ViralCosmosQuirk.getCostMultiplier(entity);
        if (multiplier == 1.0D || tracadamia$multiplying) {
            return;
        }

        tracadamia$multiplying = true;
        try {
            callback.setReturnValue(EnergyHelper.isOutOfEnergy(entity, aura * multiplier, magicule * multiplier));
        } finally {
            tracadamia$multiplying = false;
        }
    }

    // Cloned quirks cost more to use, 1.5x by default (QuirkCloning clonedCostMultiplier)
    @Inject(method = "isOutOfEnergy(Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;IF)Z", at = @At("HEAD"), cancellable = true)
    private static void tracadamia$clonedCost(LivingEntity entity, ManasSkillInstance instance, int mode, float multiplier, CallbackInfoReturnable<Boolean> callback) {
        double cloned = QuirkCloningSkill.getCostMultiplier(instance);
        if (cloned == 1.0D || tracadamia$cloning) {
            return;
        }

        tracadamia$cloning = true;
        try {
            callback.setReturnValue(EnergyHelper.isOutOfEnergy(entity, instance, mode, (float) (multiplier * cloned)));
        } finally {
            tracadamia$cloning = false;
        }
    }

}

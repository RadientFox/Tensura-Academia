package com.radient.tensuraacadamia.quirks.beast;

import com.radient.tensuraacadamia.regestry.MHAEffects;
import io.github.manasmods.tensura.effect.ability.BeastTransformationEffect;
import io.github.manasmods.tensura.particle.TensuraParticleHelper;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class QuirkBeastEffect extends BeastTransformationEffect {
    @Override public void onEffectStarted(LivingEntity entity, int amplifier) {}
    @Override public void onAttributeRemoved(LivingEntity entity, MobEffectInstance effect) {}
    @Override public void onEffectRemoved(LivingEntity entity, MobEffectInstance effect) {}

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (failedToActivate(entity, MHAEffects.BEAST_FORM)) return false;
        TensuraParticleHelper.addParticlesAroundSelf(entity, TensuraParticleTypes.LIGHTNING_SPARK.get());
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // Infinite MobEffectInstances supply the living entity's tick count here.
        return duration % 10 == 0;
    }
}

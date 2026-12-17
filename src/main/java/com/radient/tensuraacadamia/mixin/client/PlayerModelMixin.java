package com.radient.tensuraacadamia.mixin.client;

import com.radient.tensuraacadamia.client.BruiserClient;
import com.radient.tensuraacadamia.client.GigantificationClient;
import com.radient.tensuraacadamia.client.JetClient;
import com.radient.tensuraacadamia.client.MultiArmsClient;
import com.radient.tensuraacadamia.client.QuirkFormsClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Poses for the player's own arms
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void tracadamia$restoreOverhaulPose(LivingEntity entity, float swing, float amount, float ticks, float yaw, float pitch, CallbackInfo ci) {
        com.radient.tensuraacadamia.quirks.overhaul.OverhaulClient.restorePose((PlayerModel<?>) (Object) this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void tracadamia$quirkPoses(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        MultiArmsClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks, netHeadYaw, headPitch);
        com.radient.tensuraacadamia.quirks.overhaul.OverhaulClient.posePlayer((PlayerModel<?>) (Object) this, entity, ageInTicks);
        BruiserClient.poseModel((PlayerModel<?>) (Object) this, entity);
        GigantificationClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        JetClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.arbor.ArborRenderer.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.acid_sweat.AcidSweatClient.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.bat.BatClient.pose((PlayerModel<?>) (Object) this, entity);
        QuirkFormsClient.scaleBigFistArms((PlayerModel<?>) (Object) this, entity);
        com.radient.tensuraacadamia.quirks.amplivolt.AmplivoltClient.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);

    }

}

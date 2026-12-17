package com.radient.tensuraacadamia.mixin.client;

import com.radient.tensuraacadamia.client.BruiserClient;
import com.radient.tensuraacadamia.client.FierceGainsClient;
import com.radient.tensuraacadamia.client.GigantificationClient;
import com.radient.tensuraacadamia.client.JetClient;
import com.radient.tensuraacadamia.client.LimbsClient;
import com.radient.tensuraacadamia.client.MuscleExpansionClient;
import com.radient.tensuraacadamia.client.MultiArmsClient;
import com.radient.tensuraacadamia.client.QuirkFormsClient;
import com.radient.tensuraacadamia.client.QuirkAnimClient;
import com.radient.tensuraacadamia.client.SlideAndGlideMotionClient;
import com.radient.tensuraacadamia.quirks.overhaul.OverhaulClient;
import com.radient.tensuraacadamia.client.TongueTankClient;
import com.radient.tensuraacadamia.client.WhaleClient;
import com.radient.tensuraacadamia.client.WingClient;
import com.radient.tensuraacadamia.client.FlameClient;
import com.radient.tensuraacadamia.client.FrostClient;
import com.radient.tensuraacadamia.client.SpringlikeLimbsClient;
import com.radient.tensuraacadamia.client.IcePlyClient;
import com.radient.tensuraacadamia.client.FlySwatterClient;
import com.radient.tensuraacadamia.client.neworder.AirCopyRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Poses for the player's arms
// This is bringing about pseudo animations through poses
// Its cancerous
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void tracadamia$restoreOverhaulPose(LivingEntity entity, float swing, float amount, float ticks, float yaw, float pitch, CallbackInfo ci) {
        OverhaulClient.restorePose((PlayerModel<?>) (Object) this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void tracadamia$quirkPoses(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        MultiArmsClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks, netHeadYaw, headPitch);
        OverhaulClient.posePlayer((PlayerModel<?>) (Object) this, entity, ageInTicks);
        BruiserClient.poseModel((PlayerModel<?>) (Object) this, entity);
        MuscleExpansionClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        FierceGainsClient.poseModel((PlayerModel<?>) (Object) this, entity);
        GigantificationClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        JetClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.arbor.ArborRenderer.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.acid_sweat.AcidSweatClient.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);
        com.radient.tensuraacadamia.quirks.bat.BatClient.pose((PlayerModel<?>) (Object) this, entity);
        QuirkFormsClient.scaleBigFistArms((PlayerModel<?>) (Object) this, entity);
        com.radient.tensuraacadamia.quirks.amplivolt.AmplivoltClient.pose((PlayerModel<?>) (Object) this, entity, ageInTicks);
        SlideAndGlideMotionClient.poseModel((PlayerModel<?>) (Object) this, entity, limbSwing, limbSwingAmount, ageInTicks);
        QuirkAnimClient.poseModel((PlayerModel<?>) (Object) this, entity, limbSwing, limbSwingAmount, ageInTicks);
        WhaleClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        WingClient.poseModel((PlayerModel<?>) (Object) this, entity);
        FlameClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        FrostClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        SpringlikeLimbsClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        IcePlyClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        FlySwatterClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        TongueTankClient.poseModel((PlayerModel<?>) (Object) this, entity);
        LimbsClient.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks);
        AirCopyRenderer.poseModel((PlayerModel<?>) (Object) this, entity, ageInTicks, headPitch);

    }

}

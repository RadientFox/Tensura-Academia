package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.ability.unique.quirks.MultiArms;
import com.radient.tensuraacadamia.quirks.big_fist.BigFistQuirk;
import com.radient.tensuraacadamia.regestry.MHAEffects;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

public final class QuirkFormsClient {
    private static final float BIG_FIST_WIDTH = 1.30F;
    private static final float BIG_FIST_LENGTH = 1.08F;

    private QuirkFormsClient() {}

    public static void poseGrip(PlayerModel<?> model, AbstractClientPlayer player) {
        if (!BigFistQuirk.hasBigHands(player) || MultiArms.getClientHolds().values().stream()
                .noneMatch(hold -> hold.holderId() == player.getId())) return;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.xRot = -1.38F + model.head.xRot * 0.35F;
        arm.yRot = left ? 0.18F : -0.18F;
        if (left) model.leftSleeve.copyFrom(arm);
        else model.rightSleeve.copyFrom(arm);
    }

    public static void scaleBigFistArms(PlayerModel<?> model, LivingEntity player) {
        if (hasEnlargedArm(player, HumanoidArm.RIGHT)) scaleArm(model.rightArm, model.rightSleeve);
        if (hasEnlargedArm(player, HumanoidArm.LEFT)) scaleArm(model.leftArm, model.leftSleeve);
    }

    private static void scaleArm(ModelPart arm, ModelPart sleeve) {
        arm.xScale *= BIG_FIST_WIDTH;
        arm.yScale *= BIG_FIST_LENGTH;
        arm.zScale *= BIG_FIST_WIDTH;
        sleeve.xScale = arm.xScale;
        sleeve.yScale = arm.yScale;
        sleeve.zScale = arm.zScale;
    }

    private static boolean hasEnlargedArm(LivingEntity player, HumanoidArm arm) {
        var effect = player.getEffect(MHAEffects.BIG_HAND);
        return !player.isInvisible() && effect != null && (effect.getAmplifier() == 0 || arm == player.getMainArm());
    }
}

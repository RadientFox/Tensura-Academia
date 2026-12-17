package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.AirWalkQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.AirWalkQuirk.AirWalkPayloads;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class AirWalkClient {

    private static boolean wasJumping;
    private static int usedJumps;

    private AirWalkClient() {
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }

        Input input = event.getInput();
        boolean grounded = player.onGround() || player.isInLiquid() || player.onClimbable() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying();
        if (grounded) {
            usedJumps = 0;
        }
        boolean jumping = input.jumping;
        if (jumping && !wasJumping && !grounded && usedJumps < AirWalkQuirk.getAirJumps(player)) {
            usedJumps++;
            Vec3 motion = player.getDeltaMovement();
            double power = player.getAttributeValue(Attributes.JUMP_STRENGTH) + player.getJumpBoostPower();
            player.setDeltaMovement(motion.x, Math.max(motion.y, power), motion.z);
            player.fallDistance = 0.0F;
            PacketDistributor.sendToServer(new AirWalkPayloads.JumpPayload());
        }
        wasJumping = jumping;

        if (AirWalkPayloads.takeClientRise() > 0) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, AirWalkPayloads.getClientRiseSpeed(), motion.z);
            player.fallDistance = 0.0F;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        AirWalkPayloads.clearClient();
        wasJumping = false;
        usedJumps = 0;
    }

}

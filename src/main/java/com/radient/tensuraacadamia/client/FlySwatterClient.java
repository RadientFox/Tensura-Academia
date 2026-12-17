package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.FlySwatterQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.FlySwatterQuirk.SwatterPayloads;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.util.FastColor;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class FlySwatterClient {

    private static final float REACH = 1.0F;
    private static @Nullable ModelPart[] wideArm;
    private static @Nullable ModelPart[] slimArm;
    private static final double SHAKE_RANGE = 64.0D;
    private static final RandomSource RANDOM = RandomSource.create();

    private record Hand(int kind, int userId, int targetId, Vec3 at, Vec3 forward, float size, long start, int ticks) {}

    private static final List<Hand> HANDS = new ArrayList<>();
    private static float shake;

    private FlySwatterClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        long now = level.getGameTime();
        for (SwatterPayloads.HandPayload payload : SwatterPayloads.getClientHands()) {
            Vec3 forward = payload.forward().lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : payload.forward().normalize();
            HANDS.add(new Hand(payload.kind(), payload.userId(), payload.targetId(), payload.at(), forward, payload.size(), now, payload.ticks()));
        }
        SwatterPayloads.getClientHands().clear();
        for (SwatterPayloads.ImpactPayload payload : SwatterPayloads.getClientImpacts()) {
            impact(level, payload);
            if (minecraft.player != null) {
                double distance = minecraft.player.position().distanceTo(payload.center());
                shake = Math.max(shake, (float) Math.max(0.0D, 1.0D - distance / (SHAKE_RANGE + payload.radius())) * 4.0F);
            }
        }
        SwatterPayloads.getClientImpacts().clear();

        for (Hand hand : HANDS) {
            float age = now - hand.start();
            if (hand.kind() == SwatterPayloads.HandPayload.SWEEP && age <= FlySwatterQuirk.SWEEP_TICKS) {
                Vec3 at = sweepPoint(level, hand, age);
                for (int i = 0; i < 3; i++) {
                    level.addParticle(ParticleTypes.GUST, at.x + RANDOM.nextGaussian() * hand.size() * 0.1D, at.y + RANDOM.nextGaussian(), at.z + RANDOM.nextGaussian() * hand.size() * 0.1D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (hand.kind() == SwatterPayloads.HandPayload.SWAT && (int) age == FlySwatterQuirk.SWAT_HIT) {
                Vec3 at = handAnchor(level, hand);
                level.addParticle(ParticleTypes.EXPLOSION, at.x, at.y + 0.5D, at.z, 0.0D, 0.0D, 0.0D);
            }
        }
        HANDS.removeIf(hand -> now > hand.start() + hand.ticks());
        shake *= 0.8F;
    }

    private static void impact(ClientLevel level, SwatterPayloads.ImpactPayload payload) {
        for (int i = 0; i < 30; i++) {
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            double distance = RANDOM.nextDouble() * payload.radius();
            level.addParticle(ParticleTypes.CLOUD, payload.center().x + Math.cos(angle) * distance, payload.center().y + 0.5D, payload.center().z + Math.sin(angle) * distance,
                    Math.cos(angle) * 0.3D, 0.05D + RANDOM.nextDouble() * 0.1D, Math.sin(angle) * 0.3D);
        }
    }

    private static Vec3 handAnchor(ClientLevel level, Hand hand) {
        if (hand.targetId() >= 0 && level.getEntity(hand.targetId()) instanceof LivingEntity target && hand.kind() != SwatterPayloads.HandPayload.SLAM) {
            return hand.kind() == SwatterPayloads.HandPayload.BACKHAND ? target.getBoundingBox().getCenter() : target.position().add(0.0D, target.getBbHeight(), 0.0D);
        }
        return hand.at();
    }

    private static Vec3 sweepDirection(Hand hand, float age) {
        double progress = Mth.clamp(age / FlySwatterQuirk.SWEEP_TICKS, 0.0D, 1.0D);
        double eased = progress * progress * (3.0D - 2.0D * progress);
        double angle = FlySwatterQuirk.SWEEP_ARC * 0.5D - FlySwatterQuirk.SWEEP_ARC * eased;
        Vec3 f = hand.forward();
        return new Vec3(f.x * Math.cos(angle) - f.z * Math.sin(angle), 0.0D, f.z * Math.cos(angle) + f.x * Math.sin(angle));
    }

    private static float sweepLength(Hand hand) {
        return Math.min(hand.size(), 14.0F);
    }

    private static Vec3 sweepShoulder(ClientLevel level, Hand hand) {
        Vec3 base = level.getEntity(hand.userId()) instanceof LivingEntity user ? user.position() : hand.at();
        float width = sweepLength(hand) / 3.0F;
        return base.add(hand.forward().scale(1.0D + width * 0.75D)).add(0.0D, 1.4D, 0.0D);
    }

    private static Vec3 sweepPoint(ClientLevel level, Hand hand, float age) {
        return sweepShoulder(level, hand).add(sweepDirection(hand, age).scale(sweepLength(hand) * REACH));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || HANDS.isEmpty()) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() + partialTick;
        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();

        for (Hand hand : HANDS) {
            renderHand(poseStack, buffers, level, hand, view, time);
        }
    }

    private static ModelPart[] arm(boolean slim) {
        ModelPart[] cached = slim ? slimArm : wideArm;
        if (cached == null) {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER);
            cached = new ModelPart[]{root.getChild("right_arm"), root.getChild("right_sleeve")};
            for (ModelPart part : cached) {
                part.setPos(0.0F, 0.0F, 0.0F);
                part.setRotation(0.0F, 0.0F, 0.0F);
            }
            if (slim) {
                slimArm = cached;
            } else {
                wideArm = cached;
            }
        }
        return cached;
    }

    private static Vec3 turn(Vec3 direction, double angle) {
        return new Vec3(direction.x * Math.cos(angle) - direction.z * Math.sin(angle), direction.y, direction.z * Math.cos(angle) + direction.x * Math.sin(angle));
    }

    private static void renderHand(PoseStack poseStack, MultiBufferSource.BufferSource buffers, ClientLevel level, Hand hand, Vec3 view, float time) {
        float age = time - hand.start();
        float fade = Mth.clamp((hand.ticks() - age) / 6.0F, 0.0F, 1.0F) * Mth.clamp(age / 2.0F + 0.2F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }

        Entity user = level.getEntity(hand.userId());
        ResourceLocation texture = user instanceof AbstractClientPlayer player ? player.getSkin().texture() : DefaultPlayerSkin.getDefaultTexture();
        boolean slim = user instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(texture));
        int color = FastColor.ARGB32.color(Math.round(150.0F * fade), 225, 240, 255);
        Vec3 forward = hand.forward();
        Vec3 side = FlameCombat.side(forward);
        switch (hand.kind()) {
            case SwatterPayloads.HandPayload.BACKHAND -> {
                float length = Math.max(4.0F, hand.size() * 1.5F);
                float swing = Mth.clamp(age / FlySwatterQuirk.BACKHAND_HIT, 0.0F, 1.25F);
                double angle = Math.toRadians(70.0D) * (1.0D - swing * 2.0D);
                Vec3 center = handAnchor(level, hand);
                Vec3 shoulder = center.subtract(forward.scale(length * REACH)).add(0.0D, 0.4D, 0.0D);
                Vec3 direction = turn(forward, angle);
                draw(poseStack, consumer, level, slim, shoulder, view, direction, FlameCombat.side(direction), length, color);
            }
            case SwatterPayloads.HandPayload.SWEEP -> {
                Vec3 direction = sweepDirection(hand, age);
                draw(poseStack, consumer, level, slim, sweepShoulder(level, hand), view, direction, FlameCombat.side(direction).reverse(), sweepLength(hand), color);
            }
            case SwatterPayloads.HandPayload.SWAT -> {
                float length = Math.max(3.5F, hand.size() * 1.3F);
                float drop = Mth.clamp(age / FlySwatterQuirk.SWAT_HIT, 0.0F, 1.0F);
                float eased = drop * drop * drop;
                Vec3 direction = new Vec3(0.0D, -1.0D, 0.0D).add(forward.scale(0.35D)).normalize();
                Vec3 palm = handAnchor(level, hand).add(0.0D, (1.0F - eased) * length * 0.9F, 0.0D);
                draw(poseStack, consumer, level, slim, palm.subtract(direction.scale(length * REACH)), view, direction, forward, length, color);
            }
            default -> {
                float length = hand.size() * 1.1F;
                float drop = Mth.clamp(age / FlySwatterQuirk.SLAM_HIT, 0.0F, 1.0F);
                float eased = drop * drop * drop;
                float press = age > FlySwatterQuirk.SLAM_HIT ? Mth.clamp((age - FlySwatterQuirk.SLAM_HIT) / 4.0F, 0.0F, 1.0F) * 0.4F : 0.0F;
                Vec3 direction = new Vec3(0.0D, -1.0D, 0.0D).add(forward.scale(0.5D)).normalize();
                Vec3 palm = hand.at().add(0.0D, length * 0.12F + (1.0F - eased) * length * 1.2F - press, 0.0D);
                draw(poseStack, consumer, level, slim, palm.subtract(direction.scale(length * REACH)), view, direction, forward, length, color);
            }
        }
        buffers.endBatch();
    }

    private static void draw(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, boolean slim, Vec3 shoulder, Vec3 view, Vec3 direction, Vec3 front, float length, int color) {
        Vec3 y = direction.normalize().reverse();
        Vec3 z = front.subtract(y.scale(front.dot(y)));
        z = (z.lengthSqr() < 1.0E-6D ? FlameCombat.side(y) : z.normalize()).reverse();
        Vec3 x = y.cross(z);
        Matrix3f basis = new Matrix3f((float) x.x, (float) x.y, (float) x.z, (float) y.x, (float) y.y, (float) y.z, (float) z.x, (float) z.y, (float) z.z);
        float scale = length / 0.75F;
        int packed = LevelRenderer.getLightColor(level, BlockPos.containing(shoulder.add(direction.scale(length * 0.5D))));
        int light = LightTexture.pack(Math.max(LightTexture.block(packed), 12), LightTexture.sky(packed));
        poseStack.pushPose();
        poseStack.translate(shoulder.x - view.x, shoulder.y - view.y, shoulder.z - view.z);
        poseStack.mulPose(new Quaternionf().setFromNormalized(basis));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(slim ? 0.03125F : 0.0625F, 0.125F, 0.0F);
        for (ModelPart part : arm(slim)) {
            part.render(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);
        }
        poseStack.popPose();
    }

    public static void poseModel(PlayerModel<?> model, LivingEntity entity, float ageInTicks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || HANDS.isEmpty()) {
            return;
        }
        float time = level.getGameTime() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        for (Hand hand : HANDS) {
            if (hand.userId() != entity.getId()) {
                continue;
            }
            float age = time - hand.start();
            float blend = Mth.clamp(age / 1.5F, 0.0F, 1.0F) * Mth.clamp((hand.ticks() - 4.0F - age) / 3.0F, 0.0F, 1.0F);
            switch (hand.kind()) {
                case SwatterPayloads.HandPayload.BACKHAND -> {
                    float swing = Mth.clamp(age / FlySwatterQuirk.BACKHAND_HIT, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, -1.45F, Mth.lerp(swing, -0.9F, 0.9F), 0.0F);
                }
                case SwatterPayloads.HandPayload.SWEEP -> {
                    float swing = Mth.clamp(age / FlySwatterQuirk.SWEEP_TICKS, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, -1.5F, Mth.lerp(swing, -1.2F, 1.2F), 0.0F);
                }
                case SwatterPayloads.HandPayload.SWAT -> {
                    float drop = Mth.clamp(age / FlySwatterQuirk.SWAT_HIT, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(drop * drop, -2.9F, -0.9F), -0.1F, 0.1F);
                }
                default -> {
                    float drop = Mth.clamp(age / FlySwatterQuirk.SLAM_HIT, 0.0F, 1.0F);
                    float x = Mth.lerp(drop * drop, -3.0F, -0.7F);
                    setArm(model.rightArm, blend, x, -0.2F, 0.15F);
                    setArm(model.leftArm, blend, x, 0.2F, -0.15F);
                }
            }
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    private static void setArm(ModelPart arm, float blend, float x, float y, float z) {
        if (blend <= 0.0F) {
            return;
        }
        arm.xRot = Mth.lerp(blend, arm.xRot, x);
        arm.yRot = Mth.lerp(blend, arm.yRot, y);
        arm.zRot = Mth.lerp(blend, arm.zRot, z);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake <= 0.02F) {
            return;
        }
        event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5F) * shake);
        event.setYaw(event.getYaw() + (RANDOM.nextFloat() - 0.5F) * shake);
        event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5F) * shake * 0.5F);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        HANDS.clear();
        shake = 0.0F;
        SwatterPayloads.getClientHands().clear();
        SwatterPayloads.getClientImpacts().clear();
    }

}

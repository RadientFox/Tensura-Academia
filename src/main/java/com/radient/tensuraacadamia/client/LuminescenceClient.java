package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.LuminescenceQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.LuminescenceQuirk.LightPayloads;
import com.radient.tensuraacadamia.entity.LightLanceEntity;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.client.entity.projectile.magic.MagicArrowRenderer;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class LuminescenceClient {

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation LANCE_TEXTURE = ResourceLocation.fromNamespaceAndPath("tensura", "textures/entity/projectiles/light_arrow.png");
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("boss_bar/white_background");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final ResourceLocation FLASH = ResourceLocation.withDefaultNamespace("boss_bar/yellow_progress");
    private static final int BAR_WIDTH = 60;
    private static final int FLASH_TICKS = 10;
    private static final int GOLD = 0xFFF2B0;
    private static final RandomSource RANDOM = RandomSource.create();

    private record Flash(Vec3 at, float radius, boolean charged, long start) {}

    private static final List<Flash> FLASHES = new ArrayList<>();
    private static final Map<Integer, Long> AFTERGLOW = new HashMap<>();
    private static float pureSpeed;

    private LuminescenceClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LightLanceEntity.TYPE.get(), LanceRenderer::new);
    }

    private static RenderType glow() {
        return RenderType.entityTranslucentEmissive(WHITE);
    }

    public static boolean isGlowing(Entity entity) {
        if (entity instanceof LivingEntity living && LuminescenceQuirk.isGlowing(living)) {
            return true;
        }
        Long until = AFTERGLOW.get(entity.getId());
        return until != null && entity.level().getGameTime() < until;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            clear();
            return;
        }

        LightPayloads.PurePayload pure = LightPayloads.takeClientPure();
        if (pure != null) {
            if (!pure.active() && pureSpeed > 0.0F && minecraft.player != null) {
                minecraft.player.setDeltaMovement(minecraft.player.getDeltaMovement().scale(0.2D));
            }
            pureSpeed = pure.active() ? pure.speed() : 0.0F;
        }
        if (minecraft.isPaused()) {
            return;
        }

        long now = level.getGameTime();
        for (LightPayloads.FlashPayload payload : LightPayloads.getClientFlashes()) {
            FLASHES.add(new Flash(payload.at(), payload.radius(), payload.charged(), now));
        }
        LightPayloads.getClientFlashes().clear();
        FLASHES.removeIf(flash -> now > flash.start() + FLASH_TICKS || flash.start() > now);
        for (LightPayloads.AfterglowPayload payload : LightPayloads.getClientAfterglows()) {
            AFTERGLOW.put(payload.entityId(), now + payload.ticks());
        }
        LightPayloads.getClientAfterglows().clear();
        AFTERGLOW.values().removeIf(until -> until <= now);

        for (Player player : level.players()) {
            if (LuminescenceQuirk.isPureLight(player)) {
                Vec3 at = player.getBoundingBox().getCenter();
                level.addParticle(ParticleTypes.END_ROD, at.x + RANDOM.nextGaussian() * 0.2D, at.y + RANDOM.nextGaussian() * 0.2D, at.z + RANDOM.nextGaussian() * 0.2D, 0.0D, 0.0D, 0.0D);
                level.addParticle(TensuraParticleTypes.SOLAR_FLASH.get(), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            } else if (LuminescenceQuirk.isGlowing(player) && RANDOM.nextInt(4) == 0) {
                double x = player.getX() + (RANDOM.nextDouble() - 0.5D) * player.getBbWidth() * 1.4D;
                double y = player.getY() + RANDOM.nextDouble() * player.getBbHeight();
                double z = player.getZ() + (RANDOM.nextDouble() - 0.5D) * player.getBbWidth() * 1.4D;
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.01D, 0.0D);
            }
        }
        for (Integer id : AFTERGLOW.keySet()) {
            Entity entity = level.getEntity(id);
            if (entity != null && RANDOM.nextInt(5) == 0) {
                level.addParticle(ParticleTypes.WAX_OFF, entity.getX() + (RANDOM.nextDouble() - 0.5D) * entity.getBbWidth(), entity.getY() + RANDOM.nextDouble() * entity.getBbHeight(),
                        entity.getZ() + (RANDOM.nextDouble() - 0.5D) * entity.getBbWidth(), 0.0D, 0.0D, 0.0D);
            }
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LightLanceEntity lance) {
                Vec3 at = lance.position().add(0.0D, lance.getBbHeight() * 0.5D, 0.0D);
                level.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (pureSpeed <= 0.0F || !(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        player.setDeltaMovement(player.getLookAngle().scale(pureSpeed));
        player.fallDistance = 0.0F;
        player.setOnGround(false);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (LuminescenceQuirk.isPureLight(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && LuminescenceQuirk.isPureLight(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() + partialTick;
        Vec3 view = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = null;
        for (Player player : level.players()) {
            if (!LuminescenceQuirk.isPureLight(player) || player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) {
                continue;
            }
            if (consumer == null) {
                consumer = buffers.getBuffer(glow());
            }
            Vec3 at = player.getPosition(partialTick).add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
            orb(poseStack, consumer, at, view, time, 0.9F, 1.0F);
        }
        for (Flash flash : FLASHES) {
            if (consumer == null) {
                consumer = buffers.getBuffer(glow());
            }
            float age = (time - flash.start()) / FLASH_TICKS;
            float size = flash.radius() * 2.0F * Mth.sqrt(Mth.clamp(age, 0.0F, 1.0F));
            orb(poseStack, consumer, flash.at(), view, time, size, 1.0F - age);
        }
        if (consumer != null) {
            buffers.endBatch(glow());
        }
    }

    private static void orb(PoseStack poseStack, VertexConsumer consumer, Vec3 at, Vec3 view, float time, float size, float alpha) {
        if (alpha <= 0.02F || size <= 0.01F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(at.x - view.x, at.y - view.y, at.z - view.z);
        for (int i = 0; i < 3; i++) {
            float layer = size * (1.0F - i * 0.28F);
            int color = FrostClient.IceModels.alpha((i == 2 ? 0xFFFFFFFF : 0xFF000000 | GOLD), alpha * (0.35F + i * 0.25F));
            poseStack.pushPose();
            poseStack.mulPose(new Quaternionf().rotationXYZ(time * 0.11F * (i + 1), time * 0.17F + i, time * 0.07F * (i + 1)));
            FrostClient.IceModels.box(poseStack, consumer, color, -layer * 0.5F, -layer * 0.5F, -layer * 0.5F, layer, layer, layer, LightTexture.FULL_BRIGHT);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.level == null) {
            return;
        }
        ManasSkillInstance instance = LuminescenceQuirk.getLuminescence(player).orElse(null);
        if (instance == null || !instance.isMastered(player)) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * (FlameClient.getHeatBars(player) + FrostClient.getColdBars(player) + PlusUltraClient.getUltraBars(player)
                + SpringlikeLimbsClient.getSpringBars(player) + ComicClient.getThroatBars(player) + SprayBottleClient.getLiquidBars(player));
        graphics.blitSprite(BACKGROUND, 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * LuminescenceQuirk.getLight(instance) / LuminescenceQuirk.getMaxLight()), 0, BAR_WIDTH);
        ResourceLocation progress = LuminescenceQuirk.isCharging(instance) && minecraft.level.getGameTime() / 4L % 2L == 0L ? FLASH : PROGRESS;
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
    }

    public static int getLightBars(Player player) {
        return LuminescenceQuirk.getLuminescence(player).filter(instance -> instance.isMastered(player)).isPresent() ? 1 : 0;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        FLASHES.clear();
        AFTERGLOW.clear();
        pureSpeed = 0.0F;
        LightPayloads.clearClient();
    }

    public static final class LanceRenderer extends EntityRenderer<LightLanceEntity> {

        private final ModelPart spike;

        public LanceRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.spike = context.bakeLayer(MagicArrowRenderer.ARROW).getChild("spike");
        }

        @Override
        public void render(LightLanceEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            Vec3 motion = entity.getDeltaMovement();
            float size = entity.getSize();
            poseStack.pushPose();
            poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
            poseStack.mulPose(Axis.YP.rotationDegrees(-((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) + 90.0F)));
            poseStack.mulPose(Axis.XP.rotationDegrees(-((float) (Mth.atan2(motion.horizontalDistance(), motion.y) * Mth.RAD_TO_DEG) - 90.0F)));
            poseStack.scale(1.6F * size, 1.6F * size, 3.2F * size);
            poseStack.translate(0.0D, -0.25D, 0.0D);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucentEmissive(LANCE_TEXTURE));
            this.spike.render(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(LightLanceEntity entity) {
            return LANCE_TEXTURE;
        }

    }

}

package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.SoulQuirk.Pino;
import com.radient.tensuraacadamia.ability.unique.quirks.SoulQuirk.SoulPayloads;
import com.radient.tensuraacadamia.entity.PinoEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ParrotModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ParrotRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Parrot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class SoulClient {

    private static final int CAMERA_WAIT = 40;

    private static int controlled = -1;
    private static int pending = -1;
    private static int waited;
    private static float forward;
    private static float strafe;
    private static float vertical;

    private SoulClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PinoEntity.TYPE.get(), ParrotRenderer::new);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new ShoulderLayer(renderer, event.getEntityModels()));
            }
        }
    }

    public static boolean isControlling() {
        return controlled >= 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            controlled = -1;
            pending = -1;
            return;
        }

        if (SoulPayloads.takeCameraChange()) {
            pending = SoulPayloads.getClientCamera();
            waited = 0;
            if (pending < 0) {
                release(minecraft, player);
            }
        }

        if (pending >= 0) {
            Entity entity = minecraft.level.getEntity(pending);
            if (entity instanceof PinoEntity pino) {
                controlled = pino.getId();
                pending = -1;
                minecraft.setCameraEntity(pino);
            } else if (++waited > CAMERA_WAIT) {
                pending = -1;
            }
        }

        if (controlled < 0) {
            return;
        }
        Entity pino = minecraft.level.getEntity(controlled);
        if (!(pino instanceof PinoEntity) || pino.isRemoved() || !player.isAlive()) {
            release(minecraft, player);
            return;
        }
        PacketDistributor.sendToServer(new SoulPayloads.ControlPayload(forward, strafe, vertical, player.getYRot(), player.getXRot()));
    }

    private static void release(Minecraft minecraft, LocalPlayer player) {
        controlled = -1;
        if (minecraft.getCameraEntity() != player) {
            minecraft.setCameraEntity(player);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (controlled < 0) {
            return;
        }

        Input input = event.getInput();
        forward = input.forwardImpulse;
        strafe = input.leftImpulse;
        vertical = (input.jumping ? 1.0F : 0.0F) - (input.shiftKeyDown ? 1.0F : 0.0F);
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.jumping = false;
        input.shiftKeyDown = false;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (controlled < 0 || minecraft.player == null || minecraft.level == null || !(minecraft.level.getEntity(controlled) instanceof PinoEntity pino)) {
            return;
        }

        LocalPlayer player = minecraft.player;
        pino.setYRot(player.getYRot());
        pino.yRotO = player.yRotO;
        pino.setXRot(player.getXRot());
        pino.xRotO = player.xRotO;
        pino.yHeadRot = player.getYRot();
        pino.yHeadRotO = player.yRotO;
        pino.yBodyRot = player.getYRot();
        pino.yBodyRotO = player.yRotO;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (controlled >= 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        controlled = -1;
        pending = -1;
        SoulPayloads.clearClient();
        SoulPayloads.takeCameraChange();
    }

    private static final class ShoulderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        private final ParrotModel model;

        private ShoulderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
            super(parent);
            this.model = new ParrotModel(models.bakeLayer(ModelLayers.PARROT));
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible() || !Pino.isOnShoulder(player)) {
                return;
            }

            boolean left = player.getShoulderEntityLeft().isEmpty();
            poseStack.pushPose();
            poseStack.translate(left ? 0.4F : -0.4F, player.isCrouching() ? -1.3F : -1.5F, 0.0F);
            VertexConsumer consumer = buffers.getBuffer(this.model.renderType(ParrotRenderer.getVariantTexture(Parrot.Variant.byId(Pino.getColor(player)))));
            this.model.renderOnShoulder(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, limbSwing, limbSwingAmount, netHeadYaw, headPitch, player.tickCount);
            poseStack.popPose();
        }
    }

}

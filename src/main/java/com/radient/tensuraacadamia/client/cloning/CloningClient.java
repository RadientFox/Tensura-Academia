package com.radient.tensuraacadamia.client.cloning;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.extra.cloning.CloningPayloads;
import com.radient.tensuraacadamia.ability.extra.cloning.CloningRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import org.joml.Vector3f;


@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class CloningClient {

    private static final int GREEN = 0xFF4FD64A;
    private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation FLOWING = ResourceLocation.withDefaultNamespace("block/water_flow");
    private static final ResourceLocation OVERLAY = ResourceLocation.withDefaultNamespace("block/water_overlay");
    private static final ResourceLocation UNDERWATER = ResourceLocation.withDefaultNamespace("textures/misc/underwater.png");

    private static float sleep;
    private static float sleepO;

    private CloningClient() {
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOWING;
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return OVERLAY;
            }

            @Override
            public ResourceLocation getRenderOverlayTexture(Minecraft minecraft) {
                return UNDERWATER;
            }

            @Override
            public int getTintColor() {
                return GREEN;
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.16F, 0.42F, 0.18F);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {
                RenderSystem.setShaderFogStart(-8.0F);
                RenderSystem.setShaderFogEnd(36.0F);
            }
        }, CloningRegistry.INCUBATION_TYPE.get());
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(CloningRegistry.INCUBATION_FLUID.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(CloningRegistry.FLOWING_INCUBATION_FLUID.get(), RenderType.translucent());
        });
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register(new DynamicFluidContainerModel.Colors(), CloningRegistry.INCUBATION_BUCKET.get());
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float fade = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), sleepO, sleep);
        if (fade <= 0.0F) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int alpha = (int) (fade * fade * 235.0F);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | 0x020803);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(CloningRegistry.DNA_SEQUENCER_MENU.get(), DnaSequencerScreen::new);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            CloningPayloads.clearClient();
            sleep = 0.0F;
        }
        sleepO = sleep;
        sleep = Mth.clamp(sleep + (CloningPayloads.isClientAsleep() ? 1.0F / 40.0F : -1.0F / 20.0F), 0.0F, 1.0F);

        CloningPayloads.ClonesPayload payload = CloningPayloads.takeClientClones();
        if (payload == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof ClonesScreen screen) {
            screen.setEntries(payload.entries());
        } else if (minecraft.screen == null) {
            minecraft.setScreen(new ClonesScreen(payload.entries()));
        }
    }

}

package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.ComicQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.ComicQuirk.ComicPayloads;
import com.radient.tensuraacadamia.entity.ComicWordEntity;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class ComicClient {

    private static final ResourceLocation[] BACKGROUND = {
            ResourceLocation.withDefaultNamespace("boss_bar/pink_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/yellow_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/red_background")
    };
    private static final ResourceLocation[] PROGRESS = {
            ResourceLocation.withDefaultNamespace("boss_bar/pink_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/yellow_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/red_progress")
    };
    private static final ResourceLocation FLASH = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final int BAR_WIDTH = 60;
    private static final float WORD_SCALE = 0.06F;
    private static final float POP_SCALE = 0.04F;
    private static final float POP_RISE = 0.8F;
    private static final RandomSource RANDOM = RandomSource.create();
    private record Pop(Vec3 at, int kind, float size, int ticks, long start, float tilt) {}

    private static final List<Pop> POPS = new ArrayList<>();

    private ComicClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ComicWordEntity.TYPE.get(), WordRenderer::new);
    }

    static int fill(int kind) {
        return switch (kind) {
            case ComicQuirk.BOING -> 0x8CFF5A;
            case ComicQuirk.KA_BOOM -> 0xFFD526;
            case ComicQuirk.ZAP -> 0xFFF7A0;
            case ComicQuirk.ZZZ, ComicQuirk.SNORE -> 0xC8ECFF;
            case ComicQuirk.SMOOCH -> 0xFF8CC0;
            default -> 0xFFFFFF;
        };
    }

    static int outline(int kind) {
        return switch (kind) {
            case ComicQuirk.BOING -> 0x1C6B1A;
            case ComicQuirk.KA_BOOM -> 0xD92B00;
            case ComicQuirk.ZAP -> 0x1550C8;
            case ComicQuirk.ZZZ, ComicQuirk.SNORE -> 0x2B3590;
            case ComicQuirk.SMOOCH -> 0xA0124C;
            default -> 0x000000;
        };
    }

    private static int darker(int color) {
        int r = (color >> 16 & 0xFF) * 3 / 5;
        int g = (color >> 8 & 0xFF) * 3 / 5;
        int b = (color & 0xFF) * 3 / 5;
        return r << 16 | g << 8 | b;
    }

    // Darker copies behind the outlined word
    // gives it like a thick comic book feel
    static void drawWord(PoseStack poseStack, MultiBufferSource buffers, Font font, Quaternionf facing, int kind, float scale, float alpha, float tilt) {
        int opacity = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
        if (opacity < 8) {
            return;
        }
        FormattedCharSequence text = Component.literal(ComicQuirk.word(kind)).withStyle(ChatFormatting.BOLD).getVisualOrderText();
        float x = -font.width(text) / 2.0F;
        int back = opacity << 24 | darker(outline(kind));
        poseStack.pushPose();
        poseStack.mulPose(facing);
        poseStack.mulPose(Axis.ZP.rotationDegrees(tilt));
        poseStack.scale(scale, -scale, scale);
        for (int layer = 3; layer >= 1; layer--) {
            font.drawInBatch(text, x + layer * 0.7F, -4.5F + layer * 0.7F, back, false, poseStack.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        font.drawInBatch8xOutline(text, x, -4.5F, opacity << 24 | fill(kind), opacity << 24 | outline(kind), poseStack.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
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
        for (ComicPayloads.PopPayload payload : ComicPayloads.getClientPops()) {
            POPS.add(new Pop(payload.at(), payload.kind(), payload.size(), payload.ticks(), now, (RANDOM.nextFloat() - 0.5F) * 24.0F));
        }
        ComicPayloads.getClientPops().clear();
        POPS.removeIf(pop -> now > pop.start() + pop.ticks() || pop.start() > now);

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ComicWordEntity word) {
                trail(level, word);
            }
        }
    }

    private static void trail(ClientLevel level, ComicWordEntity word) {
        Vec3 at = word.getBoundingBox().getCenter().subtract(word.getDeltaMovement().scale(0.5D));
        RandomSource random = level.getRandom();
        switch (word.getKind()) {
            case ComicQuirk.KA_BOOM -> {
                level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, random.nextGaussian() * 0.02D, 0.02D, random.nextGaussian() * 0.02D);
                level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, random.nextGaussian() * 0.02D, 0.02D, random.nextGaussian() * 0.02D);
            }
            case ComicQuirk.ZAP -> level.addParticle(random.nextInt(3) == 0 ? TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get() : ParticleTypes.ELECTRIC_SPARK,
                    at.x + random.nextGaussian() * 0.2D, at.y + random.nextGaussian() * 0.2D, at.z + random.nextGaussian() * 0.2D, 0.0D, 0.0D, 0.0D);
            case ComicQuirk.SMOOCH -> {
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.HEART, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
                }
            }
            default -> level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, random.nextGaussian() * 0.01D, 0.0D, random.nextGaussian() * 0.01D);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || POPS.isEmpty() || level == null) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 camera = event.getCamera().getPosition();
        Quaternionf facing = event.getCamera().rotation();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        long now = level.getGameTime();
        for (Pop pop : POPS) {
            float age = now - pop.start() + partialTick;
            float life = age / Math.max(1, pop.ticks());
            float grow = age < 3.0F ? 0.4F + age / 3.0F * 0.9F : age < 6.0F ? 1.3F - (age - 3.0F) / 3.0F * 0.3F : 1.0F;
            float alpha = life < 0.65F ? 1.0F : 1.0F - (life - 0.65F) / 0.35F;
            Vec3 at = pop.at().add(0.0D, life * POP_RISE * (pop.kind() == ComicQuirk.SNORE ? 1.6F : 1.0F), 0.0D).subtract(camera);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            drawWord(poseStack, buffers, minecraft.font, facing, pop.kind(), POP_SCALE * pop.size() * grow, alpha, pop.tilt());
            poseStack.popPose();
        }
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.level == null) {
            return;
        }
        ManasSkillInstance comic = ComicQuirk.getComic(player).orElse(null);
        if (!showsThroat(comic)) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * (FlameClient.getHeatBars(player) + FrostClient.getColdBars(player) + PlusUltraClient.getUltraBars(player) + SpringlikeLimbsClient.getSpringBars(player));
        double throat = ComicQuirk.getThroat(comic);
        int color = throat >= ComicQuirk.RAW_THROAT ? 2 : throat >= ComicQuirk.SORE_THROAT ? 1 : 0;
        graphics.blitSprite(BACKGROUND[color], 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND[color], 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * throat / ComicQuirk.MAX_THROAT), 0, BAR_WIDTH);
        boolean flash = throat >= ComicQuirk.MAX_THROAT && minecraft.level.getGameTime() / 4L % 2L == 0L;
        ResourceLocation progress = flash ? FLASH : PROGRESS[color];
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
        for (double mark : new double[]{ComicQuirk.SORE_THROAT, ComicQuirk.RAW_THROAT}) {
            int at = x + (int) Math.round(BAR_WIDTH * mark / ComicQuirk.MAX_THROAT);
            graphics.fill(at, y + 1, at + 1, y + 4, 0x88000000);
        }
    }

    private static boolean showsThroat(@Nullable ManasSkillInstance instance) {
        return instance != null;
    }

    public static int getThroatBars(Player player) {
        return showsThroat(ComicQuirk.getComic(player).orElse(null)) ? 1 : 0;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        POPS.clear();
        ComicPayloads.getClientPops().clear();
    }

    public static final class WordRenderer extends EntityRenderer<ComicWordEntity> {

        public WordRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ComicWordEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            float age = entity.tickCount + partialTick;
            poseStack.pushPose();
            poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
            float scale = WORD_SCALE * (1.0F + Mth.sin(age * 0.7F) * 0.06F) * Math.min(1.0F, 0.3F + age * 0.25F);
            drawWord(poseStack, buffers, Minecraft.getInstance().font, this.entityRenderDispatcher.cameraOrientation(), entity.getKind(), scale, 1.0F, Mth.sin(age * 0.35F) * 9.0F);
            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(ComicWordEntity entity) {
            return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
        }

    }

}

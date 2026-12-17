package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.SprayBottleQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.SprayBottleQuirk.SprayPayload;
import com.radient.tensuraacadamia.ability.unique.quirks.SprayBottleQuirk.SprayPayloads;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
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
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class SprayBottleClient {

    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final ResourceLocation[] BACKGROUND = {
            ResourceLocation.withDefaultNamespace("boss_bar/blue_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/green_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/yellow_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/pink_background")
    };
    private static final ResourceLocation[] PROGRESS = {
            ResourceLocation.withDefaultNamespace("boss_bar/blue_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/green_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/yellow_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/pink_progress")
    };
    private static final int BAR_WIDTH = 60;
    private static final float SEGMENT = 0.9F;
    private static final RandomSource RANDOM = RandomSource.create();

    private record Spray(int userId, Vec3 from, Vec3 to, int kind, int liquid, int mixture, float width, int ticks, long start) {}

    private static final List<Spray> SPRAYS = new ArrayList<>();

    private SprayBottleClient() {
    }

    static int color(int liquid) {
        return switch (liquid) {
            case SprayBottleQuirk.POISON -> 0x5BC43A;
            case SprayBottleQuirk.CORROSION -> 0xCFD83C;
            case SprayBottleQuirk.MEDICINAL -> 0xFF86BC;
            default -> 0x3F8EFF;
        };
    }

    private static RenderType type() {
        return RenderType.entityTranslucent(WATER_TEXTURE);
    }

    private static Vector3f rgb(int color) {
        return new Vector3f((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
    }

    private static ParticleOptions drop(int liquid) {
        return switch (liquid) {
            case SprayBottleQuirk.POISON -> ParticleTypes.ITEM_SLIME;
            case SprayBottleQuirk.CORROSION -> TensuraParticleTypes.FALLING_ACID.get();
            case SprayBottleQuirk.MEDICINAL -> TensuraParticleTypes.FALLING_HEAL_DROP.get();
            default -> ParticleTypes.FALLING_WATER;
        };
    }

    private static Vec3 nozzle(ClientLevel level, Spray spray, float partialTick) {
        Entity user = level.getEntity(spray.userId());
        if (!(user instanceof LivingEntity living)) {
            return spray.from();
        }
        Vec3 look = living.getViewVector(partialTick);
        return living.getEyePosition(partialTick).add(look.scale(0.35D)).subtract(0.0D, 0.05D, 0.0D);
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
        for (SprayPayload payload : SprayPayloads.getClientSprays()) {
            Spray spray = new Spray(payload.userId(), payload.from(), payload.to(), payload.kind(), payload.liquid(), payload.mixture(), payload.width(), payload.ticks(), now);
            SPRAYS.add(spray);
            splash(level, spray);
        }
        SprayPayloads.getClientSprays().clear();
        SPRAYS.removeIf(spray -> now > spray.start() + spray.ticks() || spray.start() > now);
        for (Spray spray : SPRAYS) {
            particles(level, spray, now - spray.start());
        }
    }

    private static void particles(ClientLevel level, Spray spray, long age) {
        Vec3 from = nozzle(level, spray, 1.0F);
        Vec3 path = spray.to().subtract(from);
        double length = path.length();
        if (length < 0.1D) {
            return;
        }
        Vec3 direction = path.scale(1.0D / length);
        RandomSource random = level.getRandom();
        if (spray.kind() == SprayPayload.MIST) {
            if (age > 8) {
                return;
            }
            for (int i = 0; i < 10; i++) {
                double along = random.nextDouble() * length;
                double spread = along / length * spray.width();
                Vec3 at = from.add(direction.scale(along)).add(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread);
                Vec3 speed = direction.scale(0.25D + random.nextDouble() * 0.2D);
                level.addParticle(new DustParticleOptions(rgb(color(i % 3 == 0 && spray.mixture() >= 0 ? spray.mixture() : spray.liquid())), 1.6F), at.x, at.y, at.z, speed.x, speed.y, speed.z);
            }
            return;
        }

        int count = spray.kind() == SprayPayload.JET ? 8 : 4;
        for (int i = 0; i < count; i++) {
            double along = random.nextDouble() * length;
            Vec3 at = from.add(direction.scale(along)).add(random.nextGaussian() * spray.width() * 0.6D, random.nextGaussian() * spray.width() * 0.6D, random.nextGaussian() * spray.width() * 0.6D);
            int liquid = i % 2 == 1 && spray.mixture() >= 0 ? spray.mixture() : spray.liquid();
            level.addParticle(drop(liquid), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            Vec3 speed = direction.scale(0.6D);
            level.addParticle(new DustParticleOptions(rgb(color(liquid)), 0.9F), at.x, at.y, at.z, speed.x, speed.y, speed.z);
        }
        Vec3 end = spray.to();
        for (int i = 0; i < count / 2; i++) {
            level.addParticle(ParticleTypes.SPLASH, end.x, end.y, end.z, random.nextGaussian() * 0.2D, 0.2D + random.nextDouble() * 0.2D, random.nextGaussian() * 0.2D);
        }
    }

    private static void splash(ClientLevel level, Spray spray) {
        Vec3 at = spray.to();
        RandomSource random = level.getRandom();
        if (spray.kind() == SprayPayload.MIST) {
            double radius = spray.width();
            for (int i = 0; i < 60 + radius * 20; i++) {
                double x = at.x + (random.nextDouble() * 2.0D - 1.0D) * radius;
                double y = at.y + (random.nextDouble() * 2.0D - 1.0D) * radius * 0.7D;
                double z = at.z + (random.nextDouble() * 2.0D - 1.0D) * radius;
                int liquid = i % 3 == 0 && spray.mixture() >= 0 ? spray.mixture() : spray.liquid();
                level.addParticle(new DustParticleOptions(rgb(color(liquid)), 2.2F), x, y, z, random.nextGaussian() * 0.01D, 0.005D, random.nextGaussian() * 0.01D);
                if (i % 4 == 0) {
                    level.addParticle(drop(liquid), x, y, z, 0.0D, 0.0D, 0.0D);
                }
            }
            return;
        }
        int splashes = spray.kind() == SprayPayload.JET ? 30 : 12;
        for (int i = 0; i < splashes; i++) {
            level.addParticle(ParticleTypes.SPLASH, at.x, at.y, at.z, random.nextGaussian() * 0.3D, 0.2D + random.nextDouble() * 0.3D, random.nextGaussian() * 0.3D);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SPRAYS.isEmpty() || level == null) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() + partialTick;
        Vec3 view = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(type());
        for (Spray spray : SPRAYS) {
            if (spray.kind() == SprayPayload.MIST) {
                continue;
            }
            float age = time - spray.start();
            float reach = Mth.clamp(age / 2.0F, 0.0F, 1.0F);
            float fade = Mth.clamp((spray.ticks() - age) / 5.0F, 0.0F, 1.0F);
            Vec3 from = nozzle(level, spray, partialTick);
            Vec3 path = spray.to().subtract(from);
            float length = (float) path.length() * reach;
            if (length < 0.05F || fade <= 0.0F) {
                continue;
            }
            Vec3 direction = path.normalize();
            int outer = spray.mixture() >= 0 ? spray.mixture() : spray.liquid();
            stream(poseStack, consumer, level, from, direction, length, spray.width() * fade, 0xC0000000 | color(outer), view, time, 1.0F);
            stream(poseStack, consumer, level, from, direction, length, spray.width() * 0.55F * fade, 0xFF000000 | color(spray.liquid()), view, time, 1.7F);
        }
        buffers.endBatch(type());
    }

    private static void stream(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Vec3 from, Vec3 direction, float length, float width, int color, Vec3 view, float time, float wobble) {
        if (width <= 0.01F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(from.x - view.x, from.y - view.y, from.z - view.z);
        poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) direction.x, (float) direction.y, (float) direction.z));
        int pieces = Math.max(1, Mth.ceil(length / SEGMENT));
        float piece = length / pieces;
        for (int i = 0; i < pieces; i++) {
            float pulse = 1.0F + Mth.sin(time * 1.3F * wobble - i * 0.9F) * 0.18F;
            float w = width * pulse * (i == 0 ? 0.7F : 1.0F);
            Vec3 at = from.add(direction.scale(piece * (i + 0.5F)));
            FrostClient.IceModels.box(poseStack, consumer, color, -w * 0.5F, piece * i, -w * 0.5F, w, piece * 1.05F, w, FrostClient.light(level, at));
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
        ManasSkillInstance bottle = SprayBottleQuirk.getSprayBottle(player).orElse(null);
        if (bottle == null) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * (FlameClient.getHeatBars(player) + FrostClient.getColdBars(player) + PlusUltraClient.getUltraBars(player)
                + SpringlikeLimbsClient.getSpringBars(player) + ComicClient.getThroatBars(player));
        int main = SprayBottleQuirk.getMain(bottle);
        graphics.blitSprite(BACKGROUND[main], 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND[main], 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * SprayBottleQuirk.getLiquid(bottle) / SprayBottleQuirk.getMaxLiquid(bottle, player)), 0, BAR_WIDTH);
        if (fill > 0) {
            graphics.blitSprite(PROGRESS[main], 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(PROGRESS[main], 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
        int mixture = SprayBottleQuirk.getMixture(bottle);
        if (mixture >= 0) {
            graphics.fill(x, y - 2, x + BAR_WIDTH, y - 1, 0xFF000000 | color(mixture));
        }
    }

    public static int getLiquidBars(Player player) {
        return SprayBottleQuirk.getSprayBottle(player).isPresent() ? 1 : 0;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        SPRAYS.clear();
        SprayPayloads.getClientSprays().clear();
    }

}

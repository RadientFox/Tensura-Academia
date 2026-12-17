package com.radient.tensuraacadamia.quirks.beast;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class CryptidImpactClient {
    private static final int DURATION = 22;
    private static final List<Impact> IMPACTS = new ArrayList<>();

    private record Impact(ClientLevel level, long start, Vec3 center) {}

    private CryptidImpactClient() {}

    static void show(Vec3 center) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) IMPACTS.add(new Impact(level, level.getGameTime(), center));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        IMPACTS.removeIf(impact -> impact.level != level || level.getGameTime() - impact.start >= DURATION);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || IMPACTS.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var type = RenderType.debugQuads();
        var vertices = buffers.getBuffer(type);
        Matrix4f matrix = event.getPoseStack().last().pose();
        for (Impact impact : IMPACTS) {
            if (impact.level != level || impact.center.distanceToSqr(camera) > 128 * 128) continue;
            double elapsed = level.getGameTime() - impact.start + partial;
            if (elapsed < 0 || elapsed >= DURATION) continue;
            Vec3 center = impact.center.subtract(camera);
            double progress = elapsed / DURATION;
            double radius = 0.8 + BeastQuirk.SLAM_HALF_WIDTH * progress;
            int fade = (int) (218 * (1 - progress * progress));
            ring(vertices, matrix, center.add(0, 0.13, 0), radius, 0.17, 0xDDBD8D, fade);
            ring(vertices, matrix, center.add(0, 0.08, 0), radius * 0.95, 0.50, 0xAE8964, fade / 3);
            if (elapsed > 3) {
                ring(vertices, matrix, center.add(0, 0.09, 0), radius * 0.76, 0.12, 0xE3C9A4, fade / 2);
            }
        }
        buffers.endBatch(type);
    }

    private static void ring(VertexConsumer vertices, Matrix4f matrix, Vec3 center, double radius, double width,
                             int color, int alpha) {
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            double a = Math.TAU * i / segments;
            double b = Math.TAU * (i + 1) / segments;
            point(vertices, matrix, center, radius - width, a, color, alpha);
            point(vertices, matrix, center, radius - width, b, color, alpha);
            point(vertices, matrix, center, radius + width, b, color, alpha);
            point(vertices, matrix, center, radius + width, a, color, alpha);
        }
    }

    private static void point(VertexConsumer vertices, Matrix4f matrix, Vec3 center, double radius, double angle,
                              int color, int alpha) {
        vertices.addVertex(matrix, (float) (center.x + radius * Math.cos(angle)), (float) center.y,
                (float) (center.z + radius * Math.sin(angle)))
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
    }
}

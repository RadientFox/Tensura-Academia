package com.radient.tensuraacadamia.quirks.shared.vfx;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;

import static com.radient.tensuraacadamia.quirks.shared.vfx.LightningVfxPayload.*;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class LightningVfxClient {
    private static final Map<Integer, Cast> ACTIVE = new HashMap<>();
    private static ClientLevel currentLevel;

    private record Cast(LightningVfxPayload payload, long start) {}

    private LightningVfxClient() {}

    static void show(LightningVfxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        syncLevel(level);
        if (payload.duration() <= 0) {
            ACTIVE.remove(payload.key());
            return;
        }
        ACTIVE.put(payload.key(), new Cast(payload, level.getGameTime()));
    }

    private static void syncLevel(ClientLevel level) {
        if (currentLevel != level) ACTIVE.clear();
        currentLevel = level;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        syncLevel(level);
        if (level == null) return;
        long now = level.getGameTime();
        ACTIVE.values().removeIf(cast -> now - cast.start >= cast.payload.duration());
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null || currentLevel != level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        var buffers = client.renderBuffers().bufferSource();
        RenderType type = RenderType.debugQuads();
        var glowBuffer = client.renderBuffers().crumblingBufferSource();
        double time = (level.getGameTime() % 4096) + partial;
        LightningDrawer base = new LightningDrawer(buffers.getBuffer(type), glowBuffer.getBuffer(LightningDrawer.GLOW),
                event.getPoseStack().last().pose(), camera, time, LightningDrawer.YELLOW);
        for (Map.Entry<Integer, Cast> entry : ACTIVE.entrySet()) {
            Cast cast = entry.getValue();
            LightningVfxPayload payload = cast.payload;
            double age = level.getGameTime() - cast.start + partial;
            if (age < 0 || age >= payload.duration()) continue;
            Entity follow = payload.follow() < 0 ? null : level.getEntity(payload.follow());
            Vec3 from = payload.from();
            if (follow != null) {
                Vec3 position = follow.getPosition(partial);
                from = payload.style() == POINTER ? position.add(payload.to())
                        : position.add(0, follow.getBbHeight() * 0.5, 0);
            }
            if (from.distanceToSqr(camera) > 128 * 128) continue;
            LightningDrawer draw = base.withPalette(payload.palette() == COBALT ? LightningDrawer.COBALT : LightningDrawer.YELLOW);
            long seed = cast.start * 37 + entry.getKey() * 101L;
            double life = age / payload.duration();
            switch (payload.style()) {
                case BOLT -> bolt(draw, from, payload.to(), payload.scale(), life, seed);
                case AURA -> aura(draw, from, follow, payload.scale(), level.getGameTime(), seed);
                case DISCHARGE -> discharge(draw, level, from, follow, payload.scale(), life, level.getGameTime(), seed);
                case POINTER -> pointer(draw, from, payload.scale(), level.getGameTime(), seed);
                case OVERLOAD -> overload(draw, level, from, payload.scale(), life, seed);
                default -> {}
            }
        }
        buffers.endBatch(type);
        glowBuffer.endBatch(LightningDrawer.GLOW);
    }

    private static void bolt(LightningDrawer draw, Vec3 from, Vec3 to, double width, double life, long seed) {
        double length = from.distanceTo(to);
        if (length < 0.05) return;
        double fade = 1 - life * 0.85;
        long flicker = seed + (long) (life * 8) * 13;
        draw.forkedBolt(from, to, 0.045 * width, 0.22 + length * 0.03, fade, flicker, Math.min(4, 1 + (int) (length / 4)));
        draw.flash(from, 0.22 * width, fade * 0.7);
        draw.flash(to, 0.32 * width, fade * 0.8);
        draw.sparks(to, 0.4 * width, fade * 0.8, flicker + 5, 4);
    }

    private static void aura(LightningDrawer draw, Vec3 center, Entity follow, double scale, long tick, long seed) {
        double height = follow == null ? 1.8 : follow.getBbHeight();
        double width = follow == null ? 0.6 : follow.getBbWidth();
        RandomSource random = RandomSource.create(seed + tick / 2 * 7919);
        int arcs = 2 + (int) Math.round(scale * 2);
        for (int i = 0; i < arcs; i++) {
            Vec3 a = center.add((random.nextDouble() - 0.5) * width * 1.3, (random.nextDouble() - 0.5) * height,
                    (random.nextDouble() - 0.5) * width * 1.3);
            Vec3 b = a.add((random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.3) * 0.7,
                    (random.nextDouble() - 0.5) * 0.8);
            draw.bolt(a, b, 0.016 * scale, 0.14, 0.85, seed + i * 31 + tick);
        }
        if (random.nextInt(3) == 0) draw.flash(center.add(0, height * 0.2, 0), 0.25 * scale, 0.25);
    }

    private static void discharge(LightningDrawer draw, ClientLevel level, Vec3 center, Entity follow, double radius,
                                  double life, long tick, long seed) {
        double fade = life < 0.85 ? 1 : (1 - life) / 0.15;
        double height = follow == null ? 1.8 : follow.getBbHeight();
        RandomSource random = RandomSource.create(seed + tick / 2 * 104729);
        int bolts = 5 + (int) (radius * 0.8);
        for (int i = 0; i < bolts; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double reach = radius * (0.35 + random.nextDouble() * 0.65);
            double x = center.x + Math.cos(angle) * reach, z = center.z + Math.sin(angle) * reach;
            double ground = ground(level, x, center.y, z);
            Vec3 start = center.add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.2) * height * 0.5,
                    (random.nextDouble() - 0.5) * 0.5);
            Vec3 end = new Vec3(x, ground, z);
            draw.forkedBolt(start, end, 0.05, 0.35 + reach * 0.05, fade * (0.75 + random.nextDouble() * 0.25),
                    seed + i * 53 + tick, 2);
            draw.flash(end, 0.35, fade * 0.6);
        }
        aura(draw, center, follow, 1.6, tick, seed + 3);
        draw.flash(center, 0.9 + 0.3 * Math.sin(tick * 1.7), fade * 0.45);
    }

    private static void pointer(LightningDrawer draw, Vec3 center, double scale, long tick, long seed) {
        RandomSource random = RandomSource.create(seed + tick / 3 * 613);
        for (int i = 0; i < 3; i++) {
            Vec3 end = center.add((random.nextDouble() - 0.5) * 0.7, (random.nextDouble() - 0.5) * 0.7,
                    (random.nextDouble() - 0.5) * 0.7);
            draw.bolt(center, end, 0.012 * scale, 0.1, 0.8, seed + i + tick);
        }
        draw.flash(center, 0.18 * scale + 0.04 * Math.sin(tick * 0.9), 0.75);
    }

    private static void overload(LightningDrawer draw, ClientLevel level, Vec3 center, double radius, double life,
                                 long seed) {
        double fade = 1 - life;
        double grow = Math.min(1, life * 4);
        RandomSource random = RandomSource.create(seed + (long) (life * 10) * 7);
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double reach = radius * grow * (0.5 + random.nextDouble() * 0.5);
            double x = center.x + Math.cos(angle) * reach, z = center.z + Math.sin(angle) * reach;
            Vec3 end = i % 3 == 0 ? center.add(Math.cos(angle) * 2, 10 + random.nextDouble() * 8, Math.sin(angle) * 2)
                    : new Vec3(x, ground(level, x, center.y, z), z);
            draw.forkedBolt(center, end, 0.11, 0.6 + reach * 0.06, fade, seed + i * 71, 3);
        }
        draw.flash(center, radius * 0.35 * (1 - life * 0.6), fade);
        draw.flash(center, 1.5, fade);
    }

    private static double ground(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(y + 1);
        for (int blockY = top; blockY >= top - 5; blockY--) {
            if (level.getBlockState(pos.set(Math.floor(x), blockY, Math.floor(z))).blocksMotion()) return blockY + 1.02;
        }
        return y - 1.5;
    }
}

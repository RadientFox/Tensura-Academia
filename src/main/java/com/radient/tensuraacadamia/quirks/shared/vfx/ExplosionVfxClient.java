package com.radient.tensuraacadamia.quirks.shared.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.shared.BeamGeometry;
import com.radient.tensuraacadamia.regestry.MHAParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

import static com.radient.tensuraacadamia.quirks.shared.vfx.ExplosionVfxPayload.*;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class ExplosionVfxClient {
    private static final int WHITE = 0xFFF6E0, YELLOW = 0xFFD35A, ORANGE = 0xFF7A1A, RED = 0xC8320F;
    private static final double FIELD_SPACING = 2.5;
    private static final List<Cast> ACTIVE = new ArrayList<>();
    private static final List<Shake> SHAKES = new ArrayList<>();
    private static float screenFlash;
    private static ClientLevel currentLevel;

    private record Cast(ExplosionVfxPayload payload, long start, int duration, long seed) {}

    private record Shake(Vec3 center, double strength, double radius, long start, int duration) {}

    private ExplosionVfxClient() {}

    static void show(ExplosionVfxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        syncLevel(level);
        long now = level.getGameTime();
        long seed = now * 31 + ACTIVE.size() * 17L + Double.doubleToLongBits(payload.position().x) * 7;
        RandomSource random = RandomSource.create(seed);
        Vec3 position = payload.position();
        Vec3 direction = payload.direction().lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : payload.direction().normalize();
        double size = payload.size();
        boolean cluster = payload.variant() == CLUSTER;
        double shakeScale = cluster ? 1.3 : 1.0;
        int duration;
        switch (payload.style()) {
            case BLAST -> {
                duration = 10 + (int) Math.min(20, size * 2);
                blastParticles(level, position, size, cluster, random);
                if (size >= 2) addShake(position, Math.min(1, size / 10) * shakeScale, size * 4 + 8, now, 6 + (int) size);
            }
            case THRUST -> {
                duration = 6;
                thrustParticles(level, position, direction, size, cluster, random);
            }
            case BEAM -> {
                duration = 9;
                beamParticles(level, position, direction, size, random);
                addShake(position, 0.35, 10, now, 6);
            }
            case FLASHBANG -> {
                duration = 14;
                flashbangParticles(level, position, size, random);
                flashPlayer(position, direction, size);
                addShake(position, 0.4, size * 3, now, 6);
            }
            case GROUND_FIELD -> {
                duration = fieldDelay(size, size * Math.sqrt(2)) + 8;
                addShake(position, 0.6, size * 4, now, 18);
            }
            case SPIRAL -> {
                duration = 4;
                spiralParticles(level, payload, size, cluster, now, random);
            }
            case IMPACT -> {
                duration = 34;
                impactParticles(level, position, size, cluster, random);
                addShake(position, Math.min(2.5, size / 6) * shakeScale, size * 5 + 16, now, 14 + (int) Math.min(30, size));
            }
            default -> duration = 0;
        }
        if (duration > 0) ACTIVE.add(new Cast(payload, now, duration, seed));
    }

    private static void syncLevel(ClientLevel level) {
        if (currentLevel != level) {
            ACTIVE.clear();
            SHAKES.clear();
            screenFlash = 0;
        }
        currentLevel = level;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        syncLevel(level);
        if (level == null) return;
        long now = level.getGameTime();
        for (Cast cast : ACTIVE) {
            if (cast.payload.style() == GROUND_FIELD) tickField(level, cast, (int) (now - cast.start));
        }
        ACTIVE.removeIf(cast -> now - cast.start >= cast.duration);
        SHAKES.removeIf(shake -> now - shake.start >= shake.duration);
        screenFlash = Math.max(0, screenFlash * 0.9F - 0.008F);
    }

    @SubscribeEvent
    public static void shakeCamera(ViewportEvent.ComputeCameraAngles event) {
        if (SHAKES.isEmpty() || currentLevel == null) return;
        Minecraft client = Minecraft.getInstance();
        Entity viewer = client.getCameraEntity();
        if (viewer == null) return;
        double time = currentLevel.getGameTime() + event.getPartialTick();
        double total = 0;
        for (Shake shake : SHAKES) {
            double distance = viewer.position().distanceTo(shake.center);
            if (distance >= shake.radius) continue;
            double fade = 1 - (time - shake.start) / shake.duration;
            if (fade <= 0) continue;
            total += shake.strength * (1 - distance / shake.radius) * fade * fade;
        }
        total *= client.options.screenEffectScale().get();
        if (total <= 0.001) return;
        total = Math.min(total, 3);
        event.setYaw(event.getYaw() + (float) (Math.sin(time * 37.1) * total * 1.4));
        event.setPitch(event.getPitch() + (float) (Math.cos(time * 29.3) * total * 1.4));
        event.setRoll(event.getRoll() + (float) (Math.sin(time * 23.7) * total * 0.8));
    }

    @SubscribeEvent
    public static void renderFlash(RenderGuiEvent.Post event) {
        if (screenFlash <= 0.01F) return;
        var graphics = event.getGuiGraphics();
        int alpha = (int) (Math.min(1, screenFlash) * 235);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | 0xFFFFFF);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null || currentLevel != level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        var glowBuffer = client.renderBuffers().crumblingBufferSource();
        Glow glow = new Glow(glowBuffer.getBuffer(LightningDrawer.GLOW), event.getPoseStack().last().pose(), camera);
        for (Cast cast : ACTIVE) {
            ExplosionVfxPayload payload = cast.payload;
            double age = level.getGameTime() - cast.start + partial;
            if (age < 0 || age >= cast.duration) continue;
            Vec3 position = payload.position();
            if (position.distanceToSqr(camera) > 192 * 192) continue;
            double life = age / cast.duration;
            double size = payload.size();
            Vec3 direction = payload.direction().lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : payload.direction().normalize();
            switch (payload.style()) {
                case BLAST -> blastGlow(glow, level, position, size, age, life);
                case THRUST -> {
                    double fade = 1 - life;
                    glow.disc(position, 0.45 * Math.max(1, size) * (0.6 + fade * 0.6), WHITE, ORANGE, fade);
                    glow.disc(position.add(direction.scale(0.6 * size)), 0.35 * Math.max(1, size), YELLOW, RED, fade * 0.7);
                }
                case BEAM -> beamGlow(glow, position, direction, size, life);
                case FLASHBANG -> glow.disc(position, size * (0.45 + life * 0.8), WHITE, YELLOW, Math.pow(1 - life, 2));
                case GROUND_FIELD -> fieldGlow(glow, level, position, size, age);
                case SPIRAL -> {
                    Vec3 exhaust = spiralExhaust(level, payload, partial);
                    glow.disc(exhaust, 0.45 + size * 0.9, YELLOW, RED, 0.85 * (1 - life));
                }
                case IMPACT -> impactGlow(glow, level, position, size, age, life);
                default -> {}
            }
        }
        glowBuffer.endBatch(LightningDrawer.GLOW);
    }

    private static void blastGlow(Glow glow, ClientLevel level, Vec3 center, double radius, double age, double life) {
        double flash = Math.max(0, 1 - age / 4);
        glow.disc(center, radius * (0.6 + 0.6 * Math.min(1, age / 3)), WHITE, YELLOW, flash);
        glow.disc(center, radius * 0.55 * (1 + life * 0.4), ORANGE, RED, Math.pow(1 - life, 1.5) * 0.8);
        double ground = ground(level, center.x, center.y + 1, center.z, 4);
        if (!Double.isNaN(ground)) {
            glow.ring(new Vec3(center.x, ground + 0.06, center.z), radius * (0.3 + 1.4 * life),
                    radius * 0.25 * (1 - life) + 0.2, YELLOW, (1 - life) * 0.7);
        }
    }

    private static void impactGlow(Glow glow, ClientLevel level, Vec3 center, double radius, double age, double life) {
        glow.disc(center.add(0, radius * 0.2, 0), radius * 1.2 * (0.6 + Math.min(1, age / 4) * 0.5), WHITE, YELLOW,
                Math.max(0, 1 - age / 6));
        glow.disc(center.add(0, radius * 0.35 * life, 0), radius * 0.6 * (1 + life * 0.5), ORANGE, RED,
                Math.pow(1 - life, 1.3) * 0.85);
        double ground = ground(level, center.x, center.y + 2, center.z, 6);
        double floor = Double.isNaN(ground) ? center.y : ground;
        Vec3 base = new Vec3(center.x, floor + 0.06, center.z);
        glow.ring(base, radius * (0.2 + 1.6 * life), radius * 0.3 * (1 - life) + 0.3, YELLOW, (1 - life) * 0.8);
        double late = Math.max(0, (age - 4) / 30);
        if (late > 0 && late < 1) glow.ring(base, radius * 2.2 * late, radius * 0.15 * (1 - late) + 0.2, ORANGE, (1 - late) * 0.5);
    }

    private static void beamGlow(Glow glow, Vec3 origin, Vec3 direction, double length, double life) {
        double fade = 1 - life;
        int steps = Math.max(2, (int) (length / 1.2));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 point = origin.add(direction.scale(length * t));
            double sweep = Math.clamp((life * 3 - t) * 2 + 1, 0, 1);
            glow.disc(point, 0.25 + 0.4 * fade * (1 - t * 0.4), YELLOW, ORANGE, fade * sweep);
        }
        glow.disc(origin, 0.9 * fade + 0.2, WHITE, ORANGE, fade);
        glow.disc(origin.add(direction.scale(length)), 1.4 * fade + 0.3, WHITE, RED, fade);
    }

    private static void fieldGlow(Glow glow, ClientLevel level, Vec3 center, double half, double age) {
        for (double x = -half; x <= half + 0.01; x += FIELD_SPACING) {
            for (double z = -half; z <= half + 0.01; z += FIELD_SPACING) {
                double eruption = age - fieldDelay(half, Math.sqrt(x * x + z * z));
                if (eruption < 0 || eruption >= 6) continue;
                double ground = ground(level, center.x + x, center.y + 4, center.z + z, 10);
                double floor = Double.isNaN(ground) ? center.y : ground;
                double fade = 1 - eruption / 6;
                glow.disc(new Vec3(center.x + x, floor + 1, center.z + z), 1.4 * fade + 0.4, WHITE, ORANGE, fade);
            }
        }
    }

    private static int fieldDelay(double half, double distance) {
        return (int) (distance / Math.max(1, half) * 8);
    }

    private static void tickField(ClientLevel level, Cast cast, int age) {
        Vec3 center = cast.payload.position();
        double half = cast.payload.size();
        RandomSource random = RandomSource.create(cast.seed + age * 131L);
        for (double x = -half; x <= half + 0.01; x += FIELD_SPACING) {
            for (double z = -half; z <= half + 0.01; z += FIELD_SPACING) {
                if (fieldDelay(half, Math.sqrt(x * x + z * z)) != age) continue;
                double ground = ground(level, center.x + x, center.y + 4, center.z + z, 10);
                double floor = Double.isNaN(ground) ? center.y : ground;
                eruption(level, new Vec3(center.x + x, floor, center.z + z), random);
            }
        }
    }

    private static void eruption(ClientLevel level, Vec3 base, RandomSource random) {
        add(level, MHAParticles.ORANGE_EXPLOSION.get(), base.add(0, 0.6, 0), Vec3.ZERO);
        add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), base.add(0, 1.6, 0), Vec3.ZERO);
        for (int i = 0; i < 6; i++) {
            add(level, ParticleTypes.FLAME, base.add(jitter(random, 0.5), 0.2, jitter(random, 0.5)),
                    new Vec3(jitter(random, 0.08), 0.3 + random.nextDouble() * 0.3, jitter(random, 0.08)));
        }
        for (int i = 0; i < 2; i++) {
            add(level, ParticleTypes.LARGE_SMOKE, base.add(jitter(random, 0.6), 0.8, jitter(random, 0.6)),
                    new Vec3(0, 0.08 + random.nextDouble() * 0.06, 0));
        }
        BlockState state = level.getBlockState(BlockPos.containing(base.x, base.y - 0.5, base.z));
        if (!state.isAir()) {
            for (int i = 0; i < 6; i++) {
                add(level, new BlockParticleOption(ParticleTypes.BLOCK, state), base.add(jitter(random, 0.6), 0.1,
                        jitter(random, 0.6)), new Vec3(jitter(random, 0.3), 0.35 + random.nextDouble() * 0.3, jitter(random, 0.3)));
            }
        }
    }

    private static void blastParticles(ClientLevel level, Vec3 center, double radius, boolean cluster, RandomSource random) {
        add(level, MHAParticles.EXPLOSION_IMPACT.get(), center, new Vec3(Math.clamp(radius * 0.6, 0.8, 18), 0, 0));
        int fire = (int) Math.clamp(3 + radius * 2, 3, 40);
        for (int i = 0; i < fire; i++) add(level, MHAParticles.ORANGE_EXPLOSION.get(), center.add(sphere(random).scale(radius * 0.35)), Vec3.ZERO);
        int small = (int) Math.clamp(4 + radius * 3, 4, 60) * (cluster ? 2 : 1);
        for (int i = 0; i < small; i++) add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), center.add(sphere(random).scale(radius * 0.6)), Vec3.ZERO);
        double burst = Math.sqrt(Math.max(1, radius));
        int sparks = (int) Math.clamp(10 + radius * 4, 10, 80);
        for (int i = 0; i < sparks; i++) {
            Vec3 out = sphere(random);
            add(level, ParticleTypes.FLAME, center.add(out.scale(radius * 0.2)), out.scale((0.15 + random.nextDouble() * 0.35) * burst));
        }
        int embers = (int) Math.clamp(radius, 1, 12);
        for (int i = 0; i < embers; i++) add(level, ParticleTypes.LAVA, center.add(sphere(random).scale(radius * 0.3)), Vec3.ZERO);
        int smoke = (int) Math.clamp(4 + radius * 2, 4, 40);
        for (int i = 0; i < smoke; i++) {
            Vec3 out = sphere(random);
            add(level, ParticleTypes.LARGE_SMOKE, center.add(out.scale(radius * 0.4)), out.scale(0.05 * burst).add(0, 0.04, 0));
        }
        if (radius >= 3) {
            int lingering = (int) Math.min(10, radius);
            for (int i = 0; i < lingering; i++) {
                add(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, center.add(sphere(random).scale(radius * 0.4)),
                        new Vec3(jitter(random, 0.02), 0.02 + random.nextDouble() * 0.03, jitter(random, 0.02)));
            }
        }
    }

    private static void thrustParticles(ClientLevel level, Vec3 origin, Vec3 direction, double size, boolean cluster,
                                        RandomSource random) {
        Vec3 right = BeamGeometry.perpendicular(direction), up = right.cross(direction);
        add(level, MHAParticles.ORANGE_EXPLOSION.get(), origin, Vec3.ZERO);
        double scale = Math.sqrt(Math.max(0.5, size));
        int count = (int) Math.clamp(6 + size * 8, 6, 60) * (cluster ? 2 : 1);
        for (int i = 0; i < count; i++) {
            double t = random.nextDouble();
            double angle = random.nextDouble() * Math.TAU;
            Vec3 spread = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(t * size * 0.45 * random.nextDouble());
            Vec3 point = origin.add(direction.scale(t * size * 1.6)).add(spread);
            if (i % 3 == 0) add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), point, Vec3.ZERO);
            add(level, ParticleTypes.FLAME, point, direction.scale((0.25 + random.nextDouble() * 0.4) * scale).add(spread.scale(0.15)));
        }
        for (int i = 0; i < 3 + size; i++) {
            add(level, ParticleTypes.SMOKE, origin.add(direction.scale(random.nextDouble() * size)),
                    direction.scale(0.08 * scale).add(jitter(random, 0.03), 0.02, jitter(random, 0.03)));
        }
    }

    private static void beamParticles(ClientLevel level, Vec3 origin, Vec3 direction, double length, RandomSource random) {
        Vec3 right = BeamGeometry.perpendicular(direction), up = right.cross(direction);
        for (double d = 0; d <= length; d += 0.6) {
            Vec3 point = origin.add(direction.scale(d));
            double angle = random.nextDouble() * Math.TAU;
            Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            add(level, ParticleTypes.FLAME, point.add(out.scale(0.2)), out.scale(0.06).add(direction.scale(0.15)));
            if ((int) (d / 0.6) % 3 == 0) add(level, MHAParticles.ORANGE_EXPLOSION.get(), point, Vec3.ZERO);
            if ((int) (d / 0.6) % 2 == 0) add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), point.add(out.scale(0.3)), Vec3.ZERO);
            if (random.nextInt(3) == 0) add(level, ParticleTypes.SMOKE, point, out.scale(0.03).add(0, 0.02, 0));
        }
        blastParticles(level, origin.add(direction.scale(length)), 1.6, false, random);
    }

    private static void flashbangParticles(ClientLevel level, Vec3 center, double size, RandomSource random) {
        add(level, ParticleTypes.FLASH, center, Vec3.ZERO);
        for (int i = 0; i < 30; i++) add(level, ParticleTypes.END_ROD, center.add(sphere(random).scale(0.6)), sphere(random).scale(0.15 + random.nextDouble() * 0.2));
        for (int i = 0; i < 20; i++) add(level, ParticleTypes.POOF, center.add(sphere(random).scale(size * 0.3)), sphere(random).scale(0.05));
        for (int i = 0; i < 4; i++) add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), center.add(sphere(random).scale(size * 0.25)), Vec3.ZERO);
    }

    private static void flashPlayer(Vec3 center, Vec3 forward, double size) {
        Minecraft client = Minecraft.getInstance();
        Entity viewer = client.getCameraEntity();
        if (viewer == null) return;
        Vec3 eye = viewer.getEyePosition();
        double reach = size * 3;
        double distance = eye.distanceTo(center);
        if (distance >= reach) return;
        Vec3 toward = center.subtract(eye);
        double facing = toward.lengthSqr() < 1e-6 ? 1 : Math.max(0, viewer.getViewVector(1).dot(toward.normalize()));
        float intensity = (float) ((1 - distance / reach) * (0.35 + 0.65 * facing));
        screenFlash = Math.max(screenFlash, intensity);
    }

    private static void spiralParticles(ClientLevel level, ExplosionVfxPayload payload, double ramp, boolean cluster,
                                        long now, RandomSource random) {
        Vec3 look = payload.direction().lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : payload.direction().normalize();
        Vec3 right = BeamGeometry.perpendicular(look), up = right.cross(look);
        Vec3 exhaust = spiralExhaust(level, payload, 0);
        double spin = now * (0.55 + ramp * 1.4);
        double radius = 0.4 + ramp * 0.8;
        int length = 3 + (int) (ramp * 6) + (cluster ? 3 : 0);
        for (int helix = 0; helix < (cluster ? 3 : 2); helix++) {
            double phase = spin + helix * Math.TAU / (cluster ? 3 : 2);
            for (int j = 0; j < length; j++) {
                double angle = phase + j * 0.5;
                Vec3 offset = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(radius + j * 0.05);
                Vec3 tangent = right.scale(-Math.sin(angle)).add(up.scale(Math.cos(angle)));
                Vec3 point = exhaust.subtract(look.scale(j * 0.35)).add(offset);
                add(level, ParticleTypes.FLAME, point, look.scale(-0.2).add(tangent.scale(0.12)));
                if (j % 2 == 0) add(level, MHAParticles.SMALL_ORANGE_EXPLOSION.get(), point, Vec3.ZERO);
            }
        }
        int swirl = 2 + (int) (ramp * 4);
        for (int i = 0; i < swirl; i++) {
            double angle = random.nextDouble() * Math.TAU;
            Vec3 offset = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(radius * 1.6);
            Vec3 tangent = right.scale(-Math.sin(angle)).add(up.scale(Math.cos(angle)));
            add(level, ParticleTypes.SMOKE, exhaust.add(offset), tangent.scale(0.15).subtract(look.scale(0.1)));
        }
        if (ramp > 0.5) add(level, MHAParticles.ORANGE_EXPLOSION.get(), exhaust, Vec3.ZERO);
    }

    private static Vec3 spiralExhaust(ClientLevel level, ExplosionVfxPayload payload, float partial) {
        Vec3 look = payload.direction().lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : payload.direction().normalize();
        Entity follow = payload.follow() < 0 ? null : level.getEntity(payload.follow());
        Vec3 center = follow == null ? payload.position()
                : follow.getPosition(partial).add(0, follow.getBbHeight() * 0.5, 0);
        return center.subtract(look.scale(0.9 + payload.size() * 1.35));
    }

    private static void impactParticles(ClientLevel level, Vec3 center, double radius, boolean cluster, RandomSource random) {
        blastParticles(level, center, Math.min(radius, 18) * 0.8, cluster, random);
        double height = Math.min(radius, 20);
        for (double h = 0; h < height; h += 1.2) {
            Vec3 point = center.add(jitter(random, radius * 0.1), h, jitter(random, radius * 0.1));
            add(level, MHAParticles.ORANGE_EXPLOSION.get(), point, Vec3.ZERO);
            add(level, ParticleTypes.LARGE_SMOKE, point, new Vec3(jitter(random, 0.05), 0.1 + random.nextDouble() * 0.2, jitter(random, 0.05)));
        }
        int plume = (int) Math.min(12, radius / 2);
        for (int i = 0; i < plume; i++) {
            add(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, center.add(jitter(random, radius * 0.25), height * 0.5, jitter(random, radius * 0.25)),
                    new Vec3(0, 0.05 + random.nextDouble() * 0.05, 0));
        }
        double ground = ground(level, center.x, center.y + 2, center.z, 8);
        double floor = Double.isNaN(ground) ? center.y : ground;
        BlockState state = level.getBlockState(BlockPos.containing(center.x, floor - 0.5, center.z));
        int debris = (int) Math.min(48, radius * 3);
        for (int i = 0; i < debris; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double reach = radius * (0.3 + random.nextDouble() * 0.5);
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 point = new Vec3(center.x + out.x * reach, floor + 0.2, center.z + out.z * reach);
            Vec3 velocity = out.scale(0.3 + random.nextDouble() * 0.5).add(0, 0.3 + random.nextDouble() * 0.3, 0);
            if (!state.isAir()) add(level, new BlockParticleOption(ParticleTypes.BLOCK, state), point, velocity);
            add(level, ParticleTypes.FLAME, point, out.scale(0.4 + random.nextDouble() * 0.4).add(0, 0.05, 0));
        }
    }

    private static void addShake(Vec3 center, double strength, double radius, long now, int duration) {
        SHAKES.add(new Shake(center, strength, radius, now, duration));
    }

    private static void add(ClientLevel level, ParticleOptions particle, Vec3 point, Vec3 velocity) {
        level.addParticle(particle, true, point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
    }

    private static Vec3 sphere(RandomSource random) {
        Vec3 direction = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
        return direction.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : direction.normalize().scale(0.3 + random.nextDouble() * 0.7);
    }

    private static double jitter(RandomSource random, double amount) {
        return (random.nextDouble() - 0.5) * 2 * amount;
    }

    private static double ground(ClientLevel level, double x, double startY, double z, int scanDown) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(startY);
        for (int y = top; y >= top - scanDown; y--) {
            pos.set(Math.floor(x), y, Math.floor(z));
            if (level.getBlockState(pos).blocksMotion()) return y + 1.0;
        }
        return Double.NaN;
    }

    private record Glow(VertexConsumer buffer, Matrix4f matrix, Vec3 camera) {
        void disc(Vec3 world, double radius, int inner, int outer, double alpha) {
            if (alpha <= 0 || radius <= 0) return;
            Vec3 center = world.subtract(camera);
            Vec3 normal = center.normalize();
            if (normal.lengthSqr() < 1e-8) return;
            Vec3 right = BeamGeometry.perpendicular(normal), up = normal.cross(right);
            for (int i = 0; i < 16; i++) {
                double a = Math.TAU * i / 16, b = Math.TAU * (i + 1) / 16;
                Vec3 rimA = center.add(right.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                Vec3 rimB = center.add(right.scale(Math.cos(b) * radius)).add(up.scale(Math.sin(b) * radius));
                point(center, inner, alpha);
                point(rimA, outer, 0);
                point(rimB, outer, 0);
                point(center, inner, alpha);
            }
        }

        void ring(Vec3 world, double radius, double width, int color, double alpha) {
            if (alpha <= 0 || radius <= 0) return;
            Vec3 center = world.subtract(camera);
            double inner = Math.max(0, radius - width), outer = radius + width;
            int segments = Math.clamp((int) (radius * 4), 24, 96);
            for (int i = 0; i < segments; i++) {
                double a = Math.TAU * i / segments, b = Math.TAU * (i + 1) / segments;
                Vec3 da = new Vec3(Math.cos(a), 0, Math.sin(a)), db = new Vec3(Math.cos(b), 0, Math.sin(b));
                band(center, da, db, inner, radius, color, 0, alpha);
                band(center, da, db, radius, outer, color, alpha, 0);
            }
        }

        private void band(Vec3 center, Vec3 da, Vec3 db, double from, double to, int color, double alphaFrom, double alphaTo) {
            point(center.add(da.scale(from)), color, alphaFrom);
            point(center.add(da.scale(to)), color, alphaTo);
            point(center.add(db.scale(to)), color, alphaTo);
            point(center.add(db.scale(from)), color, alphaFrom);
        }

        private void point(Vec3 point, int color, double alpha) {
            buffer.addVertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                    .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (255 * Math.clamp(alpha, 0, 1)));
        }
    }
}

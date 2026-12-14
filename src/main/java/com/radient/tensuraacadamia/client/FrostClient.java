package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.FrostQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.FrostQuirk.FrostPayloads;
import com.radient.tensuraacadamia.entity.GlacierEntity;
import com.radient.tensuraacadamia.entity.IcicleEntity;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class FrostClient {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("boss_bar/white_background");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final ResourceLocation CHILLED = ResourceLocation.withDefaultNamespace("boss_bar/blue_progress");
    private static final int BAR_WIDTH = 60;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final BlockState ICE_BLOCK = Blocks.ICE.defaultBlockState();
    private static final BlockState PACKED_BLOCK = Blocks.PACKED_ICE.defaultBlockState();
    private static final int ICE = 0xD8F2F8FF;
    private static final int PACKED = 0xF0E8F4FF;
    private static final int BLUE = 0xF0A4C8FF;
    private static final int SNOW = 0xFFFFFFFF;
    private static final int PATCH_FADE = 12;
    private static final int LINE_RISE = 3;
    private static final int LINE_FADE = 8;
    private static final int IMPALE_FADE = 8;

    private record Action(int action, long start, int ticks) {}

    private record Shard(Vec3 start, Vec3 velocity, Vector3f axis, float spin, float size, int color, long born, int life) {}

    private record Tile(Vec3 at, float yaw, float size, float thickness, int color, int delay, boolean sprout, float sproutLength) {}

    private static final class Patch {
        private final long start;
        private final int ticks;
        private final List<Tile> tiles = new ArrayList<>();

        private Patch(long start, int ticks) {
            this.start = start;
            this.ticks = ticks;
        }
    }

    private record Cluster(Vec3 at, Vec3 direction, float length, float width, int color, int delay) {}

    private static final class Line {
        private final long start;
        private final Vec3 origin;
        private int ticks;
        private final List<Cluster> clusters = new ArrayList<>();
        private final List<Vec3> points = new ArrayList<>();
        private boolean shattered;

        private Line(long start, int ticks, Vec3 origin) {
            this.start = start;
            this.ticks = ticks;
            this.origin = origin;
        }
    }

    private static final class Impale {
        private final Vec3 base;
        private final Vec3 direction;
        private final float length;
        private final float width;
        private final long start;
        private int ticks;
        private final float spin;
        private final List<Cluster> crystals = new ArrayList<>();
        private boolean shattered;

        private Impale(Vec3 base, Vec3 direction, float length, float width, long start, int ticks, float spin) {
            this.base = base;
            this.direction = direction;
            this.length = length;
            this.width = width;
            this.start = start;
            this.ticks = ticks;
            this.spin = spin;
        }
    }

    private record BodyPatch(int part, Vec3 normal, Vec3 offset, float size, float thickness, float yaw, float threshold, int color) {}

    private record Spire(Vec3 base, Vec3 direction, float length, float width, int color, float spin, int delay) {}

    private static final class Glacier {
        private final long start;
        private final int spread;
        private int life;
        private final Vec3 origin;
        private final Vec3 forward;
        private final float range;
        private final List<Spire> spires = new ArrayList<>();
        private final List<Tile> tiles = new ArrayList<>();
        private boolean shattered;

        private Glacier(long start, int spread, int life, Vec3 origin, Vec3 forward, float range) {
            this.start = start;
            this.spread = spread;
            this.life = life;
            this.origin = origin;
            this.forward = forward;
            this.range = range;
        }
    }

    private static final Map<Integer, Map<Integer, Action>> ACTIONS = new HashMap<>();
    private static final List<Shard> SHARDS = new ArrayList<>();
    private static final List<Patch> PATCHES = new ArrayList<>();
    private static final List<Line> LINES = new ArrayList<>();
    private static final List<Impale> IMPALES = new ArrayList<>();
    private static final Map<Integer, Float> COLD_SHOWN = new HashMap<>();
    private static final Map<Integer, List<BodyPatch>> BODY_PATCHES = new HashMap<>();
    private static final List<Glacier> GLACIERS = new ArrayList<>();
    private static final Map<Integer, Long> ARMOR_SINCE = new HashMap<>();
    private static final int GLACIER_RISE = 5;
    private static final int GLACIER_BREAK = 10;
    private static final double SHAKE_RANGE = 40.0D;
    private static float shake;

    private FrostClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GlacierEntity.TYPE.get(), GlacierRenderer::new);
        event.registerEntityRenderer(IcicleEntity.TYPE.get(), IcicleRenderer::new);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new FrostArmorLayer(renderer));
            }
        }
    }

    private static @Nullable Vec3 ground(ClientLevel level, Vec3 at, double up, double down) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0.0D, up, 0.0D), at.add(0.0D, -down, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    static int light(@Nullable ClientLevel level, Vec3 at) {
        if (level == null) {
            return LightTexture.FULL_BRIGHT;
        }
        int packed = LevelRenderer.getLightColor(level, BlockPos.containing(at.add(0.0D, 0.5D, 0.0D)));
        return LightTexture.pack(Math.max(LightTexture.block(packed), 9), LightTexture.sky(packed));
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
        for (FrostPayloads.ActionPayload payload : FrostPayloads.getClientActions()) {
            ACTIONS.computeIfAbsent(payload.userId(), id -> new HashMap<>()).put(payload.action(), new Action(payload.action(), now, payload.ticks()));
        }
        FrostPayloads.getClientActions().clear();
        for (FrostPayloads.EffectPayload payload : FrostPayloads.getClientEffects()) {
            takeEffect(level, payload, now);
        }
        FrostPayloads.getClientEffects().clear();
        for (FrostPayloads.GlacierPayload payload : FrostPayloads.getClientGlaciers()) {
            GLACIERS.add(glacier(level, payload, now));
        }
        FrostPayloads.getClientGlaciers().clear();

        ACTIONS.values().forEach(actions -> actions.values().removeIf(action -> now > action.start() + action.ticks()));
        ACTIONS.values().removeIf(Map::isEmpty);
        SHARDS.removeIf(shard -> now > shard.born() + shard.life());
        PATCHES.removeIf(patch -> now > patch.start + patch.ticks);
        for (Impale impale : IMPALES) {
            if (!impale.shattered && now >= impale.start + impale.ticks - IMPALE_FADE) {
                impale.shattered = true;
                for (int i = 0; i < 4; i++) {
                    burst(level, impale.base.add(impale.direction.scale(impale.length * (0.15D + i * 0.22D))), impale.width * 1.6F, null, now);
                }
            }
        }
        IMPALES.removeIf(impale -> now > impale.start + impale.ticks);
        for (Line line : LINES) {
            if (!line.shattered && now >= line.start + line.ticks - LINE_FADE) {
                line.shattered = true;
                for (Cluster cluster : line.clusters) {
                    if (RANDOM.nextInt(2) == 0) {
                        burst(level, cluster.at().add(cluster.direction().scale(cluster.length() * 0.4D)), cluster.width() * 1.4F, null, now);
                    }
                }
            }
        }
        LINES.removeIf(line -> now > line.start + line.ticks);
        for (Glacier glacier : GLACIERS) {
            glacierParticles(level, glacier, now);
        }
        GLACIERS.removeIf(glacier -> now > glacier.start + glacier.life);

        for (Line line : LINES) {
            lineParticles(level, line, now);
        }
        for (Player player : level.players()) {
            ManasSkillInstance frost = FrostQuirk.getFrost(player).orElse(null);
            float cold = frost == null ? 0.0F : (float) (FrostQuirk.getCold(frost) / FrostQuirk.MAX_COLD);
            COLD_SHOWN.put(player.getId(), Mth.lerp(0.15F, COLD_SHOWN.getOrDefault(player.getId(), 0.0F), cold));
            if (!player.isInvisible()) {
                playerParticles(level, player, now);
            }
            if (FrostQuirk.isArmored(player)) {
                ARMOR_SINCE.putIfAbsent(player.getId(), now);
            } else {
                ARMOR_SINCE.remove(player.getId());
            }
        }

        COLD_SHOWN.keySet().removeIf(id -> !(level.getEntity(id) instanceof Player));
        BODY_PATCHES.keySet().removeIf(id -> !COLD_SHOWN.containsKey(id));

        LocalPlayer player = minecraft.player;
        shake *= 0.75F;
        if (player != null) {
            for (Glacier glacier : GLACIERS) {
                float age = now - glacier.start;
                if (age <= glacier.spread + 4) {
                    Vec3 front = glacier.origin.add(glacier.forward.scale(glacier.range * Math.min(1.0F, age / Math.max(1, glacier.spread))));
                    double distance = player.position().distanceTo(front);
                    shake = Math.max(shake, (float) Math.max(0.0D, 1.0D - distance / SHAKE_RANGE) * 2.4F);
                }
            }
        }
    }

    private static void takeEffect(ClientLevel level, FrostPayloads.EffectPayload payload, long now) {
        RandomSource random = RandomSource.create(payload.seed());
        switch (payload.kind()) {
            case FrostPayloads.EffectPayload.SHATTER -> burst(level, payload.origin(), payload.size(), null, now);
            case FrostPayloads.EffectPayload.MUZZLE -> burst(level, payload.origin(), payload.size() * 0.7F, payload.direction(), now);
            case FrostPayloads.EffectPayload.FROST -> PATCHES.add(patch(level, payload.origin(), payload.size(), payload.ticks(), random, now, true));
            case FrostPayloads.EffectPayload.LINE -> LINES.add(line(level, payload, random, now));
            case FrostPayloads.EffectPayload.IMPALE -> IMPALES.add(impale(level, payload, random, now));
            case FrostPayloads.EffectPayload.MELT -> melt(payload.origin(), now);
            default -> {
            }
        }
    }

    private static void melt(Vec3 origin, long now) {
        for (Line line : LINES) {
            if (line.origin.distanceToSqr(origin) < 0.25D) {
                line.ticks = Math.min(line.ticks, (int) (now - line.start) + LINE_FADE);
            }
        }
        for (Glacier glacier : GLACIERS) {
            if (glacier.origin.distanceToSqr(origin) < 0.25D) {
                glacier.life = Math.min(glacier.life, (int) (now - glacier.start) + GLACIER_BREAK);
            }
        }
        for (Impale impale : IMPALES) {
            if (impale.base.distanceToSqr(origin) < 0.25D) {
                impale.ticks = Math.min(impale.ticks, (int) (now - impale.start) + IMPALE_FADE);
            }
        }
    }

    static void burst(ClientLevel level, Vec3 at, float size, @Nullable Vec3 direction, long now) {
        int count = Mth.clamp(6 + (int) (size * 9.0F), 6, 42);
        for (int i = 0; i < count; i++) {
            Vec3 out = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.7D + 0.35D, RANDOM.nextGaussian());
            out = out.lengthSqr() < 1.0E-4D ? UP : out.normalize();
            if (direction != null) {
                out = direction.scale(1.4D).add(out.scale(0.45D)).normalize();
            }
            double speed = (0.12D + RANDOM.nextDouble() * 0.22D) * (0.7D + size * 0.35D) * (direction != null ? 1.6D : 1.0D);
            Vector3f axis = new Vector3f(RANDOM.nextFloat() - 0.5F, RANDOM.nextFloat() - 0.5F, RANDOM.nextFloat() - 0.5F);
            if (axis.lengthSquared() < 1.0E-4F) {
                axis.set(0.0F, 1.0F, 0.0F);
            }
            axis.normalize();
            float piece = (0.07F + RANDOM.nextFloat() * 0.14F) * (0.7F + Math.min(size, 3.0F) * 0.3F);
            int state = switch (RANDOM.nextInt(4)) {
                case 0 -> BLUE;
                case 1 -> ICE;
                default -> PACKED;
            };
            SHARDS.add(new Shard(at, out.scale(speed), axis, (RANDOM.nextFloat() - 0.5F) * 1.2F, piece, state, now, 12 + RANDOM.nextInt(12)));
        }
        BlockParticleOption crack = new BlockParticleOption(ParticleTypes.BLOCK, ICE_BLOCK);
        for (int i = 0; i < count / 2; i++) {
            level.addParticle(crack, at.x + RANDOM.nextGaussian() * size * 0.2D, at.y + RANDOM.nextGaussian() * size * 0.2D, at.z + RANDOM.nextGaussian() * size * 0.2D, 0.0D, 0.0D, 0.0D);
            level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), at.x, at.y, at.z, RANDOM.nextGaussian() * 0.08D, RANDOM.nextDouble() * 0.08D, RANDOM.nextGaussian() * 0.08D);
        }
        level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0.0D, 0.02D, 0.0D);
    }

    private static Patch patch(ClientLevel level, Vec3 center, float radius, int ticks, RandomSource random, long now, boolean sprouts) {
        Patch patch = new Patch(now, Math.max(20, ticks));
        float cell = radius > 3.5F ? 0.55F : 0.4F;
        int cells = Mth.ceil(radius / cell);
        float base = random.nextFloat() * Mth.TWO_PI;
        for (int gx = -cells; gx <= cells; gx++) {
            for (int gz = -cells; gz <= cells; gz++) {
                double x = gx * cell + (random.nextDouble() - 0.5D) * cell * 0.3D;
                double z = gz * cell + (random.nextDouble() - 0.5D) * cell * 0.3D;
                double distance = Math.sqrt(x * x + z * z);
                double angle = Math.atan2(z, x);
                double reach = radius * (0.78D + 0.14D * Math.sin(angle * 3.0D + base) + 0.08D * Math.sin(angle * 7.0D + base * 2.0D) + random.nextDouble() * 0.08D);
                if (distance > reach) {
                    continue;
                }
                Vec3 floor = ground(level, center.add(x, 0.0D, z), 1.5D, 3.0D);
                if (floor == null) {
                    continue;
                }
                float edge = (float) (distance / Math.max(0.1D, reach));
                int state = random.nextInt(10) < 7 ? PACKED : ICE;
                boolean sprout = sprouts && radius >= 1.5F && edge > 0.3F && random.nextInt(14) == 0;
                float size = cell * (1.08F + random.nextFloat() * 0.18F) * (edge > 0.85F ? 0.75F : 1.0F);
                patch.tiles.add(new Tile(floor, base + (random.nextFloat() - 0.5F) * 0.35F, size, 0.02F + random.nextFloat() * 0.02F, state, (int) (edge * 8.0F),
                        sprout, 0.3F + random.nextFloat() * 0.5F));
            }
        }
        return patch;
    }

    private static Glacier glacier(ClientLevel level, FrostPayloads.GlacierPayload payload, long now) {
        RandomSource random = RandomSource.create(payload.seed());
        Vec3 forward = new Vec3(payload.forward().x, 0.0D, payload.forward().z);
        forward = forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
        Vec3 right = FlameCombat.side(forward);
        Glacier glacier = new Glacier(now, Math.max(1, payload.spread()), payload.life(), payload.origin(), forward, payload.range());
        FrostQuirk.GlacierShape shape = new FrostQuirk.GlacierShape(payload.range(), payload.width(), payload.height());
        double scale = Math.max(1.0D, payload.range() / 25.0D);
        double step = 1.15D * scale;
        double y = payload.origin().y;
        for (double along = 0.6D; along <= payload.range(); along += step * (0.85D + random.nextDouble() * 0.3D)) {
            double width = shape.widthAt(along);
            double height = shape.heightAt(along);
            int delay = (int) (along / payload.range() * glacier.spread);
            Vec3 center = payload.origin().add(forward.scale(along));
            Vec3 floor = ground(level, new Vec3(center.x, y, center.z), 4.0D, 6.0D);
            if (floor == null) {
                continue;
            }
            y = floor.y;

            int spine = 1 + random.nextInt(2);
            for (int k = 0; k < spine; k++) {
                Vec3 offset = right.scale((random.nextDouble() - 0.5D) * width * 0.25D);
                Vec3 direction = UP.add(forward.scale(0.35D + random.nextDouble() * 0.25D)).add(right.scale((random.nextDouble() - 0.5D) * 0.3D)).normalize();
                float length = (float) (height * (0.85D + random.nextDouble() * 0.25D));
                glacier.spires.add(new Spire(floor.add(offset).subtract(0.0D, 0.4D, 0.0D), direction, length, length * (0.3F + random.nextFloat() * 0.08F), k == 0 ? BLUE : ICE,
                        random.nextFloat() * Mth.TWO_PI, delay));
            }

            int across = Math.max(2, (int) Math.round(width / (1.3D * scale)));
            for (int k = 0; k < across; k++) {
                double t = (double) k / (across - 1) - 0.5D;
                double edge = Math.abs(t) * 2.0D;
                Vec3 spot = floor.add(right.scale(t * width + (random.nextDouble() - 0.5D) * 0.6D * scale)).add(forward.scale((random.nextDouble() - 0.5D) * step * 0.6D));
                Vec3 base = ground(level, spot, 3.0D, 5.0D);
                if (base == null) {
                    base = spot;
                }
                double tilt = 0.15D + edge * 0.75D + random.nextDouble() * 0.15D;
                Vec3 out = right.scale(Math.signum(t));
                Vec3 direction = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt))).add(forward.scale(0.25D + random.nextDouble() * 0.2D)).normalize();
                float length = (float) Math.max(0.7D * scale, height * (1.0D - edge * 0.6D) * (0.55D + random.nextDouble() * 0.45D));
                float thick = Math.max(0.25F, length * (0.24F + random.nextFloat() * 0.1F));
                int color = edge > 0.7D ? PACKED : random.nextInt(3) == 0 ? BLUE : ICE;
                glacier.spires.add(new Spire(base.subtract(0.0D, 0.3D, 0.0D), direction, length, thick, color, random.nextFloat() * Mth.TWO_PI, delay + (int) (edge * 2.0D)));
            }

            int tiles = Math.max(2, (int) Math.ceil(width * 1.15D / scale));
            for (int k = 0; k < tiles; k++) {
                double t = (double) k / Math.max(1, tiles - 1) - 0.5D;
                Vec3 spot = floor.add(right.scale(t * width * 1.15D)).add(forward.scale((random.nextDouble() - 0.5D) * step));
                Vec3 base = ground(level, spot, 2.0D, 4.0D);
                if (base != null) {
                    glacier.tiles.add(new Tile(base, random.nextFloat() * Mth.TWO_PI, (float) (scale * 1.3D), 0.05F, random.nextInt(3) == 0 ? ICE : PACKED, delay, false, 0.0F));
                }
            }
        }
        return glacier;
    }

    private static void glacierParticles(ClientLevel level, Glacier glacier, long now) {
        float age = now - glacier.start;
        if (age <= glacier.spread + 2) {
            Vec3 front = glacier.origin.add(glacier.forward.scale(glacier.range * Math.min(1.0F, age / glacier.spread)));
            for (int i = 0; i < 6; i++) {
                level.addParticle(ParticleTypes.CLOUD, front.x + RANDOM.nextGaussian() * 2.0D, front.y + RANDOM.nextDouble() * 2.0D, front.z + RANDOM.nextGaussian() * 2.0D, 0.0D, 0.05D, 0.0D);
                level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), front.x + RANDOM.nextGaussian() * 2.5D, front.y + RANDOM.nextDouble() * 4.0D, front.z + RANDOM.nextGaussian() * 2.5D, RANDOM.nextGaussian() * 0.1D, 0.1D, RANDOM.nextGaussian() * 0.1D);
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, PACKED_BLOCK), front.x + RANDOM.nextGaussian() * 2.0D, front.y + 0.3D, front.z + RANDOM.nextGaussian() * 2.0D, 0.0D, 0.2D, 0.0D);
            }
        } else if (RANDOM.nextInt(2) == 0 && !glacier.spires.isEmpty()) {
            Spire spire = glacier.spires.get(RANDOM.nextInt(glacier.spires.size()));
            Vec3 at = spire.base().add(spire.direction().scale(spire.length() * RANDOM.nextFloat()));
            level.addParticle(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 0.0D, -0.02D, 0.0D);
        }
        if (!glacier.shattered && age >= glacier.life - GLACIER_BREAK) {
            glacier.shattered = true;
            for (Spire spire : glacier.spires) {
                if (RANDOM.nextInt(3) == 0) {
                    burst(level, spire.base().add(spire.direction().scale(spire.length() * 0.45D)), Math.min(3.0F, spire.width() * 2.2F), null, now);
                }
            }
        }
    }

    private static Line line(ClientLevel level, FrostPayloads.EffectPayload payload, RandomSource random, long now) {
        Line line = new Line(now, Math.max(10, payload.ticks()), payload.origin());
        Vec3 forward = new Vec3(payload.direction().x, 0.0D, payload.direction().z);
        forward = forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
        Vec3 right = FlameCombat.side(forward);
        double y = payload.origin().y;
        int count = (int) payload.length();
        float size = payload.size();
        for (int i = 0; i < count; i++) {
            Vec3 at = payload.origin().add(forward.scale(i * FrostQuirk.LINE_STEP));
            Vec3 floor = ground(level, new Vec3(at.x, y, at.z), 3.0D, 3.0D);
            if (floor == null || Math.abs(floor.y - y) > 3.0D) {
                break;
            }
            y = floor.y;
            line.points.add(floor);
            int delay = i / 2;
            float scale = 0.85F + random.nextFloat() * 0.35F;
            float tilt = 0.35F + random.nextFloat() * 0.3F;
            Vec3 main = UP.scale(Math.cos(tilt)).add(forward.scale(Math.sin(tilt))).add(right.scale((random.nextFloat() - 0.5F) * 0.3F)).normalize();
            Vec3 jitter = right.scale((random.nextFloat() - 0.5F) * 0.4F);
            line.clusters.add(new Cluster(floor.add(jitter).subtract(0.0D, 0.15D, 0.0D), main, size * 2.6F * scale, size * 0.55F * scale, i % 3 == 0 ? BLUE : PACKED, delay));
            for (int side = -1; side <= 1; side += 2) {
                if (random.nextInt(4) == 0) {
                    continue;
                }
                float outward = 0.5F + random.nextFloat() * 0.35F;
                Vec3 dir = UP.scale(Math.cos(outward)).add(right.scale(side * Math.sin(outward))).add(forward.scale(0.25D)).normalize();
                Vec3 base = floor.add(right.scale(side * size * 0.35D)).add(forward.scale((random.nextFloat() - 0.5F) * 0.4F)).subtract(0.0D, 0.1D, 0.0D);
                line.clusters.add(new Cluster(base, dir, size * (1.1F + random.nextFloat() * 0.6F), size * 0.34F, random.nextInt(3) == 0 ? BLUE : PACKED, delay));
            }
        }
        return line;
    }

    private static void lineParticles(ClientLevel level, Line line, long now) {
        float age = now - line.start;
        for (Cluster cluster : line.clusters) {
            if (cluster.delay() == (int) age && RANDOM.nextInt(2) == 0) {
                Vec3 at = cluster.at();
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, PACKED_BLOCK), at.x, at.y + 0.2D, at.z, 0.0D, 0.15D, 0.0D);
                level.addParticle(ParticleTypes.CLOUD, at.x, at.y + 0.3D, at.z, 0.0D, 0.03D, 0.0D);
                level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), at.x, at.y + 0.5D, at.z, RANDOM.nextGaussian() * 0.05D, 0.08D, RANDOM.nextGaussian() * 0.05D);
            }
        }
        if (RANDOM.nextInt(3) == 0 && !line.points.isEmpty()) {
            Vec3 at = line.points.get(RANDOM.nextInt(line.points.size()));
            level.addParticle(ParticleTypes.WHITE_ASH, at.x + RANDOM.nextGaussian() * 0.5D, at.y + RANDOM.nextDouble() * 2.0D, at.z + RANDOM.nextGaussian() * 0.5D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static Impale impale(ClientLevel level, FrostPayloads.EffectPayload payload, RandomSource random, long now) {
        Vec3 direction = payload.direction().lengthSqr() < 1.0E-4D ? UP : payload.direction().normalize();
        Impale impale = new Impale(payload.origin(), direction, payload.length(), payload.size(), now, Math.max(10, payload.ticks()), random.nextFloat() * Mth.TWO_PI);
        Vec3 side = FlameCombat.side(direction);
        Vec3 normal = side.cross(direction).normalize();
        for (int i = 0; i < 2; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            Vec3 out = side.scale(Math.cos(angle)).add(normal.scale(Math.sin(angle)));
            Vec3 dir = direction.add(out.scale(0.25D + random.nextDouble() * 0.15D)).normalize();
            Vec3 base = payload.origin().add(out.scale(payload.size() * 0.45D));
            impale.crystals.add(new Cluster(base, dir, payload.length() * (0.35F + random.nextFloat() * 0.15F), payload.size() * 0.55F, random.nextBoolean() ? BLUE : ICE, 1 + i));
        }
        int ring = 6;
        for (int i = 0; i < ring; i++) {
            double angle = Mth.TWO_PI * i / ring + random.nextDouble() * 0.5D;
            Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            double tilt = 0.5D + random.nextDouble() * 0.45D;
            Vec3 dir = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt))).normalize();
            Vec3 base = payload.origin().add(out.scale(payload.size() * (0.5D + random.nextDouble() * 0.3D))).add(0.0D, 0.05D, 0.0D);
            impale.crystals.add(new Cluster(base, dir, payload.size() * (1.0F + random.nextFloat() * 0.9F), payload.size() * (0.3F + random.nextFloat() * 0.12F), i % 3 == 0 ? BLUE : PACKED, i % 2));
        }
        BlockParticleOption crack = new BlockParticleOption(ParticleTypes.BLOCK, PACKED_BLOCK);
        for (int i = 0; i < 14; i++) {
            level.addParticle(crack, payload.origin().x + random.nextGaussian() * 0.4D, payload.origin().y + 0.3D, payload.origin().z + random.nextGaussian() * 0.4D, 0.0D, 0.25D, 0.0D);
        }
        level.addParticle(ParticleTypes.CLOUD, payload.origin().x, payload.origin().y + 0.4D, payload.origin().z, 0.0D, 0.05D, 0.0D);
        return impale;
    }

    private static void playerParticles(ClientLevel level, Player player, long now) {
        ManasSkillInstance frost = FrostQuirk.getFrost(player).orElse(null);
        if (frost == null) {
            return;
        }

        if (frost.isToggled()) {
            if (now % 4L == 0L) {
                Vec3 hand = FlameCombat.hand(player, 1.0F);
                level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), hand.x + RANDOM.nextGaussian() * 0.1D, hand.y + RANDOM.nextGaussian() * 0.1D, hand.z + RANDOM.nextGaussian() * 0.1D, 0.0D, -0.01D, 0.0D);
            }
            Vec3 motion = new Vec3(player.getX() - player.xo, 0.0D, player.getZ() - player.zo);
            if (player.onGround() && motion.lengthSqr() > 1.0E-3D && RANDOM.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.WHITE_ASH, player.getX() + RANDOM.nextGaussian() * 0.3D, player.getY() + 0.05D, player.getZ() + RANDOM.nextGaussian() * 0.3D, 0.0D, 0.02D, 0.0D);
            }
        }
        if (FrostQuirk.isArmored(player) && RANDOM.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, player.getX() + RANDOM.nextGaussian() * 0.35D, player.getY() + RANDOM.nextDouble() * player.getBbHeight(), player.getZ() + RANDOM.nextGaussian() * 0.35D, 0.0D, -0.02D, 0.0D);
        }
        float cold = COLD_SHOWN.getOrDefault(player.getId(), 0.0F);
        if (cold > 0.05F && RANDOM.nextFloat() < cold * 0.55F) {
            level.addParticle(ParticleTypes.WHITE_ASH, player.getX() + RANDOM.nextGaussian() * 0.3D, player.getY() + RANDOM.nextDouble() * player.getBbHeight(), player.getZ() + RANDOM.nextGaussian() * 0.3D, 0.0D, -0.02D, 0.0D);
        }
        if (cold > 0.45F && RANDOM.nextFloat() < (cold - 0.45F) * 0.4F) {
            level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), player.getX() + RANDOM.nextGaussian() * 0.3D, player.getY() + 0.3D + RANDOM.nextDouble() * player.getBbHeight() * 0.8D, player.getZ() + RANDOM.nextGaussian() * 0.3D, 0.0D, -0.01D, 0.0D);
        }
        if (FrostQuirk.isChilled(frost) && RANDOM.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SNOWFLAKE, player.getX() + RANDOM.nextGaussian() * 0.3D, player.getY() + 0.5D + RANDOM.nextDouble() * player.getBbHeight() * 0.6D, player.getZ() + RANDOM.nextGaussian() * 0.3D, 0.0D, 0.02D, 0.0D);
        }

        Map<Integer, Action> actions = ACTIONS.get(player.getId());
        if (actions == null) {
            return;
        }
        for (Action action : actions.values()) {
            float age = now - action.start();
            switch (action.action()) {
                case FrostPayloads.ActionPayload.VOLLEY, FrostPayloads.ActionPayload.FREEZE -> {
                    Vec3 hand = FlameCombat.hand(player, 1.0F);
                    level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), hand.x, hand.y, hand.z, RANDOM.nextGaussian() * 0.03D, 0.02D, RANDOM.nextGaussian() * 0.03D);
                    level.addParticle(ParticleTypes.WHITE_ASH, hand.x, hand.y, hand.z, RANDOM.nextGaussian() * 0.02D, 0.0D, RANDOM.nextGaussian() * 0.02D);
                }
                case FrostPayloads.ActionPayload.CRYO -> {
                    if (age < 8.0F) {
                        Vec3 floor = player.position().add(Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(0.8D));
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, PACKED_BLOCK), floor.x + RANDOM.nextGaussian() * 0.3D, floor.y + 0.1D, floor.z + RANDOM.nextGaussian() * 0.3D, 0.0D, 0.1D, 0.0D);
                    }
                }
                case FrostPayloads.ActionPayload.ARMOR -> {
                    for (int i = 0; i < 3; i++) {
                        double angle = RANDOM.nextDouble() * Mth.TWO_PI;
                        double radius = 1.2D - age * 0.06D;
                        Vec3 at = player.position().add(Math.cos(angle) * radius, RANDOM.nextDouble() * player.getBbHeight(), Math.sin(angle) * radius);
                        level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), at.x, at.y, at.z, -Math.cos(angle) * 0.08D, 0.0D, -Math.sin(angle) * 0.08D);
                    }
                }
                default -> {
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || SHARDS.isEmpty() && PATCHES.isEmpty() && LINES.isEmpty() && IMPALES.isEmpty() && GLACIERS.isEmpty()) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() + partialTick;
        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(IceModels.type());

        for (Patch patch : PATCHES) {
            renderPatch(poseStack, consumer, level, patch, view, time);
        }
        for (Line line : LINES) {
            renderLine(poseStack, consumer, level, line, view, time);
        }
        for (Impale impale : IMPALES) {
            renderImpale(poseStack, consumer, level, impale, view, time);
        }
        for (Glacier glacier : GLACIERS) {
            renderGlacier(poseStack, consumer, level, glacier, view, time);
        }
        for (Shard shard : SHARDS) {
            float age = time - shard.born();
            float fade = Mth.clamp((shard.life() - age) / 5.0F, 0.0F, 1.0F);
            Vec3 at = shard.start().add(shard.velocity().scale(age)).subtract(0.0D, 0.02D * age * age, 0.0D);
            Quaternionf rotation = new Quaternionf().rotateAxis(shard.spin() * age, shard.axis());
            IceModels.chunk(poseStack, consumer, shard.color(), at, view, rotation, shard.size() * fade, light(level, at));
        }
        buffers.endBatch(IceModels.type());
    }

    private static void renderPatch(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Patch patch, Vec3 view, float time) {
        float age = time - patch.start;
        float fade = Mth.clamp((patch.ticks - age) / PATCH_FADE, 0.0F, 1.0F);
        for (Tile tile : patch.tiles) {
            float grow = Mth.clamp((age - tile.delay()) / 4.0F, 0.0F, 1.0F) * fade;
            if (grow <= 0.01F) {
                continue;
            }
            int light = light(level, tile.at());
            IceModels.tile(poseStack, consumer, tile.color(), tile.at(), view, tile.yaw(), tile.size() * grow, tile.thickness(), light);
            if (tile.sprout()) {
                Vec3 dir = new Vec3(Math.cos(tile.yaw() * 5.0F) * 0.4D, 1.0D, Math.sin(tile.yaw() * 5.0F) * 0.4D).normalize();
                IceModels.crystal(poseStack, consumer, PACKED, tile.at().subtract(0.0D, 0.05D, 0.0D), view, dir, tile.sproutLength() * grow, 0.13F * grow, tile.yaw(), light);
                IceModels.crystal(poseStack, consumer, BLUE, tile.at().subtract(0.0D, 0.05D, 0.0D), view, dir.add(0.3D, 0.0D, -0.2D).normalize(), tile.sproutLength() * 0.6F * grow, 0.09F * grow, tile.yaw() + 1.0F, light);
            }
        }
    }

    private static void renderLine(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Line line, Vec3 view, float time) {
        float age = time - line.start;
        float fade = Mth.clamp((line.ticks - age) / LINE_FADE, 0.0F, 1.0F);
        for (int i = 0; i < line.points.size(); i++) {
            float grow = Mth.clamp((age - i / 2.0F) / 3.0F, 0.0F, 1.0F) * Mth.clamp((line.ticks - age) / (LINE_FADE + 6.0F), 0.0F, 1.0F);
            if (grow > 0.01F) {
                Vec3 point = line.points.get(i);
                IceModels.tile(poseStack, consumer, PACKED, point, view, i * 1.3F, 1.1F * grow, 0.04F, light(level, point));
            }
        }
        for (Cluster cluster : line.clusters) {
            float rise = Mth.clamp((age - cluster.delay()) / LINE_RISE, 0.0F, 1.0F);
            if (rise <= 0.0F) {
                continue;
            }
            float overshoot = rise < 1.0F ? rise * 1.15F : 1.0F + Math.max(0.0F, 0.15F - (age - cluster.delay() - LINE_RISE) * 0.05F);
            float length = cluster.length() * Math.min(overshoot, 1.15F) * fade;
            IceModels.crystal(poseStack, consumer, cluster.color(), cluster.at(), view, cluster.direction(), length, cluster.width() * (0.6F + 0.4F * fade), cluster.delay() * 0.7F, light(level, cluster.at()));
        }
    }

    private static void renderGlacier(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Glacier glacier, Vec3 view, float time) {
        float age = time - glacier.start;
        float end = Mth.clamp((glacier.life - age) / GLACIER_BREAK, 0.0F, 1.0F);
        if (end <= 0.0F) {
            return;
        }
        for (Tile tile : glacier.tiles) {
            float grow = Mth.clamp((age - tile.delay()) / 3.0F, 0.0F, 1.0F) * end;
            if (grow > 0.01F) {
                IceModels.tile(poseStack, consumer, tile.color(), tile.at(), view, tile.yaw(), tile.size() * grow, tile.thickness(), light(level, tile.at()));
            }
        }
        float sink = (float) Math.sqrt(end);
        for (Spire spire : glacier.spires) {
            float rise = Mth.clamp((age - spire.delay()) / GLACIER_RISE, 0.0F, 1.0F);
            if (rise <= 0.0F) {
                continue;
            }
            float eased = 1.0F - (1.0F - rise) * (1.0F - rise) * (1.0F - rise);
            float overshoot = rise < 1.0F ? eased * 1.08F : 1.0F;
            float length = spire.length() * overshoot * (0.35F + 0.65F * end);
            float width = spire.width() * Math.min(1.0F, 0.4F + eased) * sink;
            IceModels.crystal(poseStack, consumer, spire.color(), spire.base(), view, spire.direction(), length, width, spire.spin(), light(level, spire.base()));
        }
    }

    private static void renderImpale(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Impale impale, Vec3 view, float time) {
        float age = time - impale.start;
        float end = Mth.clamp((impale.ticks - IMPALE_FADE - age) / 2.0F, 0.0F, 1.0F);
        if (end <= 0.0F) {
            return;
        }
        float rise = Mth.clamp(age / FrostQuirk.IMPALE_RISE, 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - rise) * (1.0F - rise) * (1.0F - rise);
        float overshoot = rise < 1.0F ? eased * 1.06F : 1.0F;
        int light = light(level, impale.base.add(impale.direction.scale(impale.length * 0.5D)));
        float length = impale.length * overshoot;
        float width = impale.width * Math.min(1.0F, 0.45F + eased) * end;
        IceModels.crystal(poseStack, consumer, PACKED, impale.base, view, impale.direction, length, width, impale.spin, light);
        IceModels.crystal(poseStack, consumer, BLUE, impale.base.add(impale.direction.scale(0.1D)), view, impale.direction, length * 0.86F, width * 0.68F, impale.spin + 0.8F, light);
        IceModels.crystal(poseStack, consumer, ICE, impale.base, view, impale.direction, length * 0.55F, width * 1.15F, impale.spin + 0.4F, light);
        for (Cluster crystal : impale.crystals) {
            float grow = Mth.clamp((age - crystal.delay()) / 3.0F, 0.0F, 1.0F);
            float shaped = 1.0F - (1.0F - grow) * (1.0F - grow);
            IceModels.crystal(poseStack, consumer, crystal.color(), crystal.at(), view, crystal.direction(), crystal.length() * shaped, crystal.width() * shaped * end, crystal.delay() * 1.7F + impale.spin, light(level, crystal.at()));
        }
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

    public static void poseModel(PlayerModel<?> model, LivingEntity entity, float ageInTicks) {
        Map<Integer, Action> actions = ACTIONS.get(entity.getId());
        ClientLevel level = Minecraft.getInstance().level;
        if (actions == null || level == null) {
            return;
        }

        float time = level.getGameTime() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float aimX = model.head.xRot - Mth.HALF_PI;
        float aimY = model.head.yRot;
        for (Action action : actions.values()) {
            float age = time - action.start();
            float blend = Mth.clamp(age / 3.0F, 0.0F, 1.0F) * Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
            switch (action.action()) {
                case FrostPayloads.ActionPayload.VOLLEY -> {
                    float recoil = Math.max(0.0F, Mth.sin(age * Mth.TWO_PI / 3.0F)) * 0.25F;
                    setArm(model.rightArm, blend, aimX + recoil, aimY - 0.05F, 0.0F);
                    setArm(model.leftArm, blend, aimX + 0.3F, aimY + 0.4F, 0.0F);
                }
                case FrostPayloads.ActionPayload.CRYO -> {
                    float reach = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(reach, -0.2F, -0.55F), -0.1F, 0.1F);
                    setArm(model.leftArm, blend, 0.5F, 0.1F, -0.25F);
                }
                case FrostPayloads.ActionPayload.FROSTLINE -> {
                    float swipe = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                    float eased = swipe * swipe * (3.0F - 2.0F * swipe);
                    setArm(model.rightArm, blend, Mth.lerp(eased, 0.8F, -1.0F), Mth.lerp(eased, 0.5F, -0.15F), 0.15F);
                    setArm(model.leftArm, blend, 0.3F, 0.0F, -0.2F);
                }
                case FrostPayloads.ActionPayload.IMPALE -> {
                    float strike = Mth.clamp((age - 1.0F) / 2.0F, 0.0F, 1.0F);
                    float eased = strike * strike * (3.0F - 2.0F * strike);
                    setArm(model.rightArm, blend, Mth.lerp(eased, -2.6F, -0.75F), Mth.lerp(eased, -0.2F, -0.1F), 0.1F);
                    setArm(model.leftArm, blend, -0.35F, 0.15F, -0.35F);
                }
                case FrostPayloads.ActionPayload.FREEZE -> {
                    float thrust = Mth.clamp(age / 2.0F, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(thrust, 0.6F, aimX - 0.1F), aimY, 0.0F);
                }
                case FrostPayloads.ActionPayload.GLACIER -> {
                    float slam = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                    float eased = slam * slam * (3.0F - 2.0F * slam);
                    setArm(model.rightArm, blend, Mth.lerp(eased, -2.7F, -0.85F), -0.12F, 0.1F);
                    setArm(model.leftArm, blend, Mth.lerp(eased, -2.7F, -0.85F), 0.12F, -0.1F);
                }
                case FrostPayloads.ActionPayload.ARMOR -> {
                    float flex = Mth.clamp((age - 6.0F) / 4.0F, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(flex, -1.4F, -0.3F), Mth.lerp(flex, -0.8F, 0.2F), Mth.lerp(flex, 0.0F, 0.6F));
                    setArm(model.leftArm, blend, Mth.lerp(flex, -1.4F, -0.3F), Mth.lerp(flex, 0.8F, -0.2F), Mth.lerp(flex, 0.0F, -0.6F));
                }
                default -> {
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
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        if (minecraft.options.hideGui) {
            return;
        }

        ManasSkillInstance frost = FrostQuirk.getFrost(player).orElse(null);
        if (!showsCold(frost)) {
            return;
        }
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * FlameClient.getHeatBars(player);
        graphics.blitSprite(BACKGROUND, 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * FrostQuirk.getCold(frost) / FrostQuirk.MAX_COLD), 0, BAR_WIDTH);
        boolean flash = FrostQuirk.isChilled(frost) && minecraft.level.getGameTime() / 4L % 2L == 0L;
        ResourceLocation progress = flash ? CHILLED : PROGRESS;
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
    }

    private static boolean showsCold(@Nullable ManasSkillInstance instance) {
        return instance != null && (FrostQuirk.getCold(instance) > 0.0D || FrostQuirk.isChilled(instance));
    }

    public static int getColdBars(Player player) {
        return showsCold(FrostQuirk.getFrost(player).orElse(null)) ? 1 : 0;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        ACTIONS.clear();
        SHARDS.clear();
        PATCHES.clear();
        LINES.clear();
        IMPALES.clear();
        GLACIERS.clear();
        ARMOR_SINCE.clear();
        COLD_SHOWN.clear();
        BODY_PATCHES.clear();
        FrostPayloads.getClientGlaciers().clear();
        shake = 0.0F;
        FrostPayloads.getClientActions().clear();
        FrostPayloads.getClientEffects().clear();
    }

    static final class IceModels {

        static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("tensura", "textures/models/layer/block/ice.png");
        private static final float[][] SEGMENTS = {{1.0F, 0.4F}, {0.7F, 0.28F}, {0.42F, 0.2F}, {0.16F, 0.14F}};
        private static @Nullable ModelPart cube;

        private IceModels() {
        }

        static RenderType type() {
            return RenderType.entityTranslucent(TEXTURE);
        }

        private static ModelPart cube() {
            if (cube == null) {
                ModelPart body = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.GHAST).getChild("body");
                body.setPos(0.0F, 0.0F, 0.0F);
                cube = body;
            }
            return cube;
        }

        static int alpha(int color, float alpha) {
            int base = color >>> 24;
            return Mth.clamp(Math.round(base * alpha), 0, 255) << 24 | color & 0xFFFFFF;
        }

        static void box(PoseStack poseStack, VertexConsumer consumer, int color, float x, float y, float z, float width, float height, float depth, int light) {
            if (width <= 0.001F || height <= 0.001F || depth <= 0.001F) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(x + width * 0.5F, y + height * 0.5F, z + depth * 0.5F);
            poseStack.scale(width, height, depth);
            cube().render(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);
            poseStack.popPose();
        }

        static void crystal(PoseStack poseStack, VertexConsumer consumer, int color, Vec3 base, Vec3 camera, Vec3 direction, float length, float width, float spin, int light) {
            if (length <= 0.02F || width <= 0.01F) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(base.x - camera.x, base.y - camera.y, base.z - camera.z);
            Vec3 axis = direction.lengthSqr() < 1.0E-6D ? UP : direction.normalize();
            poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) axis.x, (float) axis.y, (float) axis.z));
            poseStack.mulPose(new Quaternionf().rotationY(spin + Mth.PI / 4.0F));
            float y = 0.0F;
            for (float[] segment : SEGMENTS) {
                float w = width * segment[0];
                float h = length * segment[1];
                box(poseStack, consumer, color, -w * 0.5F, y, -w * 0.5F, w, h, w, light);
                y += h * 0.9F;
            }
            poseStack.popPose();
        }

        static void tile(PoseStack poseStack, VertexConsumer consumer, int color, Vec3 at, Vec3 camera, float yaw, float size, float thickness, int light) {
            if (size <= 0.01F) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(at.x - camera.x, at.y - camera.y + 0.005D, at.z - camera.z);
            poseStack.mulPose(new Quaternionf().rotationY(yaw));
            box(poseStack, consumer, color, -size * 0.5F, 0.0F, -size * 0.5F, size, thickness, size, light);
            poseStack.popPose();
        }

        static void chunk(PoseStack poseStack, VertexConsumer consumer, int color, Vec3 at, Vec3 camera, Quaternionf rotation, float size, int light) {
            if (size <= 0.01F) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            poseStack.mulPose(rotation);
            box(poseStack, consumer, color, -size * 0.5F, -size * 0.5F, -size * 0.5F, size, size * 1.6F, size, light);
            poseStack.popPose();
        }

    }

    public static class IcicleRenderer extends EntityRenderer<IcicleEntity> {

        public IcicleRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(IcicleEntity icicle, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            float size = icicle.getSize();
            float rise = icicle.getRiseProgress(partialTick);
            float grow = rise * rise * (3.0F - 2.0F * rise);
            float yRot = Mth.rotLerp(partialTick, icicle.yRotO, icicle.getYRot()) * Mth.DEG_TO_RAD;
            float xRot = Mth.lerp(partialTick, icicle.xRotO, icicle.getXRot()) * Mth.DEG_TO_RAD;
            Vec3 direction = new Vec3(Mth.sin(yRot) * Mth.cos(xRot), Mth.sin(xRot), Mth.cos(yRot) * Mth.cos(xRot));
            float length = size * 3.4F * (0.25F + 0.75F * grow);
            Vec3 center = new Vec3(0.0D, icicle.getBbHeight() * 0.5D, 0.0D);
            Vec3 base = center.subtract(direction.scale(length * 0.5D));
            VertexConsumer consumer = buffers.getBuffer(IceModels.type());
            int bright = Math.max(light, LightTexture.pack(10, 15));
            float spin = icicle.getId() * 0.7F + (icicle.isRising() ? 0.0F : (icicle.tickCount + partialTick) * 0.5F);
            IceModels.crystal(poseStack, consumer, PACKED, base, Vec3.ZERO, direction, length, size * 0.42F, spin, bright);
            IceModels.crystal(poseStack, consumer, BLUE, base.add(direction.scale(length * 0.05D)), Vec3.ZERO, direction, length * 0.78F, size * 0.3F, spin + 0.8F, bright);
            Vec3 side = FlameCombat.side(direction);
            Vec3 normal = side.cross(direction).normalize();
            for (int i = 0; i < 3; i++) {
                double angle = i * Mth.TWO_PI / 3.0D + spin;
                Vec3 out = side.scale(Math.cos(angle)).add(normal.scale(Math.sin(angle)));
                Vec3 at = base.add(direction.scale(length * 0.12D));
                IceModels.crystal(poseStack, consumer, ICE, at, Vec3.ZERO, out.scale(0.45D).subtract(direction), size * 0.55F * grow, size * 0.14F, (float) angle, bright);
            }
            super.render(icicle, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(IcicleEntity icicle) {
            return IceModels.TEXTURE;
        }

    }

    public static class GlacierRenderer extends EntityRenderer<GlacierEntity> {

        public GlacierRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.8F;
        }

        @Override
        public void render(GlacierEntity glacier, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            float width = glacier.getSize();
            float height = glacier.getHeight() * width;
            float age = glacier.getAge() + partialTick;
            float extend = Math.max(1, glacier.getExtendingTick());
            float left = glacier.getLife() - age;
            float grow = age < extend ? age / extend : left <= extend ? Math.max(0.0F, left / extend) : 1.0F;
            grow = grow * grow * (3.0F - 2.0F * grow);
            if (grow <= 0.01F || width <= 0.01F) {
                return;
            }

            RandomSource random = RandomSource.create(glacier.getId() * 7919L);
            VertexConsumer consumer = buffers.getBuffer(IceModels.type());
            float[][] cores = {{0.96F, 0.9F, 0.0F}, {0.82F, 1.0F, Mth.PI / 4.0F}, {0.62F, 1.12F, Mth.PI / 8.0F}};
            for (float[] core : cores) {
                float w = width * core[0];
                float h = height * core[1] * grow;
                poseStack.pushPose();
                poseStack.mulPose(new Quaternionf().rotationY(core[2] + (random.nextFloat() - 0.5F) * 0.15F).rotateX((random.nextFloat() - 0.5F) * 0.1F));
                IceModels.box(poseStack, consumer, ICE, -w * 0.5F, -0.1F, -w * 0.5F, w, h, w, light);
                poseStack.popPose();
            }

            int ring = 12;
            for (int i = 0; i < ring; i++) {
                double angle = Mth.TWO_PI * i / ring + (random.nextDouble() - 0.5D) * 0.4D;
                double tilt = 0.35D + random.nextDouble() * 0.55D;
                Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                Vec3 dir = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt)));
                Vec3 base = out.scale(width * (0.32D + random.nextDouble() * 0.12D)).subtract(0.0D, 0.2D, 0.0D);
                float stagger = Mth.clamp(grow * 1.4F - i * 0.03F, 0.0F, 1.0F);
                float length = height * (0.55F + random.nextFloat() * 0.4F) * stagger;
                IceModels.crystal(poseStack, consumer, i % 3 == 0 ? BLUE : PACKED, base, Vec3.ZERO, dir, length, width * (0.28F + random.nextFloat() * 0.1F) * stagger, (float) angle, light);
            }
            int upper = 8;
            for (int i = 0; i < upper; i++) {
                double angle = Mth.TWO_PI * i / upper + random.nextDouble();
                double tilt = 0.3D + random.nextDouble() * 0.5D;
                Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                Vec3 dir = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt)));
                Vec3 base = out.scale(width * 0.36D).add(0.0D, height * (0.35D + random.nextDouble() * 0.5D) * grow, 0.0D);
                float stagger = Mth.clamp(grow * 1.5F - 0.3F - i * 0.03F, 0.0F, 1.0F);
                IceModels.crystal(poseStack, consumer, i % 2 == 0 ? PACKED : BLUE, base, Vec3.ZERO, dir, height * (0.32F + random.nextFloat() * 0.28F) * stagger, width * 0.2F * stagger, (float) angle, light);
            }
            for (int i = 0; i < 3; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                Vec3 dir = UP.add(Math.cos(angle) * 0.25D, 0.0D, Math.sin(angle) * 0.25D).normalize();
                float stagger = Mth.clamp(grow * 1.6F - 0.5F, 0.0F, 1.0F);
                Vec3 base = new Vec3(Math.cos(angle) * width * 0.15D, height * grow * 0.9D, Math.sin(angle) * width * 0.15D);
                IceModels.crystal(poseStack, consumer, i == 0 ? BLUE : PACKED, base, Vec3.ZERO, dir, height * (0.45F + random.nextFloat() * 0.25F) * stagger, width * 0.28F * stagger, (float) angle, light);
            }
            super.render(glacier, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(GlacierEntity glacier) {
            return IceModels.TEXTURE;
        }

    }

    public static final class FrostArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        FrostArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        private static final float[][] PARTS = {
                {0.0F, -0.25F, 0.0F, 0.25F, 0.25F, 0.25F},
                {0.0F, 0.375F, 0.0F, 0.25F, 0.375F, 0.125F},
                {-0.0625F, 0.25F, 0.0F, 0.125F, 0.375F, 0.125F},
                {0.0625F, 0.25F, 0.0F, 0.125F, 0.375F, 0.125F},
                {0.0F, 0.375F, 0.0F, 0.125F, 0.375F, 0.125F},
                {0.0F, 0.375F, 0.0F, 0.125F, 0.375F, 0.125F}
        };
        private static final int[][] FACES = {
                {0, 1, 2, 3, 4},
                {2, 2, 3, 3, 0, 1},
                {1, 2, 3},
                {0, 2, 3},
                {2, 3, 1},
                {2, 3, 0}
        };
        private static final int[] PATCHES_PER_PART = {2, 6, 3, 3, 3, 3};
        private static final float[] PART_ORDER = {3.0F, 1.0F, 0.0F, 0.2F, 2.0F, 2.2F};
        private static final Vec3[] NORMALS = {
                new Vec3(1.0D, 0.0D, 0.0D), new Vec3(-1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, -1.0D), new Vec3(0.0D, 0.0D, 1.0D), new Vec3(0.0D, -1.0D, 0.0D)
        };

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible()) {
                return;
            }

            float cold = COLD_SHOWN.getOrDefault(player.getId(), 0.0F);
            boolean armored = FrostQuirk.isArmored(player);
            if (!armored && cold < 0.04F) {
                return;
            }

            PlayerModel<AbstractClientPlayer> model = this.getParentModel();
            VertexConsumer consumer = buffers.getBuffer(IceModels.type());
            if (cold >= 0.04F) {
                patches(poseStack, consumer, model, player, cold, light);
            }
            if (!armored) {
                return;
            }

            Long since = ARMOR_SINCE.get(player.getId());
            ClientLevel level = Minecraft.getInstance().level;
            float raw = since == null || level == null ? 1.0F : Mth.clamp((level.getGameTime() + partialTick - since) / 12.0F, 0.0F, 1.0F);
            float grow = raw * raw * (3.0F - 2.0F * raw);
            shell(poseStack, consumer, model.head, 0.0F, -0.25F, 0.0F, 0.6F, 0.6F, 0.6F, grow, light);
            shell(poseStack, consumer, model.body, 0.0F, 0.375F, 0.0F, 0.6F, 0.84F, 0.36F, grow, light);
            shell(poseStack, consumer, model.rightArm, -0.0625F, 0.25F, 0.0F, 0.34F, 0.86F, 0.34F, grow, light);
            shell(poseStack, consumer, model.leftArm, 0.0625F, 0.25F, 0.0F, 0.34F, 0.86F, 0.34F, grow, light);
            shell(poseStack, consumer, model.rightLeg, 0.0F, 0.375F, 0.0F, 0.34F, 0.84F, 0.34F, grow, light);
            shell(poseStack, consumer, model.leftLeg, 0.0F, 0.375F, 0.0F, 0.34F, 0.84F, 0.34F, grow, light);
        }

        private static List<BodyPatch> layout(int id) {
            RandomSource random = RandomSource.create(id * 31L + 7L);
            List<BodyPatch> patches = new ArrayList<>();
            List<Float> order = new ArrayList<>();
            for (int part = 0; part < PARTS.length; part++) {
                float[] box = PARTS[part];
                for (int i = 0; i < PATCHES_PER_PART[part]; i++) {
                    int face = FACES[part][i % FACES[part].length];
                    Vec3 normal = NORMALS[face];
                    double depth = Math.abs(normal.x) * box[3] + Math.abs(normal.y) * box[4] + Math.abs(normal.z) * box[5];
                    double u = (random.nextDouble() - 0.5D) * 1.3D;
                    double v = (random.nextDouble() - 0.5D) * 1.3D;
                    Vec3 offset = switch (face) {
                        case 0, 1 -> new Vec3(0.0D, v * box[4], u * box[5]);
                        case 4 -> new Vec3(u * box[3], 0.0D, v * box[5]);
                        default -> new Vec3(u * box[3], v * box[4], 0.0D);
                    };
                    offset = offset.add(box[0], box[1], box[2]).add(normal.scale(depth));
                    float size = Math.min((float) Math.min(box[3], box[4]) * 1.6F, 0.12F + random.nextFloat() * 0.12F);
                    order.add(PART_ORDER[part] + random.nextFloat() * 2.5F);
                    patches.add(new BodyPatch(part, normal, offset, size, 0.035F + random.nextFloat() * 0.03F, random.nextFloat() * Mth.TWO_PI, 0.0F, random.nextInt(3) == 0 ? BLUE : ICE));
                }
            }
            List<Integer> ranks = new ArrayList<>();
            for (int i = 0; i < patches.size(); i++) {
                ranks.add(i);
            }
            ranks.sort((a, b) -> Float.compare(order.get(a), order.get(b)));
            List<BodyPatch> sorted = new ArrayList<>();
            for (int rank = 0; rank < ranks.size(); rank++) {
                BodyPatch patch = patches.get(ranks.get(rank));
                float threshold = 0.05F + 0.85F * rank / Math.max(1, ranks.size() - 1);
                sorted.add(new BodyPatch(patch.part(), patch.normal(), patch.offset(), patch.size(), patch.thickness(), patch.yaw(), threshold, patch.color()));
            }
            return sorted;
        }

        private static void patches(PoseStack poseStack, VertexConsumer consumer, PlayerModel<AbstractClientPlayer> model, AbstractClientPlayer player, float cold, int light) {
            ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            for (BodyPatch patch : BODY_PATCHES.computeIfAbsent(player.getId(), FrostArmorLayer::layout)) {
                float grow = Mth.clamp((cold - patch.threshold()) / 0.15F, 0.0F, 1.0F);
                ModelPart part = parts[patch.part()];
                if (grow <= 0.0F || !part.visible) {
                    continue;
                }
                float shaped = grow * grow * (3.0F - 2.0F * grow);
                Vec3 at = patch.offset();
                if (slim && patch.part() >= 2 && patch.part() <= 3) {
                    double inward = patch.part() == 2 ? 0.03125D : -0.03125D;
                    at = at.add(patch.normal().x != 0.0D ? inward + patch.normal().x * -0.03125D : inward, 0.0D, 0.0D);
                }
                float size = patch.size() * (0.35F + 0.65F * shaped);
                float thick = patch.thickness() * shaped;
                poseStack.pushPose();
                part.translateAndRotate(poseStack);
                poseStack.translate(at.x, at.y, at.z);
                poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) patch.normal().x, (float) patch.normal().y, (float) patch.normal().z));
                poseStack.mulPose(new Quaternionf().rotationY(patch.yaw()));
                IceModels.box(poseStack, consumer, patch.color(), -size * 0.5F, -0.012F, -size * 0.5F, size, thick + 0.012F, size, light);
                float top = size * 0.58F;
                IceModels.box(poseStack, consumer, PACKED, -top * 0.5F + size * 0.08F, thick - 0.005F, -top * 0.5F - size * 0.06F, top, thick * 0.75F + 0.005F, top, light);
                poseStack.popPose();
            }
        }

        private static void shell(PoseStack poseStack, VertexConsumer consumer, ModelPart part, float x, float y, float z, float width, float height, float depth, float grow, int light) {
            if (!part.visible || grow <= 0.01F) {
                return;
            }
            poseStack.pushPose();
            part.translateAndRotate(poseStack);
            float w = width * grow;
            float h = height * grow;
            float d = depth * grow;
            IceModels.box(poseStack, consumer, ICE, x - w * 0.5F, y - h * 0.5F, z - d * 0.5F, w, h, d, light);
            poseStack.popPose();
        }

    }

}

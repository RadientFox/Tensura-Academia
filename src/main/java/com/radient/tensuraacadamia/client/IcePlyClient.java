package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.IcePlyQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.IcePlyQuirk.IcePlyPayloads;
import com.radient.tensuraacadamia.entity.IceDragonEntity;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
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
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class IcePlyClient {

    private static final int ICE = 0xD8F2F8FF;
    private static final int PACKED = 0xF0E8F4FF;
    private static final int BLUE = 0xF0A4C8FF;
    private static final int WATER = 0xB06AA8FF;
    private static final int EYE = 0xFF6FD8FF;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final int TRAIL = 400;
    private static final int ARENA_MELT = 14;
    private static final RandomSource RANDOM = RandomSource.create();

    private record Action(int action, long start, int ticks) {}

    private record Piece(Vec3 from, int kind, float delay, Vector3f axis, float spin, Vec3 offset) {}

    private record Gather(int userId, int construct, long start, int ticks, Vec3 to, List<Piece> pieces) {}

    private record Spire(Vec3 base, Vec3 direction, float length, float width, int color, float spin, float delay) {}

    private record Tile(Vec3 at, float yaw, float size, int color, float delay) {}

    private static final class Arena {
        private final Vec3 center;
        private final float radius;
        private final long start;
        private final int spread;
        private int life;
        private boolean shattered;
        private final List<Spire> spires = new ArrayList<>();
        private final List<Tile> tiles = new ArrayList<>();

        private Arena(Vec3 center, float radius, long start, int life, int spread) {
            this.center = center;
            this.radius = radius;
            this.start = start;
            this.life = life;
            this.spread = spread;
        }
    }

    private static final Map<Integer, Map<Integer, Action>> ACTIONS = new HashMap<>();
    private static final List<Gather> GATHERS = new ArrayList<>();
    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final Map<Integer, LinkedList<Vec3>> TRAILS = new HashMap<>();

    private IcePlyClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(IceDragonEntity.TYPE.get(), DragonRenderer::new);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new IcePlyLayer(renderer));
            }
        }
    }

    private static Quaternionf facing(Vec3 direction) {
        Vec3 axis = direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : direction.normalize();
        return new Quaternionf().rotationY((float) Mth.atan2(axis.x, axis.z)).rotateX((float) -Math.asin(Mth.clamp(axis.y, -1.0D, 1.0D)));
    }

    private static void cube(PoseStack poseStack, VertexConsumer consumer, int color, float x, float y, float z, float width, float height, float depth, int light) {
        FrostClient.IceModels.box(poseStack, consumer, color, x - width * 0.5F, y - height * 0.5F, z - depth * 0.5F, width, height, depth, light);
    }

    private static @Nullable Vec3 ground(ClientLevel level, Vec3 at, double up, double down) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0.0D, up, 0.0D), at.add(0.0D, -down, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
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
        for (IcePlyPayloads.ActionPayload payload : IcePlyPayloads.getClientActions()) {
            ACTIONS.computeIfAbsent(payload.userId(), id -> new HashMap<>()).put(payload.action(), new Action(payload.action(), now, payload.ticks()));
        }
        IcePlyPayloads.getClientActions().clear();
        for (IcePlyPayloads.GatherPayload payload : IcePlyPayloads.getClientGathers()) {
            GATHERS.add(gather(level, payload, now));
        }
        IcePlyPayloads.getClientGathers().clear();
        for (IcePlyPayloads.ArenaPayload payload : IcePlyPayloads.getClientArenas()) {
            if (payload.life() > 0) {
                ARENAS.add(arena(level, payload, now));
            } else {
                for (Arena arena : ARENAS) {
                    if (arena.center.distanceToSqr(payload.center()) < 0.25D) {
                        arena.life = Math.min(arena.life, (int) (now - arena.start) + ARENA_MELT);
                    }
                }
            }
        }
        IcePlyPayloads.getClientArenas().clear();
        ACTIONS.values().forEach(actions -> actions.values().removeIf(action -> now > action.start() + action.ticks()));
        ACTIONS.values().removeIf(Map::isEmpty);

        for (Gather gather : GATHERS) {
            if (!(level.getEntity(gather.userId()) instanceof LivingEntity user)) {
                continue;
            }
            float age = now - gather.start();
            for (Piece piece : gather.pieces()) {
                float progress = progress(gather, piece, age);
                if (progress > 0.0F && progress < 1.0F && piece.kind() == IcePlyQuirk.WATER && RANDOM.nextInt(3) == 0) {
                    Vec3 at = piecePosition(gather, piece, user, progress, 1.0F);
                    level.addParticle(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
                }
                if (progress >= 1.0F && progress(gather, piece, age - 1.0F) < 1.0F && RANDOM.nextInt(2) == 0) {
                    Vec3 at = piecePosition(gather, piece, user, 1.0F, 1.0F);
                    level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), at.x, at.y, at.z, RANDOM.nextGaussian() * 0.04D, 0.03D, RANDOM.nextGaussian() * 0.04D);
                }
            }
        }
        GATHERS.removeIf(gather -> now > gather.start() + gather.ticks() + 4);

        for (Arena arena : ARENAS) {
            float age = now - arena.start;
            if (!arena.shattered && age >= arena.life - ARENA_MELT) {
                arena.shattered = true;
                for (int i = 0; i < arena.spires.size(); i += 4) {
                    Spire spire = arena.spires.get(i);
                    FrostClient.burst(level, spire.base().add(spire.direction().scale(spire.length() * 0.4D)), Math.min(2.5F, spire.width() * 2.0F), null, now);
                }
            }
            if (age <= arena.spread + 2) {
                double front = arena.radius * Math.min(1.0D, age / arena.spread);
                for (int i = 0; i < 10; i++) {
                    double angle = RANDOM.nextDouble() * Mth.TWO_PI;
                    Vec3 at = arena.center.add(Math.cos(angle) * front, 0.3D, Math.sin(angle) * front);
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y, at.z, Math.cos(angle) * 0.2D, 0.25D, Math.sin(angle) * 0.2D);
                    level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), at.x, at.y + 1.0D, at.z, Math.cos(angle) * 0.1D, 0.1D, Math.sin(angle) * 0.1D);
                }
            } else if (RANDOM.nextInt(2) == 0) {
                Vec3 at = arena.center.add((RANDOM.nextDouble() - 0.5D) * arena.radius * 2.0D, 0.2D + RANDOM.nextDouble() * 2.5D, (RANDOM.nextDouble() - 0.5D) * arena.radius * 2.0D);
                level.addParticle(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 0.0D, -0.02D, 0.0D);
            }
        }
        ARENAS.removeIf(arena -> now > arena.start + arena.life);

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof IceDragonEntity dragon) {
                LinkedList<Vec3> trail = TRAILS.computeIfAbsent(dragon.getId(), id -> new LinkedList<>());
                if (trail.isEmpty() || trail.getFirst().distanceToSqr(dragon.position()) > 1.0E-4D) {
                    trail.addFirst(dragon.position());
                }
                while (trail.size() > TRAIL) {
                    trail.removeLast();
                }
            }
        }
        TRAILS.keySet().removeIf(id -> !(level.getEntity(id) instanceof IceDragonEntity));

        for (Player player : level.players()) {
            ManasSkillInstance instance = IcePlyQuirk.getIcePly(player).orElse(null);
            if (instance == null || player.isInvisible()) {
                continue;
            }
            if (IcePlyQuirk.isOnPlatform(instance)) {
                Vec3 below = player.position().subtract(0.0D, 0.6D, 0.0D);
                level.addParticle(TensuraParticleTypes.SNOWFLAKE.get(), below.x + RANDOM.nextGaussian() * 0.4D, below.y, below.z + RANDOM.nextGaussian() * 0.4D, 0.0D, -0.05D, 0.0D);
                if (RANDOM.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.WHITE_ASH, below.x + RANDOM.nextGaussian() * 0.5D, below.y - 0.3D, below.z + RANDOM.nextGaussian() * 0.5D, 0.0D, -0.04D, 0.0D);
                }
            }
        }
    }

    private static Gather gather(ClientLevel level, IcePlyPayloads.GatherPayload payload, long now) {
        List<Piece> pieces = new ArrayList<>();
        Vec3 user = level.getEntity(payload.userId()) instanceof LivingEntity living ? living.position() : payload.to();
        double farthest = 1.0D;
        for (long position : payload.positions()) {
            farthest = Math.max(farthest, Vec3.atCenterOf(BlockPos.of(position)).distanceTo(user));
        }
        for (int i = 0; i < payload.positions().length; i++) {
            Vec3 from = Vec3.atCenterOf(BlockPos.of(payload.positions()[i]));
            int kind = payload.kinds()[i];
            float delay = (float) (from.distanceTo(user) / farthest) * payload.ticks() * 0.3F;
            Vector3f axis = new Vector3f(RANDOM.nextFloat() - 0.5F, RANDOM.nextFloat() - 0.5F, RANDOM.nextFloat() - 0.5F);
            if (axis.lengthSquared() < 1.0E-4F) {
                axis.set(0.0F, 1.0F, 0.0F);
            }
            axis.normalize();
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            double lift = RANDOM.nextDouble() * 1.3D;
            Vec3 offset = new Vec3(Math.cos(angle) * Math.cos(lift), Math.sin(lift), Math.sin(angle) * Math.cos(lift));
            pieces.add(new Piece(from, kind, delay, axis, (RANDOM.nextFloat() - 0.5F) * 0.8F, offset));
            if (kind == IcePlyQuirk.WATER) {
                level.addParticle(ParticleTypes.SPLASH, from.x, from.y + 0.4D, from.z, 0.0D, 0.1D, 0.0D);
            }
        }
        return new Gather(payload.userId(), payload.construct(), now, Math.max(4, payload.ticks()), payload.to(), pieces);
    }

    private static Arena arena(ClientLevel level, IcePlyPayloads.ArenaPayload payload, long now) {
        RandomSource random = RandomSource.create(payload.seed());
        Arena arena = new Arena(payload.center(), payload.radius(), now, payload.life(), Math.max(1, payload.spread()));
        float radius = payload.radius();
        Vec3 center = payload.center();
        float cell = Math.max(0.9F, radius / 13.0F);
        int cells = Mth.ceil(radius / cell);
        for (int gx = -cells; gx <= cells; gx++) {
            for (int gz = -cells; gz <= cells; gz++) {
                double x = gx * cell + (random.nextDouble() - 0.5D) * cell * 0.3D;
                double z = gz * cell + (random.nextDouble() - 0.5D) * cell * 0.3D;
                if (Math.abs(x) > radius || Math.abs(z) > radius) {
                    continue;
                }
                Vec3 floor = ground(level, center.add(x, 0.0D, z), 3.0D, 5.0D);
                if (floor != null) {
                    double distance = Math.sqrt(x * x + z * z);
                    arena.tiles.add(new Tile(floor, random.nextFloat() * Mth.TWO_PI, cell * (1.05F + random.nextFloat() * 0.2F), random.nextInt(4) == 0 ? ICE : PACKED,
                            (float) (distance / radius * arena.spread)));
                }
            }
        }

        int field = (int) (radius * radius * 0.35F);
        for (int i = 0; i < field; i++) {
            double x = (random.nextDouble() * 2.0D - 1.0D) * radius;
            double z = (random.nextDouble() * 2.0D - 1.0D) * radius;
            double distance = Math.sqrt(x * x + z * z);
            if (distance < 2.5D) {
                continue;
            }
            Vec3 floor = ground(level, center.add(x, 0.0D, z), 3.0D, 5.0D);
            if (floor == null) {
                continue;
            }
            Vec3 out = new Vec3(x, 0.0D, z).normalize();
            double share = Math.min(1.0D, distance / radius);
            double tilt = 0.25D + share * 0.6D + random.nextDouble() * 0.2D;
            Vec3 direction = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt))).normalize();
            float length = (float) ((0.8D + random.nextDouble() * 1.4D) * (0.7D + share * 0.8D) * Math.max(1.0D, radius / 14.0D));
            arena.spires.add(new Spire(floor.subtract(0.0D, 0.2D, 0.0D), direction, length, length * (0.26F + random.nextFloat() * 0.1F), random.nextInt(3) == 0 ? BLUE : PACKED,
                    random.nextFloat() * Mth.TWO_PI, (float) (share * arena.spread)));
        }

        double perimeter = radius * 8.0D;
        int wall = (int) (perimeter / Math.max(1.2D, radius / 10.0D));
        for (int i = 0; i < wall; i++) {
            double along = perimeter * i / wall;
            int edge = (int) (along / (radius * 2.0D));
            double t = along - edge * radius * 2.0D - radius;
            double x = switch (edge) {
                case 0 -> t;
                case 1 -> radius;
                case 2 -> -t;
                default -> -radius;
            };
            double z = switch (edge) {
                case 0 -> -radius;
                case 1 -> t;
                case 2 -> radius;
                default -> -t;
            };
            Vec3 floor = ground(level, center.add(x, 0.0D, z), 3.0D, 5.0D);
            if (floor == null) {
                continue;
            }
            Vec3 out = new Vec3(x, 0.0D, z).normalize();
            double tilt = 0.15D + random.nextDouble() * 0.35D;
            Vec3 direction = UP.scale(Math.cos(tilt)).add(out.scale(Math.sin(tilt))).normalize();
            float length = (float) ((2.4D + random.nextDouble() * 2.2D) * Math.max(1.0D, radius / 16.0D));
            arena.spires.add(new Spire(floor.subtract(0.0D, 0.3D, 0.0D), direction, length, length * (0.3F + random.nextFloat() * 0.08F), i % 3 == 0 ? BLUE : ICE,
                    random.nextFloat() * Mth.TWO_PI, arena.spread + random.nextFloat() * 2.0F));
        }
        return arena;
    }

    private static float progress(Gather gather, Piece piece, float age) {
        return Mth.clamp((age - piece.delay()) / Math.max(1.0F, gather.ticks() * 0.75F), 0.0F, 1.0F);
    }

    private static Vec3 destination(Gather gather, Piece piece, LivingEntity user, float partialTick) {
        Vec3 look = user.getViewVector(partialTick);
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, user.getYRot()) : flat.normalize();
        Vec3 side = FlameCombat.side(flat);
        Vec3 chest = user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.62D, 0.0D).add(flat.scale(0.55D));
        return switch (gather.construct()) {
            case IcePlyPayloads.GatherPayload.SHARDS -> chest.add(side.scale(piece.offset().x > 0.0D ? 0.45D : -0.45D)).add(piece.offset().scale(0.15D));
            case IcePlyPayloads.GatherPayload.SPIKE -> gather.to().add(piece.offset().multiply(0.5D, 0.2D, 0.5D));
            case IcePlyPayloads.GatherPayload.ARENA -> gather.to().add(piece.offset().scale(1.2D));
            default -> gather.to().add(piece.offset().scale(0.8D));
        };
    }

    private static Vec3 piecePosition(Gather gather, Piece piece, LivingEntity user, float progress, float partialTick) {
        Vec3 to = destination(gather, piece, user, partialTick);
        float eased = progress * progress;
        double arc = Math.sin(progress * Mth.PI) * (0.8D + piece.from().distanceTo(to) * 0.12D);
        return piece.from().lerp(to, eased).add(0.0D, arc, 0.0D);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || GATHERS.isEmpty() && ARENAS.isEmpty()) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() + partialTick;
        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(FrostClient.IceModels.type());

        for (Arena arena : ARENAS) {
            renderArena(poseStack, consumer, level, arena, view, time);
        }
        for (Gather gather : GATHERS) {
            if (!(level.getEntity(gather.userId()) instanceof LivingEntity user)) {
                continue;
            }
            float age = time - gather.start();
            for (Piece piece : gather.pieces()) {
                float progress = progress(gather, piece, age);
                if (progress >= 1.0F) {
                    continue;
                }
                Vec3 at = piecePosition(gather, piece, user, progress, partialTick);
                float size = (piece.kind() == IcePlyQuirk.WATER ? 0.32F : 0.42F) * (1.0F - progress * 0.65F);
                int color = switch (piece.kind()) {
                    case IcePlyQuirk.BLUE -> BLUE;
                    case IcePlyQuirk.PACKED -> PACKED;
                    case IcePlyQuirk.ICE -> ICE;
                    default -> progress > 0.6F ? ICE : WATER;
                };
                Quaternionf rotation = new Quaternionf().rotateAxis(piece.spin() * age, piece.axis());
                FrostClient.IceModels.chunk(poseStack, consumer, color, at, view, rotation, size, FrostClient.light(level, at));
            }
        }
        buffers.endBatch(FrostClient.IceModels.type());
    }

    private static void renderArena(PoseStack poseStack, VertexConsumer consumer, ClientLevel level, Arena arena, Vec3 view, float time) {
        float age = time - arena.start;
        float end = Mth.clamp((arena.life - age) / ARENA_MELT, 0.0F, 1.0F);
        if (end <= 0.0F) {
            return;
        }
        for (Tile tile : arena.tiles) {
            float grow = Mth.clamp((age - tile.delay()) / 3.0F, 0.0F, 1.0F) * end;
            if (grow > 0.01F) {
                FrostClient.IceModels.tile(poseStack, consumer, tile.color(), tile.at(), view, tile.yaw(), tile.size() * grow, 0.06F, FrostClient.light(level, tile.at()));
            }
        }
        float sink = (float) Math.sqrt(end);
        for (Spire spire : arena.spires) {
            float rise = Mth.clamp((age - spire.delay()) / 4.0F, 0.0F, 1.0F);
            if (rise <= 0.0F) {
                continue;
            }
            float eased = 1.0F - (1.0F - rise) * (1.0F - rise) * (1.0F - rise);
            float overshoot = rise < 1.0F ? eased * 1.1F : 1.0F;
            FrostClient.IceModels.crystal(poseStack, consumer, spire.color(), spire.base(), view, spire.direction(), spire.length() * overshoot * (0.4F + 0.6F * end),
                    spire.width() * Math.min(1.0F, 0.4F + eased) * sink, spire.spin(), FrostClient.light(level, spire.base()));
        }
    }

    public static void poseModel(PlayerModel<?> model, LivingEntity entity, float ageInTicks) {
        ManasSkillInstance instance = IcePlyQuirk.getIcePly(entity).orElse(null);
        ClientLevel level = Minecraft.getInstance().level;
        if (instance == null || level == null) {
            return;
        }

        float time = level.getGameTime() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float aimX = model.head.xRot - Mth.HALF_PI;
        float aimY = model.head.yRot;
        if (IcePlyQuirk.isOnPlatform(instance)) {
            model.rightLeg.xRot = 0.15F;
            model.leftLeg.xRot = -0.1F;
            model.rightLeg.zRot = 0.08F;
            model.leftLeg.zRot = -0.08F;
            setArm(model.rightArm, 1.0F, -0.15F + Mth.sin(time * 0.12F) * 0.06F, 0.0F, 0.55F);
            setArm(model.leftArm, 1.0F, -0.15F - Mth.sin(time * 0.12F) * 0.06F, 0.0F, -0.55F);
        }

        Map<Integer, Action> actions = ACTIONS.get(entity.getId());
        if (actions != null) {
            for (Action action : actions.values()) {
                float age = time - action.start();
                float blend = Mth.clamp(age / 2.0F, 0.0F, 1.0F) * Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
                switch (action.action()) {
                    case IcePlyPayloads.ActionPayload.SHARDS -> {
                        float push = Mth.clamp((age - IcePlyQuirk.GATHER_TICKS) / 2.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(push, -0.9F, aimX), aimY - 0.25F, 0.0F);
                        setArm(model.leftArm, blend, Mth.lerp(push, -0.9F, aimX), aimY + 0.25F, 0.0F);
                    }
                    case IcePlyPayloads.ActionPayload.SPIKE -> {
                        float raise = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                        float slam = Mth.clamp((age - IcePlyQuirk.GATHER_TICKS + IcePlyQuirk.SPIKE_RISE) / 2.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(slam, Mth.lerp(raise, -0.4F, -2.6F), -0.7F), aimY, 0.1F);
                    }
                    case IcePlyPayloads.ActionPayload.ARENA -> {
                        float spread = Mth.clamp(age / 5.0F, 0.0F, 1.0F);
                        float eased = spread * spread * (3.0F - 2.0F * spread);
                        setArm(model.rightArm, blend, Mth.lerp(eased, -2.4F, -0.3F), 0.0F, Mth.lerp(eased, 0.2F, 1.1F));
                        setArm(model.leftArm, blend, Mth.lerp(eased, -2.4F, -0.3F), 0.0F, Mth.lerp(eased, -0.2F, -1.1F));
                    }
                    case IcePlyPayloads.ActionPayload.DRAGON -> {
                        float raise = Mth.clamp(age / 6.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(raise, -0.5F, -2.9F), -0.2F, 0.3F);
                        setArm(model.leftArm, blend, Mth.lerp(raise, -0.5F, -2.9F), 0.2F, -0.3F);
                    }
                    case IcePlyPayloads.ActionPayload.LAUNCH -> {
                        float point = Mth.clamp(age / 2.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(point, -2.6F, aimX), aimY, 0.0F);
                    }
                    default -> {
                    }
                }
            }
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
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
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        ACTIONS.clear();
        GATHERS.clear();
        ARENAS.clear();
        TRAILS.clear();
        IcePlyPayloads.getClientActions().clear();
        IcePlyPayloads.getClientGathers().clear();
        IcePlyPayloads.getClientArenas().clear();
    }

    public static final class IcePlyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        IcePlyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ManasSkillInstance instance = IcePlyQuirk.getIcePly(player).orElse(null);
            if (!IcePlyQuirk.isOnPlatform(instance) || player.isInvisible()) {
                return;
            }

            ClientLevel level = Minecraft.getInstance().level;
            float time = level == null ? ageInTicks : level.getGameTime() + partialTick;
            VertexConsumer consumer = buffers.getBuffer(FrostClient.IceModels.type());
            platform(poseStack, consumer, time, Math.max(light, LightTexture.pack(9, 15)));
        }

        private static void platform(PoseStack poseStack, VertexConsumer consumer, float time, int light) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 1.56F + Mth.sin(time * 0.15F) * 0.04F, 0.0F);
            poseStack.mulPose(new Quaternionf().rotationY(time * 0.01F));
            cube(poseStack, consumer, PACKED, 0.0F, 0.05F, 0.0F, 1.5F, 0.16F, 1.5F, light);
            cube(poseStack, consumer, ICE, 0.0F, 0.06F, 0.0F, 1.15F, 0.18F, 1.7F, light);
            cube(poseStack, consumer, ICE, 0.0F, 0.06F, 0.0F, 1.7F, 0.17F, 1.1F, light);
            RandomSource random = RandomSource.create(73L);
            for (int i = 0; i < 9; i++) {
                double angle = Mth.TWO_PI * i / 9.0D + random.nextDouble() * 0.3D;
                double out = 0.25D + random.nextDouble() * 0.45D;
                Vec3 base = new Vec3(Math.cos(angle) * out, 0.1D, Math.sin(angle) * out);
                Vec3 direction = new Vec3(-Math.cos(angle) * 0.35D, 1.0D, -Math.sin(angle) * 0.35D).normalize();
                float length = 0.6F + random.nextFloat() * 0.7F;
                FrostClient.IceModels.crystal(poseStack, consumer, i % 3 == 0 ? BLUE : PACKED, base, Vec3.ZERO, direction, length, 0.38F + random.nextFloat() * 0.15F, (float) angle, light);
            }
            FrostClient.IceModels.crystal(poseStack, consumer, BLUE, new Vec3(0.0D, 0.1D, 0.0D), Vec3.ZERO, new Vec3(0.0D, 1.0D, 0.0D), 1.5F, 0.55F, 0.3F, light);
            for (int i = 0; i < 6; i++) {
                double angle = Mth.TWO_PI * i / 6.0D + 0.4D;
                Vec3 base = new Vec3(Math.cos(angle) * 0.75D, 0.05D, Math.sin(angle) * 0.75D);
                Vec3 direction = new Vec3(Math.cos(angle) * 0.9D, -0.35D, Math.sin(angle) * 0.9D).normalize();
                FrostClient.IceModels.crystal(poseStack, consumer, ICE, base, Vec3.ZERO, direction, 0.35F, 0.2F, (float) angle, light);
            }
            poseStack.popPose();
        }

    }

    public static class DragonRenderer extends EntityRenderer<IceDragonEntity> {

        public DragonRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.0F;
        }

        @Override
        public boolean shouldRender(IceDragonEntity dragon, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(IceDragonEntity dragon, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            float size = dragon.getWidth();
            Vec3 head = dragon.getPosition(partialTick);
            List<Vec3> points = new ArrayList<>();
            points.add(head);
            LinkedList<Vec3> trail = TRAILS.get(dragon.getId());
            if (trail != null) {
                points.addAll(trail);
            }
            float yRot = Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot()) * Mth.DEG_TO_RAD;
            float xRot = Mth.lerp(partialTick, dragon.xRotO, dragon.getXRot()) * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(Mth.sin(yRot) * Mth.cos(xRot), Mth.sin(xRot), Mth.cos(yRot) * Mth.cos(xRot));
            float time = level.getGameTime() + partialTick;
            VertexConsumer consumer = buffers.getBuffer(FrostClient.IceModels.type());
            int bright = Math.max(light, LightTexture.pack(10, 15));

            float spacing = size * 0.8F;
            int segments = Math.max(3, Math.round(dragon.getLength() / spacing));
            double walked = 0.0D;
            int index = 0;
            for (int segment = 0; segment < segments; segment++) {
                double wanted = (segment + 1) * spacing;
                while (index + 1 < points.size() && walked + points.get(index).distanceTo(points.get(index + 1)) < wanted) {
                    walked += points.get(index).distanceTo(points.get(index + 1));
                    index++;
                }
                if (index + 1 >= points.size()) {
                    break;
                }
                Vec3 a = points.get(index);
                Vec3 b = points.get(index + 1);
                double gap = a.distanceTo(b);
                Vec3 at = gap < 1.0E-4D ? a : a.lerp(b, (wanted - walked) / gap);
                Vec3 along = gap < 1.0E-4D ? forward : a.subtract(b).normalize();
                float share = (float) segment / segments;
                float width = size * (1.0F - 0.62F * share);
                poseStack.pushPose();
                poseStack.translate(at.x - head.x, at.y - head.y + dragon.getBbHeight() * 0.5D, at.z - head.z);
                poseStack.mulPose(facing(along));
                poseStack.mulPose(new Quaternionf().rotationZ(Mth.sin(segment * 0.9F + time * 0.1F) * 0.2F));
                int color = segment % 3 == 0 ? PACKED : ICE;
                cube(poseStack, consumer, color, 0.0F, 0.0F, 0.0F, width, width * 0.86F, spacing * 1.35F, bright);
                cube(poseStack, consumer, BLUE, 0.0F, -width * 0.32F, 0.0F, width * 0.6F, width * 0.28F, spacing * 1.2F, bright);
                FrostClient.IceModels.crystal(poseStack, consumer, segment % 2 == 0 ? BLUE : PACKED, new Vec3(0.0D, width * 0.38D, 0.0D), Vec3.ZERO, new Vec3(0.0D, 1.0D, -0.7D), width * 0.95F, width * 0.3F, segment * 0.6F, bright);
                if (segment == 2 || segment == segments / 2) {
                    for (int side = -1; side <= 1; side += 2) {
                        float paddle = Mth.sin(time * 0.4F + segment + side) * 0.3F;
                        FrostClient.IceModels.crystal(poseStack, consumer, PACKED, new Vec3(side * width * 0.4D, -width * 0.2D, 0.0D), Vec3.ZERO, new Vec3(side * 0.7D, -0.8D, -0.2D + paddle), width * 1.3F, width * 0.24F, side, bright);
                    }
                }
                if (segment == segments - 1) {
                    FrostClient.IceModels.crystal(poseStack, consumer, BLUE, new Vec3(0.0D, 0.0D, -spacing * 0.5D), Vec3.ZERO, new Vec3(0.0D, 0.15D, -1.0D), size * 1.6F, width * 0.9F, 0.4F, bright);
                }
                poseStack.popPose();
            }

            poseStack.pushPose();
            poseStack.translate(0.0F, dragon.getBbHeight() * 0.5F, 0.0F);
            poseStack.mulPose(facing(forward));
            float s = size * 1.25F;
            poseStack.scale(s, s, s);
            float jaw = 0.25F + Mth.sin(time * 0.35F) * 0.15F;
            cube(poseStack, consumer, ICE, 0.0F, 0.0F, 0.0F, 1.0F, 0.78F, 1.05F, bright);
            cube(poseStack, consumer, PACKED, 0.0F, 0.12F, 0.8F, 0.72F, 0.36F, 0.85F, bright);
            cube(poseStack, consumer, ICE, 0.0F, 0.2F, 1.12F, 0.5F, 0.22F, 0.3F, bright);

            for (int side = -1; side <= 1; side += 2) {
                cube(poseStack, consumer, EYE, side * 0.38F, 0.2F, 0.42F, 0.13F, 0.11F, 0.13F, LightTexture.FULL_BRIGHT);
                FrostClient.IceModels.crystal(poseStack, consumer, BLUE, new Vec3(side * 0.3D, 0.35D, -0.1D), Vec3.ZERO, new Vec3(side * 0.35D, 0.55D, -1.0D), 1.25F, 0.2F, side * 0.5F, bright);
                FrostClient.IceModels.crystal(poseStack, consumer, PACKED, new Vec3(side * 0.42D, -0.05D, 0.95D), Vec3.ZERO, new Vec3(side * 0.6D, 0.1D, -1.0D), 1.1F, 0.05F, side, bright);
                FrostClient.IceModels.crystal(poseStack, consumer, ICE, new Vec3(side * 0.5D, -0.15D, -0.1D), Vec3.ZERO, new Vec3(side * 0.9D, -0.2D, -1.0D), 0.6F, 0.14F, side * 0.3F, bright);
            }
            for (int i = 0; i < 3; i++) {
                FrostClient.IceModels.crystal(poseStack, consumer, PACKED, new Vec3(0.0D, 0.35D, -0.1D - i * 0.25D), Vec3.ZERO, new Vec3(0.0D, 0.7D, -1.0D), 0.55F - i * 0.1F, 0.16F, i, bright);
            }

            poseStack.pushPose();
            poseStack.translate(0.0F, -0.22F, 0.35F);
            poseStack.mulPose(new Quaternionf().rotationX(jaw));
            cube(poseStack, consumer, PACKED, 0.0F, -0.08F, 0.45F, 0.62F, 0.18F, 0.85F, bright);
            poseStack.popPose();
            poseStack.popPose();
            super.render(dragon, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(IceDragonEntity dragon) {
            return FrostClient.IceModels.TEXTURE;
        }

    }

}

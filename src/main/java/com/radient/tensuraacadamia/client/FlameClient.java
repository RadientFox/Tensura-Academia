package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameBurns;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameHeat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlamePayloads;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameStyle;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.EndeavorHellflameQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.WingQuirk;
import com.radient.tensuraacadamia.entity.FlameArrowEntity;
import com.radient.tensuraacadamia.entity.FlamePillarEntity;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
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
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class FlameClient {

    private static final Material SOUL_FIRE_0 = new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.withDefaultNamespace("block/soul_fire_0"));
    private static final Material SOUL_FIRE_1 = new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.withDefaultNamespace("block/soul_fire_1"));
    private static final Material BLACK_FIRE_0 = new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.fromNamespaceAndPath("tensura", "block/black_fire_0"));
    private static final Material BLACK_FIRE_1 = new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.fromNamespaceAndPath("tensura", "block/black_fire_1"));
    private static final ResourceLocation[] BAR_BACKGROUND = {
            ResourceLocation.withDefaultNamespace("boss_bar/blue_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/purple_background"),
            ResourceLocation.withDefaultNamespace("boss_bar/red_background")
    };
    private static final ResourceLocation[] BAR_PROGRESS = {
            ResourceLocation.withDefaultNamespace("boss_bar/blue_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/purple_progress"),
            ResourceLocation.withDefaultNamespace("boss_bar/red_progress")
    };
    private static final ResourceLocation BAR_FLASH = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final DustParticleOptions PHOSPHOR_DUST = new DustParticleOptions(new Vector3f(0.82F, 0.3F, 1.0F), 0.8F);
    private static final double SHAKE_RANGE = 48.0D;
    private static final float STORM_GROW = 8.0F;
    private static final float STORM_FADE = 10.0F;
    private static final double STORM_SHAKE_RANGE = 24.0D;
    private static final int BAR_WIDTH = 60;
    private static final float CHARGE_MOVE = 0.35F;
    private static final long CHARGE_GRACE = 600L;

    private static final class Beam {
        private final int userId;
        private final int kind;
        private final FlameStyle style;
        private final float width;
        private final float range;
        private final long start;
        private final Vec3 origin;
        private final Vec3 direction;
        private long until;

        private Beam(FlamePayloads.BeamPayload payload, long now) {
            this.userId = payload.userId();
            this.kind = payload.kind();
            this.style = FlameStyle.byId(payload.style());
            this.width = payload.width();
            this.range = payload.range();
            this.start = now;
            this.origin = payload.origin();
            this.direction = payload.direction().normalize();
            this.until = now + payload.ticks();
        }
    }

    private record Action(int action, FlameStyle style, long start, int ticks, float size) {}

    private static final class Claw {
        private final FlameStyle style;
        private final Vec3 origin;
        private final Vec3 forward;
        private final Vec3 right;
        private final int markTicks;
        private final long start;
        private final List<List<Vec3>> trails = new ArrayList<>();

        private Claw(FlamePayloads.ClawPayload payload, ClientLevel level, long now) {
            this.style = FlameStyle.byId(payload.style());
            this.origin = payload.origin();
            this.forward = Vec3.directionFromRotation(0.0F, payload.yaw());
            this.right = FlameCombat.side(this.forward);
            this.markTicks = payload.markTicks();
            this.start = now;
            for (int claw = -1; claw <= 1; claw++) {
                List<Vec3> trail = new ArrayList<>();
                for (double along = 1.0D; along <= payload.range() + 2.0D; along += 0.45D) {
                    Vec3 base = this.origin.add(this.forward.scale(along)).add(this.right.scale(claw * 1.15D + Math.sin(along * 0.7D) * 0.06D));
                    Vec3 ground = ground(level, base);
                    if (ground != null) {
                        trail.add(ground);
                    }
                }
                this.trails.add(trail);
            }
        }
    }

    private static final class Storm {
        private final int userId;
        private final FlameStyle style;
        private final float radius;
        private final float height;
        private final long start;
        private Vec3 at;
        private Vec3 velocity;
        private long synced;
        private long until;
        private long ending = -1L;

        private Storm(FlamePayloads.BeamPayload payload, long now) {
            this.userId = payload.userId();
            this.style = FlameStyle.byId(payload.style());
            this.radius = payload.width();
            this.height = payload.range();
            this.start = now;
            this.at = payload.origin();
            this.velocity = payload.direction();
            this.synced = now;
            this.until = now + payload.ticks();
        }

        private Vec3 position(float time) {
            return this.at.add(this.velocity.scale(Mth.clamp(time - this.synced, 0.0F, 8.0F)));
        }

        private float grow(float time) {
            float rise = Mth.clamp((time - this.start) / STORM_GROW, 0.0F, 1.0F);
            float fade = this.ending < 0L ? 1.0F : Mth.clamp(1.0F - (time - this.ending) / STORM_FADE, 0.0F, 1.0F);
            return rise * fade;
        }

        private float burst(float time) {
            return this.ending < 0L ? 0.0F : Mth.clamp((time - this.ending) / STORM_FADE, 0.0F, 1.0F);
        }
    }

    private record Piece(Vec3 velocity, Vec3 up, float spin, float width, float height, int variant) {}

    private record Burst(Vec3 at, FlameStyle style, float size, int kind, long start, int life, List<Piece> pieces) {}

    private static final Map<Integer, Beam> FISTS = new HashMap<>();
    private static final List<Beam> PROMINENCES = new ArrayList<>();
    private static final Map<Integer, Map<Integer, Action>> ACTIONS = new HashMap<>();
    private static final List<Claw> CLAWS = new ArrayList<>();
    private static final List<Beam> CURTAINS = new ArrayList<>();
    private static final List<Storm> STORMS = new ArrayList<>();
    private static final Map<Integer, Beam> GRIPS = new HashMap<>();
    private static final List<Beam> VANISHES = new ArrayList<>();
    private static final int VANISH_LINGER = 5;
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private static int jetTarget = -1;
    private static float jetSpeed;
    private static int jetTicks;
    private static Vec3 dashVelocity = Vec3.ZERO;
    private static int dashTicks;
    private static @Nullable Vec3 holdAt;
    private static int holdTicks;
    private static @Nullable FlameStyle overlayStyle;
    private static float shake;

    private FlameClient() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new EndeavorFlamesLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FlamePillarEntity.TYPE.get(), FlamePillarRenderer::new);
        event.registerEntityRenderer(FlameArrowEntity.TYPE.get(), FlameArrowRenderer::new);
    }

    private static long now(ClientLevel level) {
        return level.getGameTime();
    }

    private static @Nullable Vec3 ground(ClientLevel level, Vec3 at) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0.0D, 2.0D, 0.0D), at.add(0.0D, -4.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    private static @Nullable Action getAction(Entity entity, int action) {
        Map<Integer, Action> actions = ACTIONS.get(entity.getId());
        return actions == null ? null : actions.get(action);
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

        long now = now(level);
        takePayloads(level, now);

        FISTS.values().removeIf(beam -> now > beam.until || !(level.getEntity(beam.userId) instanceof LivingEntity));
        PROMINENCES.removeIf(beam -> now > beam.until);
        ACTIONS.values().forEach(actions -> actions.values().removeIf(action -> now > expiry(action)));
        ACTIONS.values().removeIf(Map::isEmpty);
        CLAWS.removeIf(claw -> now > claw.start + Math.max(10, claw.markTicks));
        CURTAINS.removeIf(curtain -> now > curtain.until + EndeavorHellflameQuirk.CURTAIN_BURN);
        VANISHES.removeIf(vanish -> now > vanish.until + VANISH_LINGER);
        STORMS.removeIf(storm -> now > (storm.ending >= 0L ? storm.ending : storm.until) + STORM_FADE);
        GRIPS.values().removeIf(grip -> now > grip.until || !(level.getEntity(grip.userId) instanceof LivingEntity));
        BURSTS.removeIf(burst -> now > burst.start() + burst.life());
        if (now % 40L == 0L) {
            FlameBurns.prune(now);
        }

        for (Beam beam : FISTS.values()) {
            if (level.getEntity(beam.userId) instanceof LivingEntity user) {
                Vec3 origin = FlameCombat.hand(user, 1.0F);
                Vec3 direction = user.getViewVector(1.0F);
                beamParticles(level, beam.style, origin, FlameCombat.beamEnd(level, null, origin, direction, beam.range), beam.width, 1.0F);
            }
        }
        for (Beam beam : PROMINENCES) {
            float fade = Mth.clamp((beam.until - now) / 6.0F, 0.0F, 1.0F);
            beamParticles(level, beam.style, beam.origin, beam.origin.add(beam.direction.scale(beam.range)), beam.width, fade * 3.0F);
        }
        for (Map.Entry<Integer, Map<Integer, Action>> entry : ACTIONS.entrySet()) {
            if (level.getEntity(entry.getKey()) instanceof LivingEntity user) {
                for (Action action : entry.getValue().values()) {
                    actionParticles(level, user, action, now);
                }
            }
        }
        for (Claw claw : CLAWS) {
            clawParticles(level, claw, now);
        }
        for (Beam curtain : CURTAINS) {
            curtainParticles(level, curtain, now);
        }
        for (Beam vanish : VANISHES) {
            vanishParticles(level, vanish, now);
        }
        for (Storm storm : STORMS) {
            stormParticles(level, storm, now);
        }
        for (Beam grip : GRIPS.values()) {
            if (level.getEntity(grip.userId) instanceof LivingEntity user) {
                gripParticles(level, user, grip, now);
            }
        }
        for (Player player : level.players()) {
            playerParticles(level, player, now);
        }

        shake *= 0.8F;
        for (Beam beam : PROMINENCES) {
            if (minecraft.player != null) {
                double distance = Math.min(minecraft.player.position().distanceTo(beam.origin), minecraft.player.position().distanceTo(beam.origin.add(beam.direction.scale(beam.range))));
                shake = Math.max(shake, (float) Math.max(0.0D, 1.0D - distance / SHAKE_RANGE) * 2.2F);
            }
        }
        for (Storm storm : STORMS) {
            if (minecraft.player != null) {
                double distance = minecraft.player.position().distanceTo(storm.position(now));
                shake = Math.max(shake, (float) Math.max(0.0D, 1.0D - distance / STORM_SHAKE_RANGE) * 0.7F * storm.grow(now));
            }
        }
    }

    private static void takePayloads(ClientLevel level, long now) {
        for (FlamePayloads.BeamPayload payload : FlamePayloads.getClientBeams()) {
            if (payload.kind() == FlamePayloads.BeamPayload.PROMINENCE) {
                PROMINENCES.add(new Beam(payload, now));
                continue;
            }
            if (payload.kind() == FlamePayloads.BeamPayload.CURTAIN) {
                CURTAINS.add(new Beam(payload, now));
                continue;
            }
            if (payload.kind() == FlamePayloads.BeamPayload.VANISH) {
                VANISHES.add(new Beam(payload, now));
                continue;
            }
            if (payload.kind() == FlamePayloads.BeamPayload.STORM) {
                takeStorm(payload, now);
                continue;
            }
            if (payload.kind() == FlamePayloads.BeamPayload.GRIP) {
                if (payload.ticks() <= 0) {
                    GRIPS.remove(payload.userId());
                } else {
                    GRIPS.put(payload.userId(), new Beam(payload, now));
                }
                continue;
            }
            if (payload.ticks() <= 0) {
                FISTS.remove(payload.userId());
                continue;
            }

            Beam current = FISTS.get(payload.userId());
            if (current != null && current.style.ordinal() == payload.style()) {
                current.until = now + payload.ticks();
            } else {
                FISTS.put(payload.userId(), new Beam(payload, now));
            }
        }
        FlamePayloads.getClientBeams().clear();

        for (FlamePayloads.ActionPayload payload : FlamePayloads.getClientActions()) {
            Map<Integer, Action> actions = ACTIONS.computeIfAbsent(payload.userId(), id -> new HashMap<>());
            Action current = actions.get(payload.action());
            if (payload.ticks() <= 0) {
                actions.remove(payload.action());
            } else if (current != null && (payload.action() == FlamePayloads.ActionPayload.CHARGE || payload.action() == FlamePayloads.ActionPayload.MINEFIELD
                    || payload.action() == FlamePayloads.ActionPayload.GRIP)) {
                actions.put(payload.action(), new Action(payload.action(), FlameStyle.byId(payload.style()), current.start(), payload.ticks(), payload.size()));
            } else {
                actions.put(payload.action(), new Action(payload.action(), FlameStyle.byId(payload.style()), now, payload.ticks(), payload.size()));
            }
        }
        FlamePayloads.getClientActions().clear();

        for (FlamePayloads.ClawPayload payload : FlamePayloads.getClientClaws()) {
            CLAWS.add(new Claw(payload, level, now));
        }
        FlamePayloads.getClientClaws().clear();

        for (FlamePayloads.BurstPayload payload : FlamePayloads.getClientBursts()) {
            Burst burst = burst(payload, now);
            BURSTS.add(burst);
            burstParticles(level, burst);
        }
        FlamePayloads.getClientBursts().clear();

        for (FlamePayloads.BurnPayload payload : FlamePayloads.getClientBurns()) {
            FlameBurns.mark(payload.entityId(), FlameStyle.byId(payload.style()), now + payload.ticks());
        }
        FlamePayloads.getClientBurns().clear();

        FlamePayloads.DashPayload dash = FlamePayloads.takeClientDash();
        if (dash != null) {
            if (dash.ticks() <= 0 && dashTicks > 0 && Minecraft.getInstance().player != null) {
                LocalPlayer player = Minecraft.getInstance().player;
                player.setDeltaMovement(player.getDeltaMovement().scale(0.15D));
            }
            dashVelocity = dash.velocity();
            dashTicks = Math.max(0, dash.ticks());
        }
        FlamePayloads.HoldPayload hold = FlamePayloads.takeClientHold();
        if (hold != null) {
            holdAt = hold.ticks() > 0 ? hold.at() : null;
            holdTicks = hold.ticks();
        }

        FlamePayloads.JetPayload jet = FlamePayloads.takeClientJet();
        if (jet != null) {
            if (jet.targetId() < 0) {
                if (jetTarget >= 0 && Minecraft.getInstance().player != null) {
                    LocalPlayer player = Minecraft.getInstance().player;
                    player.setDeltaMovement(player.getDeltaMovement().scale(0.15D));
                }
                jetTarget = -1;
            } else {
                jetTarget = jet.targetId();
                jetSpeed = jet.speed();
                jetTicks = jet.ticks();
            }
        }
    }

    private static void takeStorm(FlamePayloads.BeamPayload payload, long now) {
        Storm match = null;
        double best = 16.0D;
        for (Storm storm : STORMS) {
            if (storm.userId != payload.userId() || storm.ending >= 0L) {
                continue;
            }
            double distance = storm.position(now).distanceToSqr(payload.origin());
            if (distance < best) {
                best = distance;
                match = storm;
            }
        }
        if (match == null) {
            if (payload.ticks() > 0) {
                STORMS.add(new Storm(payload, now));
            }
            return;
        }
        if (payload.ticks() <= 0) {
            match.ending = now;
            return;
        }
        match.at = payload.origin();
        match.velocity = payload.direction();
        match.synced = now;
        match.until = now + payload.ticks();
    }

    private static long expiry(Action action) {
        return action.start() + action.ticks() + (action.action() == FlamePayloads.ActionPayload.CHARGE ? CHARGE_GRACE : 0L);
    }

    private static Burst burst(FlamePayloads.BurstPayload payload, long now) {
        FlameStyle style = FlameStyle.byId(payload.style());
        float size = Math.max(0.3F, payload.size());
        List<Piece> pieces = new ArrayList<>();
        int kind = payload.kind();
        int count;
        int life;
        float speed;
        switch (kind) {
            case FlamePayloads.BurstPayload.IMPACT -> {
                count = 12;
                life = 9;
                speed = size * 0.22F;
            }
            case FlamePayloads.BurstPayload.EXPLOSION -> {
                count = 22;
                life = 14;
                speed = size * 0.16F;
            }
            case FlamePayloads.BurstPayload.ERUPTION -> {
                count = Mth.clamp(12 + (int) (size * 2.5F), 12, 48);
                life = 12;
                speed = size / (0.6F * life);
            }
            default -> {
                count = 6;
                life = 7;
                speed = size * 0.18F;
            }
        }

        for (int i = 0; i < count; i++) {
            Vec3 direction;
            Vec3 up;
            if (kind == FlamePayloads.BurstPayload.ERUPTION) {
                double angle = Math.PI * 2.0D * i / count;
                direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                up = new Vec3(0.0D, 1.0D, 0.0D);
            } else {
                direction = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.8D + 0.15D, RANDOM.nextGaussian());
                direction = direction.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : direction.normalize();
                up = direction;
            }
            float width = kind == FlamePayloads.BurstPayload.ERUPTION ? Math.min(1.1F, 0.45F + size * 0.03F) * (0.8F + RANDOM.nextFloat() * 0.4F) : size * (0.35F + RANDOM.nextFloat() * 0.3F);
            pieces.add(new Piece(direction.scale(speed * (0.7F + RANDOM.nextFloat() * 0.6F)), up, RANDOM.nextFloat() * Mth.TWO_PI, width, width * (1.3F + RANDOM.nextFloat() * 0.6F), RANDOM.nextInt(2)));
        }
        if (kind == FlamePayloads.BurstPayload.EXPLOSION) {
            for (int i = 0; i < 6; i++) {
                Vec3 up = new Vec3(RANDOM.nextGaussian() * 0.15D, 1.0D, RANDOM.nextGaussian() * 0.15D).normalize();
                pieces.add(new Piece(up.scale(speed * (1.2F + RANDOM.nextFloat())), up, RANDOM.nextFloat() * Mth.TWO_PI, size * 0.6F, size * 1.4F, i));
            }
        }
        return new Burst(payload.at(), style, size, kind, now, life, pieces);
    }

    private static void burstParticles(ClientLevel level, Burst burst) {
        Vec3 at = burst.at();
        FlameStyle style = burst.style();
        float size = burst.size();
        int flames = burst.kind() == FlamePayloads.BurstPayload.EXPLOSION ? 60 : burst.kind() == FlamePayloads.BurstPayload.SPARK ? 12 : 30;
        for (int i = 0; i < flames; i++) {
            double speed = 0.05D + RANDOM.nextDouble() * 0.25D * size;
            level.addAlwaysVisibleParticle(i % 3 == 0 ? style.bigFlame() : style.flame(), at.x, at.y, at.z, RANDOM.nextGaussian() * speed, RANDOM.nextGaussian() * speed * 0.6D + 0.04D, RANDOM.nextGaussian() * speed);
        }
        for (int i = 0; i < flames / 4; i++) {
            level.addParticle(style.ember(), at.x + RANDOM.nextGaussian() * size * 0.3D, at.y + RANDOM.nextGaussian() * size * 0.3D, at.z + RANDOM.nextGaussian() * size * 0.3D, RANDOM.nextGaussian() * 0.1D, 0.1D + RANDOM.nextDouble() * 0.2D, RANDOM.nextGaussian() * 0.1D);
            if (i % 2 == 0) {
                level.addParticle(burst.kind() == FlamePayloads.BurstPayload.EXPLOSION ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, at.x, at.y, at.z, RANDOM.nextGaussian() * 0.08D * size, 0.05D + RANDOM.nextDouble() * 0.08D, RANDOM.nextGaussian() * 0.08D * size);
            }
        }
        level.addAlwaysVisibleParticle(style.glow(0.9F, size * 2.5F, 6), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        if (burst.kind() != FlamePayloads.BurstPayload.SPARK) {
            level.addAlwaysVisibleParticle(burst.kind() == FlamePayloads.BurstPayload.ERUPTION ? style.ring(0.8F, size * 1.6F) : style.ring(0.8F, size * 1.2F), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        }
        if (burst.kind() == FlamePayloads.BurstPayload.EXPLOSION) {
            level.addAlwaysVisibleParticle(style.ring(0.6F, size * 2.2F), at.x, at.y - size * 0.4D, at.z, 0.0D, 0.0D, 0.0D);
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.player.position().distanceTo(at) < SHAKE_RANGE * 0.6D) {
                shake = Math.max(shake, (float) (1.0D - minecraft.player.position().distanceTo(at) / (SHAKE_RANGE * 0.6D)) * Math.min(3.0F, size * 0.7F));
            }
        }
    }

    private static void beamParticles(ClientLevel level, FlameStyle style, Vec3 from, Vec3 to, float width, float density) {
        Vec3 axis = to.subtract(from);
        double length = axis.length();
        if (length < 0.1D) {
            return;
        }

        Vec3 direction = axis.scale(1.0D / length);
        int count = (int) Math.ceil(length * 0.35D * density);
        for (int i = 0; i < count; i++) {
            Vec3 at = from.add(direction.scale(RANDOM.nextDouble() * length));
            double spread = width * 0.4D;
            Vec3 speed = direction.scale(0.25D + RANDOM.nextDouble() * 0.3D);
            level.addParticle(RANDOM.nextInt(3) == 0 ? style.bigFlame() : style.flame(), at.x + RANDOM.nextGaussian() * spread, at.y + RANDOM.nextGaussian() * spread, at.z + RANDOM.nextGaussian() * spread, speed.x, speed.y, speed.z);
        }
        for (int i = 0; i < 3 * density; i++) {
            level.addParticle(style.flame(), to.x, to.y, to.z, RANDOM.nextGaussian() * 0.15D, RANDOM.nextDouble() * 0.15D, RANDOM.nextGaussian() * 0.15D);
        }
        if (RANDOM.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, to.x, to.y, to.z, RANDOM.nextGaussian() * 0.05D, 0.08D, RANDOM.nextGaussian() * 0.05D);
            level.addParticle(style.ember(), to.x, to.y, to.z, RANDOM.nextGaussian() * 0.12D, 0.15D, RANDOM.nextGaussian() * 0.12D);
        }
        level.addParticle(style.glow(0.7F, width * 1.6F, 3), from.x, from.y, from.z, 0.0D, 0.0D, 0.0D);
    }

    private static void actionParticles(ClientLevel level, LivingEntity user, Action action, long now) {
        FlameStyle style = action.style();
        float age = now - action.start();
        switch (action.action()) {
            case FlamePayloads.ActionPayload.CHARGE -> {
                float progress = Mth.clamp(age / Math.max(1, action.ticks()), 0.0F, 1.0F);
                Vec3 chest = user.position().add(0.0D, user.getBbHeight() * 0.6D, 0.0D);
                int count = 2 + (int) (progress * 8.0F);
                for (int i = 0; i < count; i++) {
                    Vec3 offset = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.6D, RANDOM.nextGaussian()).normalize().scale(3.0D + RANDOM.nextDouble() * 2.5D);
                    Vec3 at = chest.add(offset);
                    Vec3 speed = offset.scale(-0.12D);
                    level.addParticle(style.flame(), at.x, at.y, at.z, speed.x, speed.y, speed.z);
                }
                if (progress > 0.5F && RANDOM.nextInt(3) == 0) {
                    level.addParticle(style.ember(), user.getX() + RANDOM.nextGaussian() * 0.8D, user.getY() + RANDOM.nextDouble() * user.getBbHeight(), user.getZ() + RANDOM.nextGaussian() * 0.8D, 0.0D, 0.05D, 0.0D);
                }
                if (progress >= 1.0F && (int) age % 4 == 0) {
                    level.addParticle(style.glow(0.8F, 2.5F, 5), chest.x, chest.y, chest.z, 0.0D, 0.0D, 0.0D);
                }
            }
            case FlamePayloads.ActionPayload.JET -> {
                Vec3 motion = new Vec3(user.getX() - user.xo, user.getY() - user.yo, user.getZ() - user.zo);
                Vec3 back = motion.lengthSqr() < 1.0E-4D ? user.getViewVector(1.0F).reverse() : motion.normalize().reverse();
                Vec3 center = user.position().add(0.0D, user.getBbHeight() * 0.45D, 0.0D);
                for (int i = 0; i < 6; i++) {
                    Vec3 at = center.add(motion.scale(RANDOM.nextDouble()));
                    Vec3 speed = back.scale(0.3D + RANDOM.nextDouble() * 0.3D);
                    level.addParticle(i % 2 == 0 ? style.bigFlame() : style.flame(), at.x + RANDOM.nextGaussian() * 0.2D, at.y + RANDOM.nextGaussian() * 0.3D, at.z + RANDOM.nextGaussian() * 0.2D, speed.x, speed.y, speed.z);
                }
                level.addParticle(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, back.x * 0.1D, 0.02D, back.z * 0.1D);
            }
            case FlamePayloads.ActionPayload.MINEFIELD -> {
                double radius = action.size();
                for (int i = 0; i < 8; i++) {
                    double angle = RANDOM.nextDouble() * Mth.TWO_PI;
                    level.addParticle(style.flame(), user.getX() + Math.cos(angle) * radius, user.getY() + 0.1D, user.getZ() + Math.sin(angle) * radius, 0.0D, 0.03D + RANDOM.nextDouble() * 0.05D, 0.0D);
                }
                for (int i = 0; i < 3; i++) {
                    double angle = RANDOM.nextDouble() * Mth.TWO_PI;
                    double distance = Math.sqrt(RANDOM.nextDouble()) * radius;
                    level.addParticle(style.ember(), user.getX() + Math.cos(angle) * distance, user.getY() + 0.1D, user.getZ() + Math.sin(angle) * distance, 0.0D, 0.04D, 0.0D);
                }
                level.addParticle(style.flame(), user.getX() + RANDOM.nextGaussian() * 0.25D, user.getY() + 0.05D, user.getZ() + RANDOM.nextGaussian() * 0.25D, 0.0D, 0.01D, 0.0D);
            }
            case FlamePayloads.ActionPayload.CURTAIN -> {
                float charge = Math.max(1.0F, action.size());
                if (age >= charge) {
                    return;
                }
                float progress = age / charge;
                Vec3 point = curtainPoint(user, 1.0F);
                int count = 3 + (int) (progress * 6.0F);
                for (int i = 0; i < count; i++) {
                    Vec3 offset = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.7D, RANDOM.nextGaussian()).normalize().scale(1.8D + RANDOM.nextDouble() * 1.5D);
                    Vec3 at = point.add(offset);
                    Vec3 speed = offset.scale(-0.16D);
                    level.addParticle(i % 3 == 0 ? style.bigFlame() : style.flame(), at.x, at.y, at.z, speed.x, speed.y, speed.z);
                }
                for (Vec3 fist : curtainFists(user, 1.0F)) {
                    Vec3 speed = point.subtract(fist).scale(0.18D);
                    level.addParticle(style.flame(), fist.x, fist.y, fist.z, speed.x, speed.y, speed.z);
                }
                if ((int) age % 3 == 0) {
                    level.addParticle(style.glow(0.6F + progress * 0.3F, 0.8F + progress * 1.6F, 4), point.x, point.y, point.z, 0.0D, 0.0D, 0.0D);
                }
            }
            case FlamePayloads.ActionPayload.VANISH -> {
                float charge = Math.max(1.0F, action.size());
                if (age < charge) {
                    Vec3 fist = vanishHand(user, 1.0F);
                    for (int i = 0; i < 4; i++) {
                        Vec3 offset = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).normalize().scale(1.2D + RANDOM.nextDouble());
                        Vec3 at = fist.add(offset);
                        Vec3 speed = offset.scale(-0.2D);
                        level.addParticle(i % 2 == 0 ? style.bigFlame() : style.flame(), at.x, at.y, at.z, speed.x, speed.y, speed.z);
                    }
                    level.addParticle(style.glow(0.6F, 0.6F + age / charge * 1.2F, 3), fist.x, fist.y, fist.z, 0.0D, 0.0D, 0.0D);
                }
            }
            case FlamePayloads.ActionPayload.STORM -> {
                float ignite = Math.max(1.0F, action.size());
                if (age < ignite) {
                    for (int i = 0; i < 6; i++) {
                        double angle = RANDOM.nextDouble() * Mth.TWO_PI;
                        double radius = 0.5D + RANDOM.nextDouble() * 0.6D;
                        level.addParticle(i % 2 == 0 ? style.bigFlame() : style.flame(), user.getX() + Math.cos(angle) * radius, user.getY() + RANDOM.nextDouble() * user.getBbHeight(), user.getZ() + Math.sin(angle) * radius,
                                -Math.sin(angle) * 0.08D, 0.1D + RANDOM.nextDouble() * 0.1D, Math.cos(angle) * 0.08D);
                    }
                } else if (age < ignite + 10.0F) {
                    Vec3 fist = stormFist(user, 1.0F);
                    for (int i = 0; i < 5; i++) {
                        level.addParticle(i % 2 == 0 ? style.bigFlame() : style.flame(), fist.x + RANDOM.nextGaussian() * 0.15D, fist.y, fist.z + RANDOM.nextGaussian() * 0.15D,
                                RANDOM.nextGaussian() * 0.04D, 0.5D + RANDOM.nextDouble() * 0.4D, RANDOM.nextGaussian() * 0.04D);
                    }
                }
            }
            case FlamePayloads.ActionPayload.FLARE, FlamePayloads.ActionPayload.ARROW, FlamePayloads.ActionPayload.VOLLEY, FlamePayloads.ActionPayload.RELEASE -> {
                Vec3 hand = FlameCombat.hand(user, 1.0F);
                level.addParticle(style.flame(), hand.x + RANDOM.nextGaussian() * 0.08D, hand.y + RANDOM.nextGaussian() * 0.08D, hand.z + RANDOM.nextGaussian() * 0.08D, 0.0D, 0.03D, 0.0D);
            }
            default -> {
            }
        }
    }

    private static Vec3 bodyForward(LivingEntity user, float partialTick) {
        return Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, user.yBodyRotO, user.yBodyRot));
    }

    private static Vec3 curtainPoint(LivingEntity user, float partialTick) {
        float scale = user.getScale();
        return user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.62D, 0.0D).add(bodyForward(user, partialTick).scale(0.8D * scale));
    }

    private static Vec3[] curtainFists(LivingEntity user, float partialTick) {
        Vec3 forward = bodyForward(user, partialTick);
        Vec3 right = FlameCombat.side(forward);
        float scale = user.getScale();
        Vec3 base = user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.45D, 0.0D).subtract(forward.scale(0.45D * scale));
        return new Vec3[]{base.add(right.scale(0.42D * scale)), base.add(right.scale(-0.42D * scale))};
    }

    private static Vec3 vanishHand(LivingEntity user, float partialTick) {
        Vec3 forward = bodyForward(user, partialTick);
        Vec3 right = FlameCombat.side(forward);
        float scale = user.getScale();
        return user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.55D, 0.0D).subtract(forward.scale(0.35D * scale)).add(right.scale(0.45D * scale));
    }

    private static Vec3 vanishPoint(Beam vanish, float time) {
        float progress = Mth.clamp((time - vanish.start) / Math.max(1L, vanish.until - vanish.start), 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        return vanish.origin.add(vanish.direction.scale(vanish.range * eased));
    }

    private static void vanishParticles(ClientLevel level, Beam vanish, long now) {
        Vec3 fist = vanishPoint(vanish, now);
        Vec3 back = vanish.direction.reverse();
        for (int i = 0; i < 6; i++) {
            Vec3 at = fist.add(back.scale(RANDOM.nextDouble() * vanish.width)).add(RANDOM.nextGaussian() * vanish.width * 0.3D, RANDOM.nextGaussian() * vanish.width * 0.3D, RANDOM.nextGaussian() * vanish.width * 0.3D);
            Vec3 speed = back.scale(0.2D + RANDOM.nextDouble() * 0.2D);
            level.addParticle(i % 2 == 0 ? vanish.style.bigFlame() : vanish.style.flame(), at.x, at.y, at.z, speed.x, speed.y + 0.03D, speed.z);
        }
        if (RANDOM.nextInt(2) == 0) {
            level.addParticle(vanish.style.ember(), fist.x, fist.y, fist.z, back.x * 0.1D, 0.05D, back.z * 0.1D);
        }
    }

    private static Vec3 stormFist(LivingEntity user, float partialTick) {
        Vec3 right = FlameCombat.side(bodyForward(user, partialTick));
        float scale = user.getScale();
        return user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 1.22D, 0.0D).add(right.scale(0.36D * scale));
    }

    private static Vec3 curtainLanding(Beam curtain) {
        return curtain.origin.add(curtain.direction.scale(curtain.range));
    }

    private static Vec3 curtainForward(Beam curtain) {
        Vec3 flat = new Vec3(curtain.direction.x, 0.0D, curtain.direction.z);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    private static void curtainParticles(ClientLevel level, Beam curtain, long now) {
        float age = now - curtain.start;
        int travel = (int) Math.max(1L, curtain.until - curtain.start);
        float progress = Mth.clamp(age / travel, 0.0F, 1.0F);
        float burn = age > travel ? Mth.clamp(1.0F - (age - travel) / EndeavorHellflameQuirk.CURTAIN_BURN, 0.0F, 1.0F) : 1.0F;
        if (burn <= 0.0F) {
            return;
        }
        Vec3 center = EndeavorHellflameQuirk.curtainCenter(curtain.origin, curtainLanding(curtain), curtain.width, progress);
        double width = EndeavorHellflameQuirk.curtainWidth(curtain.width, progress);
        double radius = EndeavorHellflameQuirk.curtainRadius(curtain.width, progress);
        double spread = EndeavorHellflameQuirk.curtainSpread(progress);
        Vec3 forward = curtainForward(curtain);
        Vec3 right = FlameCombat.side(forward);
        int count = (int) (4 + width * 1.5D * burn);
        for (int i = 0; i < count; i++) {
            double theta = (RANDOM.nextDouble() * 2.0D - 1.0D) * spread;
            Vec3 at = center.add(right.scale((RANDOM.nextDouble() - 0.5D) * width)).add(0.0D, (Math.cos(theta) - 1.0D) * radius, 0.0D).add(forward.scale(Math.sin(theta) * radius));
            ParticleOptions particle = RANDOM.nextInt(5) == 0 ? ParticleTypes.LARGE_SMOKE : RANDOM.nextInt(3) == 0 ? curtain.style.bigFlame() : curtain.style.flame();
            level.addParticle(particle, at.x, at.y, at.z, forward.x * 0.05D, 0.06D + RANDOM.nextDouble() * 0.06D, forward.z * 0.05D);
        }
        if (age <= travel && RANDOM.nextInt(2) == 0) {
            level.addParticle(curtain.style.ember(), center.x + RANDOM.nextGaussian(), center.y, center.z + RANDOM.nextGaussian(), 0.0D, 0.05D, 0.0D);
        }
    }

    private static void stormParticles(ClientLevel level, Storm storm, long now) {
        float grow = storm.grow(now);
        if (grow <= 0.0F) {
            return;
        }
        Vec3 base = storm.position(now);
        float height = storm.height * grow;
        for (int i = 0; i < 10; i++) {
            double frac = RANDOM.nextDouble();
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            double radius = (0.5D + storm.radius * (0.35D + 0.75D * Math.pow(frac, 0.8D))) * grow;
            double x = base.x + Math.cos(angle) * radius;
            double z = base.z + Math.sin(angle) * radius;
            ParticleOptions particle = i % 3 == 0 ? storm.style.bigFlame() : storm.style.flame();
            level.addParticle(particle, x, base.y + frac * height, z, -Math.sin(angle) * 0.35D, 0.15D + RANDOM.nextDouble() * 0.2D, Math.cos(angle) * 0.35D);
        }
        for (int i = 0; i < 2; i++) {
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            double radius = storm.radius * (1.2D + RANDOM.nextDouble() * 0.5D) * grow;
            level.addParticle(ParticleTypes.LARGE_SMOKE, base.x + Math.cos(angle) * radius, base.y + height * (0.85D + RANDOM.nextDouble() * 0.2D), base.z + Math.sin(angle) * radius, -Math.sin(angle) * 0.2D, 0.05D, Math.cos(angle) * 0.2D);
        }
        if (RANDOM.nextInt(2) == 0) {
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            double radius = storm.radius * (0.8D + RANDOM.nextDouble() * 0.6D);
            level.addParticle(storm.style.ember(), base.x + Math.cos(angle) * radius, base.y + 0.1D, base.z + Math.sin(angle) * radius, 0.0D, 0.1D, 0.0D);
        }
        if (RANDOM.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, base.x + RANDOM.nextGaussian() * 0.5D, base.y + height, base.z + RANDOM.nextGaussian() * 0.5D, 0.0D, 0.06D, 0.0D);
        }
    }

    private static void gripParticles(ClientLevel level, LivingEntity user, Beam grip, long now) {
        FlameStyle style = grip.style;
        Vec3 head = grip.origin.add(grip.direction.scale(grip.range * 0.3D));
        Vec3 side = FlameCombat.side(grip.direction);
        for (int i = 0; i < 6; i++) {
            Vec3 spray = grip.direction.scale(0.25D + RANDOM.nextDouble() * 0.25D).add(side.scale(RANDOM.nextGaussian() * 0.12D)).add(0.0D, 0.06D + RANDOM.nextGaussian() * 0.08D, 0.0D);
            level.addParticle(i % 2 == 0 ? style.bigFlame() : style.flame(), head.x + RANDOM.nextGaussian() * 0.15D, head.y + RANDOM.nextGaussian() * 0.15D, head.z + RANDOM.nextGaussian() * 0.15D, spray.x, spray.y, spray.z);
        }
        if (RANDOM.nextInt(2) == 0) {
            level.addParticle(style == FlameStyle.BLUE ? ParticleTypes.SOUL : ParticleTypes.LARGE_SMOKE, head.x, head.y + 0.4D, head.z, grip.direction.x * 0.05D, 0.08D, grip.direction.z * 0.05D);
        }
        for (Vec3 shoulder : gripShoulders(user, 1.0F)) {
            Vec3 at = shoulder.lerp(grip.origin, 0.3D + RANDOM.nextDouble() * 0.6D);
            level.addParticle(style.flame(), at.x + RANDOM.nextGaussian() * 0.05D, at.y + RANDOM.nextGaussian() * 0.05D, at.z + RANDOM.nextGaussian() * 0.05D, 0.0D, 0.04D, 0.0D);
        }
    }

    private static Vec3[] gripShoulders(LivingEntity user, float partialTick) {
        Vec3 right = FlameCombat.side(bodyForward(user, partialTick));
        float scale = user.getScale();
        Vec3 base = user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.78D, 0.0D);
        return new Vec3[]{base.add(right.scale(0.33D * scale)), base.add(right.scale(-0.33D * scale))};
    }

    private static Vec3 clawPoint(Claw claw, int index, double along) {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 start = claw.origin.add(up.scale(2.3D)).add(claw.right.scale(1.6D)).add(claw.forward.scale(1.4D));
        Vec3 end = claw.origin.add(up.scale(0.2D)).add(claw.right.scale(-1.6D)).add(claw.forward.scale(2.4D));
        Vec3 slash = end.subtract(start).normalize();
        Vec3 offset = slash.cross(claw.forward).normalize();
        return start.lerp(end, along).add(claw.forward.scale(Math.sin(along * Math.PI) * 0.9D)).add(offset.scale(index * 0.62D));
    }

    private static void clawParticles(ClientLevel level, Claw claw, long now) {
        float age = now - claw.start;
        if (age <= 5.0F) {
            double head = Mth.clamp(age / 4.0D, 0.0D, 1.0D);
            for (int index = -1; index <= 1; index++) {
                Vec3 at = clawPoint(claw, index, head);
                level.addParticle(claw.style.flame(), at.x, at.y, at.z, RANDOM.nextGaussian() * 0.03D, 0.02D, RANDOM.nextGaussian() * 0.03D);
                level.addParticle(claw.style.glow(0.7F, 0.6F, 4), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            }
        }

        float reveal = (age - 2.0F) * 2.0F;
        if (age > claw.markTicks || reveal <= 0.0F) {
            return;
        }
        for (List<Vec3> trail : claw.trails) {
            for (int i = 0; i < trail.size(); i++) {
                if (i * 0.45F > reveal || RANDOM.nextInt(12) != 0) {
                    continue;
                }
                Vec3 at = trail.get(i);
                level.addParticle(RANDOM.nextInt(4) == 0 ? ParticleTypes.SMOKE : claw.style.flame(), at.x + RANDOM.nextGaussian() * 0.1D, at.y + 0.1D, at.z + RANDOM.nextGaussian() * 0.1D, 0.0D, 0.04D, 0.0D);
            }
        }
    }

    private static void playerParticles(ClientLevel level, Player player, long now) {
        if (player.isInvisible()) {
            return;
        }

        if (BlueflameQuirk.isPhosphor(player)) {
            phosphorCross(level, player);
        }

        ManasSkillInstance hellflame = EndeavorHellflameQuirk.getHellflame(player).orElse(null);
        if (hellflame != null && hellflame.isToggled()) {
            Vec3 motion = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
            Vec3 right = FlameCombat.side(Vec3.directionFromRotation(0.0F, player.yBodyRot));
            if (isFlying(player)) {
                boolean flat = WingQuirk.isFlat(player);
                Vec3 heading = motion.lengthSqr() > 1.0E-3D ? motion.normalize() : player.getViewVector(1.0F);
                Vec3 exhaust = flat ? heading.reverse() : new Vec3(0.0D, -1.0D, 0.0D);
                Vec3 feet = flat ? player.position().add(0.0D, 0.3D, 0.0D).subtract(heading.scale(0.9D)) : player.position().add(0.0D, 0.05D, 0.0D);
                for (int side = -1; side <= 1; side += 2) {
                    if (flat && RANDOM.nextBoolean()) {
                        continue;
                    }
                    Vec3 at = feet.add(right.scale(side * 0.12D));
                    Vec3 speed = flat ? motion.scale(0.85D).add(exhaust.scale(0.05D)) : motion.add(exhaust.scale(0.12D + RANDOM.nextDouble() * 0.15D));
                    FlameStyle exhaustStyle = EndeavorHellflameQuirk.style(player);
                    level.addParticle(!flat && RANDOM.nextBoolean() ? exhaustStyle.bigFlame() : exhaustStyle.flame(), at.x + RANDOM.nextGaussian() * 0.04D, at.y, at.z + RANDOM.nextGaussian() * 0.04D, speed.x, speed.y, speed.z);
                }
                if (!flat && RANDOM.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, feet.x, feet.y, feet.z, motion.x + exhaust.x * 0.1D, motion.y + exhaust.y * 0.1D, motion.z + exhaust.z * 0.1D);
                }
            }
        }

        if (hellflame != null && FlameHeat.isOverheated(hellflame) || BlueflameQuirk.getBlueflame(player).map(FlameHeat::isOverheated).orElse(false)) {
            if (RANDOM.nextInt(4) == 0) {
                level.addParticle(RANDOM.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, player.getX() + RANDOM.nextGaussian() * 0.25D, player.getY() + 0.6D + RANDOM.nextDouble() * player.getBbHeight() * 0.6D, player.getZ() + RANDOM.nextGaussian() * 0.25D, 0.0D, 0.04D, 0.0D);
            }
        }
    }

    private static boolean isFlying(Player player) {
        if (player.isLocalPlayer()) {
            return player.getAbilities().flying;
        }
        ManasSkillInstance instance = EndeavorHellflameQuirk.getHellflame(player).orElse(null);
        return instance != null && instance.getTag() != null && instance.getTag().getBoolean(EndeavorHellflameQuirk.FLYING_TAG);
    }

    private static void phosphorCross(ClientLevel level, Player player) {
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 right = FlameCombat.side(forward);
        float scale = player.getScale();
        double chestY = player.isCrouching() ? 0.85D : 1.1D;
        Vec3 chest = player.position().add(0.0D, chestY * scale, 0.0D).add(forward.scale(0.19D * scale));
        double half = 0.2D * scale;
        double tall = 0.24D * scale;
        int points = 8;
        for (int i = 0; i <= points; i++) {
            double t = (double) i / points * 2.0D - 1.0D;
            Vec3 first = chest.add(right.scale(t * half)).add(0.0D, t * tall, 0.0D);
            Vec3 second = chest.add(right.scale(t * half)).add(0.0D, -t * tall, 0.0D);
            level.addParticle(PHOSPHOR_DUST, first.x, first.y, first.z, 0.0D, 0.0D, 0.0D);
            level.addParticle(PHOSPHOR_DUST, second.x, second.y, second.z, 0.0D, 0.0D, 0.0D);
        }
        if (RANDOM.nextInt(3) == 0) {
            double t = RANDOM.nextDouble() * 2.0D - 1.0D;
            Vec3 at = chest.add(right.scale(t * half)).add(0.0D, (RANDOM.nextBoolean() ? t : -t) * tall, 0.0D);
            level.addParticle(FlameStyle.PURPLE.flame(), at.x, at.y, at.z, 0.0D, 0.02D, 0.0D);
        }
        if (RANDOM.nextInt(2) == 0) {
            level.addParticle(FlameStyle.PURPLE.flame(), player.getX() + RANDOM.nextGaussian() * 0.3D, player.getY() + RANDOM.nextDouble() * player.getBbHeight(), player.getZ() + RANDOM.nextGaussian() * 0.3D, 0.0D, 0.05D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || FISTS.isEmpty() && PROMINENCES.isEmpty() && ACTIONS.isEmpty() && CLAWS.isEmpty() && BURSTS.isEmpty() && CURTAINS.isEmpty() && STORMS.isEmpty() && GRIPS.isEmpty()
                && VANISHES.isEmpty()) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = now(level) + partialTick;
        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(FlameModels.type());

        for (Beam beam : FISTS.values()) {
            if (!(level.getEntity(beam.userId) instanceof LivingEntity user)) {
                continue;
            }
            Vec3 origin = FlameCombat.hand(user, partialTick);
            Vec3 direction = user.getViewVector(partialTick);
            Vec3 end = FlameCombat.beamEnd(level, null, origin, direction, beam.range);
            float grow = Mth.clamp((time - beam.start) / 4.0F, 0.0F, 1.0F);
            FlameModels.beam(poseStack, consumer, beam.style, origin, end, view, beam.width, time, grow, 0);
            muzzle(poseStack, consumer, beam.style, origin, direction, view, beam.width * 0.8F, time);
            splash(poseStack, consumer, beam.style, end, direction, view, beam.width, time);
        }

        for (Beam beam : PROMINENCES) {
            float age = time - beam.start;
            float grow = Mth.clamp(age / 3.0F, 0.0F, 1.0F) * Mth.clamp((beam.until - time) / 6.0F, 0.0F, 1.0F);
            Vec3 end = beam.origin.add(beam.direction.scale(beam.range));
            FlameModels.beam(poseStack, consumer, beam.style, beam.origin, end, view, beam.width, time, grow, 0);
            helix(poseStack, consumer, beam, end, view, time, grow);
            muzzle(poseStack, consumer, beam.style, beam.origin, beam.direction, view, beam.width * grow, time);
            splash(poseStack, consumer, beam.style, end, beam.direction, view, beam.width * 1.4F * grow, time);
        }

        for (Map.Entry<Integer, Map<Integer, Action>> entry : ACTIONS.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof LivingEntity user)) {
                continue;
            }
            for (Action action : entry.getValue().values()) {
                if (action.action() == FlamePayloads.ActionPayload.CHARGE) {
                    renderCharge(poseStack, consumer, user, action, view, time, partialTick);
                } else if (action.action() == FlamePayloads.ActionPayload.JET) {
                    renderJet(poseStack, consumer, user, action, view, time, partialTick);
                } else if (action.action() == FlamePayloads.ActionPayload.CURTAIN) {
                    renderCurtainCharge(poseStack, consumer, user, action, view, time, partialTick);
                } else if (action.action() == FlamePayloads.ActionPayload.STORM) {
                    renderStormFist(poseStack, consumer, user, action, view, time, partialTick);
                } else if (action.action() == FlamePayloads.ActionPayload.VANISH) {
                    float charge = Math.max(1.0F, action.size());
                    float age = time - action.start();
                    if (age < charge) {
                        float grow = Mth.clamp(age / charge, 0.0F, 1.0F);
                        flameFist(poseStack, consumer, action.style(), vanishHand(user, partialTick), bodyForward(user, partialTick), view, (0.35F + grow * 0.75F) * user.getScale(), time);
                    }
                }
            }
        }

        for (Claw claw : CLAWS) {
            renderClaw(poseStack, consumer, claw, view, time);
        }

        for (Beam curtain : CURTAINS) {
            renderCurtain(poseStack, consumer, curtain, view, time);
        }

        for (Beam vanish : VANISHES) {
            renderVanish(poseStack, consumer, vanish, view, time);
        }

        for (Storm storm : STORMS) {
            renderStorm(poseStack, consumer, storm, view, time);
        }

        for (Beam grip : GRIPS.values()) {
            if (level.getEntity(grip.userId) instanceof LivingEntity user) {
                renderGrip(poseStack, consumer, user, grip, view, time, partialTick);
            }
        }

        for (Burst burst : BURSTS) {
            float t = Mth.clamp((time - burst.start()) / burst.life(), 0.0F, 1.0F);
            float travel = burst.life() * (1.0F - (1.0F - t) * (1.0F - t)) * 0.6F;
            float shrink = (float) Math.pow(1.0F - t, 0.7D);
            for (Piece piece : burst.pieces()) {
                Vec3 at = burst.at().add(piece.velocity().scale(travel));
                FlameModels.flame(poseStack, consumer, burst.style(), at, view, piece.up(), piece.spin() + t * 2.0F, piece.width() * shrink, piece.height() * shrink, piece.variant());
            }
        }


        buffers.endBatch(FlameModels.type());
    }


    private static void muzzle(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, Vec3 origin, Vec3 direction, Vec3 view, float size, float time) {
        Vec3 side = FlameCombat.side(direction);
        Vec3 up = side.cross(direction).normalize();
        for (int i = 0; i < 4; i++) {
            double angle = i * Mth.HALF_PI + time * 0.4D;
            Vec3 out = direction.scale(0.8D).add(side.scale(Math.cos(angle) * 0.6D)).add(up.scale(Math.sin(angle) * 0.6D)).normalize();
            float flicker = 0.75F + 0.25F * Mth.sin(time * 1.7F + i);
            FlameModels.flame(poseStack, consumer, style, origin, view, out, i * 1.3F, size * 0.5F * flicker, size * 0.9F * flicker, i);
        }
    }

    private static void splash(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, Vec3 end, Vec3 direction, Vec3 view, float size, float time) {
        Vec3 back = direction.reverse();
        for (int i = 0; i < 5; i++) {
            double angle = i * Mth.TWO_PI / 5.0D + time * 0.2D;
            Vec3 side = FlameCombat.side(direction);
            Vec3 up = side.cross(direction).normalize();
            Vec3 out = back.scale(0.6D).add(side.scale(Math.cos(angle))).add(up.scale(Math.sin(angle))).add(0.0D, 0.6D, 0.0D).normalize();
            float flicker = 0.7F + 0.3F * Mth.sin(time * 2.1F + i * 1.7F);
            FlameModels.flame(poseStack, consumer, style, end, view, out, i * 2.0F + time * 0.3F, size * 0.6F * flicker, size * 1.1F * flicker, i);
        }
    }

    private static void helix(PoseStack poseStack, VertexConsumer consumer, Beam beam, Vec3 end, Vec3 view, float time, float grow) {
        Vec3 side = FlameCombat.side(beam.direction);
        Vec3 up = side.cross(beam.direction).normalize();
        double length = beam.origin.distanceTo(end);
        double step = 0.9D;
        for (int strand = 0; strand < 2; strand++) {
            for (double along = 0.0D; along < length; along += step) {
                double angle = along * 0.45D + time * 0.45D + strand * Mth.PI;
                Vec3 at = beam.origin.add(beam.direction.scale(along)).add(side.scale(Math.cos(angle) * beam.width * 0.62D * grow)).add(up.scale(Math.sin(angle) * beam.width * 0.62D * grow));
                FlameModels.flame(poseStack, consumer, beam.style, at, view, beam.direction, (float) angle, 0.9F * grow, (float) step * 1.8F * grow, strand);
            }
        }
    }

    private static void renderCharge(PoseStack poseStack, VertexConsumer consumer, LivingEntity user, Action action, Vec3 view, float time, float partialTick) {
        float age = time - action.start();
        float progress = Mth.clamp(age / Math.max(1, action.ticks()), 0.0F, 1.0F);
        Vec3 base = user.getPosition(partialTick);
        Vec3 chest = base.add(0.0D, user.getBbHeight() * 0.55D, 0.0D);
        int count = 4 + Math.round(progress * 8.0F);
        float radius = (1.7F - progress * 0.5F) * user.getScale();
        float speed = 0.12F + progress * 0.3F;
        for (int ring = 0; ring < (progress > 0.5F ? 2 : 1); ring++) {
            float tilt = ring == 0 ? 0.25F : -0.45F;
            for (int i = 0; i < count; i++) {
                double angle = Mth.TWO_PI * i / count + age * speed * (ring == 0 ? 1.0F : -1.3F);
                Vec3 offset = new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius * tilt, Math.sin(angle) * radius);
                Vec3 tangent = new Vec3(-Math.sin(angle), Math.cos(angle) * tilt, Math.cos(angle)).scale(ring == 0 ? 1.0D : -1.0D);
                float size = (0.3F + progress * 0.45F) * (0.85F + 0.15F * Mth.sin(time * 1.5F + i));
                FlameModels.flame(poseStack, consumer, action.style(), chest.add(offset), view, tangent.add(0.0D, 0.6D, 0.0D), i * 1.1F, size, size * 1.5F, i + ring);
            }
        }
    }

    private static void renderJet(PoseStack poseStack, VertexConsumer consumer, LivingEntity user, Action action, Vec3 view, float time, float partialTick) {
        Vec3 motion = new Vec3(user.getX() - user.xo, user.getY() - user.yo, user.getZ() - user.zo);
        Vec3 back = motion.lengthSqr() < 1.0E-4D ? user.getViewVector(partialTick).reverse() : motion.normalize().reverse();
        Vec3 body = user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.45D, 0.0D);
        Vec3 right = FlameCombat.side(back.reverse());
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = body.add(right.scale(side * 0.25D)).add(back.scale(0.2D));
            float flicker = 0.8F + 0.2F * Mth.sin(time * 2.3F + side);
            FlameModels.flame(poseStack, consumer, action.style(), at, view, back, time * 0.5F + side, 0.5F * flicker, 1.6F * flicker, side < 0 ? 0 : 1);
        }
    }


    private static void renderCurtainCharge(PoseStack poseStack, VertexConsumer consumer, LivingEntity user, Action action, Vec3 view, float time, float partialTick) {
        float charge = Math.max(1.0F, action.size());
        float age = time - action.start();
        if (age >= charge + 1.0F) {
            return;
        }
        float progress = Mth.clamp(age / charge, 0.0F, 1.0F);
        Vec3 point = curtainPoint(user, partialTick);
        float size = (0.2F + progress * 0.6F) * user.getScale();
        for (int i = 0; i < 8; i++) {
            double yaw = i * 2.39996D + time * 0.35D;
            double pitch = Math.acos(1.0D - 2.0D * (i + 0.5D) / 8.0D);
            Vec3 out = new Vec3(Math.cos(yaw) * Math.sin(pitch), Math.cos(pitch), Math.sin(yaw) * Math.sin(pitch)).add(0.0D, 0.5D, 0.0D);
            float flicker = 0.75F + 0.25F * Mth.sin(time * 1.9F + i * 1.3F);
            FlameModels.flame(poseStack, consumer, action.style(), point, view, out, i * 1.7F, size * 0.7F * flicker, size * 1.3F * flicker, i);
        }
        FlameModels.flame(poseStack, consumer, action.style(), point.subtract(0.0D, size * 0.4D, 0.0D), view, new Vec3(0.0D, 1.0D, 0.0D), time * 0.3F, size, size * 1.6F, 0);
        for (Vec3 fist : curtainFists(user, partialTick)) {
            Vec3 toward = point.subtract(fist);
            float flicker = 0.8F + 0.2F * Mth.sin(time * 2.2F + (float) fist.x);
            FlameModels.flame(poseStack, consumer, action.style(), fist, view, toward.add(0.0D, 0.4D, 0.0D), time * 0.4F, (0.22F + progress * 0.18F) * flicker, (0.5F + progress * 0.4F) * flicker, 1);
        }
    }

    private static void renderStormFist(PoseStack poseStack, VertexConsumer consumer, LivingEntity user, Action action, Vec3 view, float time, float partialTick) {
        float ignite = Math.max(1.0F, action.size());
        float age = time - action.start();
        if (age < ignite) {
            float progress = Mth.clamp(age / ignite, 0.0F, 1.0F);
            Vec3 base = user.getPosition(partialTick);
            for (int i = 0; i < 6; i++) {
                double angle = i * Mth.TWO_PI / 6.0D + time * 0.5D;
                Vec3 at = base.add(Math.cos(angle) * 0.75D, 0.0D, Math.sin(angle) * 0.75D);
                float flicker = 0.8F + 0.2F * Mth.sin(time * 1.7F + i);
                FlameModels.flame(poseStack, consumer, action.style(), at, view, new Vec3(-Math.sin(angle) * 0.4D, 1.0D, Math.cos(angle) * 0.4D), (float) angle, 0.45F * progress * flicker, 1.5F * progress * flicker, i);
            }
            return;
        }
        float fade = Mth.clamp(1.0F - (age - ignite) / 12.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        Vec3 fist = stormFist(user, partialTick);
        FlameModels.beam(poseStack, consumer, action.style(), fist, fist.add(0.0D, 3.5D * user.getScale(), 0.0D), view, 0.9F, time, fade, 3);
    }

    private static void flameFist(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, Vec3 center, Vec3 direction, Vec3 view, float size, float time) {
        Vec3 back = direction.reverse();
        Vec3 side = FlameCombat.side(direction);
        Vec3 up = side.cross(direction).normalize();
        int count = 14;
        for (int i = 0; i < count; i++) {
            double polar = Math.acos(1.0D - 2.0D * (i + 0.5D) / count);
            double around = i * 2.39996D + time * 0.25D;
            Vec3 out = direction.scale(Math.cos(polar)).add(side.scale(Math.sin(polar) * Math.cos(around))).add(up.scale(Math.sin(polar) * Math.sin(around)));
            Vec3 at = center.add(out.scale(size * 0.45D));
            float flicker = 0.78F + 0.22F * Mth.sin(time * 1.9F + i * 1.7F);
            FlameModels.flame(poseStack, consumer, style, at, view, out.scale(0.4D).add(back.scale(0.9D)).add(0.0D, 0.3D, 0.0D), (float) around, size * 0.5F * flicker, size * 1.1F * flicker, i);
        }
        for (int k = -1; k <= 1; k++) {
            Vec3 knuckle = center.add(direction.scale(size * 0.45D)).add(side.scale(k * size * 0.28D)).add(up.scale(size * 0.15D));
            float flicker = 0.8F + 0.2F * Mth.sin(time * 2.3F + k);
            FlameModels.flame(poseStack, consumer, style, knuckle, view, back.add(0.0D, 0.4D, 0.0D), time * 0.4F + k, size * 0.38F * flicker, size * 0.8F * flicker, k + 2);
        }
        FlameModels.flame(poseStack, consumer, style, center.subtract(direction.scale(size * 0.2D)), view, back.add(0.0D, 0.25D, 0.0D), time * 0.3F, size * 0.8F, size * 1.4F, 0);
    }

    private static void renderVanish(PoseStack poseStack, VertexConsumer consumer, Beam vanish, Vec3 view, float time) {
        float age = time - vanish.start;
        int travel = (int) Math.max(1L, vanish.until - vanish.start);
        float linger = age > travel ? Mth.clamp(1.0F - (age - travel) / VANISH_LINGER, 0.0F, 1.0F) : 1.0F;
        if (linger <= 0.0F) {
            return;
        }
        Vec3 fist = vanishPoint(vanish, time);
        float size = vanish.width * (0.8F + 0.4F * linger) * linger;
        float trail = Mth.clamp(1.0F - (age - travel) / 3.0F, 0.0F, 1.0F);
        if (trail > 0.0F) {
            FlameModels.beam(poseStack, consumer, vanish.style, vanish.origin, fist, view, vanish.width * 0.55F, time, trail, 7);
        }
        flameFist(poseStack, consumer, vanish.style, fist, vanish.direction, view, size, time);
    }

    private static void renderCurtain(PoseStack poseStack, VertexConsumer consumer, Beam curtain, Vec3 view, float time) {
        float age = time - curtain.start;
        int travel = (int) Math.max(1L, curtain.until - curtain.start);
        float progress = Mth.clamp(age / travel, 0.0F, 1.0F);
        float burn = age > travel ? Mth.clamp(1.0F - (age - travel) / EndeavorHellflameQuirk.CURTAIN_BURN, 0.0F, 1.0F) : 1.0F;
        if (burn <= 0.0F) {
            return;
        }

        Vec3 center = EndeavorHellflameQuirk.curtainCenter(curtain.origin, curtainLanding(curtain), curtain.width, progress).subtract(0.0D, (1.0F - burn) * 0.8D, 0.0D);
        double width = EndeavorHellflameQuirk.curtainWidth(curtain.width, progress);
        double radius = EndeavorHellflameQuirk.curtainRadius(curtain.width, progress);
        double spread = EndeavorHellflameQuirk.curtainSpread(progress);
        Vec3 forward = curtainForward(curtain);
        Vec3 right = FlameCombat.side(forward);
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        int columns = Math.max(3, (int) Math.round(width / 0.75D));
        int rows = Math.max(2, (int) Math.round(2.0D * spread * radius / 0.75D));
        float billow = 0.3F * (1.0F - progress * 0.6F);
        for (int i = 0; i < columns; i++) {
            double across = (i / (double) (columns - 1) - 0.5D) * width;
            double edge = Math.abs(across) / (width * 0.5D);
            float taper = (float) (0.55D + 0.45D * (1.0D - edge * edge));
            for (int j = 0; j < rows; j++) {
                double theta = (j / (double) (rows - 1) * 2.0D - 1.0D) * spread;
                Vec3 normal = up.scale(Math.cos(theta)).add(forward.scale(Math.sin(theta)));
                double wave = Math.sin(time * 0.45D + i * 0.9D + j * 0.7D) * billow;
                Vec3 at = center.add(right.scale(across)).add(up.scale((Math.cos(theta) - 1.0D) * radius)).add(forward.scale(Math.sin(theta) * radius)).add(normal.scale(wave));
                float flicker = 0.78F + 0.22F * Mth.sin(time * 1.6F + i * 1.7F + j * 2.3F);
                float lead = j == rows - 1 ? 1.35F : 1.0F;
                float size = 0.9F * taper * flicker * burn * lead;
                FlameModels.flame(poseStack, consumer, curtain.style, at, view, normal.scale(0.5D).add(up.scale(0.8D)), i * 1.3F + j * 0.7F, size, size * 1.6F, i + j);
            }
        }
    }

    private static void renderStorm(PoseStack poseStack, VertexConsumer consumer, Storm storm, Vec3 view, float time) {
        float grow = storm.grow(time);
        if (grow <= 0.01F) {
            return;
        }

        Vec3 base = storm.position(time);
        float burst = storm.burst(time);
        float spread = 1.0F + burst * burst * 2.5F;
        float height = storm.height * Math.min(1.0F, storm.ending < 0L ? grow * 1.2F : 1.0F) * (1.0F - burst * 0.45F);
        int levels = Math.max(4, Mth.ceil(storm.height / 0.8F));
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        for (int k = 0; k < levels; k++) {
            float frac = (float) k / (levels - 1);
            double sway = frac * frac * 0.9D;
            Vec3 axis = base.add(Math.sin(time * 0.13D + k * 0.3D) * sway, frac * height, Math.cos(time * 0.11D + k * 0.27D) * sway);
            float radius = (0.5F + storm.radius * (0.35F + 0.75F * (float) Math.pow(frac, 0.8D))) * (0.92F + 0.08F * Mth.sin(time * 0.4F + k)) * Math.min(1.0F, grow + burst) * spread;
            float scale = Math.max(1.0F, storm.radius / 5.0F);
            int around = Math.max(4, Math.round(Mth.TWO_PI * radius / (0.95F * scale)));
            double spin = time * (0.5D + (1.0D - frac) * 0.25D) + k * 0.45D;
            for (int j = 0; j < around; j++) {
                if ((j * 5 + k * 3) % 7 == 0) {
                    continue;
                }
                double angle = spin + Mth.TWO_PI * j / around;
                Vec3 at = axis.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
                Vec3 tangent = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
                float flicker = 0.8F + 0.2F * Mth.sin(time * 1.5F + j * 1.3F + k);
                float size = (0.7F + frac * 0.45F) * flicker * grow * scale;
                FlameModels.flame(poseStack, consumer, storm.style, at, view, up.scale(0.7D).subtract(tangent.scale(0.55D)), (float) angle, size, size * 1.7F, j + k);
            }
            if (k < levels / 2) {
                float flicker = 0.8F + 0.2F * Mth.sin(time * 2.0F + k);
                FlameModels.flame(poseStack, consumer, storm.style, axis, view, up, time * 0.3F + k, 0.55F * grow * flicker, 1.3F * grow * flicker, k);
            }
        }
        int ring = Math.max(6, Math.round(storm.radius * 4.0F));
        for (int i = 0; i < ring; i++) {
            double angle = Mth.TWO_PI * i / ring - time * 0.3D;
            Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 at = base.add(out.scale(storm.radius * 1.15D * Math.min(1.0F, grow + burst) * spread));
            float flicker = 0.75F + 0.25F * Mth.sin(time * 1.8F + i * 2.1F);
            FlameModels.flame(poseStack, consumer, storm.style, at, view, out.scale(0.5D).add(up), (float) angle, 0.6F * grow * flicker, 1.0F * grow * flicker, i);
        }
    }

    private static void renderGrip(PoseStack poseStack, VertexConsumer consumer, LivingEntity user, Beam grip, Vec3 view, float time, float partialTick) {
        float grow = Mth.clamp((time - grip.start) / 3.0F, 0.0F, 1.0F);
        FlameStyle style = grip.style;
        Vec3 end = grip.origin.add(grip.direction.scale(grip.range));
        FlameModels.beam(poseStack, consumer, style, grip.origin, end, view, grip.width, time, grow, 5);
        Vec3 head = grip.origin.add(grip.direction.scale(grip.range * 0.25D));
        Vec3 side = FlameCombat.side(grip.direction);
        Vec3 up = side.cross(grip.direction).normalize();
        for (int i = 0; i < 6; i++) {
            double angle = i * Mth.TWO_PI / 6.0D + time * 0.6D;
            Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 at = head.add(out.scale(0.35D));
            float flicker = 0.75F + 0.25F * Mth.sin(time * 2.1F + i * 1.9F);
            FlameModels.flame(poseStack, consumer, style, at, view, out.add(grip.direction.scale(0.6D)).add(0.0D, 0.5D, 0.0D), (float) angle, 0.42F * grow * flicker, 0.85F * grow * flicker, i);
        }
        for (Vec3 shoulder : gripShoulders(user, partialTick)) {
            for (int i = 1; i <= 3; i++) {
                Vec3 at = shoulder.lerp(grip.origin, 0.25D + i * 0.22D);
                float flicker = 0.75F + 0.25F * Mth.sin(time * 2.4F + i * 1.5F + (float) shoulder.x);
                FlameModels.flame(poseStack, consumer, style, at, view, new Vec3(0.0D, 1.0D, 0.0D), time * 0.3F + i, 0.2F * grow * flicker, 0.45F * grow * flicker, i);
            }
        }
    }

    private static void renderClaw(PoseStack poseStack, VertexConsumer consumer, Claw claw, Vec3 view, float time) {
        float age = time - claw.start;
        if (age <= 6.0F) {
            double head = Mth.clamp(age / 4.0D, 0.0D, 1.25D);
            for (int index = -1; index <= 1; index++) {
                for (int i = 0; i <= 10; i++) {
                    double along = head - i * 0.05D;
                    if (along < 0.0D || along > 1.0D) {
                        continue;
                    }
                    Vec3 at = clawPoint(claw, index, along);
                    Vec3 tangent = clawPoint(claw, index, Math.min(1.0D, along + 0.05D)).subtract(clawPoint(claw, index, Math.max(0.0D, along - 0.05D)));
                    float size = (0.32F - i * 0.022F) * Mth.clamp((6.0F - age) / 2.0F, 0.0F, 1.0F);
                    FlameModels.flame(poseStack, consumer, claw.style, at, view, tangent, i * 0.9F, size, size * 2.8F, i);
                }
            }
        }

        float reveal = (age - 2.0F) * 2.0F;
        if (reveal <= 0.0F || age > claw.markTicks) {
            return;
        }
        float fade = Mth.clamp((claw.markTicks - age) / 20.0F, 0.0F, 1.0F);
        for (int trail = 0; trail < claw.trails.size(); trail++) {
            List<Vec3> points = claw.trails.get(trail);
            for (int i = 0; i < points.size(); i++) {
                float distance = i * 0.45F;
                if (distance > reveal) {
                    break;
                }
                float front = Mth.clamp(1.0F + (reveal - distance) * -0.15F, 0.0F, 1.0F) * 0.3F;
                float flicker = 0.75F + 0.25F * Mth.sin(time * 1.9F + i * 1.7F + trail * 3.1F);
                float size = (0.3F + front) * flicker * fade;
                FlameModels.flame(poseStack, consumer, claw.style, points.get(i), view, new Vec3(0.0D, 1.0D, 0.0D), i * 1.3F + trail, size, size * 2.6F, i + trail);
            }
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

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        Input input = event.getInput();
        if (jetTarget >= 0 || dashTicks > 0 || holdAt != null) {
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.jumping = false;
            input.shiftKeyDown = false;
            return;
        }

        float scale = 1.0F;
        Action curtain = getAction(player, FlamePayloads.ActionPayload.CURTAIN);
        if (getAction(player, FlamePayloads.ActionPayload.CHARGE) != null || curtain != null && player.level().getGameTime() - curtain.start() < curtain.size()) {
            scale = CHARGE_MOVE;
            input.jumping = false;
        }
        if (EndeavorHellflameQuirk.isOverheated(player)) {
            scale *= (float) EndeavorHellflameQuirk.getOverheatMovePercent();
        }
        if (scale < 1.0F) {
            input.forwardImpulse *= scale;
            input.leftImpulse *= scale;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!event.getEntity().isLocalPlayer()) {
            return;
        }

        Player player = event.getEntity();
        if (holdAt != null) {
            if (--holdTicks < 0) {
                holdAt = null;
            } else {
                Vec3 pull = holdAt.subtract(player.position());
                double distance = pull.length();
                player.setOnGround(false);
                player.fallDistance = 0.0F;
                player.setDeltaMovement(distance < 1.0E-3D ? Vec3.ZERO : pull.scale(Math.min(1.0D, distance) / distance));
                return;
            }
        }
        if (dashTicks > 0) {
            dashTicks--;
            player.setOnGround(false);
            player.fallDistance = 0.0F;
            player.setDeltaMovement(dashVelocity);
            return;
        }
        if (jetTarget < 0) {
            return;
        }

        if (--jetTicks < 0 || !(player.level().getEntity(jetTarget) instanceof LivingEntity target) || !target.isAlive()) {
            jetTarget = -1;
            return;
        }

        Vec3 between = target.getBoundingBox().getCenter().subtract(player.getBoundingBox().getCenter());
        double gap = between.length() - (target.getBbWidth() + player.getBbWidth()) * 0.5D;
        if (gap <= 0.8D) {
            player.setDeltaMovement(between.normalize().scale(0.1D));
            return;
        }
        player.setOnGround(false);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(between.normalize().scale(Math.min(jetSpeed, gap + 0.4D)));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13;
        ManasSkillInstance blueflame = BlueflameQuirk.getBlueflame(player).orElse(null);
        if (drawHeat(graphics, minecraft, blueflame, BlueflameQuirk.isPhosphor(player) ? FlameStyle.PURPLE : FlameStyle.BLUE, x, y)) {
            y -= 8;
        }
        drawHeat(graphics, minecraft, EndeavorHellflameQuirk.getHellflame(player).orElse(null), EndeavorHellflameQuirk.style(player), x, y);
    }

    public static int getHeatBars(Player player) {
        return (showsHeat(BlueflameQuirk.getBlueflame(player).orElse(null)) ? 1 : 0) + (showsHeat(EndeavorHellflameQuirk.getHellflame(player).orElse(null)) ? 1 : 0);
    }

    private static boolean showsHeat(@Nullable ManasSkillInstance instance) {
        return instance != null && (FlameHeat.get(instance) > 0.0D || FlameHeat.isOverheated(instance));
    }

    private static boolean drawHeat(GuiGraphics graphics, Minecraft minecraft, @Nullable ManasSkillInstance instance, FlameStyle style, int x, int y) {
        if (instance == null) {
            return false;
        }

        double heat = FlameHeat.get(instance);
        boolean overheated = FlameHeat.isOverheated(instance);
        if (heat <= 0.0D && !overheated) {
            return false;
        }

        int barX = x;
        int barY = y;
        int sprite = style.ordinal();
        graphics.blitSprite(BAR_BACKGROUND[sprite], 182, 5, 0, 0, barX, barY, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BAR_BACKGROUND[sprite], 182, 5, 179, 0, barX + BAR_WIDTH - 3, barY, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * heat / FlameHeat.MAX), 0, BAR_WIDTH);
        boolean flash = overheated && minecraft.level != null && minecraft.level.getGameTime() / 4L % 2L == 0L;
        ResourceLocation progress = flash ? BAR_FLASH : BAR_PROGRESS[sprite];
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, barX, barY, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, barX + BAR_WIDTH - 3, barY, fill - (BAR_WIDTH - 3), 5);
            }
        }
        return true;
    }

    public static void poseModel(PlayerModel<?> model, LivingEntity entity, float ageInTicks) {
        Map<Integer, Action> actions = ACTIONS.get(entity.getId());
        boolean firing = FISTS.containsKey(entity.getId());
        if (actions == null && !firing) {
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float time = level.getGameTime() + partialTick;
        float aimX = model.head.xRot - Mth.HALF_PI;
        float aimY = model.head.yRot;

        if (firing) {
            Beam beam = FISTS.get(entity.getId());
            float blend = Mth.clamp((time - beam.start) / 3.0F, 0.0F, 1.0F);
            setArm(model.rightArm, blend, aimX, aimY - 0.08F, 0.0F);
            setArm(model.leftArm, blend, -0.9F, 0.6F, 0.0F);
        }

        if (actions != null) {
            for (Action action : actions.values()) {
                float age = time - action.start();
                float blend = Mth.clamp(age / 3.0F, 0.0F, 1.0F) * Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
                switch (action.action()) {
                    case FlamePayloads.ActionPayload.CHARGE -> {
                        float progress = Mth.clamp(age / Math.max(1, action.ticks()), 0.0F, 1.0F);
                        float tremble = Mth.sin(ageInTicks * 2.3F) * 0.04F * progress;
                        float hold = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, hold, 0.35F + progress * 0.35F + tremble, -0.2F, 0.35F + progress * 0.2F);
                        setArm(model.leftArm, hold, 0.35F + progress * 0.35F - tremble, 0.2F, -0.35F - progress * 0.2F);
                    }
                    case FlamePayloads.ActionPayload.RELEASE -> {
                        setArm(model.rightArm, blend, aimX, aimY - 0.2F, 0.0F);
                        setArm(model.leftArm, blend, aimX, aimY + 0.2F, 0.0F);
                    }
                    case FlamePayloads.ActionPayload.JET -> {
                        setArm(model.rightArm, blend, 0.9F, -0.2F, 0.3F);
                        setArm(model.leftArm, blend, -1.3F, 0.35F, 0.0F);
                    }
                    case FlamePayloads.ActionPayload.PUNCH -> {
                        setArm(model.rightArm, blend, aimX, aimY, 0.0F);
                        setArm(model.leftArm, blend, 0.5F, 0.0F, -0.2F);
                    }
                    case FlamePayloads.ActionPayload.CLAW -> {
                        float swipe = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                        float eased = swipe * swipe * (3.0F - 2.0F * swipe);
                        setArm(model.rightArm, blend, Mth.lerp(eased, -2.7F, -0.5F), Mth.lerp(eased, -0.3F, 0.45F), Mth.lerp(eased, -0.4F, 0.5F));
                    }
                    case FlamePayloads.ActionPayload.ARROW -> {
                        setArm(model.rightArm, blend, aimX, aimY, 0.0F);
                        setArm(model.leftArm, blend, -1.4F, 0.9F, 0.0F);
                    }
                    case FlamePayloads.ActionPayload.VOLLEY -> {
                        float sweep = Mth.clamp(age / Math.max(1.0F, action.ticks() - 10.0F), 0.0F, 1.0F);
                        setArm(model.rightArm, blend, aimX, aimY + Mth.lerp(sweep, -0.45F, 0.45F), 0.0F);
                        setArm(model.leftArm, blend, -1.4F, 0.9F, 0.0F);
                    }
                    case FlamePayloads.ActionPayload.FLARE -> setArm(model.rightArm, blend, aimX - 0.2F, aimY, 0.0F);
                    case FlamePayloads.ActionPayload.MINEFIELD -> {
                        setArm(model.rightArm, blend, -0.55F, 0.0F, 0.25F);
                        setArm(model.leftArm, blend, -0.55F, 0.0F, -0.25F);
                    }
                    case FlamePayloads.ActionPayload.VANISH -> {
                        float charge = Math.max(1.0F, action.size());
                        float release = Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
                        if (age < charge) {
                            float pull = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
                            setArm(model.rightArm, pull, 0.9F, 0.2F, 0.35F);
                            setArm(model.leftArm, pull, -1.0F, 0.4F, -0.1F);
                        } else {
                            float thrust = Mth.clamp((age - charge) / 1.5F, 0.0F, 1.0F);
                            setArm(model.rightArm, release, Mth.lerp(thrust, 0.9F, aimX), Mth.lerp(thrust, 0.2F, aimY), Mth.lerp(thrust, 0.35F, 0.0F));
                            setArm(model.leftArm, release, 0.4F, 0.0F, -0.2F);
                        }
                    }
                    case FlamePayloads.ActionPayload.CURTAIN -> {
                        float charge = Math.max(1.0F, action.size());
                        if (age < charge) {
                            float pull = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                            float progress = Mth.clamp(age / charge, 0.0F, 1.0F);
                            float tremble = Mth.sin(ageInTicks * 2.7F) * 0.05F * progress;
                            setArm(model.rightArm, pull, 0.85F + progress * 0.25F + tremble, 0.0F, 0.35F);
                            setArm(model.leftArm, pull, 0.85F + progress * 0.25F - tremble, 0.0F, -0.35F);
                        } else {
                            float toss = Mth.clamp((age - charge) / 2.5F, 0.0F, 1.0F);
                            float eased = toss * toss * (3.0F - 2.0F * toss);
                            float release = Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
                            float x = Mth.lerp(eased, 1.1F, aimX - 0.35F);
                            setArm(model.rightArm, release, x, Mth.lerp(eased, 0.0F, aimY + 0.3F), Mth.lerp(eased, 0.35F, 0.0F));
                            setArm(model.leftArm, release, x, Mth.lerp(eased, 0.0F, aimY - 0.3F), Mth.lerp(eased, -0.35F, 0.0F));
                        }
                    }
                    case FlamePayloads.ActionPayload.STORM -> {
                        float ignite = Math.max(1.0F, action.size());
                        float release = Mth.clamp((action.ticks() - age) / 4.0F, 0.0F, 1.0F);
                        if (age < ignite) {
                            float wind = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
                            setArm(model.rightArm, wind, 0.6F, 0.1F, 0.3F);
                            setArm(model.leftArm, wind, -0.4F, 0.2F, -0.2F);
                        } else {
                            float thrust = Mth.clamp((age - ignite) / 2.0F, 0.0F, 1.0F);
                            setArm(model.rightArm, release, Mth.lerp(thrust, 0.6F, -3.0F), 0.1F, Mth.lerp(thrust, 0.3F, 0.12F));
                            setArm(model.leftArm, release, -0.4F, 0.2F, -0.25F);
                        }
                    }
                    case FlamePayloads.ActionPayload.GRIP -> {
                        Beam grip = GRIPS.get(entity.getId());
                        if (grip != null) {
                            float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
                            Vec3[] shoulders = gripShoulders(entity, partialTick);
                            Vec3 side = FlameCombat.side(grip.direction);
                            reach(model.rightArm, blend, shoulders[0], grip.origin.add(side.scale(0.12D)), body);
                            reach(model.leftArm, blend, shoulders[1], grip.origin.subtract(side.scale(0.12D)), body);
                        }
                    }
                    default -> {
                    }
                }
            }
        }

        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    private static void reach(ModelPart arm, float blend, Vec3 shoulder, Vec3 hand, float body) {
        Vec3 to = hand.subtract(shoulder);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(to.y, flat) * Mth.RAD_TO_DEG);
        setArm(arm, blend, pitch * Mth.DEG_TO_RAD - Mth.HALF_PI, Mth.wrapDegrees(yaw - body) * Mth.DEG_TO_RAD, 0.0F);
    }

    private static void setArm(ModelPart arm, float blend, float x, float y, float z) {
        if (blend <= 0.0F) {
            return;
        }
        arm.xRot = Mth.lerp(blend, arm.xRot, x);
        arm.yRot = Mth.lerp(blend, arm.yRot, y);
        arm.zRot = Mth.lerp(blend, arm.zRot, z);
    }

    public static void beginFlame(Entity entity) {
        overlayStyle = FlameBurns.getStyle(entity);
    }

    public static void endFlame() {
        overlayStyle = null;
    }

    public static TextureAtlasSprite flameSprite(Material material, int index) {
        FlameStyle style = overlayStyle;
        if (style == FlameStyle.BLUE) {
            return (index == 0 ? SOUL_FIRE_0 : SOUL_FIRE_1).sprite();
        }
        if (style == FlameStyle.PURPLE) {
            return (index == 0 ? BLACK_FIRE_0 : BLACK_FIRE_1).sprite();
        }
        return material.sprite();
    }

    public static int flameColor(int color) {
        FlameStyle style = overlayStyle;
        if (style == null || style == FlameStyle.BLUE) {
            return color;
        }
        return FastColor.ARGB32.color(FastColor.ARGB32.alpha(color), Math.round(FastColor.ARGB32.red(color) * style.tintRed), Math.round(FastColor.ARGB32.green(color) * style.tintGreen), Math.round(FastColor.ARGB32.blue(color) * style.tintBlue));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        FISTS.clear();
        PROMINENCES.clear();
        ACTIONS.clear();
        CLAWS.clear();
        BURSTS.clear();
        CURTAINS.clear();
        STORMS.clear();
        GRIPS.clear();
        VANISHES.clear();
        FlamePayloads.clearClient();
        FlameBurns.clear();
        jetTarget = -1;
        dashTicks = 0;
        holdAt = null;
        shake = 0.0F;
    }

    static final class FlameModels {

        private static final Direction[] SIDES = Direction.values();
        private static final RandomSource RANDOM = RandomSource.create();
        private static final int VARIANTS = 2;
        private static final float PIECE = 1.15F;

        private record Cached(BakedModel model, List<List<BakedQuad>> variants) {}

        private static final Map<FlameStyle, Cached> QUADS = new EnumMap<>(FlameStyle.class);
        private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

        private FlameModels() {
        }

        static RenderType type() {
            return RenderType.translucentMovingBlock();
        }

        private static List<BakedQuad> quads(FlameStyle style, int variant) {
            BlockState state = style.block();
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            Cached cached = QUADS.get(style);
            if (cached == null || cached.model() != model) {
                List<List<BakedQuad>> built = new ArrayList<>();
                for (int seed = 0; seed < VARIANTS; seed++) {
                    List<BakedQuad> quads = new ArrayList<>();
                    for (Direction side : SIDES) {
                        RANDOM.setSeed(seed * 31L + 7L);
                        quads.addAll(model.getQuads(state, side, RANDOM, ModelData.EMPTY, null));
                    }
                    RANDOM.setSeed(seed * 31L + 7L);
                    quads.addAll(model.getQuads(state, null, RANDOM, ModelData.EMPTY, null));
                    built.add(quads);
                }
                cached = new Cached(model, built);
                QUADS.put(style, cached);
            }
            return cached.variants().get(Math.floorMod(variant, cached.variants().size()));
        }

        static void flame(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, Vec3 at, Vec3 camera, Vec3 up, float spin, float width, float height, int variant) {
            if (width <= 0.01F || height <= 0.01F) {
                return;
            }

            poseStack.pushPose();
            poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            Vec3 axis = up.lengthSqr() < 1.0E-6D ? UP : up.normalize();
            poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) axis.x, (float) axis.y, (float) axis.z));
            poseStack.mulPose(new Quaternionf().rotationY(spin));
            poseStack.scale(width, height, width);
            poseStack.translate(-0.5F, 0.0F, -0.5F);
            PoseStack.Pose pose = poseStack.last();
            for (BakedQuad quad : quads(style, variant)) {
                consumer.putBulkData(pose, quad, style.tintRed, style.tintGreen, style.tintBlue, 1.0F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            poseStack.popPose();
        }

        static void beam(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, Vec3 from, Vec3 to, Vec3 camera, float width, float time, float grow, int salt) {
            Vec3 axis = to.subtract(from);
            double length = axis.length();
            if (length < 0.2D || width <= 0.01F || grow <= 0.01F) {
                return;
            }

            Vec3 direction = axis.scale(1.0D / length);
            Vec3 side = side(direction);
            Vec3 up = side.cross(direction).normalize();
            float piece = Math.min(width, PIECE);
            int rings = width > PIECE * 1.2F ? Math.max(1, Math.round(width / PIECE)) : width > PIECE * 0.6F ? 1 : 0;
            float step = piece * 0.85F;
            int count = (int) Math.ceil(length / step);
            for (int i = 0; i < count; i++) {
                double along = i * step;
                float taper = (float) Math.min(1.0D, 0.4D + along / Math.max(1.0D, width * 1.5D));
                float tail = (float) Math.min(1.0D, (length - along) / Math.max(0.5D, piece) + 0.3D);
                float shape = taper * tail * grow;
                Vec3 center = from.add(direction.scale(along - step * 0.2D));
                float flicker = 0.8F + 0.2F * (float) Math.sin(time * 1.3F + i * 2.1F + salt);
                flame(poseStack, consumer, style, center, camera, direction, i * 1.9F + time * 0.35F + salt, piece * shape * flicker, step * 1.9F * grow, i + salt);
                for (int ring = 1; ring <= rings; ring++) {
                    double radius = width * 0.5D * ring / rings * 0.8D * shape;
                    int around = Math.max(3, (int) Math.round(Math.PI * 2.0D * radius / (piece * 0.85D)));
                    double spin = time * 0.25D * (ring % 2 == 0 ? 1.0D : -1.0D) + i * 0.7D + salt;
                    for (int k = 0; k < around; k++) {
                        if ((i * 7 + k * 3 + ring + salt) % 4 == 0) {
                            continue;
                        }
                        double angle = spin + Math.PI * 2.0D * k / around;
                        Vec3 at = center.add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                        float ringFlicker = 0.75F + 0.25F * (float) Math.sin(time * 1.7F + k * 1.3F + i + ring);
                        float size = piece * (0.9F - ring * 0.08F) * shape * ringFlicker;
                        flame(poseStack, consumer, style, at, camera, direction, (float) angle + i, size, step * 1.8F * grow, i + k + ring);
                    }
                }
            }
        }

        static Vec3 side(Vec3 direction) {
            Vec3 right = direction.cross(UP);
            return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        }

    }

    public static class FlamePillarRenderer extends EntityRenderer<FlamePillarEntity> {

        private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

        public FlamePillarRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(FlamePillarEntity pillar, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            float size = pillar.getVisualSize();
            float age = pillar.getAge() + partialTick;
            float extend = Math.max(1, pillar.getExtendingTick());
            float left = pillar.getLife() - age;
            float grow = age < extend ? age / extend : left <= extend ? Math.max(0.0F, left / extend) : 1.0F;
            grow = grow * grow * (3.0F - 2.0F * grow);
            if (grow <= 0.01F || size <= 0.01F) {
                return;
            }

            FlameStyle style = pillar.getStyle();
            VertexConsumer consumer = buffers.getBuffer(FlameModels.type());
            float time = pillar.tickCount + partialTick;
            int levels = Math.max(1, Mth.ceil(pillar.getHeight()));
            float step = size * grow;
            for (int i = 0; i < levels; i++) {
                float flicker = 0.85F + 0.15F * Mth.sin(time * 1.4F + i * 2.3F);
                float narrow = 1.0F - (float) i / levels * 0.35F;
                Vec3 at = new Vec3(0.0D, i * step * 0.9D, 0.0D);
                FlameModels.flame(poseStack, consumer, style, at, Vec3.ZERO, UP, i * 1.7F + time * 0.08F, size * narrow * flicker, step * 1.35F * flicker, i);
                FlameModels.flame(poseStack, consumer, style, at.add(0.0D, step * 0.3D, 0.0D), Vec3.ZERO, UP, i * 2.9F - time * 0.11F, size * narrow * 0.6F, step * 1.2F, i + 1);
            }
            FlameModels.flame(poseStack, consumer, style, new Vec3(0.0D, levels * step * 0.9D, 0.0D), Vec3.ZERO, UP, time * 0.2F, size * 0.5F, step * (0.8F + 0.3F * Mth.sin(time * 2.0F)), 0);
            super.render(pillar, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(FlamePillarEntity pillar) {
            return TextureAtlas.LOCATION_BLOCKS;
        }

    }

    public static class FlameArrowRenderer extends EntityRenderer<FlameArrowEntity> {

        public FlameArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(FlameArrowEntity arrow, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            Vec3 motion = arrow.getDeltaMovement();
            Vec3 back = motion.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, -1.0D, 0.0D) : motion.normalize().reverse();
            float time = arrow.tickCount + partialTick;
            float flicker = 0.85F + 0.15F * Mth.sin(time * 2.7F);
            VertexConsumer consumer = buffers.getBuffer(FlameModels.type());
            Vec3 center = new Vec3(0.0D, arrow.getBbHeight() * 0.5D, 0.0D);
            FlameModels.flame(poseStack, consumer, arrow.getStyle(), center.subtract(back.scale(0.25D)), Vec3.ZERO, back, time * 0.6F, 0.34F * flicker, 1.6F * flicker, 0);
            FlameModels.flame(poseStack, consumer, arrow.getStyle(), center, Vec3.ZERO, back, -time * 0.8F, 0.2F, 2.2F * flicker, 1);
            super.render(arrow, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(FlameArrowEntity arrow) {
            return TextureAtlas.LOCATION_BLOCKS;
        }

    }

    public static final class EndeavorFlamesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        private static final Vec3 DOWN = new Vec3(0.0D, 1.0D, 0.0D);
        private static final Vec3 RISE = new Vec3(0.0D, -1.0D, 0.0D);

        EndeavorFlamesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible() || !EndeavorHellflameQuirk.isFlameOn(player)) {
                return;
            }

            PlayerModel<AbstractClientPlayer> model = this.getParentModel();
            FlameStyle style = EndeavorHellflameQuirk.style(player);
            if (style != FlameStyle.RED) {
                VertexConsumer hands = buffers.getBuffer(FlameModels.type());
                int flame = 10;
                for (ModelPart arm : new ModelPart[]{model.rightArm, model.leftArm}) {
                    poseStack.pushPose();
                    arm.translateAndRotate(poseStack);
                    flame(poseStack, hands, style, 0.0D, 0.66D, 0.0D, RISE, ageInTicks, flame++, 0.34F, 0.6F);
                    flame(poseStack, hands, style, 0.06D, 0.48D, 0.05D, RISE, ageInTicks, flame++, 0.24F, 0.45F);
                    flame(poseStack, hands, style, -0.05D, 0.52D, -0.06D, RISE, ageInTicks, flame++, 0.22F, 0.42F);
                    poseStack.popPose();
                }
            }
            if (!isFlying(player)) {
                return;
            }

            VertexConsumer consumer = buffers.getBuffer(FlameModels.type());
            boolean flat = WingQuirk.isFlat(player);
            int index = 0;
            for (ModelPart leg : new ModelPart[]{model.rightLeg, model.leftLeg}) {
                poseStack.pushPose();
                leg.translateAndRotate(poseStack);
                flame(poseStack, consumer, style, 0.0D, 0.74D, 0.0D, DOWN, ageInTicks, index++, flat ? 0.22F : 0.28F, flat ? 0.85F : 0.7F);
                poseStack.popPose();
            }
        }

        private static void flame(PoseStack poseStack, VertexConsumer consumer, FlameStyle style, double x, double y, double z, Vec3 up, float time, int index, float width, float height) {
            float flicker = 0.82F + 0.18F * Mth.sin(time * 1.6F + index * 2.3F);
            FlameModels.flame(poseStack, consumer, style, new Vec3(x, y, z), Vec3.ZERO, up, index * 1.3F + time * 0.15F, width * flicker, height * flicker, index);
        }

    }

}

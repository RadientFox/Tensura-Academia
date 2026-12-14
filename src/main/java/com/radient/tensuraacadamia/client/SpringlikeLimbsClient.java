package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.ImpactRecoilQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.SpringlikeLimbsQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.SpringlikeLimbsQuirk.SpringPayloads;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.particle.option.ShockWaveParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class SpringlikeLimbsClient {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("boss_bar/green_background");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/green_progress");
    private static final ResourceLocation FLASH = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final int BAR_WIDTH = 60;
    private static final double SHAKE_RANGE = 48.0D;
    private static final RandomSource RANDOM = RandomSource.create();

    private record Action(int action, long start, int ticks, int data) {}

    private record Motion(Vec3 velocity, long start, int ticks) {}

    private record Wave(int kind, Vec3 origin, Vec3 direction, float size, long start, int ticks) {}

    private static final Map<Integer, Map<Integer, Action>> ACTIONS = new HashMap<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final List<Motion> MOTIONS = new ArrayList<>();
    private static float shake;

    private SpringlikeLimbsClient() {
    }

    private static @Nullable Action getAction(LivingEntity entity, int action) {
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

        long now = level.getGameTime();
        for (SpringPayloads.ActionPayload payload : SpringPayloads.getClientActions()) {
            Map<Integer, Action> actions = ACTIONS.computeIfAbsent(payload.userId(), id -> new HashMap<>());
            if (payload.ticks() <= 0) {
                actions.remove(payload.action());
            } else {
                actions.put(payload.action(), new Action(payload.action(), now, payload.ticks(), payload.data()));
            }
        }
        SpringPayloads.getClientActions().clear();
        for (SpringPayloads.WavePayload payload : SpringPayloads.getClientWaves()) {
            Wave wave = new Wave(payload.kind(), payload.origin(), payload.direction(), payload.size(), now, Math.max(1, payload.ticks()));
            WAVES.add(wave);
            if (minecraft.player != null) {
                double distance = minecraft.player.position().distanceTo(wave.origin());
                shake = Math.max(shake, (float) Math.max(0.0D, 1.0D - distance / SHAKE_RANGE) * (wave.kind() == SpringPayloads.WavePayload.CANNON ? 2.0F : 2.6F));
            }
        }
        SpringPayloads.getClientWaves().clear();

        ACTIONS.values().forEach(actions -> actions.values().removeIf(action -> now > action.start() + action.ticks()));
        ACTIONS.values().removeIf(Map::isEmpty);
        for (Wave wave : WAVES) {
            if (wave.kind() == SpringPayloads.WavePayload.CANNON) {
                cannonParticles(level, wave, now);
            } else {
                groundParticles(level, wave, now);
            }
        }
        WAVES.removeIf(wave -> now > wave.start() + wave.ticks());

        for (Player player : level.players()) {
            ManasSkillInstance limbs = SpringlikeLimbsQuirk.getSpringlikeLimbs(player).orElse(null);
            if (limbs == null || player.isInvisible()) {
                continue;
            }
            if (SpringlikeLimbsQuirk.isRebounding(limbs, player) && RANDOM.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.CRIT, player.getX() + RANDOM.nextGaussian() * 0.35D, player.getY() + RANDOM.nextDouble() * player.getBbHeight(), player.getZ() + RANDOM.nextGaussian() * 0.35D, 0.0D, 0.02D, 0.0D);
            }
            if (getAction(player, SpringPayloads.ActionPayload.DASH) != null) {
                level.addParticle(ParticleTypes.CLOUD, player.getX() + RANDOM.nextGaussian() * 0.2D, player.getY() + RANDOM.nextDouble() * player.getBbHeight() * 0.6D, player.getZ() + RANDOM.nextGaussian() * 0.2D, 0.0D, 0.0D, 0.0D);
            }
        }
        shake *= 0.78F;
    }

    private static @Nullable Vec3 ground(ClientLevel level, Vec3 at, double up, double down) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0.0D, up, 0.0D), at.add(0.0D, -down, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    private static void cannonParticles(ClientLevel level, Wave wave, long now) {
        int age = (int) (now - wave.start());
        Vec3 direction = wave.direction().lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : wave.direction().normalize();
        Vec3 right = FlameCombat.side(direction);
        Vec3 up = right.cross(direction).normalize();
        if (age == 0) {
            level.addParticle(ParticleTypes.EXPLOSION, wave.origin().x, wave.origin().y, wave.origin().z, 0.0D, 0.0D, 0.0D);
            for (int i = 0; i < 16; i++) {
                Vec3 out = right.scale(RANDOM.nextGaussian()).add(up.scale(RANDOM.nextGaussian())).normalize().scale(0.15D).add(direction.scale(0.3D + RANDOM.nextDouble() * 0.4D));
                level.addParticle(ParticleTypes.CLOUD, wave.origin().x, wave.origin().y, wave.origin().z, out.x, out.y, out.z);
            }
        }
        if (age >= wave.ticks()) {
            return;
        }

        float share = (age + 1.0F) / wave.ticks();
        double front = wave.size() * share;
        double width = Math.max(3.0D, wave.size() * (0.2D + 0.8D * share));
        Vec3 center = wave.origin().add(direction.scale(front));
        Vec3 ring = direction.scale(width / 3.0D);
        level.addParticle(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, center.x, center.y, center.z, ring.x, ring.y, ring.z);
        Vec3 inner = direction.scale(width / 5.0D);
        Vec3 lag = center.subtract(direction.scale(wave.size() / wave.ticks() * 0.5D));
        level.addParticle(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, lag.x, lag.y, lag.z, inner.x, inner.y, inner.z);

        int points = 10 + (int) width;
        for (int i = 0; i < points; i++) {
            double angle = Mth.TWO_PI * i / points + RANDOM.nextDouble() * 0.3D;
            Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle) * 0.5D));
            Vec3 at = center.add(out.scale(width * 0.5D * (0.85D + RANDOM.nextDouble() * 0.2D)));
            Vec3 velocity = direction.scale(0.35D).add(out.scale(0.08D));
            level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        }
        int gusts = 3 + (int) (width / 4.0D);
        for (int i = 0; i < gusts; i++) {
            double angle = RANDOM.nextDouble() * Mth.TWO_PI;
            Vec3 at = center.add(right.scale(Math.cos(angle) * width * 0.45D)).add(up.scale(Math.sin(angle) * width * 0.22D));
            level.addParticle(ParticleTypes.GUST, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        }

        Vec3 floor = ground(level, center, 0.5D, width * 0.25D + 2.0D);
        if (floor != null) {
            BlockState state = level.getBlockState(BlockPos.containing(floor.x, floor.y - 0.5D, floor.z));
            if (!state.isAir()) {
                BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, state);
                int bits = 6 + (int) (width * 0.8D);
                for (int i = 0; i < bits; i++) {
                    Vec3 at = floor.add(right.scale((RANDOM.nextDouble() - 0.5D) * width)).add(direction.scale((RANDOM.nextDouble() - 0.5D) * 1.5D));
                    level.addParticle(debris, at.x, at.y + 0.1D, at.z, direction.x * 0.2D, 0.25D + RANDOM.nextDouble() * 0.3D, direction.z * 0.2D);
                }
                level.addParticle(new BlockParticleOption(ParticleTypes.DUST_PILLAR, state), floor.x, floor.y + 0.1D, floor.z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void groundParticles(ClientLevel level, Wave wave, long now) {
        int age = (int) (now - wave.start());
        if (age >= wave.ticks()) {
            return;
        }
        Vec3 origin = wave.origin();
        if (age == 0) {
            level.addParticle(new ShockWaveParticleOptions(0.92F, 0.92F, 0.9F, 0.7F, wave.size() * 0.9F, 0.0F, false), origin.x, origin.y + 0.1D, origin.z, 0.0D, 0.0D, 0.0D);
            level.addParticle(new ShockWaveParticleOptions(0.85F, 0.85F, 0.8F, 0.5F, wave.size() * 0.5F, 0.0F, false), origin.x, origin.y + 0.4D, origin.z, 0.0D, 0.0D, 0.0D);
        }

        double radius = wave.size() * (age + 1.0D) / wave.ticks();
        int points = 12 + (int) (radius * 5.0D);
        for (int i = 0; i < points; i++) {
            double angle = Mth.TWO_PI * i / points + RANDOM.nextDouble() * 0.2D;
            Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 spot = origin.add(out.scale(radius));
            Vec3 floor = ground(level, spot, 1.5D, 3.0D);
            if (floor == null) {
                continue;
            }
            BlockState state = level.getBlockState(BlockPos.containing(floor.x, floor.y - 0.5D, floor.z));
            if (!state.isAir() && RANDOM.nextInt(2) == 0) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), floor.x, floor.y + 0.1D, floor.z, out.x * 0.15D, 0.3D + RANDOM.nextDouble() * 0.35D, out.z * 0.15D);
            }
            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.CLOUD, floor.x, floor.y + 0.2D, floor.z, out.x * 0.25D, 0.03D, out.z * 0.25D);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!event.getEntity().isLocalPlayer() || !(event.getEntity().level() instanceof ClientLevel level)) {
            return;
        }

        Player player = event.getEntity();
        long now = level.getGameTime();
        for (SpringPayloads.MotionPayload payload : SpringPayloads.getClientMotions()) {
            if (payload.ticks() < 0) {
                stopMotion(player);
            } else {
                MOTIONS.add(new Motion(payload.velocity(), now + payload.delay(), payload.ticks()));
            }
        }
        SpringPayloads.getClientMotions().clear();
        boolean moving = !MOTIONS.isEmpty() && MOTIONS.stream().anyMatch(motion -> motion.start() < now);
        MOTIONS.removeIf(motion -> now >= motion.start() + motion.ticks());
        Motion active = MOTIONS.stream().filter(motion -> motion.start() <= now).min(Comparator.comparingLong(Motion::start)).orElse(null);
        if (active == null) {
            if (moving && MOTIONS.isEmpty()) {
                player.setDeltaMovement(player.getDeltaMovement().scale(0.15D));
            }
            return;
        }

        Vec3 velocity = active.velocity();
        if (velocity.y < -0.01D && player.onGround() || velocity.horizontalDistanceSqr() > 1.0E-4D && player.horizontalCollision) {
            stopMotion(player);
            return;
        }
        player.fallDistance = 0.0F;
        if (velocity.y >= 0.0D) {
            player.setOnGround(false);
        }
        player.setDeltaMovement(velocity);
    }

    private static void stopMotion(Player player) {
        if (!MOTIONS.isEmpty()) {
            player.setDeltaMovement(player.getDeltaMovement().scale(0.15D));
        }
        MOTIONS.clear();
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
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.level == null) {
            return;
        }

        ManasSkillInstance limbs = SpringlikeLimbsQuirk.getSpringlikeLimbs(player).orElse(null);
        if (limbs == null) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * (FlameClient.getHeatBars(player) + FrostClient.getColdBars(player) + PlusUltraClient.getUltraBars(player));
        graphics.blitSprite(BACKGROUND, 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        double energy = SpringlikeLimbsQuirk.getEnergy(limbs);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * energy / SpringlikeLimbsQuirk.getShownMaxEnergy(limbs)), 0, BAR_WIDTH);
        boolean flash = SpringlikeLimbsQuirk.isRebounding(limbs, player) && minecraft.level.getGameTime() / 4L % 2L == 0L;
        ResourceLocation progress = flash ? FLASH : PROGRESS;
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
        for (int mark = 1; mark < 4; mark++) {
            int at = x + BAR_WIDTH * mark / 4;
            graphics.fill(at, y + 1, at + 1, y + 4, 0x66000000);
        }
    }

    public static int getSpringBars(Player player) {
        return SpringlikeLimbsQuirk.getSpringlikeLimbs(player).isPresent() ? 1 : 0;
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
            float blend = Mth.clamp(age / 2.0F, 0.0F, 1.0F) * Mth.clamp((action.ticks() - age) / 3.0F, 0.0F, 1.0F);
            switch (action.action()) {
                case SpringPayloads.ActionPayload.HAMMER -> {
                    if (age < action.data()) {
                        float raise = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(raise, -0.6F, -2.95F), -0.25F, 0.15F);
                        setArm(model.leftArm, blend, Mth.lerp(raise, -0.6F, -2.95F), 0.25F, -0.15F);
                    } else {
                        float swing = Mth.clamp((age - action.data()) / 3.0F, 0.0F, 1.0F);
                        float eased = swing * swing * (3.0F - 2.0F * swing);
                        setArm(model.rightArm, blend, Mth.lerp(eased, -2.95F, -0.9F), -0.25F, 0.15F);
                        setArm(model.leftArm, blend, Mth.lerp(eased, -2.95F, -0.9F), 0.25F, -0.15F);
                    }
                }
                case SpringPayloads.ActionPayload.IMPACT -> {
                    float settle = Mth.clamp(age / 10.0F, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(settle, -0.9F, -0.3F), -0.2F, 0.35F);
                    setArm(model.leftArm, blend, Mth.lerp(settle, -0.9F, -0.3F), 0.2F, -0.35F);
                }
                case SpringPayloads.ActionPayload.REBOUND -> {
                    Action absorb = actions.get(SpringPayloads.ActionPayload.ABSORB);
                    float recoil = absorb == null ? 0.0F : Math.max(0.0F, 1.0F - (time - absorb.start()) / absorb.ticks()) * 0.45F;
                    setArm(model.rightArm, blend, -1.45F + recoil, -0.62F, 0.0F);
                    setArm(model.leftArm, blend, -1.35F + recoil, 0.62F, 0.0F);
                }
                case SpringPayloads.ActionPayload.DASH -> {
                    setArm(model.rightArm, blend, 1.05F, 0.0F, 0.3F);
                    setArm(model.leftArm, blend, 1.05F, 0.0F, -0.3F);
                }
                case SpringPayloads.ActionPayload.CANNON -> {
                    if (age < action.data()) {
                        float pull = Mth.clamp(age / action.data(), 0.0F, 1.0F);
                        float eased = pull * pull * (3.0F - 2.0F * pull);
                        setArm(model.rightArm, blend, Mth.lerp(eased, 0.0F, 0.95F), Mth.lerp(eased, 0.0F, 0.35F), 0.2F);
                        setArm(model.leftArm, blend, -1.25F, 0.45F, 0.0F);
                    } else {
                        float thrust = Mth.clamp((age - action.data()) / 1.5F, 0.0F, 1.0F);
                        setArm(model.rightArm, blend, Mth.lerp(thrust, 0.95F, aimX), Mth.lerp(thrust, 0.35F, aimY - 0.1F), 0.0F);
                        setArm(model.leftArm, blend, Mth.lerp(thrust, -1.25F, 0.65F), 0.25F, -0.2F);
                    }
                }
                case SpringPayloads.ActionPayload.PUNCH -> {
                    float thrust = Mth.clamp(age / 1.5F, 0.0F, 1.0F);
                    setArm(model.rightArm, blend, Mth.lerp(thrust, -0.4F, aimX), aimY, 0.0F);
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
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        ACTIONS.clear();
        WAVES.clear();
        MOTIONS.clear();
        shake = 0.0F;
        SpringPayloads.getClientActions().clear();
        SpringPayloads.getClientWaves().clear();
        SpringPayloads.getClientMotions().clear();
    }

}

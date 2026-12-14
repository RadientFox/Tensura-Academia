package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.mixin.ServerGamePacketListenerAccessor;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class AirWalkQuirk extends Skill {

    private static final QuirkSkillsConfig.AirWalk CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).AirWalk;

    static final int RISE = 0;
    static final int WALK = 1;
    static final int MODES = 2;

    private static final int RISE_LEASE = 3;

    private static final Map<Entity, Double> FLOORS = new WeakHashMap<>();
    private static final Map<LivingEntity, Integer> AIR_JUMPS = new WeakHashMap<>();
    private static final Map<LivingEntity, ManasSkillInstance> RISING = new WeakHashMap<>();

    public AirWalkQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/air_walk.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case RISE -> CONFIG.riseAuraCost;
            case WALK -> CONFIG.walkAuraCost;
            default -> 0.0D;
        };
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return MODES;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), MODES);
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case RISE -> "air_walk.rise";
            case WALK -> "air_walk.walk";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getAirWalk(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.AIR_WALK.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static int getAirJumps(LivingEntity entity) {
        ManasSkillInstance instance = getAirWalk(entity).orElse(null);
        if (instance == null || !TensuraStorages.getAbilityFrom(entity).isAbilityInActivePreset(QuirkSkills.AIR_WALK.get())) {
            return 0;
        }
        return Math.max(0, instance.isMastered(entity) ? CONFIG.jumpCountMastered : CONFIG.jumpCount);
    }

    public static float getRiseSpeed() {
        return (float) (CONFIG.riseSpeed / 20.0D);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        setFloor(entity, null);
        RISING.remove(entity);
        AIR_JUMPS.remove(entity);
    }

    public static @Nullable Double getFloor(Entity entity) {
        if (entity.level().isClientSide) {
            return AirWalkPayloads.clientFloor(entity);
        }
        return FLOORS.isEmpty() ? null : FLOORS.get(entity);
    }

    public static @Nullable VoxelShape floorShape(@Nullable Entity entity, Vec3 movement, AABB box) {
        if (entity == null) {
            return null;
        }
        Double floor = getFloor(entity);
        if (floor == null || box.minY < floor - 1.0E-3D) {
            return null;
        }
        AABB area = box.expandTowards(movement).inflate(1.0D);
        return Shapes.create(new AABB(area.minX, floor - 1.0D, area.minZ, area.maxX, floor, area.maxZ));
    }

    private static void setFloor(LivingEntity entity, @Nullable Double y) {
        if (entity.level().isClientSide) {
            return;
        }
        if (y == null) {
            if (FLOORS.remove(entity) == null) {
                return;
            }
        } else {
            FLOORS.put(entity, y);
        }
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new AirWalkPayloads.FloorPayload(y != null, y == null ? 0.0D : y));
        }
    }

    private static boolean onAirFloor(LivingEntity entity, double floor) {
        return Math.abs(entity.getY() - floor) < 0.05D && entity.level().noCollision(entity, entity.getBoundingBox().move(0.0D, -0.1D, 0.0D));
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case RISE -> rise(level, instance, entity);
            case WALK -> walk(level, instance, entity);
            default -> {
            }
        }
    }

    private static void rise(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, RISE)) {
            return;
        }
        RISING.put(user, instance);
        puff(level, user.position(), 14, 0.5D);
        FlameCombat.sound(level, user.position(), SoundEvents.BREEZE_JUMP, 1.0F, 1.2F);
        instance.setCoolDown(CONFIG.riseCooldown, RISE);
        instance.addMasteryPoint(user);
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (mode != RISE || !(entity.level() instanceof ServerLevel level) || !RISING.containsKey(entity)) {
            return false;
        }
        if (heldTicks > 0 && heldTicks % 20 == 0 && EnergyHelper.isOutOfEnergy(entity, instance, RISE)) {
            stopRising(entity);
            return false;
        }

        float speed = getRiseSpeed();
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new AirWalkPayloads.RisePayload(RISE_LEASE, speed));
        } else {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, speed, motion.z);
            entity.hurtMarked = true;
        }
        entity.fallDistance = 0.0F;
        if (heldTicks % 3 == 0) {
            puff(level, entity.position(), 3, 0.25D);
        }
        if (heldTicks % 40 == 0) {
            instance.addMasteryPoint(entity);
        }
        return true;
    }

    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int keyNumber, int mode) {
        if (mode == RISE && !entity.level().isClientSide) {
            stopRising(entity);
        }
    }

    private static void stopRising(LivingEntity entity) {
        if (RISING.remove(entity) != null && entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new AirWalkPayloads.RisePayload(0, 0.0F));
        }
    }

    private static void walk(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        Double floor = FLOORS.get(user);
        if (floor != null && Math.abs(user.getY() - floor) < 0.5D) {
            setFloor(user, null);
            puff(level, user.position(), 10, 0.6D);

            FlameCombat.sound(level, user.position(), SoundEvents.BREEZE_DEFLECT, 1.0F, 0.8F);

            instance.setCoolDown(CONFIG.walkCooldown, WALK);
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, WALK)) {
            return;
        }

        setFloor(user, user.getY());
        user.fallDistance = 0.0F;
        Vec3 motion = user.getDeltaMovement();
        if (motion.y < 0.0D && !(user instanceof Player)) {
            user.setDeltaMovement(motion.x, 0.0D, motion.z);
            user.hurtMarked = true;
        }
        ring(level, user.position(), 1.2D);
        FlameCombat.sound(level, user.position(), SoundEvents.BREEZE_LAND, 1.2F, 1.1F);
        instance.setCoolDown(CONFIG.walkCooldown, WALK);
        instance.addMasteryPoint(user);
    }

    private static void puff(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.05D, at.z, count, spread, 0.05D, spread, 0.02D);
    }

    private static void ring(ServerLevel level, Vec3 at, double radius) {
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0D * i / 16.0D;
            level.sendParticles(ParticleTypes.CLOUD, at.x + Math.cos(angle) * radius, at.y + 0.05D, at.z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.01D);
        }
        level.sendParticles(ParticleTypes.GUST, at.x, at.y + 0.1D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    static void airJump(ServerPlayer player) {
        if (player.onGround() || player.isPassenger() || player.getAbilities().flying || player.isInLiquid()) {
            return;
        }
        int used = AIR_JUMPS.getOrDefault(player, 0);
        if (used >= getAirJumps(player)) {
            return;
        }
        AIR_JUMPS.put(player, used + 1);
        player.fallDistance = 0.0F;
        ServerLevel level = player.serverLevel();
        ring(level, player.position(), 0.7D);
        puff(level, player.position(), 6, 0.3D);
        FlameCombat.sound(level, player.position(), SoundEvents.BREEZE_JUMP, 1.0F, 1.0F + used * 0.15F);
        getAirWalk(player).ifPresent(instance -> instance.addMasteryPoint(player));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!AIR_JUMPS.isEmpty()) {
            AIR_JUMPS.keySet().removeIf(entity -> entity.isRemoved() || entity.onGround() || entity.isInLiquid());
        }
        if (FLOORS.isEmpty()) {
            return;
        }

        for (Map.Entry<Entity, Double> entry : List.copyOf(FLOORS.entrySet())) {
            if (!(entry.getKey() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)) {
                FLOORS.remove(entry.getKey());
                continue;
            }
            ManasSkillInstance instance = getAirWalk(entity).orElse(null);
            if (instance == null || !entity.isAlive() || entity.isRemoved()) {
                setFloor(entity, null);
                continue;
            }
            double floor = entry.getValue();
            if (!onAirFloor(entity, floor)) {
                continue;
            }
            if (entity instanceof ServerPlayer player) {
                ((ServerGamePacketListenerAccessor) player.connection).tracadamia$setAboveGroundTickCount(0);
            }
            if (entity.tickCount % 20 == 0 && CONFIG.walkingAuraCost > 0.0D && EnergyHelper.isOutOfEnergy(entity, CONFIG.walkingAuraCost, 0.0D)) {
                setFloor(entity, null);
                continue;
            }
            if (entity.tickCount % 100 == 0) {
                instance.addMasteryPoint(entity);
            }
            Vec3 motion = entity.position().subtract(entity.xo, entity.yo, entity.zo);
            if (motion.horizontalDistanceSqr() > 1.0E-3D && entity.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, entity.getX(), floor + 0.02D, entity.getZ(), 2, entity.getBbWidth() * 0.3D, 0.0D, entity.getBbWidth() * 0.3D, 0.005D);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FLOORS.clear();
        AIR_JUMPS.clear();
        RISING.clear();
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class AirWalkPayloads {

        private static int clientFloorId = -1;
        private static double clientFloorY;
        private static int clientRiseTicks;
        private static float clientRiseSpeed;

        private AirWalkPayloads() {
        }

        static @Nullable Double clientFloor(Entity entity) {
            return clientFloorId >= 0 && entity.getId() == clientFloorId ? clientFloorY : null;
        }

        public static void setClientFloor(int playerId, boolean on, double y) {
            clientFloorId = on ? playerId : -1;
            clientFloorY = y;
        }

        public static int takeClientRise() {
            return clientRiseTicks > 0 ? clientRiseTicks-- : 0;
        }

        public static float getClientRiseSpeed() {
            return clientRiseSpeed;
        }

        public static void clearClient() {
            clientFloorId = -1;
            clientRiseTicks = 0;
        }

        public record FloorPayload(boolean on, double y) implements CustomPacketPayload {
            public static final Type<FloorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "air_walk_floor"));
            public static final StreamCodec<RegistryFriendlyByteBuf, FloorPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeBoolean(payload.on());
                buf.writeDouble(payload.y());
            }, buf -> new FloorPayload(buf.readBoolean(), buf.readDouble()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record RisePayload(int ticks, float speed) implements CustomPacketPayload {
            public static final Type<RisePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "air_walk_rise"));
            public static final StreamCodec<RegistryFriendlyByteBuf, RisePayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.ticks());
                buf.writeFloat(payload.speed());
            }, buf -> new RisePayload(buf.readVarInt(), buf.readFloat()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record JumpPayload() implements CustomPacketPayload {
            public static final Type<JumpPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "air_walk_jump"));
            public static final StreamCodec<RegistryFriendlyByteBuf, JumpPayload> STREAM_CODEC = StreamCodec.unit(new JumpPayload());

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(FloorPayload.TYPE, FloorPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                Player player = context.player();
                setClientFloor(player.getId(), payload.on(), payload.y());
                if (payload.on()) {
                    player.fallDistance = 0.0F;
                    if (player.getY() < payload.y() && player.getY() > payload.y() - 1.5D) {
                        player.setPos(player.getX(), payload.y(), player.getZ());
                    }
                    Vec3 motion = player.getDeltaMovement();
                    if (motion.y < 0.0D) {
                        player.setDeltaMovement(motion.x, 0.0D, motion.z);
                    }
                }
            }));
            registrar.playToClient(RisePayload.TYPE, RisePayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                clientRiseTicks = payload.ticks();
                clientRiseSpeed = payload.speed();
            }));
            registrar.playToServer(JumpPayload.TYPE, JumpPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    airJump(player);
                }
            }));
        }

    }

}

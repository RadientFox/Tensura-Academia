package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameMoves;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.IceDragonEntity;
import com.radient.tensuraacadamia.entity.IcicleEntity;
import com.radient.tensuraacadamia.mixin.ServerGamePacketListenerAccessor;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import io.github.manasmods.tensura.registry.skill.ResistanceSkills;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class IcePlyQuirk extends Skill {

    private static final QuirkSkillsConfig.IcePly CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).IcePly;

    static final int ICE_SHARDS = 0;
    static final int ICE_SPIKE = 1;
    static final int ICE_PLATFORM = 2;
    static final int ICE_ARENA = 3;
    public static final int ICE_DRAGON = 4;
    static final int MODES = 5;

    public static final int WATER = 0;
    public static final int ICE = 1;
    public static final int PACKED = 2;
    public static final int BLUE = 3;

    public static final String PLATFORM_TAG = "Surfing";
    private static final String PLATFORM_FLIGHT_TAG = "SurfFlight";
    private static final String PLATFORM_SPEED_TAG = "SurfSpeed";
    private static final String PLATFORM_SINCE_TAG = "SurfSince";

    public static final int GATHER_TICKS = 8;
    public static final int SPIKE_RISE = 3;
    public static final int ARENA_SPREAD = 14;
    private static final double VISUAL_RANGE = 160.0D;
    private static final float DEFAULT_FLYING_SPEED = 0.05F;

    private static final ResourceLocation BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "ice_ply_cold_boost");

    private record Piece(Vec3 at, int kind) {}

    private static final class Gathered {
        private final List<Piece> pieces = new ArrayList<>();
        private int blocks;
        private boolean arena;
    }

    private record Shot(LivingEntity user, ManasSkillInstance instance, int count, float damage, @Nullable LivingEntity target, long at) {}

    private record Spike(LivingEntity user, ManasSkillInstance instance, LivingEntity target, float damage, long at) {}

    private static final class Arena {
        private final LivingEntity owner;
        private final ManasSkillInstance instance;
        private final ServerLevel level;
        private final Vec3 center;
        private final double radius;
        private final int life;
        private final List<BlockPos> water = new ArrayList<>();
        private final Set<Integer> hit = new HashSet<>();
        private double health;
        private int ticks;

        private Arena(LivingEntity owner, ManasSkillInstance instance, ServerLevel level, Vec3 center, double radius, int life, double health) {
            this.owner = owner;
            this.instance = instance;
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.life = life;
            this.health = health;
        }

        private boolean contains(Vec3 at) {
            double dx = at.x - this.center.x;
            double dz = at.z - this.center.z;
            return Math.abs(dx) <= this.radius && Math.abs(dz) <= this.radius && at.y >= this.center.y - 3.0D && at.y <= this.center.y + this.radius;
        }
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static final List<Spike> SPIKES = new ArrayList<>();
    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final Map<LivingEntity, IceDragonEntity> DRAGONS = new WeakHashMap<>();

    public IcePlyQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/iceply.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case ICE_SHARDS -> CONFIG.shardsAuraCost;
            case ICE_SPIKE -> CONFIG.spikeAuraCost;
            case ICE_PLATFORM -> CONFIG.platformAuraCost;
            case ICE_ARENA -> CONFIG.arenaAuraCost;
            case ICE_DRAGON -> DRAGONS.containsKey(entity) ? 0.0D : CONFIG.dragonAuraCost;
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
            case ICE_SHARDS -> "ice_ply.ice_shards";
            case ICE_SPIKE -> "ice_ply.ice_spike";
            case ICE_PLATFORM -> "ice_ply.ice_platform";
            case ICE_ARENA -> "ice_ply.ice_arena";
            case ICE_DRAGON -> "ice_ply.ice_dragon";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getIcePly(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.ICE_PLY.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    private static boolean flag(@Nullable ManasSkillInstance instance, String key) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag != null && tag.getBoolean(key);
    }

    public static boolean isOnPlatform(@Nullable ManasSkillInstance instance) {
        return flag(instance, PLATFORM_TAG);
    }

    private static double iceRange(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isMastered(entity) ? CONFIG.iceRangeMastered : CONFIG.iceRange;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case ICE_SHARDS -> shards(level, instance, entity);
            case ICE_SPIKE -> spike(level, instance, entity);
            case ICE_PLATFORM -> platform(level, instance, entity);
            case ICE_ARENA -> arena(level, instance, entity);
            case ICE_DRAGON -> dragon(level, instance, entity);
            default -> {
            }
        }
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        updateBoost(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FrostQuirk.sound(level, entity.position(), TensuraSoundEvents.CAST_ICE.get(), 1.0F, 1.2F);
            FrostQuirk.frostPatch(level, entity.position(), 2.0F, 30);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateBoost(instance, entity);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (!instance.isTemporarySkill()) {
            FrostQuirk.lendColdResistance(entity);
        }
        updateBoost(instance, entity);
        if (instance.isToggled()) {
            instance.addMasteryPoint(entity);
        }
    }

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        if (instance.getMastery() >= 0.0D && !instance.isTemporarySkill()) {
            FrostQuirk.lendColdResistance(entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        if (entity instanceof ServerPlayer player && isOnPlatform(instance)) {
            stopPlatform(instance, player);
        }
        IceDragonEntity dragon = DRAGONS.remove(entity);
        if (dragon != null) {
            dragon.discard();
        }
        ARENAS.stream().filter(arena -> arena.owner == entity).toList().forEach(arena -> endArena(arena, true));
        FrostQuirk.coldBoost().ifPresent(boost -> AdditiveBoost.apply(entity, boost, BOOST, 0.0D));
        SkillStorage skills = SkillAPI.getSkillsFrom(entity);
        if (FrostQuirk.getFrost(entity).isEmpty() && skills.getSkill(ResistanceSkills.COLD_RESISTANCE.get()).filter(ManasSkillInstance::isTemporarySkill).isPresent()) {
            skills.forgetSkill(ResistanceSkills.COLD_RESISTANCE.get());
        }
    }

    private static void updateBoost(ManasSkillInstance instance, LivingEntity entity) {
        boolean on = instance.isToggled() && instance.getMastery() >= 0.0D;
        FrostQuirk.coldBoost().ifPresent(boost -> AdditiveBoost.apply(entity, boost, BOOST, on ? CONFIG.coldBoost : 0.0D));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ManasSkillInstance instance = getIcePly(player).orElse(null);
        if (instance == null) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();

        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (player.tickCount % 10 == 0) {
            updateBoost(instance, player);
        }
        if (isOnPlatform(instance)) {
            tickPlatform(player.serverLevel(), instance, player);
        }
    }

    private static boolean isIce(BlockState state) {
        return state.is(Blocks.WATER) || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }

    private static int kindOf(BlockState state) {
        if (state.is(Blocks.BLUE_ICE)) {
            return BLUE;
        }
        if (state.is(Blocks.PACKED_ICE)) {
            return PACKED;
        }
        if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
            return ICE;
        }
        return state.is(Blocks.WATER) && state.getFluidState().isSource() ? WATER : -1;
    }

    private static double sectionDistance(Vec3 center, int sx, int sy, int sz) {
        double minX = SectionPos.sectionToBlockCoord(sx);
        double minY = SectionPos.sectionToBlockCoord(sy);
        double minZ = SectionPos.sectionToBlockCoord(sz);
        double dx = Math.max(Math.max(minX - center.x, 0.0D), center.x - (minX + 16.0D));
        double dy = Math.max(Math.max(minY - center.y, 0.0D), center.y - (minY + 16.0D));
        double dz = Math.max(Math.max(minZ - center.z, 0.0D), center.z - (minZ + 16.0D));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static List<BlockPos> scan(ServerLevel level, Vec3 center, double range, int wanted, boolean waterOnly) {
        List<BlockPos> found = new ArrayList<>();
        if (wanted <= 0) {
            return found;
        }

        int minX = SectionPos.blockToSectionCoord(Mth.floor(center.x - range));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(center.x + range));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(center.z - range));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(center.z + range));
        int minY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(Mth.floor(center.y - range)));
        int maxY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(Mth.floor(center.y + range)));
        List<int[]> sections = new ArrayList<>();
        for (int sx = minX; sx <= maxX; sx++) {
            for (int sz = minZ; sz <= maxZ; sz++) {
                for (int sy = minY; sy <= maxY; sy++) {
                    if (sectionDistance(center, sx, sy, sz) <= range) {
                        sections.add(new int[]{sx, sy, sz});
                    }
                }
            }
        }
        sections.sort(Comparator.comparingDouble(section -> sectionDistance(center, section[0], section[1], section[2])));
        Comparator<BlockPos> nearest = Comparator.comparingDouble(pos -> pos.distToCenterSqr(center));
        for (int[] section : sections) {
            double near = sectionDistance(center, section[0], section[1], section[2]);
            if (found.size() >= wanted && near * near > found.get(wanted - 1).distToCenterSqr(center)) {
                break;
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(section[0], section[2]);
            if (chunk == null) {
                continue;
            }
            int index = chunk.getSectionIndexFromSectionY(section[1]);
            if (index < 0 || index >= chunk.getSections().length) {
                continue;
            }
            LevelChunkSection blocks = chunk.getSection(index);
            if (blocks.hasOnlyAir() || !blocks.maybeHas(IcePlyQuirk::isIce)) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int kind = kindOf(blocks.getBlockState(x, y, z));
                        if (kind < 0 || waterOnly && kind != WATER) {
                            continue;
                        }
                        BlockPos pos = new BlockPos(SectionPos.sectionToBlockCoord(section[0]) + x, SectionPos.sectionToBlockCoord(section[1]) + y, SectionPos.sectionToBlockCoord(section[2]) + z);
                        if (pos.distToCenterSqr(center) <= range * range) {
                            found.add(pos);
                        }
                    }
                }
            }
            found.sort(nearest);
            if (found.size() > wanted) {
                found.subList(wanted, found.size()).clear();
            }
        }
        return found;
    }

    private static boolean takeBlock(ServerLevel level, ManasSkillInstance instance, LivingEntity user, BlockPos pos) {
        if (!TensuraGameRules.canSkillGrief(level) || TensuraSkillEvents.SKILL_GRIEF_PRE.invoker().grief(instance, level, user, pos.getX(), pos.getY(), pos.getZ()).isFalse()) {
            return false;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        TensuraSkillEvents.SKILL_GRIEF_POS.invoker().grief(instance, level, user, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    private static @Nullable Arena arenaAt(Level level, Vec3 at) {
        for (Arena arena : ARENAS) {
            if (arena.level == level && arena.contains(at)) {
                return arena;
            }
        }
        return null;
    }

    public static boolean isInArena(Level level, Vec3 at) {
        return arenaAt(level, at) != null;
    }

    private static Gathered gather(ServerLevel level, ManasSkillInstance instance, LivingEntity user, int wanted) {
        Gathered gathered = new Gathered();
        Vec3 center = user.position().add(0.0D, user.getBbHeight() * 0.5D, 0.0D);
        Arena arena = arenaAt(level, user.position());
        if (arena != null) {
            gathered.arena = true;
            gathered.blocks = wanted;
            for (int i = 0; i < Math.min(wanted, 16); i++) {
                double angle = level.getRandom().nextDouble() * Mth.TWO_PI;
                double distance = Math.min(arena.radius, 3.0D + level.getRandom().nextDouble() * arena.radius * 0.6D);
                gathered.pieces.add(new Piece(new Vec3(user.getX() + Math.cos(angle) * distance, arena.center.y + 0.5D + level.getRandom().nextDouble() * 2.0D, user.getZ() + Math.sin(angle) * distance), PACKED));
            }
            return gathered;
        }

        double range = iceRange(instance, user);
        int index = 0;
        for (BlockPos pos : scan(level, center, range, wanted, false)) {
            BlockState state = level.getBlockState(pos);
            int kind = kindOf(state);
            if (kind < 0) {
                continue;
            }
            takeBlock(level, instance, user, pos);
            gathered.pieces.add(new Piece(Vec3.atCenterOf(pos), kind));
            gathered.blocks++;
            if (kind == WATER) {
                level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D, 4, 0.3D, 0.1D, 0.3D, 0.1D);
            } else {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 4, 0.3D, 0.3D, 0.3D, 0.1D);
            }
            if (index++ % 6 == 0) {
                FrostQuirk.sound(level, Vec3.atCenterOf(pos), kind == WATER ? SoundEvents.BUCKET_FILL : SoundEvents.GLASS_BREAK, 0.6F, 1.2F);
            }
        }

        if (gathered.blocks < wanted) {
            for (Vec3 point : FrostQuirk.takeIce(level, center, range, wanted - gathered.blocks)) {
                gathered.pieces.add(new Piece(point, PACKED));
                gathered.blocks++;
            }
        }

        IceDragonEntity dragon = DRAGONS.get(user);
        if (gathered.blocks < wanted && dragon != null && dragon.isAlive() && dragon.isHovering()) {
            int taken = dragon.shrink(wanted - gathered.blocks);
            Vec3 at = dragon.position();
            for (int i = 0; i < taken; i++) {
                gathered.pieces.add(new Piece(at, BLUE));
            }
            gathered.blocks += taken;
        }
        return gathered;
    }

    private static boolean lacksIce(LivingEntity user, Gathered gathered) {
        if (gathered.blocks <= 0) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.ice_ply.no_ice"));
            return true;
        }
        return false;
    }

    private static float bonus(Gathered gathered) {
        return gathered.arena ? (float) (1.0D + CONFIG.arenaDamageBonus) : 1.0F;
    }

    private static void sendGather(ServerLevel level, LivingEntity user, Gathered gathered, int construct, Vec3 to) {
        int count = Math.min(gathered.pieces.size(), 64);
        long[] positions = new long[count];
        byte[] kinds = new byte[count];
        for (int i = 0; i < count; i++) {
            Piece piece = gathered.pieces.get(i);
            positions[i] = BlockPos.containing(piece.at()).asLong();
            kinds[i] = (byte) piece.kind();
        }
        IcePlyPayloads.send(level, user.position(), new IcePlyPayloads.GatherPayload(user.getId(), construct, GATHER_TICKS, to, positions, kinds));
    }

    private static int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * 20.0D));
    }

    private static void shards(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, ICE_SHARDS)) {
            return;
        }
        Gathered gathered = gather(level, instance, user, CONFIG.shardsCount);
        if (lacksIce(user, gathered)) {
            return;
        }

        sendGather(level, user, gathered, IcePlyPayloads.GatherPayload.SHARDS, user.getEyePosition());

        float damage = (float) (instance.isMastered(user) ? CONFIG.shardsDamageMastered : CONFIG.shardsDamage) * bonus(gathered);

        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, 48.0D, false, true);

        SHOTS.add(new Shot(user, instance, Math.min(CONFIG.shardsCount, gathered.blocks), damage, target, level.getGameTime() + GATHER_TICKS));

        IcePlyPayloads.action(level, user, IcePlyPayloads.ActionPayload.SHARDS, GATHER_TICKS + 8);
        FrostQuirk.sound(level, user.position(), TensuraSoundEvents.CAST_ICE.get(), 1.0F, 1.3F);

        instance.setCoolDown(CONFIG.shardsCooldown, ICE_SHARDS);
        instance.addMasteryPoint(user);
    }

    private static void fireShot(ServerLevel level, Shot shot) {
        LivingEntity user = shot.user();
        Vec3 look = user.getLookAngle();
        Vec3 side = FlameCombat.side(look);
        for (int i = 0; i < shot.count(); i++) {
            double offset = shot.count() == 1 ? 0.0D : (i == 0 ? -0.55D : 0.55D);
            Vec3 from = user.getEyePosition().add(look.scale(0.6D)).add(side.scale(offset)).subtract(0.0D, 0.25D, 0.0D);

            IcicleEntity shard = IcicleEntity.create(level, user, shot.instance(), ICE_SHARDS, shot.damage(), false, 0.65F);
            shard.setPos(from.x, from.y - shard.getBbHeight() * 0.5D, from.z);

            Vec3 aim = shot.target() != null && shot.target().isAlive() ? shot.target().getBoundingBox().getCenter().subtract(from) : look;
            shard.launch(aim.normalize().scale(CONFIG.shardsSpeed / 20.0D));
            shard.home(shot.target());

            level.addFreshEntity(shard);
            FrostQuirk.effect(level, from, FrostQuirk.FrostPayloads.EffectPayload.MUZZLE, user.getId(), aim.normalize(), 0.6F, 0.0F, 0);
        }
        user.swing(InteractionHand.MAIN_HAND, true);

        FrostQuirk.sound(level, user.position(), SoundEvents.AMETHYST_CLUSTER_PLACE, 1.2F, 1.5F);
        FrostQuirk.sound(level, user.position(), SoundEvents.SNOW_GOLEM_SHOOT, 1.0F, 0.7F);
    }

    private static void spike(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        double range = instance.isMastered(user) ? CONFIG.spikeRangeMastered : CONFIG.spikeRange;
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, range, false, true);
        if (target == null || !FlameCombat.canHit(user, target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.ice_ply.no_target"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, ICE_SPIKE)) {
            return;
        }
        Gathered gathered = gather(level, instance, user, CONFIG.spikeBlocks);
        if (lacksIce(user, gathered)) {
            return;
        }

        sendGather(level, user, gathered, IcePlyPayloads.GatherPayload.SPIKE, target.position());
        float damage = (float) (instance.isMastered(user) ? CONFIG.spikeDamageMastered : CONFIG.spikeDamage) * bonus(gathered);
        SPIKES.add(new Spike(user, instance, target, damage, level.getGameTime() + GATHER_TICKS - SPIKE_RISE));
        user.swing(InteractionHand.MAIN_HAND, true);
        IcePlyPayloads.action(level, user, IcePlyPayloads.ActionPayload.SPIKE, GATHER_TICKS + 6);
        FrostQuirk.sound(level, target.position(), TensuraSoundEvents.CAST_ICE.get(), 1.2F, 1.0F);
        instance.setCoolDown(CONFIG.spikeCooldown, ICE_SPIKE);
        instance.addMasteryPoint(user);
    }

    private static void raiseSpike(ServerLevel level, Spike spike) {
        LivingEntity target = spike.target();
        if (!target.isAlive() || target.level() != level) {
            return;
        }
        Vec3 feet = target.position();
        Vec3 ground = FlameMoves.findGround(level, feet.x, feet.y, feet.z);
        Vec3 base = (ground != null && feet.y - ground.y < 4.0D ? ground : feet).subtract(0.0D, 0.3D, 0.0D);
        Vec3 axis = new Vec3((level.getRandom().nextDouble() - 0.5D) * 0.3D, 1.0D, (level.getRandom().nextDouble() - 0.5D) * 0.3D).normalize();
        float width = (float) Math.max(1.3D, target.getBbWidth() * 2.0D);
        float length = (float) (target.getBbHeight() + 4.0D);
        FrostQuirk.effect(level, base, FrostQuirk.FrostPayloads.EffectPayload.IMPALE, spike.user().getId(), axis, width, length, SPIKE_RISE + 30);
        FrostQuirk.frostPatch(level, base.add(0.0D, 0.3D, 0.0D), width * 2.0F + 0.6F, 50);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), base.x, base.y + 0.4D, base.z, 18, 0.4D, 0.1D, 0.4D, 0.2D);
        FrostQuirk.sound(level, base, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.6F, 0.6F);
        FrostQuirk.sound(level, base, SoundEvents.GLASS_PLACE, 1.4F, 0.5F);
    }

    private static void strikeSpike(ServerLevel level, Spike spike) {
        LivingEntity target = spike.target();
        if (!target.isAlive() || target.level() != level) {
            return;
        }
        FrostQuirk.iceHit(spike.user(), spike.instance(), ICE_SPIKE, target, spike.damage(), true);
        target.setDeltaMovement(target.getDeltaMovement().multiply(0.3D, 0.0D, 0.3D).add(0.0D, 1.0D, 0.0D));
        target.hurtMarked = true;
        FrostQuirk.shatter(level, target.getBoundingBox().getCenter(), 1.0F);
        FrostQuirk.sound(level, target.position(), SoundEvents.GLASS_BREAK, 1.2F, 0.6F);
        FrostQuirk.sound(level, target.position(), SoundEvents.TRIDENT_HIT, 1.0F, 0.6F);
    }

    private static void platform(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (!(user instanceof ServerPlayer player)) {
            return;
        }
        if (isOnPlatform(instance)) {
            stopPlatform(instance, player);
            return;
        }
        if (EnergyHelper.isOutOfEnergy(player, instance, ICE_PLATFORM)) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        tag.putBoolean(PLATFORM_TAG, true);
        tag.putLong(PLATFORM_SINCE_TAG, level.getGameTime());
        float speed = player.getAbilities().getFlyingSpeed();
        tag.putFloat(PLATFORM_SPEED_TAG, speed);
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            tag.putBoolean(PLATFORM_FLIGHT_TAG, true);
        }
        player.getAbilities().flying = true;
        player.getAbilities().setFlyingSpeed((float) (speed * CONFIG.platformSpeedMultiplier));
        player.onUpdateAbilities();
        PacketDistributor.sendToPlayer(player, new BruiserQuirk.LeapPayload(new Vec3(0.0D, 0.45D, 0.0D).toVector3f()));
        FlameCombat.dirty(instance, player);
        FrostQuirk.frostPatch(level, player.position(), 1.8F, 30);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), player.getX(), player.getY(), player.getZ(), 20, 0.6D, 0.1D, 0.6D, 0.15D);
        FrostQuirk.sound(level, player.position(), TensuraSoundEvents.CAST_ICE.get(), 1.2F, 1.1F);
        FrostQuirk.sound(level, player.position(), SoundEvents.GLASS_PLACE, 1.2F, 0.8F);
        instance.addMasteryPoint(player);
    }

    private static void tickPlatform(ServerLevel level, ManasSkillInstance instance, ServerPlayer player) {
        long age = level.getGameTime() - instance.getOrCreateTag().getLong(PLATFORM_SINCE_TAG);
        player.resetFallDistance();
        ((ServerGamePacketListenerAccessor) player.connection).tracadamia$setAboveGroundTickCount(0);
        if (age > 0L && age % 20L == 0L) {
            if (EnergyHelper.isOutOfEnergy(player, instance, ICE_PLATFORM)) {
                stopPlatform(instance, player);
                return;
            }
            if (age % 100L == 0L) {
                instance.addMasteryPoint(player);
            }
        }
        if (age > 10L && (player.onGround() || !player.getAbilities().flying) || player.isPassenger() || player.isSpectator()) {
            stopPlatform(instance, player);
        }
    }

    private static void stopPlatform(ManasSkillInstance instance, ServerPlayer player) {
        CompoundTag tag = instance.getOrCreateTag();
        tag.putBoolean(PLATFORM_TAG, false);
        float speed = tag.getFloat(PLATFORM_SPEED_TAG);
        player.getAbilities().setFlyingSpeed(speed > 0.0F ? speed : DEFAULT_FLYING_SPEED);
        if (tag.getBoolean(PLATFORM_FLIGHT_TAG)) {
            tag.remove(PLATFORM_FLIGHT_TAG);
            if (!SkillUtils.canFlyLegit(player)) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
        }
        player.onUpdateAbilities();
        FlameCombat.dirty(instance, player);
        FrostQuirk.shatter(player.serverLevel(), player.position().subtract(0.0D, 0.4D, 0.0D), 1.6F);
        FrostQuirk.sound(player.level(), player.position(), SoundEvents.GLASS_BREAK, 1.0F, 1.0F);
        instance.setCoolDown(CONFIG.platformCooldown, ICE_PLATFORM);
    }

    private static void arena(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, ICE_ARENA)) {
            return;
        }
        ARENAS.stream().filter(arena -> arena.owner == user).toList().forEach(arena -> endArena(arena, true));
        Gathered gathered = gather(level, instance, user, CONFIG.arenaBlocks);
        if (lacksIce(user, gathered)) {
            return;
        }

        boolean mastered = instance.isMastered(user);
        double radius = (mastered ? CONFIG.arenaSizeMastered : CONFIG.arenaSize) * 0.5D;
        Vec3 ground = FlameMoves.findGround(level, user.getX(), user.getY(), user.getZ());
        Vec3 center = ground != null && Math.abs(ground.y - user.getY()) < 3.0D ? ground : user.position();
        int life = ticks(mastered ? CONFIG.arenaSecondsMastered : CONFIG.arenaSeconds);
        Arena arena = new Arena(user, instance, level, center, radius, life, CONFIG.arenaHealth);
        for (BlockPos pos : scan(level, center, radius * 1.42D, CONFIG.arenaWaterBlocks, true)) {
            if (arena.contains(Vec3.atCenterOf(pos)) && takeBlock(level, instance, user, pos)) {
                arena.water.add(pos.immutable());
            }
        }
        ARENAS.add(arena);
        sendGather(level, user, gathered, IcePlyPayloads.GatherPayload.ARENA, center);
        IcePlyPayloads.send(level, center, new IcePlyPayloads.ArenaPayload(user.getId(), center, (float) radius, life, ARENA_SPREAD, level.getRandom().nextInt()));
        IcePlyPayloads.action(level, user, IcePlyPayloads.ActionPayload.ARENA, 16);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), center.x, center.y + 0.3D, center.z, 40, 1.0D, 0.2D, 1.0D, 0.3D);
        FrostQuirk.sound(level, center, TensuraSoundEvents.CAST_ICE.get(), 3.0F, 0.5F);
        FrostQuirk.sound(level, center, SoundEvents.AMETHYST_CLUSTER_PLACE, 3.0F, 0.4F);
        FrostQuirk.sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 1.4F);
        instance.setCoolDown(CONFIG.arenaCooldown, ICE_ARENA);
        instance.addMasteryPoint(user);
    }

    private static boolean tickArena(Arena arena) {
        if (arena.owner.isRemoved() && !arena.owner.isAlive() || arena.ticks >= arena.life || arena.health <= 0.0D) {
            endArena(arena, false);
            return true;
        }

        arena.ticks++;
        ServerLevel level = arena.level;
        if (arena.ticks <= ARENA_SPREAD + 1) {
            double front = arena.radius * Math.min(1.0D, (double) arena.ticks / ARENA_SPREAD);
            AABB area = new AABB(arena.center, arena.center).inflate(front + 1.0D, 0.0D, front + 1.0D).expandTowards(0.0D, 4.0D, 0.0D).expandTowards(0.0D, -2.0D, 0.0D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> FlameCombat.canHit(arena.owner, other) && !arena.hit.contains(other.getId()))) {
                Vec3 out = target.position().subtract(arena.center).multiply(1.0D, 0.0D, 1.0D);
                if (Math.max(Math.abs(out.x), Math.abs(out.z)) > front + target.getBbWidth() * 0.5D) {
                    continue;
                }
                arena.hit.add(target.getId());
                FrostQuirk.iceHit(arena.owner, arena.instance, ICE_ARENA, target, (float) CONFIG.arenaDamage, true);
                SkillHelper.knockBack(target, arena.owner, arena.instance, out.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : out, 1.0D, 0.0D, 0.5D);
                target.hurtMarked = true;
            }
            if (arena.ticks % 2 == 0) {
                FrostQuirk.sound(level, arena.center, SoundEvents.AMETHYST_CLUSTER_PLACE, 2.5F, 0.4F + level.getRandom().nextFloat() * 0.3F);
                FrostQuirk.sound(level, arena.center, SoundEvents.GLASS_PLACE, 2.0F, 0.5F);
            }
        }
        if (arena.ticks % 20 == 0) {
            AABB area = new AABB(arena.center, arena.center).inflate(arena.radius, 0.0D, arena.radius).expandTowards(0.0D, arena.radius, 0.0D).expandTowards(0.0D, -3.0D, 0.0D);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, other -> arena.contains(other.position()))) {
                FrostQuirk.chill(entity, CONFIG.arenaCold);
            }
            if (arena.ticks % 100 == 0) {
                arena.instance.addMasteryPoint(arena.owner);
            }
        }
        return false;
    }

    private static void endArena(Arena arena, boolean remove) {
        if (remove) {
            ARENAS.remove(arena);
        }
        ServerLevel level = arena.level;
        for (BlockPos pos : arena.water) {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            }
        }
        arena.water.clear();
        IcePlyPayloads.send(level, arena.center, new IcePlyPayloads.ArenaPayload(arena.owner.getId(), arena.center, (float) arena.radius, 0, 0, 0));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), arena.center.x, arena.center.y + 1.0D, arena.center.z, 80, arena.radius * 0.5D, 1.0D, arena.radius * 0.5D, 0.2D);
        FrostQuirk.sound(level, arena.center, SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
        FrostQuirk.sound(level, arena.center, SoundEvents.AMETHYST_CLUSTER_BREAK, 3.0F, 0.4F);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onArenaFlame(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (ARENAS.isEmpty() || target.level().isClientSide || event.getAmount() <= 0.0F || !BlueflameQuirk.isFlame(event.getSource())) {
            return;
        }
        Arena arena = arenaAt(target.level(), target.position());
        if (arena == null) {
            return;
        }
        float amount = (float) (event.getAmount() * (1.0D - CONFIG.arenaFlameReduction));
        event.setAmount(amount);
        arena.health -= amount;
        if (target.level() instanceof ServerLevel level && level.getRandom().nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 0.2D, target.getZ(), 4, 0.4D, 0.1D, 0.4D, 0.02D);
            FrostQuirk.sound(level, target.position(), SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
        }
    }

    private static void dragon(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        IceDragonEntity hovering = DRAGONS.get(user);
        if (hovering != null && hovering.isAlive() && hovering.isHovering()) {
            launch(level, instance, user, hovering);
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, ICE_DRAGON)) {
            return;
        }
        Gathered gathered = gather(level, instance, user, CONFIG.dragonMaxSize);
        if (lacksIce(user, gathered)) {
            return;
        }

        Vec3 start = user.position().add(0.0D, user.getBbHeight() + 1.5D, 0.0D);
        IceDragonEntity dragon = IceDragonEntity.create(level, user, instance, Math.min(CONFIG.dragonMaxSize, gathered.blocks), bonus(gathered));
        dragon.setPos(start.x, start.y, start.z);
        level.addFreshEntity(dragon);
        DRAGONS.put(user, dragon);
        sendGather(level, user, gathered, IcePlyPayloads.GatherPayload.DRAGON, start);
        IcePlyPayloads.action(level, user, IcePlyPayloads.ActionPayload.DRAGON, GATHER_TICKS + 10);
        FrostQuirk.sound(level, user.position(), TensuraSoundEvents.CAST_ICE.get(), 2.0F, 0.6F);
        FrostQuirk.sound(level, user.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.8F, 1.6F);
        instance.addMasteryPoint(user);
    }

    private static void launch(ServerLevel level, ManasSkillInstance instance, LivingEntity user, IceDragonEntity dragon) {
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, CONFIG.dragonRange, false, true);
        dragon.launch(target, (float) ((instance.isMastered(user) ? CONFIG.dragonDamageMastered : CONFIG.dragonDamage) * dragon.getBonus()));
        DRAGONS.remove(user);
        user.swing(InteractionHand.MAIN_HAND, true);
        IcePlyPayloads.action(level, user, IcePlyPayloads.ActionPayload.LAUNCH, 12);
        FrostQuirk.sound(level, dragon.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2F, 1.4F);
        FrostQuirk.sound(level, dragon.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.4F, 0.6F);
        instance.setCoolDown(CONFIG.dragonCooldown, ICE_DRAGON);
        instance.addMasteryPoint(user);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SHOTS.isEmpty()) {
            SHOTS.removeIf(shot -> {
                if (!(shot.user().level() instanceof ServerLevel level) || !shot.user().isAlive()) {
                    return true;
                }
                if (level.getGameTime() < shot.at()) {
                    return false;
                }
                fireShot(level, shot);
                return true;
            });
        }
        if (!SPIKES.isEmpty()) {
            SPIKES.removeIf(spike -> {
                if (!(spike.user().level() instanceof ServerLevel level)) {
                    return true;
                }
                long now = level.getGameTime();
                if (now == spike.at()) {
                    raiseSpike(level, spike);
                }
                if (now >= spike.at() + SPIKE_RISE) {
                    strikeSpike(level, spike);
                    return true;
                }
                return false;
            });
        }
        if (!ARENAS.isEmpty()) {
            ARENAS.removeIf(IcePlyQuirk::tickArena);
        }
        if (!DRAGONS.isEmpty()) {
            DRAGONS.entrySet().removeIf(entry -> !entry.getValue().isAlive() || !entry.getValue().isHovering());
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide && getIcePly(event.getEntity()).filter(IcePlyQuirk::isOnPlatform).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel)) {
            return;
        }
        getIcePly(entity).ifPresent(instance -> {
            if (entity instanceof ServerPlayer player && isOnPlatform(instance)) {
                stopPlatform(instance, player);
            }
        });
        IceDragonEntity dragon = DRAGONS.remove(entity);
        if (dragon != null) {
            dragon.discard();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Arena arena : List.copyOf(ARENAS)) {
            endArena(arena, true);
        }
        SHOTS.clear();
        SPIKES.clear();
        DRAGONS.clear();
    }

    public static void impact(ServerLevel level, LivingEntity owner, @Nullable ManasSkillInstance instance, int mode, Vec3 at, double radius, float damage, Vec3 push, float size) {
        if (instance != null) {
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                    other -> FlameCombat.canHit(owner, other) && other.getBoundingBox().getCenter().distanceTo(at) <= radius + other.getBbWidth() * 0.5D)) {
                FrostQuirk.iceHit(owner, instance, mode, target, damage, true);
                Vec3 out = target.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
                Vec3 direction = push.multiply(1.0D, 0.0D, 1.0D).add(out.lengthSqr() < 1.0E-4D ? Vec3.ZERO : out.normalize().scale(0.6D));
                SkillHelper.knockBack(target, owner, instance, direction.lengthSqr() < 1.0E-4D ? push : direction, 1.2D + size * 0.3D, 0.0D, 0.45D);
                target.hurtMarked = true;
            }
        }
        FrostQuirk.shatter(level, at, size * 1.5F);
        FrostQuirk.shatter(level, at.add(0.0D, size * 0.4D, 0.0D), size);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y, at.z, 40, size * 0.5D, size * 0.4D, size * 0.5D, 0.25D);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 16, size * 0.4D, size * 0.3D, size * 0.4D, 0.08D);
        Vec3 ground = FlameMoves.findGround(level, at.x, at.y, at.z);
        if (ground != null && at.y - ground.y < radius + 2.0D) {
            FrostQuirk.frostPatch(level, ground, (float) (radius * 1.1D), 60);
        }
        FrostQuirk.sound(level, at, SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
        FrostQuirk.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.5F);
        FrostQuirk.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.3F);
    }

    public static void face(Entity entity, Vec3 direction) {
        double flat = direction.horizontalDistance();
        entity.setYRot((float) (Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG));
        entity.setXRot((float) (Mth.atan2(direction.y, flat) * Mth.RAD_TO_DEG));
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class IcePlyPayloads {

        private static final List<ActionPayload> CLIENT_ACTIONS = new ArrayList<>();
        private static final List<GatherPayload> CLIENT_GATHERS = new ArrayList<>();
        private static final List<ArenaPayload> CLIENT_ARENAS = new ArrayList<>();

        private IcePlyPayloads() {
        }

        public static List<ActionPayload> getClientActions() {
            return CLIENT_ACTIONS;
        }

        public static List<GatherPayload> getClientGathers() {
            return CLIENT_GATHERS;
        }

        public static List<ArenaPayload> getClientArenas() {
            return CLIENT_ARENAS;
        }

        static void send(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(at) <= VISUAL_RANGE * VISUAL_RANGE) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        static void action(ServerLevel level, LivingEntity user, int action, int ticks) {
            send(level, user.position(), new ActionPayload(user.getId(), action, ticks));
        }

        public record ActionPayload(int userId, int action, int ticks) implements CustomPacketPayload {
            public static final int SHARDS = 1;
            public static final int SPIKE = 2;
            public static final int ARENA = 3;
            public static final int DRAGON = 4;
            public static final int LAUNCH = 5;
            public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "ice_ply_action"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.action());
                buf.writeVarInt(payload.ticks());
            }, buf -> new ActionPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record GatherPayload(int userId, int construct, int ticks, Vec3 to, long[] positions, byte[] kinds) implements CustomPacketPayload {
            public static final int SHARDS = 1;
            public static final int SPIKE = 2;
            public static final int ARENA = 3;
            public static final int DRAGON = 4;
            public static final Type<GatherPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "ice_ply_gather"));
            public static final StreamCodec<RegistryFriendlyByteBuf, GatherPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.construct());
                buf.writeVarInt(payload.ticks());
                buf.writeVec3(payload.to());
                buf.writeLongArray(payload.positions());
                buf.writeByteArray(payload.kinds());
            }, buf -> new GatherPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readLongArray(), buf.readByteArray()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record ArenaPayload(int userId, Vec3 center, float radius, int life, int spread, int seed) implements CustomPacketPayload {
            public static final Type<ArenaPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "ice_ply_arena"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ArenaPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVec3(payload.center());
                buf.writeFloat(payload.radius());
                buf.writeVarInt(payload.life());
                buf.writeVarInt(payload.spread());
                buf.writeInt(payload.seed());
            }, buf -> new ArenaPayload(buf.readVarInt(), buf.readVec3(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_ACTIONS.add(payload)));
            registrar.playToClient(GatherPayload.TYPE, GatherPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_GATHERS.add(payload)));
            registrar.playToClient(ArenaPayload.TYPE, ArenaPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_ARENAS.add(payload)));
        }

    }

}

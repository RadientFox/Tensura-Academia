package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameMoves;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.GroundBlocks;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class FlySwatterQuirk extends Skill {

    private static final QuirkSkillsConfig.FlySwatter CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).FlySwatter;

    static final int BACKHAND = 0;
    static final int SWEEP = 1;
    static final int SWAT = 2;
    static final int SLAM = 3;
    static final int MODES = 4;

    public static final int BACKHAND_HIT = 3;
    public static final int SWEEP_TICKS = 8;
    public static final double SWEEP_ARC = Math.toRadians(160.0D);
    public static final int SWAT_HIT = 4;
    public static final int SLAM_HIT = 7;
    private static final double VISUAL_RANGE = 160.0D;

    private static final ResourceLocation REACH = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "fly_swatter_reach");

    private static final class Strike {
        private final ManasSkillInstance instance;
        private final int mode;
        private final @Nullable LivingEntity target;
        private final Vec3 at;
        private final Vec3 forward;
        private final double size;
        private final Set<Integer> hit = new HashSet<>();
        private int ticks;

        private Strike(ManasSkillInstance instance, int mode, @Nullable LivingEntity target, Vec3 at, Vec3 forward, double size) {
            this.instance = instance;
            this.mode = mode;
            this.target = target;
            this.at = at;
            this.forward = forward;
            this.size = size;
        }
    }

    private static final Map<LivingEntity, List<Strike>> STRIKES = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> GROUNDED = new WeakHashMap<>();

    public FlySwatterQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/fly_swatter.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case BACKHAND -> CONFIG.backhandAuraCost;
            case SWEEP -> CONFIG.sweepAuraCost;
            case SWAT -> CONFIG.swatAuraCost;
            case SLAM -> CONFIG.slamAuraCost;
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
            case BACKHAND -> "fly_swatter.backhand";
            case SWEEP -> "fly_swatter.sweep";
            case SWAT -> "fly_swatter.swat";
            case SLAM -> "fly_swatter.slam";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getFlySwatter(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.FLY_SWATTER.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        updateReach(instance, entity);
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateReach(instance, entity);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        updateReach(instance, entity);
        if (instance.isToggled()) {
            instance.addMasteryPoint(entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        Modifiers.set(entity, Attributes.BLOCK_INTERACTION_RANGE, REACH, 0.0D, AttributeModifier.Operation.ADD_VALUE);
        Modifiers.set(entity, Attributes.ENTITY_INTERACTION_RANGE, REACH, 0.0D, AttributeModifier.Operation.ADD_VALUE);
        STRIKES.remove(entity);
    }

    private static void updateReach(ManasSkillInstance instance, LivingEntity entity) {
        double reach = instance.isToggled() && instance.getMastery() >= 0.0D ? instance.isMastered(entity) ? CONFIG.reachBonusMastered : CONFIG.reachBonus : 0.0D;
        Modifiers.set(entity, Attributes.BLOCK_INTERACTION_RANGE, REACH, reach, AttributeModifier.Operation.ADD_VALUE);
        Modifiers.set(entity, Attributes.ENTITY_INTERACTION_RANGE, REACH, reach, AttributeModifier.Operation.ADD_VALUE);
    }

    public static boolean isAirborne(LivingEntity entity) {
        return !entity.onGround() && !entity.isInLiquid() && !entity.isPassenger() && !entity.onClimbable()
                && entity.level().noCollision(entity, entity.getBoundingBox().move(0.0D, -0.3D, 0.0D));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAntiAir(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0.0F || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == target || !isAirborne(target)) {
            return;
        }
        if (getFlySwatter(attacker).filter(ManasSkillInstance::isToggled).isPresent()) {
            event.setAmount((float) (event.getAmount() * CONFIG.antiAirMultiplier));
        }
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case BACKHAND -> backhand(level, instance, entity);
            case SWEEP -> sweep(level, instance, entity);
            case SWAT -> swat(level, instance, entity);
            case SLAM -> slam(level, instance, entity);
            default -> {
            }
        }
    }

    private static @Nullable LivingEntity aim(LivingEntity user, double range) {
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, range, false, true);
        if (target == null || !FlameCombat.canHit(user, target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.fly_swatter.no_target"));
            return null;
        }
        return target;
    }

    private static Vec3 flat(Vec3 direction, float yaw) {
        Vec3 flat = new Vec3(direction.x, 0.0D, direction.z);
        return flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, yaw) : flat.normalize();
    }

    private static void start(LivingEntity user, Strike strike) {
        STRIKES.computeIfAbsent(user, key -> new ArrayList<>()).add(strike);
    }

    private static void backhand(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        LivingEntity target = aim(user, instance.isMastered(user) ? CONFIG.backhandRangeMastered : CONFIG.backhandRange);
        if (target == null || EnergyHelper.isOutOfEnergy(user, instance, BACKHAND)) {
            return;
        }

        Vec3 forward = flat(target.position().subtract(user.position()), user.getYRot());
        double size = Math.max(2.4D, target.getBbHeight() * 1.6D);
        start(user, new Strike(instance, BACKHAND, target, target.getBoundingBox().getCenter(), forward, size));
        SwatterPayloads.hand(level, user, SwatterPayloads.HandPayload.BACKHAND, target.getBoundingBox().getCenter(), forward, (float) size, BACKHAND_HIT + 9, target.getId());
        user.swing(InteractionHand.MAIN_HAND, true);
        FlameCombat.sound(level, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        instance.setCoolDown(CONFIG.backhandCooldown, BACKHAND);
        instance.addMasteryPoint(user);
    }

    private static void sweep(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, SWEEP)) {
            return;
        }

        Vec3 forward = flat(user.getLookAngle(), user.getYRot());
        start(user, new Strike(instance, SWEEP, null, user.position(), forward, CONFIG.sweepRange));
        SwatterPayloads.hand(level, user, SwatterPayloads.HandPayload.SWEEP, user.position(), forward, (float) CONFIG.sweepRange, SWEEP_TICKS + 8, -1);
        user.swing(InteractionHand.MAIN_HAND, true);
        FlameCombat.sound(level, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.4F);
        FlameCombat.sound(level, user.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6F, 0.5F);
        instance.setCoolDown(CONFIG.sweepCooldown, SWEEP);
        instance.addMasteryPoint(user);
    }

    private static void swat(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        LivingEntity target = aim(user, CONFIG.swatRange);
        if (target == null || EnergyHelper.isOutOfEnergy(user, instance, SWAT)) {
            return;
        }

        Vec3 forward = flat(target.position().subtract(user.position()), user.getYRot());
        double size = Math.max(3.0D, Math.max(target.getBbWidth(), target.getBbHeight()) * 2.0D);
        start(user, new Strike(instance, SWAT, target, target.position(), forward, size));
        SwatterPayloads.hand(level, user, SwatterPayloads.HandPayload.SWAT, target.position(), forward, (float) size, SWAT_HIT + 10, target.getId());
        user.swing(InteractionHand.MAIN_HAND, true);
        FlameCombat.sound(level, target.position(), SoundEvents.BREEZE_INHALE, 1.2F, 0.6F);
        instance.setCoolDown(CONFIG.swatCooldown, SWAT);
        instance.addMasteryPoint(user);
    }

    private static void slam(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        LivingEntity target = aim(user, CONFIG.slamRange);
        if (target == null || EnergyHelper.isOutOfEnergy(user, instance, SLAM)) {
            return;
        }

        Vec3 forward = flat(target.position().subtract(user.position()), user.getYRot());
        double size = instance.isMastered(user) ? CONFIG.slamSizeMastered : CONFIG.slamSize;
        Vec3 ground = FlameMoves.findGround(level, target.getX(), target.getY(), target.getZ());
        Vec3 at = ground != null && target.getY() - ground.y < 12.0D ? ground : target.position();
        start(user, new Strike(instance, SLAM, target, at, forward, size));
        SwatterPayloads.hand(level, user, SwatterPayloads.HandPayload.SLAM, at, forward, (float) size, SLAM_HIT + 16, target.getId());
        user.swing(InteractionHand.MAIN_HAND, true);
        FlameCombat.sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.6F);
        FlameCombat.sound(level, at, SoundEvents.BREEZE_INHALE, 2.0F, 0.4F);
        instance.setCoolDown(CONFIG.slamCooldown, SLAM);
        instance.addMasteryPoint(user);
    }

    private static float melee(LivingEntity user) {
        return (float) user.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static DamageSource strikeSource(ManasSkillInstance instance, LivingEntity user, int mode) {
        return ((Skill) instance.getSkill()).createSource(instance, user, user instanceof Player ? DamageTypes.PLAYER_ATTACK : DamageTypes.MOB_ATTACK, mode);
    }

    private static void hurt(LivingEntity target, DamageSource source, float damage) {
        target.invulnerableTime = 0;
        target.hurt(source, damage);
    }

    private static void ground(LivingEntity target, int ticks) {
        if (ticks > 0) {
            GROUNDED.merge(target, target.level().getGameTime() + ticks, Math::max);
        }
        if (target instanceof ServerPlayer player && (player.getAbilities().flying || player.isFallFlying())) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.stopFallFlying();
        }
        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(motion.x * 0.3D, Math.min(motion.y, -1.6D), motion.z * 0.3D);
        target.hurtMarked = true;
    }

    private static boolean tickStrike(LivingEntity user, Strike strike) {
        if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
            return true;
        }
        strike.ticks++;
        return switch (strike.mode) {
            case BACKHAND -> tickBackhand(level, user, strike);
            case SWEEP -> tickSweep(level, user, strike);
            case SWAT -> tickSwat(level, user, strike);
            default -> tickSlam(level, user, strike);
        };
    }

    private static boolean tickBackhand(ServerLevel level, LivingEntity user, Strike strike) {
        if (strike.ticks < BACKHAND_HIT) {
            return false;
        }
        LivingEntity target = strike.target;
        if (target != null && target.isAlive()) {
            Vec3 side = FlameCombat.side(strike.forward).reverse();
            hurt(target, strikeSource(strike.instance, user, BACKHAND), (float) CONFIG.backhandDamage);
            SkillHelper.knockBack(target, user, strike.instance, side.add(strike.forward.scale(0.4D)), 1.6D, 0.0D, 0.4D);
            target.hurtMarked = true;
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.3D, 0.4D, 0.3D, 0.4D);
            level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, at.x, at.y, at.z, 0, side.x, side.y, side.z, 1.2D);
            FlameCombat.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1.6F, 0.6F);
            FlameCombat.sound(level, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.4F, 0.8F);
        }
        return true;
    }

    private static boolean tickSweep(ServerLevel level, LivingEntity user, Strike strike) {
        double progress = Math.min(1.0D, (double) strike.ticks / SWEEP_TICKS);
        double reached = SWEEP_ARC * 0.5D - SWEEP_ARC * progress;
        double radius = strike.size;
        Vec3 center = strike.at;
        float damage = (float) (melee(user) * CONFIG.sweepDamagePercent);
        AABB area = new AABB(center, center).inflate(radius, 0.0D, radius).expandTowards(0.0D, CONFIG.sweepHeight, 0.0D).expandTowards(0.0D, -3.0D, 0.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> FlameCombat.canHit(user, other) && !strike.hit.contains(other.getId()))) {
            Vec3 offset = target.position().subtract(center);
            Vec3 flatOffset = new Vec3(offset.x, 0.0D, offset.z);
            if (flatOffset.length() > radius + target.getBbWidth() * 0.5D) {
                continue;
            }
            double angle = flatOffset.lengthSqr() < 1.0E-4D ? 0.0D : signedAngle(strike.forward, flatOffset.normalize());
            if (Math.abs(angle) > SWEEP_ARC * 0.5D || angle < reached) {
                continue;
            }
            strike.hit.add(target.getId());
            boolean airborne = isAirborne(target);
            hurt(target, strikeSource(strike.instance, user, SWEEP), damage);
            Vec3 tangent = FlameCombat.side(flatOffset.lengthSqr() < 1.0E-4D ? strike.forward : flatOffset.normalize());
            if (airborne) {
                ground(target, 0);
            } else {
                SkillHelper.knockBack(target, user, strike.instance, tangent.add(flatOffset.normalize().scale(0.5D)), 1.4D, 0.0D, 0.35D);
                target.hurtMarked = true;
            }
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.3D, 0.4D, 0.3D, 0.3D);
            FlameCombat.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.7F);
        }
        return strike.ticks >= SWEEP_TICKS + 1;
    }

    private static double signedAngle(Vec3 from, Vec3 to) {
        double cross = from.x * to.z - from.z * to.x;
        double dot = from.x * to.x + from.z * to.z;
        return Math.atan2(cross, dot);
    }

    private static boolean tickSwat(ServerLevel level, LivingEntity user, Strike strike) {
        if (strike.ticks < SWAT_HIT) {
            return false;
        }
        LivingEntity target = strike.target;
        if (target != null && target.isAlive()) {
            boolean airborne = isAirborne(target);
            hurt(target, strikeSource(strike.instance, user, SWAT), (float) (melee(user) * CONFIG.swatDamagePercent));
            ground(target, airborne ? CONFIG.swatGroundedSeconds * 20 : 0);
            Vec3 at = target.position();
            level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, at.x, target.getY(1.0D), at.z, 0, 0.0D, 1.0D, 0.0D, Math.max(1.2D, target.getBbWidth() * 1.5D));
            level.sendParticles(ParticleTypes.CRIT, at.x, target.getY(0.6D), at.z, 18, 0.4D, 0.4D, 0.4D, 0.4D);
            FlameCombat.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 2.0F, 0.5F);
            FlameCombat.sound(level, at, SoundEvents.MACE_SMASH_AIR, 1.4F, 0.7F);
        }
        return true;
    }

    private static boolean tickSlam(ServerLevel level, LivingEntity user, Strike strike) {
        if (strike.ticks < SLAM_HIT) {
            return false;
        }

        double radius = strike.size * 0.5D;
        Vec3 center = strike.at;
        float melee = melee(user);
        LivingEntity target = strike.target;
        if (target != null && target.isAlive()) {
            DamageSource direct = strikeSource(strike.instance, user, SLAM);
            ((TensuraDamageSource) direct).tensura$setResistanceBypassLevel(1.0F);
            hurt(target, direct, (float) (melee * CONFIG.slamDamagePercent));
            ground(target, 0);
            strike.hit.add(target.getId());
        }
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3.0D, radius).expandTowards(0.0D, radius, 0.0D),
                other -> FlameCombat.canHit(user, other) && !strike.hit.contains(other.getId()) && other.position().subtract(center).horizontalDistance() <= radius + other.getBbWidth() * 0.5D)) {
            DamageSource wave = strikeSource(strike.instance, user, SLAM);
            ((TensuraDamageSource) wave).tensura$setResistanceBypassLevel(1.0F);
            hurt(other, wave, (float) (melee * CONFIG.slamShockwaveDamagePercent));
            Vec3 out = other.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
            SkillHelper.knockBack(other, user, strike.instance, out.lengthSqr() < 1.0E-4D ? strike.forward : out, 1.8D, 0.0D, 0.6D);
            other.hurtMarked = true;
        }

        crater(level, strike.instance, user, center, radius);
        level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, center.x, center.y + 0.1D, center.z, 0, 0.0D, 1.0D, 0.0D, radius / 1.5D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.5D, center.z, 3, radius * 0.3D, 0.2D, radius * 0.3D, 0.0D);
        BlockPos below = BlockPos.containing(center.x, center.y - 0.5D, center.z);
        GroundBlocks.dust(level, below, level.getBlockState(below), 40);
        FlameCombat.sound(level, center, SoundEvents.MACE_SMASH_GROUND_HEAVY, 4.0F, 0.5F);
        FlameCombat.sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
        FlameCombat.sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 0.6F);
        return true;
    }

    private static void crater(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Vec3 center, double radius) {
        if (TensuraGameRules.canSkillGrief(level)) {
            double depth = Math.max(2.0D, radius * 0.45D);
            int reach = Mth.ceil(radius);
            int deep = Mth.ceil(depth);
            BlockPos origin = BlockPos.containing(center);
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-reach, -deep, -reach), origin.offset(reach, 2, reach))) {
                double dx = (pos.getX() + 0.5D - center.x) / radius;
                double dz = (pos.getZ() + 0.5D - center.z) / radius;
                double dy = (pos.getY() + 0.5D - center.y) / depth;
                double wobble = Math.sin(pos.getX() * 1.7D + pos.getZ() * 2.3D) * 0.08D;
                if (dx * dx + dz * dz + (dy < 0.0D ? dy * dy : dy * dy * 4.0D) > 1.0D + wobble) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F || !state.getFluidState().isEmpty()) {
                    continue;
                }
                if (TensuraSkillEvents.SKILL_GRIEF_PRE.invoker().grief(instance, level, user, pos.getX(), pos.getY(), pos.getZ()).isFalse()) {
                    continue;
                }
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                TensuraSkillEvents.SKILL_GRIEF_POS.invoker().grief(instance, level, user, pos.getX(), pos.getY(), pos.getZ());
            }
        }

        SwatterPayloads.send(level, center, new SwatterPayloads.ImpactPayload(center, (float) radius));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!STRIKES.isEmpty()) {
            for (Map.Entry<LivingEntity, List<Strike>> entry : List.copyOf(STRIKES.entrySet())) {
                entry.getValue().removeIf(strike -> tickStrike(entry.getKey(), strike));
                if (entry.getValue().isEmpty()) {
                    STRIKES.remove(entry.getKey());
                }
            }
        }
        if (!GROUNDED.isEmpty()) {
            GROUNDED.entrySet().removeIf(entry -> {
                LivingEntity target = entry.getKey();
                if (!target.isAlive() || target.level().getGameTime() > entry.getValue()) {
                    return true;
                }
                if (target instanceof ServerPlayer player && (player.getAbilities().flying || player.isFallFlying())) {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    player.stopFallFlying();
                }
                if (isAirborne(target)) {
                    Vec3 motion = target.getDeltaMovement();
                    target.setDeltaMovement(motion.x * 0.6D, Math.min(motion.y, -0.9D), motion.z * 0.6D);
                    target.hurtMarked = true;
                }
                if (target.tickCount % 5 == 0 && target.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(1.05D), target.getZ(), 2, target.getBbWidth() * 0.3D, 0.05D, target.getBbWidth() * 0.3D, 0.0D);
                }
                return false;
            });
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        STRIKES.clear();
        GROUNDED.clear();
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class SwatterPayloads {

        private static final List<HandPayload> CLIENT_HANDS = new ArrayList<>();
        private static final List<ImpactPayload> CLIENT_IMPACTS = new ArrayList<>();

        private SwatterPayloads() {
        }

        public static List<HandPayload> getClientHands() {
            return CLIENT_HANDS;
        }

        public static List<ImpactPayload> getClientImpacts() {
            return CLIENT_IMPACTS;
        }

        static void send(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(at) <= VISUAL_RANGE * VISUAL_RANGE) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        static void hand(ServerLevel level, LivingEntity user, int kind, Vec3 at, Vec3 forward, float size, int ticks, int targetId) {
            send(level, at, new HandPayload(kind, user.getId(), targetId, at, forward, size, ticks));
        }

        public record HandPayload(int kind, int userId, int targetId, Vec3 at, Vec3 forward, float size, int ticks) implements CustomPacketPayload {
            public static final int BACKHAND = 1;
            public static final int SWEEP = 2;
            public static final int SWAT = 3;
            public static final int SLAM = 4;
            public static final Type<HandPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "fly_swatter_hand"));
            public static final StreamCodec<RegistryFriendlyByteBuf, HandPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.kind());
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.targetId());
                buf.writeVec3(payload.at());
                buf.writeVec3(payload.forward());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.ticks());
            }, buf -> new HandPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record ImpactPayload(Vec3 center, float radius) implements CustomPacketPayload {
            public static final Type<ImpactPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "fly_swatter_impact"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ImpactPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.center());
                buf.writeFloat(payload.radius());
            }, buf -> new ImpactPayload(buf.readVec3(), buf.readFloat()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(HandPayload.TYPE, HandPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_HANDS.add(payload)));
            registrar.playToClient(ImpactPayload.TYPE, ImpactPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_IMPACTS.add(payload)));
        }

    }

}

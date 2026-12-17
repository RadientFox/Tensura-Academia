package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.mixin.ServerGamePacketListenerAccessor;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.DamageReduction;
import com.radient.tensuraacadamia.util.GroundBlocks;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class SpringlikeLimbsQuirk extends Skill {

    private static final QuirkSkillsConfig.SpringlikeLimbs CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).SpringlikeLimbs;

    private static final int SPRING_PUNCH = 0;
    private static final int SUPER_JUMP = 1;
    private static final int HAMMER_DROP = 2;
    private static final int REBOUND = 3;
    private static final int COIL_DASH = 4;
    private static final int SPRING_CANNON = 5;
    private static final int MODES = 6;

    public static final String ENERGY_TAG = "energy";
    public static final String MAX_ENERGY_TAG = "maxEnergy";
    private static final String ARM_ENERGY_TAG = "armEnergy";
    private static final String LEG_ENERGY_TAG = "legEnergy";
    public static final String SPRING_PUNCH_TAG = "springPunch";
    public static final String SUPER_JUMP_TAG = "superJump";
    private static final String SUPER_JUMP_USED_TAG = "superJumpUsed";
    public static final String REBOUND_TAG = "reboundUntil";
    private static final int ENERGY_TICKS = 20;

    private static final double RISE_SPEED = 1.1D;
    private static final double SLAM_SPEED = 2.4D;
    public static final int HAMMER_HANG = 5;
    private static final int HAMMER_SLAM = 80;
    private static final int DASH_TIMEOUT = 60;
    private static final double DASH_DRAG = 0.91D;
    private static final double DASH_END_SPEED = 0.25D;
    public static final int CANNON_WINDUP = 6;
    public static final int CANNON_SPREAD = 8;
    private static final double VISUAL_RANGE = 128.0D;

    private static final ResourceLocation SUPER_JUMP_ID = ResourceLocation.fromNamespaceAndPath("tracadamia", "springlike_limbs_super_jump");
    private static final ResourceLocation SPRING_PUNCH_ID = ResourceLocation.fromNamespaceAndPath("tracadamia", "springlike_limbs_spring_punch");

    private static final Set<UUID> CROUCHING = new HashSet<>();

    private static final class Hammer {
        private final ManasSkillInstance instance;
        private final int rise;
        private final double speed;
        private int ticks;

        private Hammer(ManasSkillInstance instance, int rise, double speed) {
            this.instance = instance;
            this.rise = rise;
            this.speed = speed;
        }
    }

    private static final class Dash {
        private final ManasSkillInstance instance;
        private final Set<Integer> hit = new HashSet<>();
        private Vec3 motion;
        private Vec3 last;
        private int age;
        private boolean airborne;

        private Dash(ManasSkillInstance instance, Vec3 motion, Vec3 start) {
            this.instance = instance;
            this.motion = motion;
            this.last = start;
        }
    }

    private static final class Cannon {
        private final ManasSkillInstance instance;
        private final double energy;
        private final double size;
        private final Set<Integer> hit = new HashSet<>();
        private Vec3 origin = Vec3.ZERO;
        private Vec3 direction = Vec3.ZERO;
        private Vec3 right = Vec3.ZERO;
        private Vec3 up = Vec3.ZERO;
        private int age;

        private Cannon(ManasSkillInstance instance, double energy, double size) {
            this.instance = instance;
            this.energy = energy;
            this.size = size;
        }
    }

    private static final Map<LivingEntity, Hammer> HAMMERS = new WeakHashMap<>();
    private static final Map<LivingEntity, Dash> DASHES = new WeakHashMap<>();
    private static final Map<LivingEntity, Cannon> CANNONS = new WeakHashMap<>();
    private static final Set<LivingEntity> SOFT_LANDING = Collections.newSetFromMap(new WeakHashMap<>());

    public SpringlikeLimbsQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case HAMMER_DROP -> CONFIG.hammerDropAuraCost;
            case REBOUND -> CONFIG.reboundAuraCost;
            case COIL_DASH -> CONFIG.coilDashAuraCost;
            case SPRING_CANNON -> CONFIG.springCannonAuraCost;
            default -> CONFIG.auraCost;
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
            case SPRING_PUNCH -> "springlike_limbs.spring_punch";
            case SUPER_JUMP -> "springlike_limbs.super_jump";
            case HAMMER_DROP -> "springlike_limbs.hammer_drop";
            case REBOUND -> "springlike_limbs.rebound";
            case COIL_DASH -> "springlike_limbs.coil_dash";
            case SPRING_CANNON -> "springlike_limbs.spring_cannon";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getSpringlikeLimbs(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.SPRINGLIKE_LIMBS.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    // Store Arms and Store Legs, Passive

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity living) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }

        BlueflameQuirk.fixCooldowns(instance, MODES);
        combineEnergy(instance, entity);
        if (isArmed(instance, SUPER_JUMP_TAG)) {
            applySuperJump(entity);
        }

        updateSpringPunch(instance, entity);

        if (!instance.isToggled()) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        int time = tag.getInt("activatedTimes");
        if (time % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(entity);
        }

        tag.putInt("activatedTimes", time + 1);
    }

    @Override
    public void onRespawn(ManasSkillInstance instance, ServerPlayer owner, boolean conqueredEnd) {
        if (isArmed(instance, SUPER_JUMP_TAG)) {
            applySuperJump(owner);
        }

        updateSpringPunch(instance, owner);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        removeSuperJump(entity);
        HAMMERS.remove(entity);
        DASHES.remove(entity);
        CANNONS.remove(entity);

        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(SPRING_PUNCH_ID);
        }
    }

    private static void dirty(ManasSkillInstance instance, LivingEntity entity) {
        instance.markDirty();
        SkillAPI.getSkillsFrom(entity).markDirty();
    }

    public static double getEnergy(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(ENERGY_TAG);
    }

    public static double getShownMaxEnergy(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null || tag.getDouble(MAX_ENERGY_TAG) <= 0.0D ? CONFIG.maxEnergy : tag.getDouble(MAX_ENERGY_TAG);
    }

    private static void setEnergy(ManasSkillInstance instance, LivingEntity entity, double energy) {
        instance.getOrCreateTag().putDouble(ENERGY_TAG, Math.max(0.0D, energy));
        dirty(instance, entity);
    }

    private static double getMaxEnergy(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isMastered(entity) ? CONFIG.maxEnergyMastered : CONFIG.maxEnergy;
    }

    private static void addEnergy(LivingEntity entity, ManasSkillInstance instance, double amount) {
        double max = getMaxEnergy(instance, entity);
        double energy = getEnergy(instance);
        if (energy >= max || amount <= 0.0D) {
            return;
        }

        setEnergy(instance, entity, Math.min(max, energy + amount));
    }

    private static boolean isCoiled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isToggled() && instance.isMastered(entity);
    }

    private static double getCost(ManasSkillInstance instance, LivingEntity entity, double used) {
        return isCoiled(instance, entity) ? used * Math.max(0.0D, 1.0D - CONFIG.coilEfficiencyReduction) : used;
    }

    private static void useEnergy(ManasSkillInstance instance, LivingEntity entity, double used) {
        setEnergy(instance, entity, getEnergy(instance) - getCost(instance, entity, used));
    }

    private static void combineEnergy(ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance.getOrCreateTag();
        double max = getMaxEnergy(instance, entity);
        boolean changed = false;
        if (tag.contains(ARM_ENERGY_TAG) || tag.contains(LEG_ENERGY_TAG)) {
            tag.putDouble(ENERGY_TAG, Math.min(max, tag.getDouble(ENERGY_TAG) + tag.getDouble(ARM_ENERGY_TAG) + tag.getDouble(LEG_ENERGY_TAG)));
            tag.remove(ARM_ENERGY_TAG);
            tag.remove(LEG_ENERGY_TAG);
            changed = true;
        }

        if (tag.getDouble(MAX_ENERGY_TAG) != max) {
            tag.putDouble(MAX_ENERGY_TAG, max);
            changed = true;
        }

        if (changed) {
            dirty(instance, entity);
        }
    }

    private static boolean isOwnAttack(DamageSource source) {
        ManasSkillInstance ability = ((TensuraDamageSource) source).tensura$getAbilityInstance();
        return ability != null && ability.getSkill() == QuirkSkills.SPRINGLIKE_LIMBS.get();
    }

    @Override
    public boolean onDamageEntity(ManasSkillInstance instance, LivingEntity owner, LivingEntity target, DamageSource source, Changeable<Float> amount) {
        if (instance.getMastery() < 0.0D || !(owner.level() instanceof ServerLevel level) || source.getDirectEntity() != owner || !TensuraDamageHelper.isPhysicalAttack(source) || isOwnAttack(source)) {
            return true;
        }

        // Spring Punch
        if (isArmed(instance, SPRING_PUNCH_TAG)) {
            useEnergy(instance, owner, getEnergy(instance));
            setArmed(instance, owner, SPRING_PUNCH_TAG, false);
            updateSpringPunch(instance, owner);
            playSpring(owner, SoundEvents.PISTON_EXTEND);
            SpringPayloads.action(level, owner, SpringPayloads.ActionPayload.PUNCH, 8, 0);
            Vec3 hit = target.getBoundingBox().getCenter().add(owner.position().subtract(target.position()).normalize().scale(target.getBbWidth() * 0.5D));
            level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, hit.x, hit.y, hit.z, 0, owner.getLookAngle().x, owner.getLookAngle().y, owner.getLookAngle().z, 1.2D);
            instance.addMasteryPoint(owner);
            instance.setCoolDown(CONFIG.springPunchCooldown, SPRING_PUNCH);
            return true;
        }

        // Store Arms, Passive
        if (instance.isToggled()) {
            addEnergy(owner, instance, CONFIG.armEnergyPerAttack * HeavyPayloadQuirk.getSpringEnergyMultiplier(owner));
        }

        return true;
    }

    // Store Legs fall damage
    @Override
    public boolean onTakenDamage(ManasSkillInstance instance, LivingEntity owner, DamageSource source, Changeable<Float> amount) {
        if (!instance.isToggled() || owner.level().isClientSide || !source.is(DamageTypeTags.IS_FALL)) {
            return true;
        }

        float damage = amount.get();
        amount.set(DamageReduction.reduce(owner, source, damage, CONFIG.fallReduction));
        addEnergy(owner, instance, (damage - amount.get()) * HeavyPayloadQuirk.getSpringEnergyMultiplier(owner));
        return true;
    }

    // Changed so body parts build up energy on mastery
    private static void generateEnergy(LivingEntity entity, ManasSkillInstance instance) {
        if (entity.tickCount % ENERGY_TICKS != 0) {
            return;
        }

        addEnergy(entity, instance, CONFIG.energyPerSecondMastered * HeavyPayloadQuirk.getSpringEnergyMultiplier(entity));
    }

    // Store Legs crouching
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        ManasSkillInstance limbs = getSpringlikeLimbs(player).orElse(null);
        if (limbs != null) {
            BlueflameQuirk.fixCooldowns(limbs, MODES);
            combineEnergy(limbs, player);
            if (limbs.isToggled() && limbs.isMastered(player)) {
                generateEnergy(player, limbs);
            }
            if (player.tickCount % 10 == 0 && isArmed(limbs, SPRING_PUNCH_TAG)) {
                updateSpringPunch(limbs, player);
            }
        }

        if (!player.isShiftKeyDown()) {
            CROUCHING.remove(player.getUUID());
            return;
        }

        if (CROUCHING.add(player.getUUID()) && limbs != null && limbs.isToggled()) {
            addEnergy(player, limbs, CONFIG.legEnergyPerMove * HeavyPayloadQuirk.getSpringEnergyMultiplier(player));
        }
    }

    // Store Legs jumping and Super Jump energy
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }

        getSpringlikeLimbs(entity).ifPresent(instance -> {
            if (!isArmed(instance, SUPER_JUMP_TAG)) {
                if (instance.isToggled()) {
                    addEnergy(entity, instance, CONFIG.legEnergyPerMove * HeavyPayloadQuirk.getSpringEnergyMultiplier(entity));
                }
                return;
            }

            useEnergy(instance, entity, CONFIG.superJumpCost);
            setArmed(instance, entity, SUPER_JUMP_USED_TAG, true);
            playSpring(entity, SoundEvents.PISTON_EXTEND);
            if (entity.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.1D, entity.getZ(), 6, 0.25D, 0.02D, 0.25D, 0.03D);
            }
            if (entity.getRandom().nextBoolean()) {
                instance.addMasteryPoint(entity);
            }

            if (getEnergy(instance) < getCost(instance, entity, CONFIG.superJumpCost)) {
                disarmSuperJump(instance, entity);
            }
        });
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case SPRING_PUNCH -> toggleSpringPunch(instance, entity);
            case SUPER_JUMP -> toggleSuperJump(instance, entity);
            case HAMMER_DROP -> hammerDrop(level, instance, entity);
            case REBOUND -> rebound(level, instance, entity);
            case COIL_DASH -> coilDash(level, instance, entity);
            case SPRING_CANNON -> springCannon(level, instance, entity);
            default -> {
            }
        }
    }

    private static boolean isArmed(ManasSkillInstance instance, String key) {
        CompoundTag tag = instance.getTag();
        return tag != null && tag.getBoolean(key);
    }

    private static void setArmed(ManasSkillInstance instance, LivingEntity entity, String key, boolean armed) {
        instance.getOrCreateTag().putBoolean(key, armed);
        dirty(instance, entity);
    }

    private static boolean isBusy(LivingEntity entity) {
        return HAMMERS.containsKey(entity) || DASHES.containsKey(entity) || CANNONS.containsKey(entity);
    }

    // Spring Punch
    private static void updateSpringPunch(ManasSkillInstance instance, LivingEntity entity) {
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null || entity.level().isClientSide) {
            return;
        }

        double perEnergy = instance.isMastered(entity) ? CONFIG.springPunchDamageMastered : CONFIG.springPunchDamage;
        double bonus = isArmed(instance, SPRING_PUNCH_TAG) ? getEnergy(instance) * perEnergy : 0.0D;
        if (bonus <= 0.0D) {
            attack.removeModifier(SPRING_PUNCH_ID);
            return;
        }

        AttributeModifier current = attack.getModifier(SPRING_PUNCH_ID);
        if (current != null && current.amount() == bonus) {
            return;
        }

        attack.addOrReplacePermanentModifier(new AttributeModifier(SPRING_PUNCH_ID, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void toggleSpringPunch(ManasSkillInstance instance, LivingEntity entity) {
        if (isArmed(instance, SPRING_PUNCH_TAG)) {
            setArmed(instance, entity, SPRING_PUNCH_TAG, false);
            updateSpringPunch(instance, entity);
            message(entity, "tracadamia.skill.springlike_limbs.spring_punch_disarmed", ChatFormatting.YELLOW);
            return;
        }

        if (getEnergy(instance) <= 0.0D) {
            fail(entity);
            return;
        }

        if (EnergyHelper.isOutOfEnergy(entity, instance, SPRING_PUNCH)) {
            return;
        }

        setArmed(instance, entity, SPRING_PUNCH_TAG, true);
        updateSpringPunch(instance, entity);
        playSpring(entity, SoundEvents.PISTON_CONTRACT);
        message(entity, "tracadamia.skill.springlike_limbs.spring_punch_armed", ChatFormatting.GREEN);
    }

    // Super Jump
    private static void toggleSuperJump(ManasSkillInstance instance, LivingEntity entity) {
        if (isArmed(instance, SUPER_JUMP_TAG)) {
            disarmSuperJump(instance, entity);
            return;
        }

        if (getEnergy(instance) < getCost(instance, entity, CONFIG.superJumpCost)) {
            fail(entity);
            return;
        }

        if (EnergyHelper.isOutOfEnergy(entity, instance, SUPER_JUMP)) {
            return;
        }

        setArmed(instance, entity, SUPER_JUMP_TAG, true);
        applySuperJump(entity);
        playSpring(entity, SoundEvents.PISTON_CONTRACT);
        message(entity, "tracadamia.skill.springlike_limbs.super_jump_armed", ChatFormatting.GREEN);
    }

    private static void disarmSuperJump(ManasSkillInstance instance, LivingEntity entity) {
        if (isArmed(instance, SUPER_JUMP_USED_TAG)) {
            setArmed(instance, entity, SUPER_JUMP_USED_TAG, false);
            instance.setCoolDown(CONFIG.superJumpCooldown, SUPER_JUMP);
        }

        setArmed(instance, entity, SUPER_JUMP_TAG, false);
        removeSuperJump(entity);
        message(entity, "tracadamia.skill.springlike_limbs.super_jump_disarmed", ChatFormatting.YELLOW);
    }

    private static void applySuperJump(LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }

        AttributeInstance jump = entity.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null && !jump.hasModifier(SUPER_JUMP_ID)) {
            double gravity = entity.getAttributeValue(Attributes.GRAVITY);
            double strength = jump.getValue();
            double bonus = getJumpVelocity(getJumpHeight(strength, gravity) + CONFIG.superJumpHeight, gravity) - strength;
            jump.addOrReplacePermanentModifier(new AttributeModifier(SUPER_JUMP_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        }

        AttributeInstance safeFall = entity.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (safeFall != null && !safeFall.hasModifier(SUPER_JUMP_ID)) {
            safeFall.addOrReplacePermanentModifier(new AttributeModifier(SUPER_JUMP_ID, CONFIG.superJumpHeight, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeSuperJump(LivingEntity entity) {
        AttributeInstance jump = entity.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(SUPER_JUMP_ID);
        }

        AttributeInstance safeFall = entity.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (safeFall != null) {
            safeFall.removeModifier(SUPER_JUMP_ID);
        }
    }

    // Jump height from jump strength
    private static double getJumpHeight(double velocity, double gravity) {
        double height = 0.0D;
        for (int tick = 0; tick < 200 && velocity > 0.0D; tick++) {
            height += velocity;
            velocity = (velocity - gravity) * 0.98D;
        }

        return height;
    }

    // Jump strength for a jump height
    private static double getJumpVelocity(double height, double gravity) {
        double low = 0.0D;
        double high = 10.0D;
        for (int step = 0; step < 32; step++) {
            double middle = (low + high) * 0.5D;
            if (getJumpHeight(middle, gravity) < height) {
                low = middle;
            } else {
                high = middle;
            }
        }

        return high;
    }

    private static DamageSource attack(ManasSkillInstance instance, LivingEntity entity, int mode) {
        return ((Skill) instance.getSkill()).createSource(instance, entity, entity instanceof Player ? DamageTypes.PLAYER_ATTACK : DamageTypes.MOB_ATTACK, mode);
    }

    private static void keepAloft(LivingEntity entity) {
        entity.resetFallDistance();
        if (entity instanceof ServerPlayer player) {
            ((ServerGamePacketListenerAccessor) player.connection).tracadamia$setAboveGroundTickCount(0);
        }
    }

    private static boolean onFloor(ServerLevel level, LivingEntity entity) {
        return entity.onGround() || !level.noCollision(entity, entity.getBoundingBox().move(0.0D, -0.3D, 0.0D));
    }

    private static Vec3 floorBelow(ServerLevel level, LivingEntity entity) {
        BlockHitResult floor = level.clip(new ClipContext(entity.position().add(0.0D, 0.5D, 0.0D), entity.position().subtract(0.0D, 3.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        return floor.getType() == HitResult.Type.BLOCK ? floor.getLocation() : entity.position();
    }

    private static void land(ServerLevel level, LivingEntity entity) {
        if (!onFloor(level, entity)) {
            SOFT_LANDING.add(entity);
        }
    }

    private static void hammerDrop(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        if (isBusy(entity) || EnergyHelper.isOutOfEnergy(entity, instance, HAMMER_DROP)) {
            return;
        }

        BlockHitResult ceiling = level.clip(new ClipContext(entity.getEyePosition(), entity.getEyePosition().add(0.0D, CONFIG.hammerDropHeight, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double height = ceiling.getType() == HitResult.Type.BLOCK ? Math.max(0.0D, ceiling.getLocation().y - entity.getEyePosition().y - 0.4D) : CONFIG.hammerDropHeight;
        int rise = Math.max(2, (int) Math.ceil(height / RISE_SPEED));
        HAMMERS.put(entity, new Hammer(instance, rise, height / rise));
        if (entity instanceof ServerPlayer player) {
            SpringPayloads.motion(player, new Vec3(0.0D, height / rise, 0.0D), rise, 0);
            SpringPayloads.motion(player, Vec3.ZERO, HAMMER_HANG, rise);
            SpringPayloads.motion(player, new Vec3(0.0D, -SLAM_SPEED, 0.0D), HAMMER_SLAM, rise + HAMMER_HANG);
        }

        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.HAMMER, rise + HAMMER_HANG + HAMMER_SLAM, rise + HAMMER_HANG);
        Vec3 feet = entity.position();
        level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, feet.x, feet.y + 0.05D, feet.z, 0, 0.0D, 1.0D, 0.0D, 1.6D);
        level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.2D, feet.z, 16, 0.5D, 0.05D, 0.5D, 0.06D);
        BlockPos below = BlockPos.containing(feet.x, feet.y - 0.5D, feet.z);
        GroundBlocks.dust(level, below, level.getBlockState(below), 10);
        playSound(level, feet, SoundEvents.PISTON_EXTEND, 1.2F, 0.6F);
        playSound(level, feet, SoundEvents.SLIME_JUMP, 1.0F, 0.5F);
        playSound(level, feet, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.0F, 0.7F);
        instance.setCoolDown(CONFIG.hammerDropCooldown, HAMMER_DROP);
        instance.addMasteryPoint(entity);
    }

    private static boolean tickHammer(LivingEntity entity, Hammer hammer) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive() || entity.isRemoved()) {
            return true;
        }

        hammer.ticks++;
        keepAloft(entity);
        int slam = hammer.rise + HAMMER_HANG;
        if (!(entity instanceof Player)) {
            entity.setDeltaMovement(hammer.ticks <= hammer.rise ? new Vec3(0.0D, hammer.speed, 0.0D) : hammer.ticks <= slam ? Vec3.ZERO : new Vec3(0.0D, -SLAM_SPEED, 0.0D));
            entity.hurtMarked = true;
        }

        if (hammer.ticks <= slam) {
            if (hammer.ticks == slam - 1) {
                playSound(level, entity.position(), SoundEvents.PISTON_CONTRACT, 1.4F, 0.5F);
                playSound(level, entity.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.2F, 0.6F);
            }
            return false;
        }

        level.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + entity.getBbHeight(), entity.getZ(), 2, entity.getBbWidth() * 0.3D, 0.1D, entity.getBbWidth() * 0.3D, 0.01D);
        if (hammer.ticks > slam + 1 && (onFloor(level, entity) || entity.isInLiquid())) {
            slam(level, entity, hammer);
            return true;
        }

        if (hammer.ticks > slam + HAMMER_SLAM + 10) {
            if (entity instanceof ServerPlayer player) {
                SpringPayloads.stop(player);
            }
            SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.HAMMER, 0, 0);
            land(level, entity);
            return true;
        }
        return false;
    }

    private static void slam(ServerLevel level, LivingEntity entity, Hammer hammer) {
        ManasSkillInstance instance = hammer.instance;
        if (entity instanceof ServerPlayer player) {
            SpringPayloads.stop(player);
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        entity.resetFallDistance();

        Vec3 feet = floorBelow(level, entity);
        double radius = CONFIG.hammerDropRadius * Math.max(1.0D, entity.getScale());
        float damage = (float) (getEnergy(instance) * CONFIG.hammerDropDamage);
        DamageSource source = attack(instance, entity, HAMMER_DROP);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(radius, 2.0D, radius).expandTowards(0.0D, entity.getBbHeight(), 0.0D),
                other -> other != entity && FlameCombat.canHit(entity, other) && !MultiArms.isHoldPair(entity, other) && other.position().subtract(feet).horizontalDistance() <= radius + other.getBbWidth() * 0.5D)) {
            if (damage > 0.0F) {
                target.invulnerableTime = 0;
                target.hurt(source, damage);
            }
            Vec3 out = target.position().subtract(feet).multiply(1.0D, 0.0D, 1.0D);
            SkillHelper.knockBack(target, entity, instance, out.lengthSqr() < 1.0E-4D ? entity.getLookAngle() : out, 1.0D, 0.0D, 0.6D);
            target.hurtMarked = true;
        }

        addEnergy(entity, instance, CONFIG.hammerDropEnergy);
        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.HAMMER, 0, 0);
        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.IMPACT, 12, 0);
        SpringPayloads.wave(level, feet, new Vec3(0.0D, 1.0D, 0.0D), (float) radius, 8, SpringPayloads.WavePayload.GROUND);
        level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, feet.x, feet.y + 0.05D, feet.z, 0, 0.0D, 1.0D, 0.0D, radius / 1.5D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, feet.x, feet.y + 0.3D, feet.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        BlockPos below = BlockPos.containing(feet.x, feet.y - 0.5D, feet.z);
        GroundBlocks.dust(level, below, level.getBlockState(below), 20);
        playSound(level, feet, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.0F, 0.6F);
        playSound(level, feet, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.1F);
        playSound(level, feet, SoundEvents.PISTON_EXTEND, 1.4F, 0.5F);
        playSound(level, feet, SoundEvents.ANVIL_LAND, 0.5F, 0.6F);
        instance.addMasteryPoint(entity);
    }

    public static boolean isRebounding(@Nullable ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag != null && tag.getLong(REBOUND_TAG) >= entity.level().getGameTime();
    }

    private static void rebound(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        if (isRebounding(instance, entity) || EnergyHelper.isOutOfEnergy(entity, instance, REBOUND)) {
            return;
        }

        int ticks = Math.max(1, (int) Math.round((instance.isMastered(entity) ? CONFIG.reboundSecondsMastered : CONFIG.reboundSeconds) * 20.0D));
        instance.getOrCreateTag().putLong(REBOUND_TAG, level.getGameTime() + ticks);
        dirty(instance, entity);
        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.REBOUND, ticks, 0);
        level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY(0.5D), entity.getZ(), 14, 0.4D, 0.5D, 0.4D, 0.15D);
        playSound(level, entity.position(), SoundEvents.PISTON_CONTRACT, 1.2F, 0.7F);
        playSound(level, entity.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.2F, 0.8F);
        instance.setCoolDown(CONFIG.reboundCooldown, REBOUND);
        instance.addMasteryPoint(entity);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onReboundHit(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();
        if (!(entity.level() instanceof ServerLevel level) || event.getAmount() <= 0.0F || source.getEntity() == null && source.getDirectEntity() == null
                || source.getEntity() == entity || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        ManasSkillInstance instance = getSpringlikeLimbs(entity).orElse(null);
        if (instance == null || !isRebounding(instance, entity)) {
            return;
        }

        double gained = event.getAmount() * (instance.isMastered(entity) ? CONFIG.reboundEnergyMastered : CONFIG.reboundEnergy);
        event.setCanceled(true);
        addEnergy(entity, instance, gained);
        Vec3 from = source.getSourcePosition() != null ? source.getSourcePosition() : source.getDirectEntity() != null ? source.getDirectEntity().position() : entity.position();
        Vec3 center = entity.getBoundingBox().getCenter();
        Vec3 toward = from.subtract(center).multiply(1.0D, 0.0D, 1.0D);
        toward = toward.lengthSqr() < 1.0E-4D ? entity.getLookAngle() : toward.normalize();
        Vec3 hit = center.add(toward.scale(entity.getBbWidth() * 0.6D + 0.2D));
        level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, hit.x, hit.y, hit.z, 0, toward.x, toward.y, toward.z, 0.9D);
        level.sendParticles(ParticleTypes.CRIT, hit.x, hit.y, hit.z, 10, 0.2D, 0.3D, 0.2D, 0.2D);
        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.ABSORB, 10, 0);
        playSound(level, hit, SoundEvents.PISTON_CONTRACT, 1.0F, 0.9F + entity.getRandom().nextFloat() * 0.3F);
        playSound(level, hit, SoundEvents.SLIME_SQUISH, 0.8F, 0.6F);
        playSound(level, hit, SoundEvents.CHAIN_HIT, 1.0F, 0.7F);
        if (entity.getRandom().nextInt(3) == 0) {
            instance.addMasteryPoint(entity);
        }
    }

    private static void coilDash(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        double energy = getEnergy(instance);
        if (energy <= 0.0D) {
            fail(entity);
            return;
        }
        if (isBusy(entity) || EnergyHelper.isOutOfEnergy(entity, instance, COIL_DASH)) {
            return;
        }

        useEnergy(instance, entity, energy);
        double distance = Math.min(CONFIG.coilDashMaxDistance, CONFIG.coilDashMinDistance + energy * CONFIG.coilDashDistance);
        Vec3 aim = entity.getLookAngle().add(0.0D, CONFIG.coilDashLift, 0.0D).normalize();
        Vec3 velocity = MultiArms.getLaunchVelocity(new Vec3(aim.x, Math.max(aim.y, CONFIG.coilDashLift), aim.z), distance);
        DASHES.put(entity, new Dash(instance, velocity, entity.position()));
        launch(entity, velocity);

        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.DASH, DASH_TIMEOUT, 0);
        Vec3 direction = velocity.normalize();
        Vec3 behind = entity.position().add(0.0D, entity.getBbHeight() * 0.4D, 0.0D).subtract(direction.scale(0.6D));
        level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, behind.x, behind.y, behind.z, 0, direction.x, direction.y, direction.z, 1.5D + velocity.length() * 0.6D);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, behind.x, behind.y, behind.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.1D, entity.getZ(), 12, 0.3D, 0.05D, 0.3D, 0.05D);
        BlockPos below = BlockPos.containing(entity.getX(), entity.getY() - 0.5D, entity.getZ());
        GroundBlocks.dust(level, below, level.getBlockState(below), 10);
        playSound(level, entity.position(), SoundEvents.PISTON_EXTEND, 1.4F, 0.7F);
        playSound(level, entity.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.2F, 0.8F);
        playSound(level, entity.position(), SoundEvents.SLIME_JUMP, 0.8F, 0.6F);
        instance.setCoolDown(CONFIG.coilDashCooldown, COIL_DASH);
        instance.addMasteryPoint(entity);
    }

    private static void launch(LivingEntity entity, Vec3 velocity) {
        entity.setDeltaMovement(velocity);
        entity.resetFallDistance();
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new BruiserQuirk.LeapPayload(velocity.toVector3f()));
        } else {
            entity.setOnGround(false);
            entity.hurtMarked = true;
        }
    }

    private static boolean tickDash(LivingEntity entity, Dash dash) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive() || entity.isRemoved()) {
            return true;
        }

        dash.age++;
        keepAloft(entity);
        Vec3 now = entity.position();
        if (entity instanceof Player) {
            Vec3 moved = now.subtract(dash.last);
            dash.motion = moved.lengthSqr() > dash.motion.lengthSqr() * DASH_DRAG * DASH_DRAG ? moved : dash.motion.scale(DASH_DRAG);
        } else {
            dash.motion = entity.getDeltaMovement();
        }
        if (!entity.onGround()) {
            dash.airborne = true;
        }

        double speed = dash.motion.length() * 20.0D;
        AABB swept = entity.getBoundingBox().expandTowards(dash.last.subtract(now)).inflate(0.5D);
        Vec3 direction = dash.motion.lengthSqr() < 1.0E-6D ? entity.getLookAngle() : dash.motion.normalize();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, swept,
                other -> other != entity && FlameCombat.canHit(entity, other) && !MultiArms.isHoldPair(entity, other) && !dash.hit.contains(other.getId()))) {
            dash.hit.add(target.getId());
            target.invulnerableTime = 0;
            target.hurt(attack(dash.instance, entity, COIL_DASH), (float) (speed * CONFIG.coilDashDamage));
            SkillHelper.knockBack(target, entity, dash.instance, direction, 1.0D + speed / 40.0D, 0.0D, 0.4D);
            target.hurtMarked = true;
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.3D, 0.4D, 0.3D, 0.4D);
            level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, at.x, at.y, at.z, 0, direction.x, direction.y, direction.z, 1.4D);
            playSound(level, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.4F, 0.6F);
            playSound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.5F);
        }

        if (speed > 8.0D) {
            level.sendParticles(ParticleTypes.CLOUD, now.x, now.y + 0.15D, now.z, 2, 0.15D, 0.05D, 0.15D, 0.01D);
            if (dash.age % 3 == 0) {
                Vec3 ring = now.add(0.0D, entity.getBbHeight() * 0.45D, 0.0D);
                level.sendParticles(ImpactRecoilQuirk.IMPACT_SHOCKWAVE, ring.x, ring.y, ring.z, 0, direction.x, direction.y, direction.z, 0.9D);
            }
        }

        dash.last = now;
        if (dash.age > DASH_TIMEOUT || dash.airborne && entity.onGround() && dash.age > 2 || dash.age > 3 && dash.motion.length() < DASH_END_SPEED) {
            SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.DASH, 0, 0);
            return true;
        }
        return false;
    }

    private static void springCannon(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        double energy = getEnergy(instance);
        if (energy <= 0.0D) {
            fail(entity);
            return;
        }
        if (isBusy(entity) || EnergyHelper.isOutOfEnergy(entity, instance, SPRING_CANNON)) {
            return;
        }

        useEnergy(instance, entity, energy);
        double size = instance.isMastered(entity) ? CONFIG.springCannonSizeMastered : CONFIG.springCannonSize;
        CANNONS.put(entity, new Cannon(instance, energy, size));
        SpringPayloads.action(level, entity, SpringPayloads.ActionPayload.CANNON, CANNON_WINDUP + 12, CANNON_WINDUP);
        playSound(level, entity.position(), SoundEvents.PISTON_CONTRACT, 1.4F, 0.5F);
        playSound(level, entity.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.4F, 0.6F);
        instance.setCoolDown(CONFIG.springCannonCooldown, SPRING_CANNON);
        instance.addMasteryPoint(entity);
    }

    private static boolean tickCannon(LivingEntity entity, Cannon cannon) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive() || entity.isRemoved()) {
            return true;
        }

        cannon.age++;
        if (cannon.age < CANNON_WINDUP) {
            Vec3 hand = FlameCombat.hand(entity, 1.0F);
            level.sendParticles(ParticleTypes.CRIT, hand.x, hand.y, hand.z, 3, 0.3D, 0.3D, 0.3D, 0.05D);
            return false;
        }

        if (cannon.age == CANNON_WINDUP) {
            cannon.direction = entity.getLookAngle();
            cannon.right = FlameCombat.side(cannon.direction);
            cannon.up = cannon.right.cross(cannon.direction).normalize();
            cannon.origin = FlameCombat.hand(entity, 1.0F);
            entity.swing(InteractionHand.MAIN_HAND, true);
            SpringPayloads.wave(level, cannon.origin, cannon.direction, (float) cannon.size, CANNON_SPREAD, SpringPayloads.WavePayload.CANNON);
            playSound(level, cannon.origin, SoundEvents.PISTON_EXTEND, 2.0F, 0.5F);
            playSound(level, cannon.origin, SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
            playSound(level, cannon.origin, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.0F, 0.5F);
            playSound(level, cannon.origin, SoundEvents.MACE_SMASH_AIR, 1.6F, 0.6F);
        }

        double front = cannon.size * Math.min(1.0D, (double) (cannon.age - CANNON_WINDUP + 1) / CANNON_SPREAD);
        float damage = (float) (cannon.energy * CONFIG.springCannonDamage);
        Vec3 end = cannon.origin.add(cannon.direction.scale(front));
        AABB area = new AABB(cannon.origin, end).inflate(cannon.size * 0.5D + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                other -> other != entity && FlameCombat.canHit(entity, other) && !MultiArms.isHoldPair(entity, other) && !cannon.hit.contains(other.getId()))) {
            Vec3 relative = target.getBoundingBox().getCenter().subtract(cannon.origin);
            double along = relative.dot(cannon.direction);
            double half = target.getBbWidth() * 0.5D;
            double width = Math.max(3.0D, cannon.size * (0.2D + 0.8D * Math.min(1.0D, Math.max(0.0D, along) / cannon.size)));
            if (along < -half || along > front + half || Math.abs(relative.dot(cannon.right)) > width * 0.5D + half
                    || Math.abs(relative.dot(cannon.up)) > width * 0.25D + target.getBbHeight() * 0.5D) {
                continue;
            }
            cannon.hit.add(target.getId());
            target.invulnerableTime = 0;
            target.hurt(attack(cannon.instance, entity, SPRING_CANNON), damage);
            SkillHelper.knockBack(target, entity, cannon.instance, cannon.direction, 1.5D + cannon.energy / 50.0D, 0.0D, 0.5D);
            target.hurtMarked = true;
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.3D, 0.4D, 0.3D, 0.4D);
        }
        return cannon.age >= CANNON_WINDUP + CANNON_SPREAD;
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && (HAMMERS.containsKey(entity) || DASHES.containsKey(entity) || SOFT_LANDING.remove(entity))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!HAMMERS.isEmpty()) {
            HAMMERS.entrySet().removeIf(entry -> tickHammer(entry.getKey(), entry.getValue()));
        }
        if (!DASHES.isEmpty()) {
            DASHES.entrySet().removeIf(entry -> tickDash(entry.getKey(), entry.getValue()));
        }
        if (!CANNONS.isEmpty()) {
            CANNONS.entrySet().removeIf(entry -> tickCannon(entry.getKey(), entry.getValue()));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        HAMMERS.clear();
        DASHES.clear();
        CANNONS.clear();
        SOFT_LANDING.clear();
    }

    private static void playSound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void playSpring(LivingEntity entity, SoundEvent sound) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private static void message(LivingEntity entity, String key, ChatFormatting color) {
        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable(key).withStyle(color), true);
        }
    }

    private static void fail(LivingEntity entity) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), TensuraSoundEvents.GENERIC_CAST_FAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        message(entity, "tracadamia.skill.springlike_limbs.not_enough_energy", ChatFormatting.RED);
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class SpringPayloads {

        private static final List<ActionPayload> CLIENT_ACTIONS = new ArrayList<>();
        private static final List<WavePayload> CLIENT_WAVES = new ArrayList<>();
        private static final List<MotionPayload> CLIENT_MOTIONS = new ArrayList<>();

        private SpringPayloads() {
        }

        public static List<ActionPayload> getClientActions() {
            return CLIENT_ACTIONS;
        }

        public static List<WavePayload> getClientWaves() {
            return CLIENT_WAVES;
        }

        public static List<MotionPayload> getClientMotions() {
            return CLIENT_MOTIONS;
        }

        static void action(ServerLevel level, LivingEntity user, int action, int ticks, int data) {
            ActionPayload payload = new ActionPayload(user.getId(), action, ticks, data);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(user) <= VISUAL_RANGE * VISUAL_RANGE) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        static void wave(ServerLevel level, Vec3 origin, Vec3 direction, float size, int ticks, int kind) {
            WavePayload payload = new WavePayload(kind, origin, direction, size, ticks, level.getRandom().nextInt());
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(origin) <= (VISUAL_RANGE + size) * (VISUAL_RANGE + size)) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        static void motion(ServerPlayer player, Vec3 velocity, int ticks, int delay) {
            PacketDistributor.sendToPlayer(player, new MotionPayload(velocity, ticks, delay));
        }

        static void stop(ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new MotionPayload(Vec3.ZERO, -1, 0));
        }

        public record ActionPayload(int userId, int action, int ticks, int data) implements CustomPacketPayload {
            public static final int PUNCH = 1;
            public static final int HAMMER = 2;
            public static final int IMPACT = 3;
            public static final int REBOUND = 4;
            public static final int ABSORB = 5;
            public static final int DASH = 6;
            public static final int CANNON = 7;
            public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spring_action"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.action());
                buf.writeVarInt(payload.ticks());
                buf.writeVarInt(payload.data());
            }, buf -> new ActionPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record WavePayload(int kind, Vec3 origin, Vec3 direction, float size, int ticks, int seed) implements CustomPacketPayload {
            public static final int CANNON = 1;
            public static final int GROUND = 2;
            public static final Type<WavePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spring_wave"));
            public static final StreamCodec<RegistryFriendlyByteBuf, WavePayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.kind());
                buf.writeVec3(payload.origin());
                buf.writeVec3(payload.direction());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.ticks());
                buf.writeInt(payload.seed());
            }, buf -> new WavePayload(buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt(), buf.readInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record MotionPayload(Vec3 velocity, int ticks, int delay) implements CustomPacketPayload {
            public static final Type<MotionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spring_motion"));
            public static final StreamCodec<RegistryFriendlyByteBuf, MotionPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.velocity());
                buf.writeVarInt(payload.ticks());
                buf.writeVarInt(payload.delay());
            }, buf -> new MotionPayload(buf.readVec3(), buf.readVarInt(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_ACTIONS.add(payload)));
            registrar.playToClient(WavePayload.TYPE, WavePayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_WAVES.add(payload)));
            registrar.playToClient(MotionPayload.TYPE, MotionPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_MOTIONS.add(payload)));
        }

    }

}

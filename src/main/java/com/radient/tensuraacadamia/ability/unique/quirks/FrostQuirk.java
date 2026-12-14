package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameHeat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameMoves;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlamePayloads;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.GlacierEntity;
import com.radient.tensuraacadamia.entity.IcicleEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.DamageReduction;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.effect.template.TensuraMobEffect;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import io.github.manasmods.tensura.registry.skill.ResistanceSkills;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class FrostQuirk extends Skill {

    private static final QuirkSkillsConfig.Frost CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Frost;

    static final int ICICLE_VOLLEY = 0;
    static final int FROSTLINE = 1;
    public static final int FREEZE = 2;
    static final int IMPALE = 3;
    static final int GLACIER = 4;
    static final int FROST_ARMOR = 5;
    static final int MODES = 6;

    public static final String ARMOR_TAG = "FrostArmor";
    public static final String COLD_TAG = "Cold";
    public static final String CHILLED_TAG = "Chilled";
    private static final String USED_TAG = "ColdUsed";
    private static final String SHOWN_TAG = "ColdShown";
    public static final double MAX_COLD = 100.0D;
    private static final int SYNC_STEP = 3;
    private static final int LEND_SECONDS = 10;
    private static final int CHILLED_FREEZE = 60;
    private static final int VOLLEY_GAP = 3;
    private static final int CRYO_RISE = 12;
    public static final int IMPALE_RISE = 3;
    private static final double IMPALE_TILT = Math.toRadians(38.0D);
    public static final double LINE_STEP = 1.0D;
    public static final int LINE_LINGER = 30;
    private static final double VISUAL_RANGE = 128.0D;

    private static final ResourceLocation COLD_BOOST = ResourceLocation.fromNamespaceAndPath("tensura", "cold_boost");
    private static final ResourceLocation BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_cold_boost");
    private static final ResourceLocation CHILLED_SPEED = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_chilled_speed");
    private static final ResourceLocation CHILLED_ATTACK = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_chilled_attack");
    private static final ResourceLocation FROZEN_GRAVITY = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_frozen_gravity");
    private static final ResourceLocation ARMOR = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_armor");


    public FrostQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/frost.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case ICICLE_VOLLEY -> entity.isShiftKeyDown() ? CONFIG.cryoAuraCost : CONFIG.volleyAuraCost;
            case FROSTLINE -> CONFIG.frostlineAuraCost;
            case FREEZE -> CONFIG.freezeAuraCost;
            case IMPALE -> CONFIG.impaleAuraCost;
            case GLACIER -> CONFIG.glacierAuraCost;
            case FROST_ARMOR -> CONFIG.armorAuraCost;
            default -> 0.0D;
        };
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return MODES;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        for (int step = 1; step <= MODES; step++) {
            int next = Math.floorMod(mode + (reverse ? -step : step), MODES);
            if (isModeAvailable(instance, next)) {
                return next;
            }
        }
        return mode;
    }

    static boolean isModeAvailable(ManasSkillInstance instance, int mode) {
        return mode < MODES && (mode != FROST_ARMOR || FlameCombat.hasMasteryShare(instance, 1.0D));
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case ICICLE_VOLLEY -> "frost.icicle_volley";
            case FROSTLINE -> "frost.frostline";
            case FREEZE -> "frost.freeze";
            case IMPALE -> "frost.impale";
            case GLACIER -> "frost.glacier";
            case FROST_ARMOR -> "frost.frost_armor";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getFrost(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.FROST.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static boolean isArmored(LivingEntity entity) {
        CompoundTag tag = getFrost(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag != null && tag.getBoolean(ARMOR_TAG);
    }

    public static boolean isToggled(LivingEntity entity) {
        return getFrost(entity).filter(ManasSkillInstance::isToggled).isPresent();
    }

    private static double sizeFor(LivingEntity entity) {
        return isArmored(entity) ? CONFIG.armorSizeMultiplier : 1.0D;
    }

    private static TensuraSkill skill(ManasSkillInstance instance) {
        return (TensuraSkill) instance.getSkill();
    }

    private static MobEffectInstance chill() {
        return new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.CHILL), CONFIG.chillSeconds * 20, Math.max(0, CONFIG.chillLevel - 1), true, false, true);
    }

    private static Vec3 flat(Vec3 look, float yaw) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, yaw) : flat.normalize();
    }

    public static boolean iceHit(LivingEntity user, ManasSkillInstance instance, int mode, LivingEntity target, float damage, boolean chill) {
        DamageSource source = skill(instance).createSource(instance, user, TensuraDamageTypes.ICE_ELEMENTAL, mode);
        target.invulnerableTime = 0;
        boolean hit = target.hurt(source, damage);
        if (hit && chill) {
            TensuraMobEffect.addEffect(target, chill(), user, instance.getSkill(), mode);
        }
        return hit;
    }

    public static void sound(Level level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        FlameCombat.sound(level, at, sound, volume, pitch);
    }

    static void effect(ServerLevel level, Vec3 at, int kind, int userId, Vec3 direction, float size, float length, int ticks) {
        FrostPayloads.EffectPayload payload = new FrostPayloads.EffectPayload(kind, userId, at, direction, size, length, ticks, level.getRandom().nextInt());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) <= VISUAL_RANGE * VISUAL_RANGE) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public static void shatter(ServerLevel level, Vec3 at, float size) {
        effect(level, at, FrostPayloads.EffectPayload.SHATTER, -1, Vec3.ZERO, size, 0.0F, 0);
    }

    public static void frostPatch(ServerLevel level, Vec3 at, float radius, int ticks) {
        effect(level, at, FrostPayloads.EffectPayload.FROST, -1, Vec3.ZERO, radius, 0.0F, ticks);
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!isModeAvailable(instance, mode)) {
            return;
        }

        switch (mode) {
            case ICICLE_VOLLEY -> {
                if (entity.isShiftKeyDown()) {
                    cryoArm(level, instance, entity);
                } else {
                    volley(level, instance, entity);
                }
            }
            case FROSTLINE -> frostline(level, instance, entity);
            case FREEZE -> freeze(level, instance, entity);
            case IMPALE -> impale(level, instance, entity);
            case GLACIER -> glacier(level, instance, entity);
            case FROST_ARMOR -> armor(level, instance, entity);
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
            sound(level, entity.position(), TensuraSoundEvents.CAST_ICE.get(), 1.0F, 1.3F);
            sound(level, entity.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.8F);
            level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), entity.getX(), entity.getY(0.5D), entity.getZ(), 20, 0.5D, 0.6D, 0.5D, 0.03D);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateBoost(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            sound(level, entity.position(), SoundEvents.POWDER_SNOW_BREAK, 1.0F, 0.8F);
        }
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (!instance.isTemporarySkill()) {
            lendColdResistance(entity);
        }
        if (!(entity instanceof ServerPlayer)) {
            tickCold(instance, entity, 100);
            updateBoost(instance, entity);
            if (isArmored(entity)) {
                addCold(instance, entity, CONFIG.armorCold * 5.0D);
            }
        }
    }

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        if (instance.getMastery() >= 0.0D && !instance.isTemporarySkill()) {
            lendColdResistance(entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        CompoundTag tag = instance.getOrCreateTag();
        tag.putBoolean(ARMOR_TAG, false);
        tag.putBoolean(CHILLED_TAG, false);
        coldBoost().ifPresent(boost -> AdditiveBoost.apply(entity, boost, BOOST, 0.0D));
        Modifiers.set(entity, Attributes.MOVEMENT_SPEED, CHILLED_SPEED, 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        Modifiers.set(entity, Attributes.ATTACK_SPEED, CHILLED_ATTACK, 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        Modifiers.set(entity, Attributes.ARMOR, ARMOR, 0.0D, AttributeModifier.Operation.ADD_VALUE);
        SkillStorage skills = SkillAPI.getSkillsFrom(entity);
        if (skills.getSkill(ResistanceSkills.COLD_RESISTANCE.get()).filter(ManasSkillInstance::isTemporarySkill).isPresent()) {
            skills.forgetSkill(ResistanceSkills.COLD_RESISTANCE.get());
        }
        VOLLEYS.remove(entity);
        LINES.removeIf(line -> line.user == entity);
        CREEPS.removeIf(creep -> creep.user == entity);
        GLACIERS.removeIf(glacier -> glacier.user == entity);
        IMPALED.entrySet().removeIf(entry -> {
            if (entry.getValue().user != entity) {
                return false;
            }
            unpin(entry.getKey());
            return true;
        });
    }

    static void lendColdResistance(LivingEntity entity) {
        TensuraSkill resist = ResistanceSkills.COLD_RESISTANCE.get();
        SkillStorage skills = SkillAPI.getSkillsFrom(entity);
        ManasSkillInstance owned = skills.getSkill(resist).orElse(null);
        if (owned == null) {
            TensuraSkillInstance lent = resist.createLearningInstance(entity);
            lent.setMastery(0.0D);
            lent.setRemoveTime(LEND_SECONDS);
            if (SkillHelper.learnSkill(entity, lent, LEND_SECONDS)) {
                skills.getSkill(resist).filter(learned -> !learned.isToggled()).ifPresent(learned -> {
                    learned.setToggled(true);
                    learned.onToggleOn(entity);
                    skills.markDirty();
                });
            }
        } else if (owned.isTemporarySkill() && owned.getRemoveTime() < LEND_SECONDS) {
            owned.setRemoveTime(LEND_SECONDS);
            skills.markDirty();
        }
    }

    static Optional<Holder.Reference<Attribute>> coldBoost() {
        return BuiltInRegistries.ATTRIBUTE.getHolder(COLD_BOOST);
    }

    private static void updateBoost(ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance.getTag();
        boolean armored = tag != null && tag.getBoolean(ARMOR_TAG);
        double added = (instance.isToggled() ? CONFIG.coldBoost : 0.0D) + (armored ? CONFIG.armorColdBoost : 0.0D);
        coldBoost().ifPresent(boost -> AdditiveBoost.apply(entity, boost, BOOST, added));
        Modifiers.set(entity, Attributes.ARMOR, ARMOR, armored ? CONFIG.armorBonus : 0.0D, AttributeModifier.Operation.ADD_VALUE);
    }

    public static double getCold(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(COLD_TAG);
    }

    public static boolean isChilled(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag != null && tag.getBoolean(CHILLED_TAG);
    }

    public static void warmFromFlame(LivingEntity entity, double heat) {
        if (heat <= 0.0D || entity.level().isClientSide) {
            return;
        }
        getFrost(entity).ifPresent(instance -> {
            CompoundTag tag = instance.getOrCreateTag();
            double cold = tag.getDouble(COLD_TAG);
            if (cold > 0.0D) {
                tag.putDouble(COLD_TAG, Math.max(0.0D, cold - heat * CONFIG.flameColdReduction));
                syncCold(instance, entity, false);
            }
        });
    }

    private static void addCold(ManasSkillInstance instance, LivingEntity entity, double amount) {
        if (amount <= 0.0D || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        EndeavorHellflameQuirk.coolFromFrost(entity, amount);
        BlueflameQuirk.coolFromFrost(entity, amount);

        CompoundTag tag = instance.getOrCreateTag();
        double cold = Math.min(MAX_COLD, tag.getDouble(COLD_TAG) + amount);
        tag.putDouble(COLD_TAG, cold);
        tag.putLong(USED_TAG, level.getGameTime());
        if (cold >= MAX_COLD && !tag.getBoolean(CHILLED_TAG)) {
            tag.putBoolean(CHILLED_TAG, true);
            sound(level, entity.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 0.8F);
            sound(level, entity.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.6F);
            shatter(level, entity.position().add(0.0D, entity.getBbHeight() * 0.6D, 0.0D), 1.0F);
            level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), entity.getX(), entity.getY(0.5D), entity.getZ(), 30, 0.5D, 0.7D, 0.5D, 0.05D);
            syncCold(instance, entity, true);
            return;
        }
        syncCold(instance, entity, false);
    }

    private static void tickCold(ManasSkillInstance instance, LivingEntity entity, int ticks) {
        CompoundTag tag = instance.getOrCreateTag();
        double cold = tag.getDouble(COLD_TAG);
        if (cold > 0.0D && entity.level().getGameTime() - tag.getLong(USED_TAG) > CONFIG.thawSeconds * 20L) {
            cold = Math.max(0.0D, cold - CONFIG.coldLoss * ticks / 20.0D);
            tag.putDouble(COLD_TAG, cold);
        }
        boolean chilled = tag.getBoolean(CHILLED_TAG);
        if (chilled && cold <= CONFIG.chillRecoverCold) {
            chilled = false;
            tag.putBoolean(CHILLED_TAG, false);
            sound(entity.level(), entity.position(), SoundEvents.FIRE_EXTINGUISH, 0.5F, 1.6F);
            syncCold(instance, entity, true);
        } else {
            syncCold(instance, entity, false);
        }

        Modifiers.set(entity, Attributes.MOVEMENT_SPEED, CHILLED_SPEED, chilled ? CONFIG.chillMovePercent - 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        Modifiers.set(entity, Attributes.ATTACK_SPEED, CHILLED_ATTACK, chilled ? CONFIG.chillAttackPercent - 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (chilled && entity.getTicksFrozen() < CHILLED_FREEZE) {
            entity.setTicksFrozen(CHILLED_FREEZE);
        }
    }

    private static void syncCold(ManasSkillInstance instance, LivingEntity entity, boolean force) {
        CompoundTag tag = instance.getOrCreateTag();
        int shown = (int) Math.floor(tag.getDouble(COLD_TAG) / SYNC_STEP);
        if (force || shown != tag.getInt(SHOWN_TAG)) {
            tag.putInt(SHOWN_TAG, shown);
            FlameCombat.dirty(instance, entity);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ManasSkillInstance instance = getFrost(player).orElse(null);
        if (instance == null) {
            return;
        }

        tickCold(instance, player, 1);
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (player.tickCount % 10 == 0) {
            updateBoost(instance, player);
        }
        if (instance.isToggled() && player.tickCount % 2 == 0) {
            frostWalk(player.serverLevel(), instance, player, CONFIG.walkerRadius);
        }
        if (instance.getOrCreateTag().getBoolean(ARMOR_TAG)) {
            footstep(player);
            if (player.tickCount % 20 == 0) {
                addCold(instance, player, CONFIG.armorCold);
            }
            if (player.tickCount % 40 == 0) {
                instance.addMasteryPoint(player);
            }
        }
    }

    private static final Map<LivingEntity, Vec3> FOOTSTEPS = new WeakHashMap<>();
    private static final double FOOTSTEP_SPACING = 1.1D;

    private static void footstep(ServerPlayer player) {
        if (!player.onGround() || player.isInWater() || player.isSpectator()) {
            return;
        }
        Vec3 feet = player.position();
        Vec3 last = FOOTSTEPS.get(player);
        if (last != null && last.distanceToSqr(feet) < FOOTSTEP_SPACING * FOOTSTEP_SPACING) {
            return;
        }
        FOOTSTEPS.put(player, feet);
        if (last != null) {
            frostPatch(player.serverLevel(), feet, 1.2F, 50);
        }
    }

    static void frostWalk(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, double reach) {
        if (!entity.onGround() || entity.isInWater() || !TensuraGameRules.canSkillGrief(level)) {
            return;
        }

        BlockState ice = Blocks.FROSTED_ICE.defaultBlockState();
        int radius = (int) Math.ceil(reach);
        BlockPos feet = entity.blockPosition();
        int frozen = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-radius, -1, -radius), feet.offset(radius, -1, radius))) {
            if (pos.distToCenterSqr(entity.getX(), pos.getY() + 0.5D, entity.getZ()) > reach * reach) {
                continue;
            }
            BlockPos above = pos.above();
            if (!level.getBlockState(above).isAir() || !level.getBlockState(pos).is(Blocks.WATER) || !level.getFluidState(pos).isSource()
                    || !ice.canSurvive(level, pos) || !level.isUnobstructed(ice, pos, CollisionContext.empty())) {
                continue;
            }
            if (TensuraSkillEvents.SKILL_GRIEF_PRE.invoker().grief(instance, level, entity, pos.getX(), pos.getY(), pos.getZ()).isFalse()) {
                continue;
            }
            level.setBlockAndUpdate(pos, ice);
            level.scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(entity.getRandom(), 60, 120));
            TensuraSkillEvents.SKILL_GRIEF_POS.invoker().grief(instance, level, entity, pos.getX(), pos.getY(), pos.getZ());
            if (frozen++ % 3 == 0) {
                level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 2, 0.3D, 0.05D, 0.3D, 0.01D);
            }
        }
        if (frozen > 0 && entity.tickCount % 6 == 0) {
            sound(level, entity.position(), SoundEvents.POWDER_SNOW_STEP, 0.6F, 1.4F);
        }
    }

    private static final class Volley {
        private final ManasSkillInstance instance;
        private int fired;
        private int ticks;

        private Volley(ManasSkillInstance instance) {
            this.instance = instance;
        }
    }

    private static final Map<LivingEntity, Volley> VOLLEYS = new WeakHashMap<>();

    private static void volley(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (VOLLEYS.containsKey(user) || EnergyHelper.isOutOfEnergy(user, instance, ICICLE_VOLLEY)) {
            return;
        }

        VOLLEYS.put(user, new Volley(instance));
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.VOLLEY, CONFIG.volleyIcicles * VOLLEY_GAP + 8);
        sound(level, user.position(), TensuraSoundEvents.CAST_ICE.get(), 1.0F, 1.2F);
        sound(level, user.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.4F);
        addCold(instance, user, CONFIG.volleyCold);
        instance.setCoolDown(CONFIG.volleyCooldown, ICICLE_VOLLEY);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static void tickVolleys() {
        Iterator<Map.Entry<LivingEntity, Volley>> iterator = VOLLEYS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<LivingEntity, Volley> entry = iterator.next();
            LivingEntity user = entry.getKey();
            Volley volley = entry.getValue();
            if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
                iterator.remove();
                continue;
            }
            if (volley.ticks++ % VOLLEY_GAP != 0) {
                continue;
            }

            int icicles = Math.max(1, CONFIG.volleyIcicles);
            float spread = icicles == 1 ? 0.0F : Mth.lerp((float) volley.fired / (icicles - 1), -2.5F, 2.5F);
            float yaw = user.getYRot() + spread + (user.getRandom().nextFloat() - 0.5F) * 1.5F;
            float pitch = user.getXRot() + (user.getRandom().nextFloat() - 0.5F) * 1.5F;
            Vec3 direction = Vec3.directionFromRotation(pitch, yaw);
            Vec3 hand = FlameCombat.hand(user, 1.0F);
            float size = (float) (0.55D * sizeFor(user));
            IcicleEntity icicle = IcicleEntity.create(level, user, volley.instance, ICICLE_VOLLEY, (float) CONFIG.volleyDamage, true, size);
            icicle.setPos(hand.x, hand.y - icicle.getBbHeight() * 0.5D, hand.z);
            icicle.launch(direction.scale(CONFIG.volleySpeed / 20.0D));
            level.addFreshEntity(icicle);
            effect(level, hand, FrostPayloads.EffectPayload.MUZZLE, user.getId(), direction, size, 0.0F, 0);
            sound(level, hand, SoundEvents.AMETHYST_CLUSTER_PLACE, 0.9F, 1.4F + user.getRandom().nextFloat() * 0.3F);
            sound(level, hand, SoundEvents.SNOW_GOLEM_SHOOT, 0.8F, 0.7F);
            if (++volley.fired >= icicles) {
                iterator.remove();
            }
        }
    }

    private static void cryoArm(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, ICICLE_VOLLEY)) {
            return;
        }

        LivingEntity target = FlameCombat.aimed(user, CONFIG.cryoRange);
        int spikes = Math.max(1, FlameCombat.isMastered(instance, user) ? CONFIG.cryoSpikesMastered : CONFIG.cryoSpikes);
        float size = (float) (0.8D * sizeFor(user));
        Vec3 forward = flat(user.getViewVector(1.0F), user.getYRot());
        Vec3 right = FlameCombat.side(forward);
        Vec3 touch = user.position().add(forward.scale(user.getBbWidth() * 0.5D + 0.6D));
        for (int i = 0; i < spikes; i++) {
            double across = spikes == 1 ? 0.0D : (i / (double) (spikes - 1) - 0.5D) * Math.min(5.0D, spikes * 0.9D);
            Vec3 spot = user.position().add(forward.scale(1.6D - Math.abs(across) * 0.3D)).add(right.scale(across));
            Vec3 ground = FlameMoves.findGround(level, spot.x, user.getY(), spot.z);
            Vec3 at = ground != null && Math.abs(ground.y - user.getY()) < 2.0D ? ground : new Vec3(spot.x, user.getY(), spot.z);
            IcicleEntity icicle = IcicleEntity.create(level, user, instance, ICICLE_VOLLEY, (float) CONFIG.cryoDamage, false, size);
            icicle.setPos(at.x, at.y - size, at.z);
            icicle.rise(at, CRYO_RISE + i * 2, 1.2D + size, target, 2.4D);
            level.addFreshEntity(icicle);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.1D, at.z, 10, 0.3D, 0.1D, 0.3D, 0.1D);
        }

        frostPatch(level, touch, (float) (2.2D + spikes * 0.25D), CRYO_RISE + spikes * 2 + 40);
        user.swing(InteractionHand.MAIN_HAND, true);
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.CRYO, CRYO_RISE + 8);
        sound(level, touch, TensuraSoundEvents.CAST_ICE.get(), 1.4F, 0.8F);
        sound(level, touch, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.5F, 0.6F);
        sound(level, touch, SoundEvents.GLASS_PLACE, 1.2F, 0.5F);
        addCold(instance, user, CONFIG.cryoCold);
        instance.setCoolDown(CONFIG.cryoCooldown, ICICLE_VOLLEY);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static final class Line {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final Vec3 origin;
        private final Vec3 forward;
        private final int count;
        private final float size;
        private final Set<Integer> hit = new HashSet<>();
        private double y;
        private int placed;
        private int ticks;
        private boolean ended;

        private Line(LivingEntity user, ManasSkillInstance instance, Vec3 origin, Vec3 forward, int count, float size) {
            this.user = user;
            this.instance = instance;
            this.origin = origin;
            this.forward = forward;
            this.count = count;
            this.size = size;
            this.y = origin.y;
        }
    }

    private static final List<Line> LINES = new ArrayList<>();

    private static void frostline(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, FROSTLINE)) {
            return;
        }

        Vec3 forward = flat(user.getViewVector(1.0F), user.getYRot());
        Vec3 start = user.position().add(forward.scale(user.getBbWidth() * 0.5D + 0.8D));
        Vec3 ground = FlameMoves.findGround(level, start.x, user.getY(), start.z);
        Vec3 origin = ground != null && Math.abs(ground.y - user.getY()) < 2.0D ? ground : new Vec3(start.x, user.getY(), start.z);
        int count = Math.max(1, (int) Math.ceil(CONFIG.frostlineRange / LINE_STEP));
        float size = (float) (CONFIG.frostlineSize * sizeFor(user));
        LINES.add(new Line(user, instance, origin, forward, count, size));
        effect(level, origin, FrostPayloads.EffectPayload.LINE, user.getId(), forward, size, count, count / 2 + LINE_LINGER);
        user.swing(InteractionHand.MAIN_HAND, true);
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.FROSTLINE, 12);
        sound(level, user.position(), TensuraSoundEvents.CAST_ICE.get(), 1.4F, 1.0F);
        sound(level, user.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.6F);
        addCold(instance, user, CONFIG.frostlineCold);
        instance.setCoolDown(CONFIG.frostlineCooldown, FROSTLINE);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static boolean tickLine(Line line) {
        LivingEntity user = line.user;
        if (!(user.level() instanceof ServerLevel level) || user.isRemoved()) {
            return true;
        }

        line.ticks++;
        for (int i = 0; i < 2 && line.placed < line.count && !line.ended; i++) {
            Vec3 at = line.origin.add(line.forward.scale(line.placed * LINE_STEP));
            Vec3 ground = FlameMoves.findGround(level, at.x, line.y, at.z);
            if (ground == null || Math.abs(ground.y - line.y) > 3.0D) {
                line.ended = true;
                break;
            }
            line.y = ground.y;
            line.placed++;
            double reach = line.size * 0.9D;
            AABB area = new AABB(ground.x - reach - 1.0D, ground.y - 0.5D, ground.z - reach - 1.0D, ground.x + reach + 1.0D, ground.y + line.size * 2.6D, ground.z + reach + 1.0D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> FlameCombat.canHit(user, other) && !line.hit.contains(other.getId()))) {
                Vec3 offset = target.position().subtract(ground);
                if (offset.horizontalDistance() > reach + target.getBbWidth() * 0.5D) {
                    continue;
                }
                line.hit.add(target.getId());
                iceHit(user, line.instance, FROSTLINE, target, (float) CONFIG.frostlineDamage, true);
                target.setDeltaMovement(target.getDeltaMovement().add(line.forward.scale(0.2D)).add(0.0D, 0.35D, 0.0D));
                target.hurtMarked = true;
                shatter(level, target.getBoundingBox().getCenter(), 0.8F);
            }
            if (line.placed % 2 == 0) {
                sound(level, ground, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.2F, 0.6F + user.getRandom().nextFloat() * 0.3F);
                sound(level, ground, SoundEvents.GLASS_PLACE, 0.8F, 0.5F);
            }
        }
        if (line.ticks == line.count / 2 + LINE_LINGER - 6) {
            Vec3 middle = line.origin.add(line.forward.scale(line.placed * LINE_STEP * 0.5D));
            sound(level, middle, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6F, 0.6F);
            sound(level, middle, SoundEvents.GLASS_BREAK, 1.2F, 0.7F);
        }
        return line.ticks > line.count / 2 + LINE_LINGER;
    }

    public record GlacierShape(double range, double width, double height) {
        public double widthAt(double along) {
            double share = Mth.clamp(along / this.range, 0.0D, 1.0D);
            return Math.max(2.0D, this.width * (0.2D + 0.8D * share));
        }

        public double heightAt(double along) {
            double share = Mth.clamp(along / this.range, 0.0D, 1.0D);
            return this.height * (0.3D + 0.7D * Math.sqrt(share));
        }
    }

    private static final class Glacier {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final Vec3 origin;
        private final Vec3 forward;
        private final Vec3 right;
        private final GlacierShape shape;
        private final int spread;
        private final int life;
        private final AABB area;
        private final Set<Integer> hit = new HashSet<>();
        private int ticks;

        private Glacier(LivingEntity user, ManasSkillInstance instance, Vec3 origin, Vec3 forward, GlacierShape shape, int spread, int life) {
            this.user = user;
            this.instance = instance;
            this.origin = origin;
            this.forward = forward;
            this.right = FlameCombat.side(forward);
            this.shape = shape;
            this.spread = spread;
            this.life = life;
            Vec3 end = origin.add(forward.scale(shape.range()));
            double half = shape.width() * 0.5D + 2.0D;
            this.area = new AABB(origin, end).inflate(half, 0.0D, half).expandTowards(0.0D, shape.height() + 2.0D, 0.0D).expandTowards(0.0D, -3.0D, 0.0D);
        }
    }

    private static final List<Glacier> GLACIERS = new ArrayList<>();

    private static void glacier(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, GLACIER)) {
            return;
        }

        boolean armored = isArmored(user);
        double range = (armored ? CONFIG.glacierArmorRange : CONFIG.glacierRange) * HeavyPayloadQuirk.getGlacierMultiplier(user);
        double scale = range / Math.max(1.0D, CONFIG.glacierRange);
        GlacierShape shape = new GlacierShape(range, CONFIG.glacierWidth * scale, CONFIG.glacierHeight * scale);
        Vec3 forward = flat(user.getViewVector(1.0F), user.getYRot());
        Vec3 start = user.position().add(forward.scale(user.getBbWidth() * 0.5D + 0.5D));
        Vec3 ground = FlameMoves.findGround(level, start.x, user.getY(), start.z);
        Vec3 origin = ground != null && Math.abs(ground.y - user.getY()) < 2.0D ? ground : new Vec3(start.x, user.getY(), start.z);
        int spread = Math.max(4, (int) Math.ceil(range / Math.max(1.0D, CONFIG.glacierSpeed / 20.0D)));
        int life = spread + Math.max(20, (int) Math.round(CONFIG.glacierSeconds * 20.0D));
        GLACIERS.add(new Glacier(user, instance, origin, forward, shape, spread, life));

        FrostPayloads.GlacierPayload payload = new FrostPayloads.GlacierPayload(user.getId(), origin, forward, (float) range, (float) shape.width(), (float) shape.height(), spread, life, level.getRandom().nextInt());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(origin) <= (VISUAL_RANGE + range) * (VISUAL_RANGE + range)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
        user.swing(InteractionHand.MAIN_HAND, true);
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.GLACIER, spread + 10);
        sound(level, origin, TensuraSoundEvents.CAST_ICE.get(), 2.5F, 0.5F);
        sound(level, origin, SoundEvents.AMETHYST_CLUSTER_PLACE, 2.5F, 0.4F);
        sound(level, origin, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 1.4F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), origin.x, origin.y + 0.2D, origin.z, 30, 0.8D, 0.2D, 0.8D, 0.2D);
        addCold(instance, user, CONFIG.glacierCold);
        instance.setCoolDown(CONFIG.glacierCooldown, GLACIER);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static boolean tickGlacier(Glacier glacier) {
        LivingEntity user = glacier.user;
        if (!(user.level() instanceof ServerLevel level) || user.isRemoved()) {
            return true;
        }

        glacier.ticks++;
        if (glacier.ticks <= glacier.spread + 2) {
            double front = glacier.shape.range() * Math.min(1.0D, (double) glacier.ticks / glacier.spread);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, glacier.area, other -> FlameCombat.canHit(user, other) && !glacier.hit.contains(other.getId()))) {
                Vec3 relative = target.position().subtract(glacier.origin);
                double along = relative.dot(glacier.forward);
                double across = Math.abs(relative.dot(glacier.right));
                double half = target.getBbWidth() * 0.5D;
                if (along < -half || along > front + half || across > glacier.shape.widthAt(along) * 0.5D + half
                        || relative.y < -3.0D || relative.y > glacier.shape.heightAt(along) + 1.0D) {
                    continue;
                }
                glacier.hit.add(target.getId());
                iceHit(user, glacier.instance, GLACIER, target, (float) CONFIG.glacierDamage, true);
                if (target.isAlive() && !FROZEN.containsKey(target)) {
                    encase(level, user, glacier.instance, target, Math.max(10, glacier.life - glacier.ticks), false);
                }
                shatter(level, target.getBoundingBox().getCenter(), 1.0F);
            }
            if (glacier.ticks % 2 == 0) {
                Vec3 at = glacier.origin.add(glacier.forward.scale(front));
                float pitch = 0.5F + level.getRandom().nextFloat() * 0.3F;
                sound(level, at, SoundEvents.AMETHYST_CLUSTER_PLACE, 2.5F, pitch);
                sound(level, at, SoundEvents.GLASS_PLACE, 2.0F, 0.5F);
                sound(level, at, TensuraSoundEvents.CAST_ICE.get(), 1.2F, 0.6F + level.getRandom().nextFloat() * 0.2F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.5D, at.z, 12, glacier.shape.widthAt(front) * 0.3D, 0.4D, glacier.shape.widthAt(front) * 0.3D, 0.2D);
            }
        }
        if (glacier.ticks % 40 == 0) {
            glacier.instance.addMasteryPoint(user);
        }
        if (glacier.ticks == glacier.life - 8) {
            for (int i = 0; i < 6; i++) {
                Vec3 at = glacier.origin.add(glacier.forward.scale(glacier.shape.range() * (i + 0.5D) / 6.0D));
                sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.5F, 0.4F + i * 0.05F);
                sound(level, at, SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
            }
        }
        return glacier.ticks >= glacier.life;
    }

    private static final class Frozen {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final GlacierEntity glacier;
        private final Vec3 at;
        private final int total;
        private final boolean sealed;
        private int ticks;

        private Frozen(LivingEntity user, ManasSkillInstance instance, GlacierEntity glacier, Vec3 at, int total, boolean sealed) {
            this.user = user;
            this.instance = instance;
            this.glacier = glacier;
            this.at = at;
            this.total = total;
            this.sealed = sealed;
        }
    }

    private static final Map<LivingEntity, Frozen> FROZEN = new WeakHashMap<>();
    private static boolean shattering;

    public static boolean isFrozen(LivingEntity entity) {
        return FROZEN.containsKey(entity);
    }

    private static void freeze(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        boolean armored = isArmored(user);
        double reach = user instanceof Player player ? player.entityInteractionRange() : 3.0D;
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, armored ? Math.max(reach, CONFIG.freezeArmorRange) : reach, false, true);
        if (target == null || !FlameCombat.canHit(user, target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.frost.no_target"));
            return;
        }
        if (FROZEN.containsKey(target) || CREEPS.stream().anyMatch(creep -> creep.target == target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.frost.already_frozen"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, FREEZE)) {
            return;
        }

        int total = (armored ? CONFIG.freezeArmorSeconds : CONFIG.freezeSeconds) * 20;
        user.swing(InteractionHand.MAIN_HAND, true);
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.FREEZE, 12);
        if (armored && user.distanceTo(target) > reach + target.getBbWidth() * 0.5D) {
            creep(level, instance, user, target, total);
        } else {
            Vec3 hand = FlameCombat.hand(user, 1.0F);
            effect(level, hand, FrostPayloads.EffectPayload.MUZZLE, user.getId(), target.getBoundingBox().getCenter().subtract(hand).normalize(), 0.9F, 0.0F, 0);
            seal(level, instance, user, target, total);
        }
        addCold(instance, user, CONFIG.freezeCold);
        instance.setCoolDown(CONFIG.freezeCooldown, FREEZE);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static void seal(ServerLevel level, ManasSkillInstance instance, LivingEntity user, LivingEntity target, int total) {
        GlacierEntity glacier = encase(level, user, instance, target, total, true);
        Vec3 at = target.position();
        frostPatch(level, at, glacier.getSize() * 1.6F, total + 10);
        level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), target.getX(), target.getY(0.5D), target.getZ(), 30, target.getBbWidth() * 0.6D, target.getBbHeight() * 0.5D, target.getBbWidth() * 0.6D, 0.06D);
        sound(level, at, TensuraSoundEvents.CAST_ICE.get(), 1.6F, 0.7F);
        sound(level, at, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.8F, 0.5F);
        sound(level, at, SoundEvents.PLAYER_HURT_FREEZE, 1.4F, 0.6F);
    }

    private static final class Creep {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final LivingEntity target;
        private final int total;
        private Vec3 front;
        private Vec3 direction = Vec3.ZERO;
        private int left;
        private int ticks;

        private Creep(LivingEntity user, ManasSkillInstance instance, LivingEntity target, int total, Vec3 front) {
            this.user = user;
            this.instance = instance;
            this.target = target;
            this.total = total;
            this.front = front;
        }
    }

    private static final List<Creep> CREEPS = new ArrayList<>();
    private static final int CREEP_SEGMENT = 6;
    private static final int CREEP_LINGER = 50;
    private static final float CREEP_SIZE = 0.45F;

    private static void creep(ServerLevel level, ManasSkillInstance instance, LivingEntity user, LivingEntity target, int total) {
        Vec3 ground = FlameMoves.findGround(level, user.getX(), user.getY(), user.getZ());
        Vec3 start = ground != null && Math.abs(ground.y - user.getY()) < 2.0D ? ground : user.position();
        CREEPS.add(new Creep(user, instance, target, total, start));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), start.x, start.y + 0.2D, start.z, 16, 0.4D, 0.1D, 0.4D, 0.15D);
        sound(level, start, TensuraSoundEvents.CAST_ICE.get(), 1.6F, 0.8F);
        sound(level, start, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6F, 0.6F);
    }

    private static boolean tickCreep(Creep creep) {
        LivingEntity user = creep.user;
        LivingEntity target = creep.target;
        if (!(user.level() instanceof ServerLevel level) || user.isRemoved() || !target.isAlive() || target.level() != level
                || ++creep.ticks > Math.max(100, (int) CONFIG.freezeArmorRange)) {
            return true;
        }

        for (int i = 0; i < 2; i++) {
            Vec3 toward = new Vec3(target.getX() - creep.front.x, 0.0D, target.getZ() - creep.front.z);
            double reach = target.getBbWidth() * 0.5D + 0.8D;
            if (toward.length() <= reach) {
                arrive(level, creep);
                return true;
            }
            if (creep.left <= 0) {
                creep.direction = toward.normalize();
                creep.left = Math.max(1, (int) Math.min(CREEP_SEGMENT, Math.ceil((toward.length() - reach) / LINE_STEP) + 1));
                effect(level, creep.front, FrostPayloads.EffectPayload.LINE, user.getId(), creep.direction, CREEP_SIZE, creep.left, creep.left / 2 + CREEP_LINGER);
            }
            Vec3 next = creep.front.add(creep.direction.scale(LINE_STEP));
            Vec3 ground = FlameMoves.findGround(level, next.x, creep.front.y, next.z);
            creep.front = ground != null && Math.abs(ground.y - creep.front.y) <= 3.0D ? ground : next;
            creep.left--;
        }
        if (creep.ticks % 3 == 0) {
            sound(level, creep.front, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.3F);
            sound(level, creep.front, SoundEvents.GLASS_PLACE, 0.7F, 0.6F);
        }
        return false;
    }

    private static void arrive(ServerLevel level, Creep creep) {
        LivingEntity target = creep.target;
        if (FROZEN.containsKey(target)) {
            return;
        }
        double rise = target.getY() - creep.front.y;
        if (rise > 1.2D) {
            effect(level, creep.front, FrostPayloads.EffectPayload.IMPALE, creep.user.getId(), new Vec3(0.0D, 1.0D, 0.0D), 0.55F, (float) rise + 0.4F, IMPALE_RISE + 40);
        }
        seal(level, creep.instance, creep.user, target, creep.total);
        FlameCombat.dirty(creep.instance, creep.user);
    }

    private static GlacierEntity encase(ServerLevel level, LivingEntity user, ManasSkillInstance instance, LivingEntity target, int total, boolean sealed) {
        GlacierEntity glacier = GlacierEntity.create(level, user, instance, target, total);
        level.addFreshEntity(glacier);
        Vec3 at = target.position();
        FROZEN.put(target, new Frozen(user, instance, glacier, at, total, sealed));
        TensuraMobEffect.addEffect(target, new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.FROST), total, 0, false, false, true), user, instance.getSkill(), sealed ? FREEZE : GLACIER);
        weightless(target, true);
        hold(target, at);
        return glacier;
    }

    private static void weightless(LivingEntity entity, boolean on) {
        AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        if (gravity == null) {
            return;
        }
        gravity.removeModifier(FROZEN_GRAVITY);
        if (on) {
            gravity.addTransientModifier(new AttributeModifier(FROZEN_GRAVITY, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void hold(LivingEntity entity, Vec3 at) {
        entity.fallDistance = 0.0F;
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(at, 6));
            return;
        }
        entity.setPos(at.x, at.y, at.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
    }

    private static boolean tickFrozen(LivingEntity target, Frozen frozen) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || target.isRemoved()) {
            frozen.glacier.discard();
            thaw(target);
            return true;
        }

        frozen.ticks++;
        if (frozen.glacier.isRemoved()) {
            if (frozen.glacier.getHealth() <= 0.0F && frozen.sealed) {
                breakGlacier(level, target, frozen);
            } else {
                thaw(target);
                melt(level, target, frozen);
            }
            return true;
        }
        if (frozen.ticks >= frozen.total + 2) {
            frozen.glacier.discard();
            thaw(target);
            melt(level, target, frozen);
            return true;
        }

        hold(target, frozen.at);
        if (frozen.ticks % 10 == 0) {
            level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), target.getX(), target.getY(0.5D), target.getZ(), 3, target.getBbWidth() * 0.8D, target.getBbHeight() * 0.5D, target.getBbWidth() * 0.8D, 0.01D);
        }
        return false;
    }

    private static void thaw(LivingEntity target) {
        weightless(target, false);
        target.removeEffect(TensuraMobEffects.getReference(TensuraMobEffects.FROST));
        if (target instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(target.position(), 0));
        }
    }

    private static void melt(ServerLevel level, LivingEntity target, Frozen frozen) {
        shatter(level, target.getBoundingBox().getCenter(), frozen.glacier.getSize() * 0.6F);
        sound(level, target.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 1.0F);
        sound(level, target.position(), SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.6F);
    }

    private static void breakGlacier(ServerLevel level, LivingEntity target, Frozen frozen) {
        thaw(target);
        DamageSource source = skill(frozen.instance).createSource(frozen.instance, frozen.user, TensuraDamageTypes.ICE_ELEMENTAL, FREEZE);
        shattering = true;
        try {
            target.invulnerableTime = 0;
            target.hurt(source, (float) CONFIG.freezeDamage);
        } finally {
            shattering = false;
        }
        Vec3 center = target.getBoundingBox().getCenter();
        shatter(level, center, frozen.glacier.getSize() * 1.6F);
        shatter(level, center.add(0.0D, target.getBbHeight() * 0.3D, 0.0D), frozen.glacier.getSize());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), center.x, center.y, center.z, 60, target.getBbWidth() * 0.6D, target.getBbHeight() * 0.5D, target.getBbWidth() * 0.6D, 0.2D);
        sound(level, center, SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
        sound(level, center, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.5F);
        sound(level, center, TensuraSoundEvents.CAST_ICE.get(), 1.4F, 1.4F);
    }

    private static final class Impaled {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final Vec3 from;
        private final Vec3 at;
        private final Vec3 base;
        private final int total;
        private int ticks;

        private Impaled(LivingEntity user, ManasSkillInstance instance, Vec3 from, Vec3 at, Vec3 base, int total) {
            this.user = user;
            this.instance = instance;
            this.from = from;
            this.at = at;
            this.base = base;
            this.total = total;
        }
    }

    private static final Map<LivingEntity, Impaled> IMPALED = new WeakHashMap<>();

    public static boolean isImpaled(LivingEntity entity) {
        return IMPALED.containsKey(entity);
    }

    private static double groundAt(ServerLevel level, Vec3 at, double fallback) {
        Vec3 ground = FlameMoves.findGround(level, at.x, fallback, at.z);
        return ground != null && Math.abs(ground.y - fallback) < 2.0D ? ground.y : fallback;
    }

    private static void impale(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        double reach = user instanceof Player player ? player.entityInteractionRange() : 3.0D;
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(user, reach, false, true);
        if (target == null || !FlameCombat.canHit(user, target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.frost.no_target"));
            return;
        }
        if (FROZEN.containsKey(target) || IMPALED.containsKey(target)) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.frost.already_frozen"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, IMPALE)) {
            return;
        }

        Vec3 feet = target.position();
        double floor = groundAt(level, feet, feet.y);
        double lift = Math.min(1.0D, 0.35D + target.getBbHeight() * 0.25D);
        Vec3 at = new Vec3(feet.x, floor + lift, feet.z);
        Vec3 center = at.add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 toward = feet.subtract(user.position()).multiply(1.0D, 0.0D, 1.0D);
        toward = toward.lengthSqr() < 1.0E-4D ? flat(user.getViewVector(1.0F), user.getYRot()) : toward.normalize();
        Vec3 spot = center.subtract(toward.scale((center.y - floor) * Math.tan(IMPALE_TILT)));
        Vec3 base = new Vec3(spot.x, groundAt(level, spot, floor) - 0.2D, spot.z);
        Vec3 axis = center.subtract(base).normalize();
        float width = (float) (Math.max(0.6D, target.getBbWidth() * 0.9D) * Math.sqrt(sizeFor(user)));
        float length = (float) (center.distanceTo(base) + target.getBbWidth() * 0.5D + 1.8D * width + 0.6D);
        int total = Math.max(1, CONFIG.impaleSeconds * 20);

        IMPALED.put(target, new Impaled(user, instance, feet, at, base, total));
        weightless(target, true);
        effect(level, base, FrostPayloads.EffectPayload.IMPALE, user.getId(), axis, width, length, IMPALE_RISE + total + 10);
        frostPatch(level, base.add(0.0D, 0.2D, 0.0D), width * 2.2F + 0.8F, IMPALE_RISE + total + 20);
        user.swing(InteractionHand.MAIN_HAND, true);
        FrostPayloads.action(level, user, FrostPayloads.ActionPayload.IMPALE, 14);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), base.x, base.y + 0.3D, base.z, 24, 0.4D, 0.1D, 0.4D, 0.2D);
        sound(level, base, TensuraSoundEvents.CAST_ICE.get(), 1.6F, 0.7F);
        sound(level, base, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.8F, 0.5F);
        sound(level, base, SoundEvents.GLASS_PLACE, 1.4F, 0.5F);
        addCold(instance, user, CONFIG.impaleCold);
        instance.setCoolDown(CONFIG.impaleCooldown, IMPALE);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static boolean tickImpaled(LivingEntity target, Impaled impaled) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || target.isRemoved()) {
            unpin(target);
            return true;
        }

        impaled.ticks++;
        if (impaled.ticks <= IMPALE_RISE) {
            float share = (float) impaled.ticks / IMPALE_RISE;
            hold(target, impaled.from.lerp(impaled.at, 1.0F - (1.0F - share) * (1.0F - share)));
            if (impaled.ticks == IMPALE_RISE) {
                pierce(level, target, impaled);
            }
            return false;
        }
        if (impaled.ticks >= IMPALE_RISE + impaled.total) {
            unpin(target);
            Vec3 center = target.getBoundingBox().getCenter();
            shatter(level, center, 1.4F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), center.x, center.y, center.z, 30, target.getBbWidth() * 0.5D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.5D, 0.15D);
            sound(level, center, SoundEvents.GLASS_BREAK, 1.6F, 0.6F);
            sound(level, center, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6F, 0.6F);
            return true;
        }

        hold(target, impaled.at);
        if (impaled.ticks % 8 == 0) {
            level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), target.getX(), target.getY(0.5D), target.getZ(), 3, target.getBbWidth() * 0.6D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.6D, 0.01D);
        }
        return false;
    }

    private static void pierce(ServerLevel level, LivingEntity target, Impaled impaled) {
        iceHit(impaled.user, impaled.instance, IMPALE, target, (float) CONFIG.impaleDamage, true);
        if (target.isAlive()) {
            TensuraMobEffect.addEffect(target, new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.FROST), impaled.total, 0, false, false, true), impaled.user, impaled.instance.getSkill(), IMPALE);
        }
        Vec3 center = target.getBoundingBox().getCenter();
        shatter(level, center, 1.2F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), center.x, center.y, center.z, 24, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.25D);
        level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), center.x, center.y, center.z, 20, target.getBbWidth() * 0.5D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.5D, 0.06D);
        sound(level, center, SoundEvents.PLAYER_HURT_FREEZE, 1.6F, 0.6F);
        sound(level, center, SoundEvents.GLASS_BREAK, 1.4F, 0.4F);
        sound(level, center, SoundEvents.AMETHYST_CLUSTER_PLACE, 2.0F, 0.4F);
        sound(level, center, SoundEvents.TRIDENT_HIT, 1.2F, 0.5F);
    }

    private static void unpin(LivingEntity target) {
        weightless(target, false);
        target.removeEffect(TensuraMobEffects.getReference(TensuraMobEffects.FROST));
        if (target instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(target.position(), 0));
        }
    }

    private static void armor(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getBoolean(ARMOR_TAG)) {
            if (!entity.isShiftKeyDown()) {
                return;
            }
            removeArmor(level, instance, entity);
            instance.setCoolDown(CONFIG.armorCooldown, FROST_ARMOR);
            FlameCombat.dirty(instance, entity);
            return;
        }
        if (EnergyHelper.isOutOfEnergy(entity, instance, FROST_ARMOR)) {
            return;
        }

        tag.putBoolean(ARMOR_TAG, true);
        updateBoost(instance, entity);
        FrostPayloads.action(level, entity, FrostPayloads.ActionPayload.ARMOR, 16);
        FOOTSTEPS.remove(entity);
        level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), entity.getX(), entity.getY(0.5D), entity.getZ(), 30, 0.6D, 0.8D, 0.6D, 0.05D);
        sound(level, entity.position(), TensuraSoundEvents.CAST_ICE.get(), 1.5F, 0.7F);
        sound(level, entity.position(), SoundEvents.AMETHYST_CLUSTER_PLACE, 1.5F, 0.6F);
        sound(level, entity.position(), SoundEvents.GLASS_PLACE, 1.2F, 0.6F);
        instance.addMasteryPoint(entity);
        FlameCombat.dirty(instance, entity);
    }

    private static void removeArmor(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        instance.getOrCreateTag().putBoolean(ARMOR_TAG, false);
        FOOTSTEPS.remove(entity);
        updateBoost(instance, entity);
        shatter(level, entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D), 1.4F);
        sound(level, entity.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4F, 0.7F);
        sound(level, entity.position(), SoundEvents.GLASS_BREAK, 1.2F, 0.8F);
    }

    public static void chill(LivingEntity entity, double amount) {
        getFrost(entity).ifPresent(instance -> addCold(instance, entity, amount));
    }

    private record Ice(Vec3 at, int blocks, Runnable melt, List<Vec3> points) {}

    public static List<Vec3> takeIce(ServerLevel level, Vec3 center, double range, int wanted) {
        List<Ice> found = new ArrayList<>();
        for (Glacier glacier : GLACIERS) {
            if (glacier.user.level() == level && glacier.ticks < glacier.life - 1) {
                List<Vec3> points = new ArrayList<>();
                int blocks = Math.max(6, (int) (glacier.shape.range() * glacier.shape.width() * 0.12D));
                for (int i = 0; i < blocks; i++) {
                    double along = glacier.shape.range() * (i + 0.5D) / blocks;
                    points.add(glacier.origin.add(glacier.forward.scale(along)).add(glacier.right.scale((level.getRandom().nextDouble() - 0.5D) * glacier.shape.widthAt(along))).add(0.0D, glacier.shape.heightAt(along) * 0.4D, 0.0D));
                }
                found.add(new Ice(glacier.origin, blocks, () -> {
                    glacier.ticks = glacier.life - 1;
                    effect(level, glacier.origin, FrostPayloads.EffectPayload.MELT, -1, Vec3.ZERO, 0.0F, 0.0F, 0);
                }, points));
            }
        }
        for (Line line : LINES) {
            int end = line.count / 2 + LINE_LINGER;
            if (line.user.level() == level && line.ticks < end && line.placed > 0) {
                List<Vec3> points = new ArrayList<>();
                for (int i = 0; i < line.placed; i++) {
                    points.add(line.origin.add(line.forward.scale(i * LINE_STEP)).add(0.0D, line.size, 0.0D));
                }
                found.add(new Ice(line.origin, line.placed, () -> {
                    line.ticks = end;
                    effect(level, line.origin, FrostPayloads.EffectPayload.MELT, -1, Vec3.ZERO, 0.0F, 0.0F, 0);
                }, points));
            }
        }
        for (Map.Entry<LivingEntity, Impaled> entry : IMPALED.entrySet()) {
            Impaled impaled = entry.getValue();
            if (entry.getKey().level() == level && impaled.ticks > IMPALE_RISE) {
                Vec3 middle = impaled.base.add(entry.getKey().getBoundingBox().getCenter()).scale(0.5D);
                found.add(new Ice(impaled.base, 4, () -> {
                    impaled.ticks = IMPALE_RISE + impaled.total - 1;
                    effect(level, impaled.base, FrostPayloads.EffectPayload.MELT, -1, Vec3.ZERO, 0.0F, 0.0F, 0);
                }, List.of(impaled.base, middle, middle, entry.getKey().getBoundingBox().getCenter())));
            }
        }
        for (Map.Entry<LivingEntity, Frozen> entry : FROZEN.entrySet()) {
            Frozen frozen = entry.getValue();
            if (entry.getKey().level() == level && !frozen.glacier.isRemoved()) {
                Vec3 middle = frozen.glacier.position().add(0.0D, frozen.glacier.getBbHeight() * 0.5D, 0.0D);
                found.add(new Ice(frozen.glacier.position(), 8, frozen.glacier::discard, java.util.Collections.nCopies(8, middle)));
            }
        }

        found.removeIf(ice -> ice.at().distanceTo(center) > range);
        found.sort(java.util.Comparator.comparingDouble(ice -> ice.at().distanceToSqr(center)));
        List<Vec3> taken = new ArrayList<>();
        for (Ice ice : found) {
            if (taken.size() >= wanted) {
                break;
            }
            ice.melt().run();
            for (Vec3 point : ice.points()) {
                if (taken.size() >= wanted) {
                    break;
                }
                taken.add(point);
            }
        }
        return taken;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!VOLLEYS.isEmpty()) {
            tickVolleys();
        }
        if (!LINES.isEmpty()) {
            LINES.removeIf(FrostQuirk::tickLine);
        }
        if (!CREEPS.isEmpty()) {
            CREEPS.removeIf(FrostQuirk::tickCreep);
        }
        if (!GLACIERS.isEmpty()) {
            GLACIERS.removeIf(FrostQuirk::tickGlacier);
        }
        if (!FROZEN.isEmpty()) {
            for (Map.Entry<LivingEntity, Frozen> entry : List.copyOf(FROZEN.entrySet())) {
                if (tickFrozen(entry.getKey(), entry.getValue())) {
                    FROZEN.remove(entry.getKey());
                }
            }
        }
        if (!IMPALED.isEmpty()) {
            for (Map.Entry<LivingEntity, Impaled> entry : List.copyOf(IMPALED.entrySet())) {
                if (tickImpaled(entry.getKey(), entry.getValue())) {
                    IMPALED.remove(entry.getKey());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onIceHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || event.getNewDamage() <= 0.0F) {
            return;
        }

        DamageSource source = event.getSource();
        ManasSkillInstance ability = ((TensuraDamageSource) source).tensura$getAbilityInstance();
        if (ability != null && ability.getSkill() == QuirkSkills.FROST.get()) {
            if (((TensuraDamageSource) source).tensura$getAbilityMode() != FREEZE) {
                EndeavorHellflameQuirk.getHellflame(target).ifPresent(hellflame -> FlameHeat.cool(hellflame, target, CONFIG.heatCooling));
                BlueflameQuirk.getBlueflame(target).ifPresent(blueflame -> FlameHeat.cool(blueflame, target, CONFIG.heatCooling));
            }
            return;
        }

        if (source.getEntity() instanceof LivingEntity attacker && attacker != target && source.getDirectEntity() == attacker && TensuraDamageHelper.isPhysicalAttack(source)) {
            ManasSkillInstance frost = getFrost(attacker).orElse(null);
            if (frost != null && frost.isToggled()) {
                TensuraMobEffect.addEffect(target, chill(), attacker, frost.getSkill(), -1);
                shatter(level, target.getBoundingBox().getCenter().add(attacker.position().subtract(target.position()).normalize().scale(target.getBbWidth() * 0.5D)), 0.5F);
                sound(level, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.6F);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrozenDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || FROZEN.isEmpty() || shattering) {
            return;
        }
        Frozen frozen = FROZEN.get(target);
        if (frozen != null && frozen.sealed || event.getSource().getEntity() instanceof LivingEntity attacker && FROZEN.containsKey(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onArmorFlame(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!target.level().isClientSide && BlueflameQuirk.isFlame(event.getSource()) && isArmored(target)) {
            event.setAmount(DamageReduction.reduce(target, event.getSource(), event.getAmount(), CONFIG.armorFlameReduction));
        }
    }

    @SubscribeEvent
    public static void onFrozenKnockBack(LivingKnockBackEvent event) {
        if (!event.getEntity().level().isClientSide && (FROZEN.containsKey(event.getEntity()) || IMPALED.containsKey(event.getEntity()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFrozenAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && FROZEN.containsKey(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        getFrost(entity).ifPresent(instance -> {
            CompoundTag tag = instance.getOrCreateTag();
            if (tag.getBoolean(ARMOR_TAG)) {
                removeArmor(level, instance, entity);
            }
            tag.putDouble(COLD_TAG, 0.0D);
            tag.putBoolean(CHILLED_TAG, false);
            FlameCombat.dirty(instance, entity);
        });
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<LivingEntity, Frozen> entry : List.copyOf(FROZEN.entrySet())) {
            thaw(entry.getKey());
        }
        FROZEN.clear();
        for (LivingEntity target : List.copyOf(IMPALED.keySet())) {
            unpin(target);
        }
        IMPALED.clear();
        VOLLEYS.clear();
        LINES.clear();
        CREEPS.clear();
        GLACIERS.clear();
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class FrostPayloads {

        private static final List<ActionPayload> CLIENT_ACTIONS = new ArrayList<>();
        private static final List<EffectPayload> CLIENT_EFFECTS = new ArrayList<>();
        private static final List<GlacierPayload> CLIENT_GLACIERS = new ArrayList<>();

        private FrostPayloads() {
        }

        public static List<ActionPayload> getClientActions() {
            return CLIENT_ACTIONS;
        }

        public static List<EffectPayload> getClientEffects() {
            return CLIENT_EFFECTS;
        }

        public static List<GlacierPayload> getClientGlaciers() {
            return CLIENT_GLACIERS;
        }

        static void action(ServerLevel level, LivingEntity user, int action, int ticks) {
            ActionPayload payload = new ActionPayload(user.getId(), action, ticks);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(user) <= VISUAL_RANGE * VISUAL_RANGE) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        public record ActionPayload(int userId, int action, int ticks) implements CustomPacketPayload {
            public static final int VOLLEY = 1;
            public static final int CRYO = 2;
            public static final int FROSTLINE = 3;
            public static final int IMPALE = 4;
            public static final int FREEZE = 5;
            public static final int ARMOR = 6;
            public static final int GLACIER = 7;
            public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_action"));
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

        public record EffectPayload(int kind, int userId, Vec3 origin, Vec3 direction, float size, float length, int ticks, int seed) implements CustomPacketPayload {
            public static final int SHATTER = 1;
            public static final int FROST = 2;
            public static final int LINE = 3;
            public static final int IMPALE = 4;
            public static final int MUZZLE = 5;
            public static final int MELT = 6;
            public static final Type<EffectPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_effect"));
            public static final StreamCodec<RegistryFriendlyByteBuf, EffectPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.kind());
                buf.writeVarInt(payload.userId());
                buf.writeVec3(payload.origin());
                buf.writeVec3(payload.direction());
                buf.writeFloat(payload.size());
                buf.writeFloat(payload.length());
                buf.writeVarInt(payload.ticks());
                buf.writeInt(payload.seed());
            }, buf -> new EffectPayload(buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record GlacierPayload(int userId, Vec3 origin, Vec3 forward, float range, float width, float height, int spread, int life, int seed) implements CustomPacketPayload {
            public static final Type<GlacierPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_glacier"));
            public static final StreamCodec<RegistryFriendlyByteBuf, GlacierPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVec3(payload.origin());
                buf.writeVec3(payload.forward());
                buf.writeFloat(payload.range());
                buf.writeFloat(payload.width());
                buf.writeFloat(payload.height());
                buf.writeVarInt(payload.spread());
                buf.writeVarInt(payload.life());
                buf.writeInt(payload.seed());
            }, buf -> new GlacierPayload(buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(GlacierPayload.TYPE, GlacierPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_GLACIERS.add(payload)));
            registrar.playToClient(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_ACTIONS.add(payload)));
            registrar.playToClient(EffectPayload.TYPE, EffectPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_EFFECTS.add(payload)));
        }

    }

}

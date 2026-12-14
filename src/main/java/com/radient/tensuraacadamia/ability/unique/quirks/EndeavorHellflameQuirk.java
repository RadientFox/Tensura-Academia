package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.extra.PlusUltraSkill;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameEffects;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameHeat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameMoves;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlamePayloads;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameRegen;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameStyle;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.FlamePillarEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.DamageReduction;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.effect.template.TensuraMobEffectInstance;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class EndeavorHellflameQuirk extends Skill {

    private static final QuirkSkillsConfig.Hellflame CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Hellflame;

    static final int FLASHFIRE_FIST = 0;
    static final int JET_BURN = 1;
    static final int IGNITED_ARROW = 2;
    static final int HELL_SPIDER = 3;
    static final int FLARE_CIRCLE = 4;
    static final int PROMINENCE_BURN = 5;
    static final int MODES = 6;

    public static final String FLYING_TAG = "FlameOnFlying";
    public static final String BOOST_SPEED_TAG = "FlameOnBoostSpeed";
    public static final String COOLING_TAG = "CoolingUntil";
    private static final String FLIGHT_TAG = "FlameOnFlight";
    private static final String FLIGHT_SPEED_TAG = "FlameOnFlightSpeed";
    private static final String AURA_TAG = "FlameOn";
    private static final float DEFAULT_FLYING_SPEED = 0.05F;
    private static final int AURA_TICKS = 100;
    private static final int AURA_REFRESH = 40;
    private static final int FLAME_ELEMENT = 3;

    private static final ResourceLocation FLAME_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "hellflame_flame_boost");
    private static final ResourceLocation DEGRADATION = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "hellflame_degradation");
    private static final ResourceLocation OVERHEAT_SLOW = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "hellflame_overheat_slow");
    private static final ResourceLocation GRAPPLE_GRAVITY = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "hellflame_grapple_gravity");

    public EndeavorHellflameQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/hellflame.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case FLASHFIRE_FIST -> CONFIG.fistAuraCost;
            case JET_BURN -> entity.isShiftKeyDown() ? CONFIG.grabAuraCost : CONFIG.jetAuraCost;
            case IGNITED_ARROW -> entity.isShiftKeyDown() ? CONFIG.volleyAuraCost : CONFIG.arrowAuraCost;
            case HELL_SPIDER -> entity.isShiftKeyDown() ? CONFIG.curtainAuraCost : CONFIG.spiderAuraCost;
            case FLARE_CIRCLE -> entity.isShiftKeyDown() ? CONFIG.stormAuraCost : CONFIG.flareAuraCost;
            case PROMINENCE_BURN -> CONFIG.prominenceAuraCost;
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
        return mode != PROMINENCE_BURN || FlameCombat.hasMasteryShare(instance, 1.0D);
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case FLASHFIRE_FIST -> "hell_flame.flashfire_fist";
            case JET_BURN -> "hell_flame.jet_burn";
            case IGNITED_ARROW -> "hell_flame.ignited_arrow";
            case HELL_SPIDER -> "hell_flame.hell_spider";
            case FLARE_CIRCLE -> "hell_flame.flare_circle";
            case PROMINENCE_BURN -> "hell_flame.prominence_burn";
            default -> super.getModeId(instance, mode);
        };
    }

    public static FlameStyle style(LivingEntity entity) {
        return HeavyPayloadQuirk.isAmplifying(entity) ? FlameStyle.BLUE : FlameStyle.RED;
    }

    public static void coolFromFrost(LivingEntity entity, double cold) {
        getHellflame(entity).ifPresent(instance -> FlameHeat.cool(instance, entity, cold * CONFIG.frostHeatReduction));
    }

    public static Optional<ManasSkillInstance> getHellflame(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.HELL_FLAME.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static boolean isFlameOn(LivingEntity entity) {
        return getHellflame(entity).filter(ManasSkillInstance::isToggled).isPresent();
    }

    public static boolean isOverheated(LivingEntity entity) {
        return FlameHeat.isOverheated(getHellflame(entity).orElse(null));
    }

    public static double getOverheatMovePercent() {
        return CONFIG.overheatMovePercent;
    }

    public static boolean isFlyBoosting(Player player) {
        if (!player.isSprinting() || player.isPassenger()) {
            return false;
        }

        ManasSkillInstance instance = getHellflame(player).filter(ManasSkillInstance::isToggled).orElse(null);
        if (instance == null) {
            return false;
        }
        if (player.level().isClientSide && !player.isLocalPlayer()) {
            CompoundTag tag = instance.getTag();
            return tag != null && tag.getBoolean(FLYING_TAG);
        }
        return player.getAbilities().flying;
    }

    public static double getFlySpeed(Player player) {
        CompoundTag tag = getHellflame(player).map(ManasSkillInstance::getTag).orElse(null);
        return tag == null ? 0.0D : tag.getDouble(BOOST_SPEED_TAG);
    }

    private static FlameMoves.Fist fist() {
        return new FlameMoves.Fist(FLASHFIRE_FIST, CONFIG.fistDamage, CONFIG.fistHeatDamage, CONFIG.fistRange, CONFIG.fistSize, CONFIG.fistSeconds, CONFIG.fistHeat, CONFIG.fistOverHeat, CONFIG.fistCooldown);
    }

    private static FlameMoves.Jet jet() {
        return new FlameMoves.Jet(JET_BURN, CONFIG.jetRange, CONFIG.jetDamage, CONFIG.jetSpeed, CONFIG.jetKnockback, CONFIG.jetHeat, CONFIG.jetCooldown);
    }

    private static FlameMoves.Jet grabJet() {
        return new FlameMoves.Jet(JET_BURN, CONFIG.jetRange, 0.0D, CONFIG.jetSpeed, 0.0D, CONFIG.grabHeat, CONFIG.grabCooldown);
    }

    private static FlameMoves.Spider spider() {
        return new FlameMoves.Spider(HELL_SPIDER, CONFIG.spiderDamage, CONFIG.spiderHeatDamage, CONFIG.spiderRange, CONFIG.spiderSize, CONFIG.spiderMarkSeconds, CONFIG.spiderHeat, CONFIG.spiderCooldown);
    }

    private static FlameMoves.Arrow arrow() {
        return new FlameMoves.Arrow(IGNITED_ARROW, CONFIG.arrowDamage, CONFIG.arrowSpeed, CONFIG.arrowHeat, CONFIG.arrowCooldown);
    }

    private static FlameMoves.Volley volley() {
        return new FlameMoves.Volley(IGNITED_ARROW, CONFIG.volleyDamage, CONFIG.arrowSpeed, CONFIG.volleyArrows, CONFIG.volleyHeat, CONFIG.volleyCooldown);
    }

    private static FlameMoves.Flare flare() {
        return new FlameMoves.Flare(FLARE_CIRCLE, CONFIG.flareRange, CONFIG.flareDamage, CONFIG.flareRadius, CONFIG.flareSeconds, CONFIG.flareHeat, CONFIG.flareCooldown);
    }

    private static FlameMoves.Prominence prominence() {
        return new FlameMoves.Prominence(PROMINENCE_BURN, CONFIG.prominenceChargeSeconds, CONFIG.prominenceDamage, CONFIG.prominenceRange, CONFIG.prominenceSize, CONFIG.prominenceSeconds,
                CONFIG.prominenceRegenSeconds, CONFIG.prominenceCooldown);
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (!isModeAvailable(instance, mode)) {
            return;
        }

        FlameStyle style = style(entity);
        switch (mode) {
            case FLASHFIRE_FIST -> FlameMoves.startFist(level, instance, entity, fist(), style);
            case JET_BURN -> {
                if (entity.isShiftKeyDown()) {
                    FlameMoves.jet(level, instance, entity, grabJet(), style, EndeavorHellflameQuirk::seize);
                } else {
                    FlameMoves.jet(level, instance, entity, jet(), style);
                }
            }
            case IGNITED_ARROW -> {
                if (entity.isShiftKeyDown()) {
                    FlameMoves.volley(level, instance, entity, volley(), style);
                } else {
                    FlameMoves.arrow(level, instance, entity, arrow(), style);
                }
            }
            case HELL_SPIDER -> {
                if (entity.isShiftKeyDown()) {
                    curtain(level, instance, entity);
                } else {
                    FlameMoves.spider(level, instance, entity, spider(), style);
                }
            }
            case FLARE_CIRCLE -> {
                if (entity.isShiftKeyDown()) {
                    storm(level, instance, entity);
                } else {
                    FlameMoves.flare(level, instance, entity, flare(), style);
                }
            }
            case PROMINENCE_BURN -> {
                if (PlusUltraSkill.isActive(entity)) {
                    ultraProminence(level, instance, entity);
                } else {
                    FlameMoves.startCharge(level, instance, entity, prominence(), style);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }

        return switch (mode) {
            case FLASHFIRE_FIST -> FlameMoves.holdFist(level, entity, style(entity));
            case PROMINENCE_BURN -> FlameMoves.holdCharge(level, entity, style(entity));
            default -> false;
        };
    }

    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case FLASHFIRE_FIST -> FlameMoves.stopFist(level, entity, true);
            case PROMINENCE_BURN -> FlameMoves.releaseCharge(level, entity);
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
        update(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FlameEffects.burst(level, entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D), style(entity), 1.5F, FlamePayloads.BurstPayload.SPARK);
            FlameCombat.sound(level, entity.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.7F);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        update(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FlameCombat.sound(level, entity.position(), SoundEvents.FIRE_EXTINGUISH, 0.7F, 1.0F);
        }
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer)) {
            update(instance, entity);
            Modifiers.set(entity, Attributes.MOVEMENT_SPEED, OVERHEAT_SLOW, FlameHeat.isOverheated(instance) ? CONFIG.overheatMovePercent - 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        if (instance.isToggled()) {
            instance.addMasteryPoint(entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        instance.setToggled(false);
        update(instance, entity);
        Modifiers.set(entity, Attributes.MOVEMENT_SPEED, OVERHEAT_SLOW, 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        super.onForgetSkill(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FlameMoves.forget(level, entity);
        }
        Grapple grapple = GRAPPLES.remove(entity);
        if (grapple != null) {
            release(entity, grapple);
        }
        CURTAINS.remove(entity);
        STORMS.removeIf(storm -> storm.user == entity);
        Seize seize = SEIZES.get(entity);
        if (seize != null) {
            endSeize(entity, seize, false);
        }
    }

    private static void update(ManasSkillInstance instance, LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }

        boolean on = instance.isToggled() && instance.getMastery() >= 0.0D;
        AdditiveBoost.apply(entity, TensuraAttributes.FLAME_BOOST, FLAME_BOOST, (on ? CONFIG.flameBoost : 0.0D));
        Modifiers.set(entity, TensuraAttributes.FLAME_RESIST_DEGRADATION, DEGRADATION, on ? 1.0D : 0.0D, AttributeModifier.Operation.ADD_VALUE);
        aura(instance, entity, on);
        if (entity instanceof ServerPlayer player) {
            updateFlight(instance, player, on);
        }

        CompoundTag tag = instance.getOrCreateTag();
        boolean flying = on && entity instanceof Player player && player.getAbilities().flying;
        double speed = on ? CONFIG.boostSpeed * (FlameHeat.isOverheated(instance) ? CONFIG.overheatMovePercent : 1.0D) : 0.0D;
        if (tag.getBoolean(FLYING_TAG) != flying || tag.getDouble(BOOST_SPEED_TAG) != speed) {
            tag.putBoolean(FLYING_TAG, flying);
            tag.putDouble(BOOST_SPEED_TAG, speed);
            FlameCombat.dirty(instance, entity);
        }
    }


    private static Holder<MobEffect> getAura() {
        return TensuraMobEffects.getReference(TensuraMobEffects.MAGIC_AURA);
    }

    private static boolean isOurAura(@Nullable MobEffectInstance effect) {
        if (effect == null) {
            return false;
        }
        CompoundTag tag = ((TensuraMobEffectInstance) effect).tensura$getTag();
        return tag != null && tag.getBoolean(AURA_TAG);
    }

    private static void aura(ManasSkillInstance instance, LivingEntity entity, boolean on) {
        MobEffectInstance current = entity.getEffect(getAura());
        if (!on) {
            if (isOurAura(current)) {
                entity.removeEffect(getAura());
            }
            return;
        }
        if (current != null && (!isOurAura(current) || current.getDuration() > AURA_REFRESH)) {
            return;
        }

        MobEffectInstance aura = new MobEffectInstance(getAura(), AURA_TICKS, 0, false, false, false);
        TensuraMobEffectInstance tensura = (TensuraMobEffectInstance) aura;
        tensura.tensura$setSourceAbility(instance.getSkill(), 0);
        CompoundTag tag = tensura.tensura$getOrCreateTag();
        tag.putInt("element", FLAME_ELEMENT);
        tag.putBoolean(AURA_TAG, true);
        entity.addEffect(aura);
    }

    private static void updateFlight(ManasSkillInstance instance, ServerPlayer player, boolean on) {
        CompoundTag tag = instance.getOrCreateTag();
        if (on) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
                tag.putBoolean(FLIGHT_TAG, true);
                FlameCombat.dirty(instance, player);
            }
            if (tag.getBoolean(FLIGHT_TAG) && !tag.getBoolean(FLIGHT_SPEED_TAG) && player.getAbilities().getFlyingSpeed() == DEFAULT_FLYING_SPEED) {
                player.getAbilities().setFlyingSpeed((float) (DEFAULT_FLYING_SPEED * CONFIG.flightSpeedMultiplier));
                player.onUpdateAbilities();
                tag.putBoolean(FLIGHT_SPEED_TAG, true);
                FlameCombat.dirty(instance, player);
            }
            return;
        }

        if (tag.getBoolean(FLIGHT_SPEED_TAG)) {
            tag.remove(FLIGHT_SPEED_TAG);
            player.getAbilities().setFlyingSpeed(DEFAULT_FLYING_SPEED);
            player.onUpdateAbilities();
            FlameCombat.dirty(instance, player);
        }
        if (!tag.getBoolean(FLIGHT_TAG)) {
            return;
        }

        tag.remove(FLIGHT_TAG);
        FlameCombat.dirty(instance, player);
        if (!SkillUtils.canFlyLegit(player)) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    static boolean isCooling(LivingEntity entity, ManasSkillInstance instance) {
        CompoundTag tag = instance.getTag();
        return entity.isInWaterRainOrBubble() || tag != null && tag.getLong(COOLING_TAG) > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ManasSkillInstance instance = getHellflame(player).orElse(null);
        if (instance == null) {
            return;
        }

        update(instance, player);
        FlameHeat.tick(instance, player, CONFIG.heatLoss, CONFIG.coolSeconds, CONFIG.overheatRecoverHeat);
        if (isCooling(player, instance)) {
            FlameHeat.cool(instance, player, CONFIG.coolingHeatLoss / 20.0D);
            if (player.tickCount % 10 == 0 && FlameHeat.get(instance) > 0.0D) {
                player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.7D), player.getZ(), 3, 0.3D, 0.3D, 0.3D, 0.02D);
            }
        }
        if (instance.isToggled() && player.getAbilities().flying && player.tickCount % 6 == 0) {
            FlameCombat.sound(player.level(), player.position(), SoundEvents.BLAZE_BURN, 0.4F, 0.8F + player.getRandom().nextFloat() * 0.3F);
        }
    }

    private static final class Grapple {
        private final ManasSkillInstance instance;
        private final Vec3 direction;
        private final int dashTicks;
        private final int total;
        private @Nullable LivingEntity target;
        private Vec3 base = Vec3.ZERO;
        private Vec3 last = Vec3.ZERO;
        private Vec3 facing = Vec3.ZERO;
        private int ticks;
        private int charge;

        private Grapple(ManasSkillInstance instance, Vec3 direction, int dashTicks, int total) {
            this.instance = instance;
            this.direction = direction;
            this.dashTicks = dashTicks;
            this.total = total;
        }
    }

    private static final Map<LivingEntity, Grapple> GRAPPLES = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> SAFE_FALLS = new WeakHashMap<>();
    private static final int HOLD_KEEPALIVE = 6;
    private static final int SAFE_FALL_TICKS = 200;
    private static final int CIRCLE_PILLARS = 14;
    private static boolean backlash;

    static boolean isGrappled(LivingEntity entity) {
        if (GRAPPLES.isEmpty() && SEIZES.isEmpty()) {
            return false;
        }
        Grapple own = GRAPPLES.get(entity);
        if (own != null && own.target != null || SEIZES.containsKey(entity)) {
            return true;
        }
        for (Grapple grapple : GRAPPLES.values()) {
            if (grapple.target == entity) {
                return true;
            }
        }
        for (Seize seize : SEIZES.values()) {
            if (seize.target == entity) {
                return true;
            }
        }
        return false;
    }

    private static void ultraProminence(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (GRAPPLES.containsKey(user) || EnergyHelper.isOutOfEnergy(user, instance, PROMINENCE_BURN)) {
            return;
        }

        Vec3 direction = user.getViewVector(1.0F);
        double speed = CONFIG.ultraSpeed / 20.0D;
        int dashTicks = Math.max(2, (int) Math.ceil(CONFIG.ultraRange / speed));
        GRAPPLES.put(user, new Grapple(instance, direction, dashTicks, Math.max(20, CONFIG.prominenceChargeSeconds * 20)));
        if (user instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.DashPayload(direction.scale(speed), dashTicks));
        }
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, style(user), dashTicks + 4, 0.0F);
        FlameEffects.burst(level, user.position().add(0.0D, 0.2D, 0.0D), style(user), 1.4F, FlamePayloads.BurstPayload.SPARK);
        FlameCombat.sound(level, user.position(), SoundEvents.FIRECHARGE_USE, 1.4F, 0.5F);
        FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_SHOOT, 1.2F, 0.4F);
        FlameHeat.markUsed(instance, user);
    }

    private static void tickGrapple(LivingEntity user, Grapple grapple) {
        if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
            GRAPPLES.remove(user);
            release(user, grapple);
            return;
        }

        grapple.ticks++;
        user.fallDistance = 0.0F;
        if (grapple.target == null) {
            if (!(user instanceof Player)) {
                user.setDeltaMovement(grapple.direction.scale(CONFIG.ultraSpeed / 20.0D));
                user.hurtMarked = true;
            }
            LivingEntity caught = level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(0.8D), other -> FlameCombat.canHit(user, other)).stream()
                    .min(Comparator.comparingDouble(other -> other.distanceToSqr(user))).orElse(null);
            if (caught != null) {
                grab(level, user, grapple, caught);
            } else if (grapple.ticks > grapple.dashTicks + 4) {
                GRAPPLES.remove(user);
                release(user, grapple);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, user.getX(), user.getY(0.5D), user.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.03D);
                FlameCombat.sound(level, user.position(), SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.7F);
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.hell_flame.ultra_miss"));
                grapple.instance.setCoolDown(CONFIG.ultraMissCooldown, PROMINENCE_BURN);
                FlameCombat.dirty(grapple.instance, user);
            }
            return;
        }

        grapple.charge++;
        float progress = Math.min(1.0F, (float) grapple.charge / grapple.total);
        double rise = CONFIG.ultraHeight * (1.0D - (1.0D - progress) * (1.0D - progress));
        Vec3 at = grapple.base.add(0.0D, rise, 0.0D);
        if (!level.noCollision(user, user.getDimensions(user.getPose()).makeBoundingBox(at))) {
            at = grapple.last;
        }
        grapple.last = at;
        hold(user, at);

        LivingEntity target = grapple.target;
        Vec3 middle = at.add(0.0D, user.getBbHeight() * 0.5D, 0.0D);
        if (target.isAlive() && target.level() == level) {
            Vec3 held = at.add(grapple.facing.scale((user.getBbWidth() + target.getBbWidth()) * 0.5D + 0.35D));
            hold(target, held);
            middle = middle.add(held.add(0.0D, target.getBbHeight() * 0.5D, 0.0D)).scale(0.5D);
        }

        double spin = grapple.charge * 0.45D;
        for (int i = 0; i < 3; i++) {
            double angle = spin + i * Math.PI * 2.0D / 3.0D;
            double radius = 1.3D + 0.4D * progress;
            level.sendParticles(i == 0 ? style(user).bigFlame() : style(user).flame(), middle.x + Math.cos(angle) * radius, middle.y - 0.8D + (grapple.charge % 10) * 0.18D, middle.z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (grapple.charge % 8 == 0) {
            FlameCombat.sound(level, middle, SoundEvents.FIRE_AMBIENT, 1.0F + progress * 2.0F, 0.6F + progress * 0.6F);
            FlameCombat.sound(level, middle, SoundEvents.BLAZE_AMBIENT, 0.6F + progress, 0.5F + progress * 0.5F);
        }
        if (grapple.charge % 40 == 0) {
            grapple.instance.addMasteryPoint(user);
        }
        FlameHeat.markUsed(grapple.instance, user);
        if (grapple.charge >= grapple.total) {
            erupt(level, user, grapple);
        }
    }

    private static void grab(ServerLevel level, LivingEntity user, Grapple grapple, LivingEntity target) {
        grapple.target = target;
        grapple.base = user.position();
        grapple.last = grapple.base;
        Vec3 toward = target.position().subtract(user.position()).multiply(1.0D, 0.0D, 1.0D);
        grapple.facing = toward.lengthSqr() < 1.0E-4D ? grapple.direction.multiply(1.0D, 0.0D, 1.0D).normalize() : toward.normalize();
        if (user instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.DashPayload(Vec3.ZERO, 0));
        }
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, style(user), 0, 0.0F);
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, style(user), grapple.total, (float) CONFIG.ultraRadius);
        FlameEffects.burst(level, target.getBoundingBox().getCenter(), style(user), 1.5F, FlamePayloads.BurstPayload.IMPACT);
        FlameCombat.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.6F);
        FlameCombat.sound(level, target.position(), SoundEvents.BLAZE_SHOOT, 1.2F, 0.5F);
        weightless(user, true);
        weightless(target, true);
        grapple.instance.addMasteryPoint(user);
    }

    private static void weightless(LivingEntity entity, boolean on) {
        AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        if (gravity == null) {
            return;
        }
        gravity.removeModifier(GRAPPLE_GRAVITY);
        if (on) {
            gravity.addTransientModifier(new AttributeModifier(GRAPPLE_GRAVITY, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void hold(LivingEntity entity, Vec3 at) {
        entity.fallDistance = 0.0F;
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(at, HOLD_KEEPALIVE));
            return;
        }
        entity.setPos(at.x, at.y, at.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
    }

    private static void release(LivingEntity user, Grapple grapple) {
        long until = user.level().getGameTime() + SAFE_FALL_TICKS;
        if (user instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(user.position(), 0));
            PacketDistributor.sendToPlayer(player, new FlamePayloads.DashPayload(Vec3.ZERO, 0));
        }
        if (user.level() instanceof ServerLevel level) {
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, style(user), 0, 0.0F);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, style(user), 0, 0.0F);
        }
        SAFE_FALLS.put(user, until);
        weightless(user, false);
        LivingEntity target = grapple.target;
        if (target != null) {
            weightless(target, false);
            if (target instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(target.position(), 0));
            }
            SAFE_FALLS.put(target, until);
        }
    }

    private static void erupt(ServerLevel level, LivingEntity user, Grapple grapple) {
        GRAPPLES.remove(user);
        release(user, grapple);

        double radius = CONFIG.ultraRadius;
        Vec3 center = user.position().add(0.0D, user.getBbHeight() * 0.5D, 0.0D);
        ManasSkillInstance instance = grapple.instance;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                other -> other != user && FlameCombat.canHit(user, other) && other.getBoundingBox().getCenter().distanceTo(center) <= radius + other.getBbWidth() * 0.5D)) {
            FlameCombat.burn(target, FlameCombat.flame(instance, user, PROMINENCE_BURN), (float) CONFIG.ultraDamage, FlameCombat.heat(instance, user, PROMINENCE_BURN), (float) CONFIG.ultraHeatDamage);
            FlameRegen.overwhelm(target, CONFIG.prominenceRegenSeconds * 20);
            Vec3 away = target.position().subtract(user.position());
            FlameCombat.knock(target, user, instance, away.lengthSqr() < 1.0E-4D ? grapple.facing : away, 3.0D, 0.2D);
        }
        DamageSource flame = user.damageSources().source(TensuraDamageTypes.FIRE_ELEMENTAL);
        ((TensuraDamageSource) flame).tensura$setElement(Element.FLAME);
        backlash = true;
        try {
            FlameCombat.burn(user, flame, (float) CONFIG.ultraDamage, user.damageSources().source(TensuraDamageTypes.HEAT_WAVE), (float) CONFIG.ultraHeatDamage);
        } finally {
            backlash = false;
        }

        for (int i = 0; i < CIRCLE_PILLARS; i++) {
            double angle = Math.PI * 2.0D * i / CIRCLE_PILLARS;
            Vec3 at = new Vec3(center.x + Math.cos(angle) * radius * 0.9D, user.getY() - 0.5D, center.z + Math.sin(angle) * radius * 0.9D);
            level.addFreshEntity(FlamePillarEntity.create(level, user, instance, PROMINENCE_BURN, style(user), at, 26, 4, 3.5F, 1.0F, 0.0F));
        }
        FlameEffects.burst(level, center, style(user), (float) radius, FlamePayloads.BurstPayload.ERUPTION);
        FlameEffects.burst(level, center, style(user), 3.0F, FlamePayloads.BurstPayload.EXPLOSION);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        FlameCombat.sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
        FlameCombat.sound(level, center, SoundEvents.BLAZE_SHOOT, 3.0F, 0.4F);
        FlameHeat.add(instance, user, FlameHeat.MAX);
        instance.setCoolDown(CONFIG.prominenceCooldown, PROMINENCE_BURN);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static final class Curtain {
        private final ManasSkillInstance instance;
        private final int charge;
        private final Set<Integer> hit = new HashSet<>();
        private Vec3 origin = Vec3.ZERO;
        private Vec3 landing = Vec3.ZERO;
        private Vec3 forward = Vec3.ZERO;
        private int travel;
        private int ticks;

        private Curtain(ManasSkillInstance instance, int charge) {
            this.instance = instance;
            this.charge = charge;
        }
    }

    private static final Map<LivingEntity, Curtain> CURTAINS = new WeakHashMap<>();
    private static final int CURTAIN_TOSS = 8;
    public static final int CURTAIN_BURN = 16;

    public static double curtainWidth(double size, float progress) {
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        return Mth.lerp(eased, 1.4D, size);
    }

    public static double curtainRadius(double size, float progress) {
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        return Mth.lerp(eased, 1.0D, size * 0.32D);
    }

    public static double curtainSpread(float progress) {
        return Mth.lerp(progress * progress, 0.55D, 1.4D);
    }

    public static Vec3 curtainCenter(Vec3 origin, Vec3 landing, double size, float progress) {
        Vec3 end = landing.add(0.0D, curtainRadius(size, 1.0F), 0.0D);
        double arc = Math.min(3.0D, origin.distanceTo(end) * 0.2D);
        return origin.lerp(end, progress).add(0.0D, Math.sin(progress * Math.PI) * arc, 0.0D);
    }

    private static Vec3 flat(Vec3 look, float yaw) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, yaw) : flat.normalize();
    }

    private static void curtain(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (CURTAINS.containsKey(user)) {
            return;
        }
        if (!user.getMainHandItem().isEmpty()) {
            FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.empty_hand"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(user, instance, HELL_SPIDER)) {
            return;
        }

        int charge = Math.max(4, (int) Math.round(CONFIG.curtainChargeSeconds * 20.0D));
        CURTAINS.put(user, new Curtain(instance, charge));
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.CURTAIN, style(user), charge + CURTAIN_TOSS, charge);
        FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.2F, 0.7F);
        FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_AMBIENT, 1.0F, 0.6F);
        FlameHeat.add(instance, user, CONFIG.curtainHeat);
        instance.setCoolDown(CONFIG.curtainCooldown, HELL_SPIDER);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static void tickCurtain(LivingEntity user, Curtain curtain) {
        if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
            CURTAINS.remove(user);
            return;
        }

        curtain.ticks++;
        if (curtain.ticks < curtain.charge) {
            if (curtain.ticks % 4 == 0) {
                FlameCombat.sound(level, user.position(), SoundEvents.FIRE_AMBIENT, 1.2F, 0.6F + curtain.ticks / (float) curtain.charge * 0.8F);
            }
            FlameHeat.markUsed(curtain.instance, user);
            return;
        }
        if (curtain.ticks == curtain.charge) {
            throwCurtain(level, user, curtain);
            return;
        }

        int flown = curtain.ticks - curtain.charge;
        float progress = Math.min(1.0F, (float) flown / curtain.travel);
        sweep(level, user, curtain, progress);
        if (flown >= curtain.travel) {
            CURTAINS.remove(user);
            FlameEffects.burst(level, curtain.landing.add(0.0D, 0.2D, 0.0D), style(user), (float) (CONFIG.curtainSize * 0.5D), FlamePayloads.BurstPayload.ERUPTION);
            FlameCombat.sound(level, curtain.landing, SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.9F);
            FlameCombat.sound(level, curtain.landing, SoundEvents.FIRECHARGE_USE, 1.6F, 0.5F);
            curtain.instance.addMasteryPoint(user);
        } else if (flown % 3 == 0) {
            FlameCombat.sound(level, curtainCenter(curtain.origin, curtain.landing, CONFIG.curtainSize, progress), SoundEvents.FIRE_AMBIENT, 1.8F, 0.6F);
        }
    }

    private static void throwCurtain(ServerLevel level, LivingEntity user, Curtain curtain) {
        Vec3 look = user.getViewVector(1.0F);
        Vec3 forward = flat(look, user.getYRot());
        Vec3 origin = user.position().add(0.0D, user.getBbHeight() * 0.7D, 0.0D).add(forward.scale(user.getBbWidth() * 0.5D + 0.5D));
        LivingEntity target = FlameCombat.aimed(user, CONFIG.curtainRange);
        Vec3 landing;
        if (target != null) {
            landing = target.position();
        } else {
            Vec3 end = FlameCombat.beamEnd(level, user, user.getEyePosition(), look, CONFIG.curtainRange);
            Vec3 ground = FlameMoves.findGround(level, end.x, end.y, end.z);
            landing = ground != null ? ground : end;
        }

        curtain.origin = origin;
        curtain.landing = landing;
        curtain.forward = forward;
        double distance = origin.distanceTo(landing.add(0.0D, curtainRadius(CONFIG.curtainSize, 1.0F), 0.0D));
        curtain.travel = Math.max(4, (int) Math.ceil(distance / Math.max(0.1D, CONFIG.curtainSpeed / 20.0D)));
        Vec3 toward = landing.subtract(origin);
        FlameEffects.beam(level, user, FlamePayloads.BeamPayload.CURTAIN, style(user), (float) CONFIG.curtainSize, (float) toward.length(), curtain.travel, origin, toward);
        user.swing(InteractionHand.MAIN_HAND, true);
        FlameEffects.burst(level, origin, style(user), 1.4F, FlamePayloads.BurstPayload.SPARK);
        FlameCombat.sound(level, origin, SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
        FlameCombat.sound(level, origin, SoundEvents.FIRECHARGE_USE, 1.6F, 0.6F);
        FlameCombat.sound(level, origin, TensuraSoundEvents.BREATH_FIRE.get(), 1.4F, 0.7F);
    }

    private static void sweep(ServerLevel level, LivingEntity user, Curtain curtain, float progress) {
        Vec3 center = curtainCenter(curtain.origin, curtain.landing, CONFIG.curtainSize, progress);
        double width = curtainWidth(CONFIG.curtainSize, progress);
        double radius = curtainRadius(CONFIG.curtainSize, progress);
        double spread = curtainSpread(progress);
        double reach = radius * Math.sin(spread) + 1.0D;
        double drop = radius * (1.0D - Math.cos(spread)) + 1.2D;
        Vec3 right = FlameCombat.side(curtain.forward);
        AABB area = new AABB(center, center).inflate(width * 0.5D + reach + 1.0D, drop + 1.0D, width * 0.5D + reach + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> FlameCombat.canHit(user, other) && !curtain.hit.contains(other.getId()))) {
            Vec3 relative = target.getBoundingBox().getCenter().subtract(center);
            double half = target.getBbWidth() * 0.5D;
            if (Math.abs(relative.dot(curtain.forward)) > reach + half || Math.abs(relative.dot(right)) > width * 0.5D + half
                    || target.getBoundingBox().maxY < center.y - drop || target.getY() > center.y + 0.8D) {
                continue;
            }

            curtain.hit.add(target.getId());
            FlameCombat.burn(target, FlameCombat.flame(curtain.instance, user, HELL_SPIDER), (float) CONFIG.curtainDamage, null, 0.0F);
            FlameCombat.knock(target, user, curtain.instance, curtain.forward, 1.5D, 0.0D);
            FlameEffects.burst(level, target.getBoundingBox().getCenter(), style(user), 1.3F, FlamePayloads.BurstPayload.IMPACT);
            FlameCombat.sound(level, target.position(), SoundEvents.FIRECHARGE_USE, 1.2F, 0.8F);
        }
    }

    private static final class Storm {
        private final LivingEntity user;
        private final ManasSkillInstance instance;
        private final int life;
        private final Map<Integer, Long> struck = new HashMap<>();
        private Vec3 at = Vec3.ZERO;
        private int ticks;

        private Storm(LivingEntity user, ManasSkillInstance instance, int life) {
            this.user = user;
            this.instance = instance;
            this.life = life;
        }
    }

    private static final List<Storm> STORMS = new ArrayList<>();
    private static final int STORM_IGNITE = 8;
    private static final int STORM_SYNC = 4;

    private static void storm(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, FLARE_CIRCLE)) {
            return;
        }

        STORMS.add(new Storm(user, instance, Math.max(20, (int) Math.round(CONFIG.stormSeconds * 20.0D))));
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.STORM, style(user), STORM_IGNITE + 16, STORM_IGNITE);
        FlameEffects.burst(level, user.position().add(0.0D, user.getBbHeight() * 0.5D, 0.0D), style(user), 1.8F, FlamePayloads.BurstPayload.SPARK);
        FlameCombat.sound(level, user.position(), SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F);
        FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.2F, 0.7F);
        FlameHeat.add(instance, user, CONFIG.stormHeat);
        instance.setCoolDown(CONFIG.stormCooldown, FLARE_CIRCLE);
        instance.addMasteryPoint(user);
        FlameCombat.dirty(instance, user);
    }

    private static void syncStorm(ServerLevel level, Storm storm, int left) {
        FlameEffects.beam(level, storm.user, FlamePayloads.BeamPayload.STORM, style(storm.user), (float) CONFIG.stormRadius, (float) CONFIG.stormHeight, left, storm.at, Vec3.ZERO);
    }

    private static boolean tickStorm(Storm storm) {
        LivingEntity user = storm.user;
        if (!(user.level() instanceof ServerLevel level) || user.isRemoved()) {
            return true;
        }

        storm.ticks++;
        if (storm.ticks < STORM_IGNITE) {
            return false;
        }
        if (storm.ticks == STORM_IGNITE) {
            Vec3 ground = FlameMoves.findGround(level, user.getX(), user.getY(), user.getZ());
            storm.at = ground != null && ground.y <= user.getY() + 0.5D ? ground : user.position();
            syncStorm(level, storm, storm.life);
            FlameEffects.burst(level, storm.at.add(0.0D, 0.2D, 0.0D), style(storm.user), (float) CONFIG.stormRadius * 1.5F, FlamePayloads.BurstPayload.ERUPTION);
            FlameCombat.sound(level, storm.at, SoundEvents.BLAZE_SHOOT, 2.0F, 0.4F);
            FlameCombat.sound(level, storm.at, SoundEvents.BREEZE_WHIRL, 2.0F, 0.5F);
            FlameCombat.sound(level, storm.at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.3F);
            return false;
        }

        int age = storm.ticks - STORM_IGNITE;
        if (age >= storm.life) {
            explodeStorm(level, storm);
            return true;
        }

        if (age % STORM_SYNC == 0) {
            syncStorm(level, storm, storm.life - age);
        }
        engulf(level, storm);
        if (age % 6 == 0) {
            FlameCombat.sound(level, storm.at, SoundEvents.FIRE_AMBIENT, 2.5F, 0.5F + user.getRandom().nextFloat() * 0.2F);
        }
        if (age % 16 == 0) {
            FlameCombat.sound(level, storm.at, SoundEvents.BREEZE_WHIRL, 1.8F, 0.5F + age / (float) storm.life * 0.4F);
        }
        if (age % 10 == 0) {
            FlameCombat.sound(level, storm.at, SoundEvents.BLAZE_BURN, 1.6F, 0.6F);
        }
        if (age % 40 == 0) {
            storm.instance.addMasteryPoint(user);
        }
        FlameHeat.markUsed(storm.instance, user);
        return false;
    }

    private static void explodeStorm(ServerLevel level, Storm storm) {
        syncStorm(level, storm, 0);
        double radius = CONFIG.stormExplosionRadius;
        Vec3 center = storm.at.add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, CONFIG.stormHeight, radius),
                other -> FlameCombat.canHit(storm.user, other) && other.position().subtract(storm.at).horizontalDistance() <= radius + other.getBbWidth() * 0.5D)) {
            FlameCombat.burn(target, FlameCombat.flame(storm.instance, storm.user, FLARE_CIRCLE), (float) CONFIG.stormExplosionDamage, null, 0.0F);
            Vec3 away = target.position().subtract(storm.at).multiply(1.0D, 0.0D, 1.0D);
            FlameCombat.knock(target, storm.user, storm.instance, away.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : away, 5.0D, 0.6D);
        }
        FlameEffects.burst(level, center, style(storm.user), (float) radius, FlamePayloads.BurstPayload.ERUPTION);
        FlameEffects.burst(level, center.add(0.0D, CONFIG.stormHeight * 0.3D, 0.0D), style(storm.user), (float) radius * 0.7F, FlamePayloads.BurstPayload.EXPLOSION);
        FlameEffects.burst(level, center, style(storm.user), 3.0F, FlamePayloads.BurstPayload.EXPLOSION);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0D, center.z, 2, radius * 0.3D, 1.0D, radius * 0.3D, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + CONFIG.stormHeight * 0.5D, center.z, 40, radius * 0.4D, CONFIG.stormHeight * 0.3D, radius * 0.4D, 0.08D);
        FlameCombat.sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
        FlameCombat.sound(level, center, SoundEvents.BLAZE_SHOOT, 2.5F, 0.4F);
        FlameCombat.sound(level, center, SoundEvents.FIRECHARGE_USE, 2.5F, 0.5F);
        storm.instance.addMasteryPoint(storm.user);
    }

    private static void engulf(ServerLevel level, Storm storm) {
        double radius = CONFIG.stormRadius;
        double height = CONFIG.stormHeight;
        long now = level.getGameTime();
        int hitTicks = Math.max(1, (int) Math.round(CONFIG.stormHitSeconds * 20.0D));
        Vec3 base = storm.at;
        double reach = radius + CONFIG.stormPullRange;
        AABB area = new AABB(base.x - reach, base.y - 1.0D, base.z - reach, base.x + reach, base.y + height, base.z + reach);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> FlameCombat.canHit(storm.user, other))) {
            Vec3 offset = target.position().subtract(base);
            Vec3 flat = new Vec3(offset.x, 0.0D, offset.z);
            double distance = flat.length();
            double half = target.getBbWidth() * 0.5D;
            if (distance > radius + CONFIG.stormPullRange + half) {
                continue;
            }

            Vec3 inward = distance < 1.0E-3D ? Vec3.ZERO : flat.scale(-1.0D / distance);
            Vec3 around = new Vec3(-inward.z, 0.0D, inward.x);
            Vec3 pull = inward.scale(distance > radius ? 0.5D : 0.12D).add(around.scale(0.4D));
            double rise = offset.y < height * 0.4D ? 0.2D : 0.02D;
            target.setDeltaMovement(pull.x, rise, pull.z);
            target.fallDistance = 0.0F;
            target.hurtMarked = true;
            if (distance > radius + half) {
                continue;
            }

            Long last = storm.struck.get(target.getId());
            if (last == null || now - last >= hitTicks) {
                storm.struck.put(target.getId(), now);
                FlameCombat.burn(target, FlameCombat.flame(storm.instance, storm.user, FLARE_CIRCLE), (float) CONFIG.stormDamage, null, 0.0F);
                FlameEffects.burst(level, target.getBoundingBox().getCenter(), style(storm.user), 0.9F, FlamePayloads.BurstPayload.IMPACT);
            }
        }
    }

    private static final class Seize {
        private final ManasSkillInstance instance;
        private final LivingEntity target;
        private final Vec3 userAt;
        private final Vec3 targetAt;
        private final Vec3 facing;
        private final Vec3 hands;
        private final int total;
        private final int blueAt;
        private final int hitTicks;
        private int ticks;
        private boolean blue;

        private Seize(ManasSkillInstance instance, LivingEntity target, Vec3 userAt, Vec3 targetAt, Vec3 facing, Vec3 hands, int total, int blueAt, int hitTicks) {
            this.instance = instance;
            this.target = target;
            this.userAt = userAt;
            this.targetAt = targetAt;
            this.facing = facing;
            this.hands = hands;
            this.total = total;
            this.blueAt = blueAt;
            this.hitTicks = hitTicks;
        }
    }

    private static final Map<LivingEntity, Seize> SEIZES = new WeakHashMap<>();

    private static void seize(ServerLevel level, ManasSkillInstance instance, LivingEntity user, LivingEntity target, FlameStyle style) {
        if (SEIZES.containsKey(user) || isGrappled(target)) {
            return;
        }

        Vec3 toward = target.position().subtract(user.position()).multiply(1.0D, 0.0D, 1.0D);
        Vec3 facing = toward.lengthSqr() < 1.0E-4D ? flat(user.getViewVector(1.0F), user.getYRot()) : toward.normalize();
        Vec3 userAt = user.position();
        Vec3 front = userAt.add(facing.scale((user.getBbWidth() + target.getBbWidth()) * 0.5D + 0.3D));
        Vec3 targetAt = new Vec3(front.x, target.getY(), front.z);
        if (!level.noCollision(target, target.getDimensions(target.getPose()).makeBoundingBox(targetAt))) {
            targetAt = target.position();
        }
        if (target.getBbHeight() <= user.getBbHeight() * CONFIG.grabSizePercent) {
            Vec3 lifted = targetAt.add(0.0D, CONFIG.grabLift, 0.0D);
            if (level.noCollision(target, target.getDimensions(target.getPose()).makeBoundingBox(lifted))) {
                targetAt = lifted;
            }
        }
        double headY = Math.min(targetAt.y + target.getEyeHeight(), userAt.y + user.getEyeHeight() + 0.3D);
        Vec3 hands = new Vec3(targetAt.x, headY, targetAt.z).subtract(facing.scale(target.getBbWidth() * 0.5D + 0.1D));
        int total = Math.max(10, (int) Math.round(CONFIG.grabSeconds * 20.0D));
        int blueAt = Mth.clamp((int) Math.round(CONFIG.grabBlueSeconds * 20.0D), 0, total);
        int hitTicks = Math.max(1, (int) Math.round(CONFIG.grabHitSeconds * 20.0D));
        Seize seize = new Seize(instance, target, userAt, targetAt, facing, hands, total, blueAt, hitTicks);
        SEIZES.put(user, seize);
        weightless(user, true);
        weightless(target, true);
        hold(user, userAt);
        hold(target, targetAt);

        user.swing(InteractionHand.MAIN_HAND, true);
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.GRIP, style, total, 0.0F);
        sendSeize(level, user, seize, style);
        FlameEffects.burst(level, hands, style, 1.2F, FlamePayloads.BurstPayload.IMPACT);
        FlameCombat.sound(level, hands, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.6F);
        FlameCombat.sound(level, hands, SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F);
        FlameCombat.sound(level, hands, TensuraSoundEvents.BREATH_FIRE.get(), 1.2F, 0.8F);
        instance.addMasteryPoint(user);
    }

    private static void sendSeize(ServerLevel level, LivingEntity user, Seize seize, FlameStyle style) {
        FlameEffects.beam(level, user, FlamePayloads.BeamPayload.GRIP, style, 0.9F, (float) (seize.target.getBbWidth() + 2.2D), seize.total - seize.ticks + 2, seize.hands, seize.facing);
    }

    private static void tickSeize(LivingEntity user, Seize seize) {
        LivingEntity target = seize.target;
        if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved() || !target.isAlive() || target.isRemoved() || target.level() != level) {
            endSeize(user, seize, false);
            return;
        }

        seize.ticks++;
        hold(user, seize.userAt);
        hold(target, seize.targetAt);
        if (!seize.blue && seize.ticks >= seize.blueAt) {
            seize.blue = true;
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.GRIP, FlameStyle.BLUE, seize.total, 0.0F);
            sendSeize(level, user, seize, FlameStyle.BLUE);
            FlameEffects.burst(level, seize.hands, FlameStyle.BLUE, 1.8F, FlamePayloads.BurstPayload.SPARK);
            FlameCombat.sound(level, seize.hands, SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.7F);
            FlameCombat.sound(level, seize.hands, SoundEvents.FIRECHARGE_USE, 1.4F, 1.2F);
            FlameCombat.sound(level, seize.hands, SoundEvents.BLAZE_SHOOT, 1.2F, 1.4F);
        }

        FlameStyle style = seize.blue ? FlameStyle.BLUE : style(user);
        if (seize.ticks % seize.hitTicks == 0) {
            float damage = (float) (CONFIG.grabDamage * (seize.blue ? CONFIG.grabBlueMultiplier : 1.0D));
            FlameCombat.burn(target, FlameCombat.flame(seize.instance, user, JET_BURN), damage, null, 0.0F);
            FlameEffects.burn(level, target, style, 30);
        }
        if (seize.ticks % 4 == 0) {
            FlameCombat.sound(level, seize.hands, TensuraSoundEvents.BREATH_FIRE.get(), 1.0F, seize.blue ? 1.3F : 0.9F);
        }
        if (seize.ticks % 9 == 0) {
            FlameCombat.sound(level, seize.hands, SoundEvents.FIRE_AMBIENT, 1.5F, 0.7F);
        }
        if (seize.ticks % 20 == 0) {
            seize.instance.addMasteryPoint(user);
        }
        FlameHeat.markUsed(seize.instance, user);
        if (seize.ticks >= seize.total) {
            endSeize(user, seize, true);
        }
    }

    private static void endSeize(LivingEntity user, Seize seize, boolean finished) {
        SEIZES.remove(user);
        LivingEntity target = seize.target;
        weightless(user, false);
        weightless(target, false);
        if (user instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(user.position(), 0));
        }
        if (target instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new FlamePayloads.HoldPayload(target.position(), 0));
        }
        if (!(user.level() instanceof ServerLevel level)) {
            return;
        }

        FlameStyle style = seize.blue ? FlameStyle.BLUE : style(user);
        FlameEffects.beam(level, user, FlamePayloads.BeamPayload.GRIP, style, 0.0F, 0.0F, 0, seize.hands, seize.facing);
        FlameEffects.action(level, user, FlamePayloads.ActionPayload.GRIP, style, 0, 0.0F);
        if (finished && target.isAlive()) {
            FlameCombat.knock(target, user, seize.instance, seize.facing, 3.0D, 0.25D);
            FlameEffects.burst(level, seize.hands, style, 1.8F, FlamePayloads.BurstPayload.EXPLOSION);
            FlameCombat.sound(level, seize.hands, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 1.1F);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!GRAPPLES.isEmpty()) {
            for (Map.Entry<LivingEntity, Grapple> entry : List.copyOf(GRAPPLES.entrySet())) {
                tickGrapple(entry.getKey(), entry.getValue());
            }
        }
        if (!CURTAINS.isEmpty()) {
            for (Map.Entry<LivingEntity, Curtain> entry : List.copyOf(CURTAINS.entrySet())) {
                tickCurtain(entry.getKey(), entry.getValue());
            }
        }
        if (!STORMS.isEmpty()) {
            STORMS.removeIf(EndeavorHellflameQuirk::tickStorm);
        }
        if (!SEIZES.isEmpty()) {
            for (Map.Entry<LivingEntity, Seize> entry : List.copyOf(SEIZES.entrySet())) {
                tickSeize(entry.getKey(), entry.getValue());
            }
        }
        if (!SAFE_FALLS.isEmpty() && event.getServer().getTickCount() % 40 == 0) {
            SAFE_FALLS.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().level().getGameTime() > entry.getValue());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<LivingEntity, Grapple> entry : List.copyOf(GRAPPLES.entrySet())) {
            release(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<LivingEntity, Seize> entry : List.copyOf(SEIZES.entrySet())) {
            endSeize(entry.getKey(), entry.getValue(), false);
        }
        GRAPPLES.clear();
        SAFE_FALLS.clear();
        CURTAINS.clear();
        STORMS.clear();
        SEIZES.clear();
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        Long until = SAFE_FALLS.get(event.getEntity());
        if (until != null && event.getEntity().level().getGameTime() <= until) {
            event.setCanceled(true);
            SAFE_FALLS.remove(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onMelee(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && isGrappled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onGrappleDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GRAPPLES.isEmpty()) {
            return;
        }

        DamageSource source = event.getSource();
        if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker && TensuraDamageHelper.isPhysicalAttack(source) && isGrappled(attacker)) {
            event.setCanceled(true);
            return;
        }
        if (GRAPPLES.containsKey(target)) {
            event.setAmount(DamageReduction.reduce(target, source, event.getAmount(), CONFIG.ultraReduction));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHeatAttack(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity().level().isClientSide || !(source.getEntity() instanceof LivingEntity attacker) || !TensuraDamageHelper.isHeat(source) && !BlueflameQuirk.isFlame(source)) {
            return;
        }
        if (isFlameOn(attacker)) {
            TensuraDamageSource tensura = (TensuraDamageSource) source;
            tensura.tensura$setResistanceBypassLevel(Math.max(tensura.tensura$getResistanceBypassLevel(), 1.0F));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }

        DamageSource source = event.getSource();
        ManasSkillInstance defense = getHellflame(target).orElse(null);
        if (defense != null) {
            boolean fromBlueflame = source.getEntity() instanceof LivingEntity attacker && BlueflameQuirk.getBlueflame(attacker).isPresent();
            if (!fromBlueflame && !backlash && (BlueflameQuirk.isFlame(source) || TensuraDamageHelper.isHeat(source))) {
                event.setAmount(DamageReduction.reduce(target, source, event.getAmount(), CONFIG.heatReduction));
            }
            if (TensuraDamageHelper.isWaterDamage(source) || TensuraDamageHelper.isCold(source)) {
                defense.getOrCreateTag().putLong(COOLING_TAG, target.level().getGameTime() + CONFIG.coolingSeconds * 20L);
                if (target.level() instanceof ServerLevel level && FlameHeat.get(defense) > 0.0D) {
                    level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(0.6D), target.getZ(), 10, 0.3D, 0.4D, 0.3D, 0.05D);
                    FlameCombat.sound(level, target.position(), SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.2F);
                }
            }
        }

        if (source.getEntity() instanceof LivingEntity attacker && attacker != target) {
            ManasSkillInstance offense = getHellflame(attacker).orElse(null);
            if (offense != null && isCooling(attacker, offense)) {
                event.setAmount((float) (event.getAmount() * (1.0D - CONFIG.coolingReduction)));
            }
        }
    }

}

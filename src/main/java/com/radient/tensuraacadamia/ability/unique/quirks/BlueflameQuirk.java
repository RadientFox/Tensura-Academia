package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.FlameArrowEntity;
import com.radient.tensuraacadamia.entity.FlamePillarEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.HitRules;
import io.github.manasmods.manascore.attribute.api.ManasCoreAttributeUtils;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import io.github.manasmods.tensura.particle.option.ShockWaveParticleOptions;
import io.github.manasmods.tensura.particle.option.SimpleAuraParticleOptions;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.block.TensuraBlocks;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import io.github.manasmods.tensura.registry.skill.ResistanceSkills;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class BlueflameQuirk extends Skill {

    private static final QuirkSkillsConfig.Blueflame CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Blueflame;

    static final int FLASHFIRE_FIST = 0;
    static final int JET_BURN = 1;
    static final int VANISHING_FIST = 2;
    static final int HELL_SPIDER = 3;
    static final int HELL_MINEFIELD = 4;
    static final int PROMINENCE_BURN = 5;
    static final int PHOSPHOR = 6;
    static final int MODES = 7;

    public static final String PHOSPHOR_TAG = "PhosphorUntil";
    private static final int LEND_SECONDS = 10;
    private static final double PROMINENCE_SHARE = 0.5D;
    private static final ResourceLocation FLAME_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "blueflame_flame_boost");

    public BlueflameQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/blueflame.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case FLASHFIRE_FIST -> CONFIG.fistAuraCost;
            case JET_BURN -> CONFIG.jetAuraCost;
            case VANISHING_FIST -> CONFIG.vanishAuraCost;
            case HELL_SPIDER -> CONFIG.spiderAuraCost;
            case HELL_MINEFIELD -> CONFIG.minefieldAuraCost;
            case PROMINENCE_BURN -> CONFIG.prominenceAuraCost;
            case PHOSPHOR -> CONFIG.phosphorAuraCost;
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
        return switch (mode) {
            case PROMINENCE_BURN -> FlameCombat.hasMasteryShare(instance, PROMINENCE_SHARE);
            case PHOSPHOR -> FlameCombat.hasMasteryShare(instance, 1.0D);
            default -> true;
        };
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case FLASHFIRE_FIST -> "blueflame.flashfire_fist";
            case JET_BURN -> "blueflame.jet_burn";
            case VANISHING_FIST -> "blueflame.vanishing_fist";
            case HELL_SPIDER -> "blueflame.hell_spider";
            case HELL_MINEFIELD -> "blueflame.hell_minefield";
            case PROMINENCE_BURN -> "blueflame.prominence_burn";
            case PHOSPHOR -> "blueflame.phosphor";
            default -> super.getModeId(instance, mode);
        };
    }

    public static void coolFromFrost(LivingEntity entity, double cold) {
        getBlueflame(entity).ifPresent(instance -> FlameHeat.cool(instance, entity, cold * CONFIG.frostHeatReduction));
    }

    public static Optional<ManasSkillInstance> getBlueflame(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.BLUEFLAME.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static boolean isPhosphor(LivingEntity entity) {
        CompoundTag tag = getBlueflame(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag != null && tag.getLong(PHOSPHOR_TAG) > entity.level().getGameTime();
    }

    public static FlameStyle styleFor(LivingEntity entity) {
        return isPhosphor(entity) ? FlameStyle.PURPLE : FlameStyle.BLUE;
    }

    private static FlameMoves.Fist fist() {
        return new FlameMoves.Fist(FLASHFIRE_FIST, CONFIG.fistDamage, CONFIG.fistHeatDamage, CONFIG.fistRange, CONFIG.fistSize, CONFIG.fistSeconds, CONFIG.fistHeat, CONFIG.fistOverHeat, CONFIG.fistCooldown);
    }

    private static FlameMoves.Jet jet() {
        return new FlameMoves.Jet(JET_BURN, CONFIG.jetRange, CONFIG.jetDamage, CONFIG.jetSpeed, CONFIG.jetKnockback, CONFIG.jetHeat, CONFIG.jetCooldown);
    }

    private static FlameMoves.Vanish vanish() {
        return new FlameMoves.Vanish(VANISHING_FIST, CONFIG.vanishDamage, CONFIG.vanishDamagePercent, CONFIG.vanishRange, CONFIG.vanishRadius, CONFIG.vanishSize, CONFIG.vanishHeat, CONFIG.vanishCooldown);
    }

    private static FlameMoves.Spider spider() {
        return new FlameMoves.Spider(HELL_SPIDER, CONFIG.spiderDamage, CONFIG.spiderHeatDamage, CONFIG.spiderRange, CONFIG.spiderSize, CONFIG.spiderMarkSeconds, CONFIG.spiderHeat, CONFIG.spiderCooldown);
    }

    private static FlameMoves.Minefield minefield() {
        return new FlameMoves.Minefield(HELL_MINEFIELD, CONFIG.minefieldRadius, CONFIG.minefieldDamage, CONFIG.minefieldPillarSeconds, CONFIG.minefieldInterval, CONFIG.minefieldPillarHeight,
                CONFIG.minefieldPillarCount, CONFIG.minefieldHeat, CONFIG.minefieldCooldown);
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

        FlameStyle style = styleFor(entity);
        switch (mode) {
            case FLASHFIRE_FIST -> FlameMoves.startFist(level, instance, entity, fist(), style);
            case JET_BURN -> FlameMoves.jet(level, instance, entity, jet(), style);
            case VANISHING_FIST -> FlameMoves.vanish(level, instance, entity, vanish(), style);
            case HELL_SPIDER -> FlameMoves.spider(level, instance, entity, spider(), style);
            case HELL_MINEFIELD -> FlameMoves.startMinefield(level, instance, entity, minefield(), style);
            case PROMINENCE_BURN -> FlameMoves.startCharge(level, instance, entity, prominence(), style);
            case PHOSPHOR -> phosphor(level, instance, entity);
            default -> {
            }
        }
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }

        FlameStyle style = styleFor(entity);
        return switch (mode) {
            case FLASHFIRE_FIST -> FlameMoves.holdFist(level, entity, style);
            case HELL_MINEFIELD -> FlameMoves.holdMinefield(level, entity, style);
            case PROMINENCE_BURN -> FlameMoves.holdCharge(level, entity, style);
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
            case HELL_MINEFIELD -> FlameMoves.stopMinefield(level, entity, true);
            case PROMINENCE_BURN -> FlameMoves.releaseCharge(level, entity);
            default -> {
            }
        }
    }

    private static void phosphor(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        if (isPhosphor(entity)) {
            FlameCombat.fail(entity, Component.translatable("tracadamia.skill.blueflame.phosphor_active"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(entity, instance, PHOSPHOR)) {
            return;
        }

        instance.getOrCreateTag().putLong(PHOSPHOR_TAG, level.getGameTime() + CONFIG.phosphorSeconds * 20L);
        instance.setCoolDown(CONFIG.phosphorSeconds + CONFIG.phosphorCooldown, PHOSPHOR);
        instance.addMasteryPoint(entity);
        FlameCombat.dirty(instance, entity);
        updateBoost(instance, entity);
        FlameEffects.burst(level, entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D), FlameStyle.PURPLE, 2.0F, FlamePayloads.BurstPayload.IMPACT);
        FlameCombat.sound(level, entity.position(), SoundEvents.BEACON_ACTIVATE, 1.5F, 0.6F);
        FlameCombat.sound(level, entity.position(), SoundEvents.BLAZE_SHOOT, 1.5F, 0.4F);
        FlameCombat.sound(level, entity.position(), SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.6F);
        FlameCombat.message(entity, Component.translatable("tracadamia.skill.blueflame.phosphor_on"));
    }

    private static void endPhosphor(ManasSkillInstance instance, LivingEntity entity, boolean died) {
        CompoundTag tag = instance.getOrCreateTag();
        if (!tag.contains(PHOSPHOR_TAG)) {
            return;
        }

        tag.remove(PHOSPHOR_TAG);
        instance.setCoolDown(CONFIG.phosphorCooldown, PHOSPHOR);
        FlameCombat.dirty(instance, entity);
        updateBoost(instance, entity);
        if (!died && entity.level() instanceof ServerLevel level) {
            FlameCombat.sound(level, entity.position(), SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.5F);
        }
    }

//    @Override
//    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
//        return instance.getMastery() >= 0.0D;
//    }
//
//    @Override
//    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
//        updateBoost(instance, entity);
//        if (entity.level() instanceof ServerLevel level) {
//            FlameEffects.burst(level, entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D), styleFor(entity), 1.2F, FlamePayloads.BurstPayload.SPARK);
//            FlameCombat.sound(level, entity.position(), SoundEvents.SOUL_ESCAPE.value(), 1.0F, 1.2F);
//        }
//    }
//
//    @Override
//    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
//        updateBoost(instance, entity);
//        if (entity.level() instanceof ServerLevel level) {
//            FlameCombat.sound(level, entity.position(), SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.2F);
//        }
//    }

    private static void updateBoost(ManasSkillInstance instance, LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }
        double boost = CONFIG.flameBoost + (isPhosphor(entity) ? CONFIG.phosphorFlameBoost : 0.0D);
        AdditiveBoost.apply(entity, TensuraAttributes.FLAME_BOOST, FLAME_BOOST, instance.getMastery() >= 0.0D ? boost : 0.0D);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        fixCooldowns(instance, MODES);
        if (!instance.isTemporarySkill()) {
            lendColdResistance(entity);
        }
        if (!(entity instanceof ServerPlayer)) {
            updateBoost(instance, entity);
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
        AdditiveBoost.apply(entity, TensuraAttributes.FLAME_BOOST, FLAME_BOOST, 0.0D);
        SkillStorage skills = SkillAPI.getSkillsFrom(entity);
        if (skills.getSkill(ResistanceSkills.COLD_RESISTANCE.get()).filter(ManasSkillInstance::isTemporarySkill).isPresent()) {
            skills.forgetSkill(ResistanceSkills.COLD_RESISTANCE.get());
        }
        if (entity.level() instanceof ServerLevel level) {
            FlameMoves.forget(level, entity);
        }
    }

    private static void lendColdResistance(LivingEntity entity) {
        TensuraSkill skill = ResistanceSkills.COLD_RESISTANCE.get();
        SkillStorage skills = SkillAPI.getSkillsFrom(entity);
        ManasSkillInstance owned = skills.getSkill(skill).orElse(null);
        if (owned == null) {
            TensuraSkillInstance lent = skill.createLearningInstance(entity);
            lent.setMastery(0.0D);
            lent.setRemoveTime(LEND_SECONDS);
            if (SkillHelper.learnSkill(entity, lent, LEND_SECONDS)) {
                skills.getSkill(skill).filter(learned -> !learned.isToggled()).ifPresent(learned -> {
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

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            getBlueflame(player).ifPresent(instance -> tickPassive(player, instance));
        }
    }

    static void fixCooldowns(ManasSkillInstance instance, int modes) {
        List<Integer> cooldowns = instance.getCooldownList();
        if (cooldowns.size() < modes) {
            List<Integer> longer = new ArrayList<>(cooldowns);
            while (longer.size() < modes) {
                longer.add(0);
            }
            instance.setCoolDownList(longer);
            instance.markDirty();
        }
    }

    private static void tickPassive(ServerPlayer player, ManasSkillInstance instance) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        fixCooldowns(instance, MODES);
        FlameHeat.tick(instance, player, CONFIG.heatLoss, CONFIG.coolSeconds, CONFIG.overheatRecoverHeat);

        boolean phosphor = isPhosphor(player);
        if (!phosphor && instance.getOrCreateTag().contains(PHOSPHOR_TAG)) {
            endPhosphor(instance, player, false);
        }
        if (now % 10L == 0L) {
            updateBoost(instance, player);
        }
        if (now % 20L != 0L || player.isCreative() || player.isSpectator()) {
            return;
        }

        double heat = FlameHeat.get(instance);
        boolean overheated = FlameHeat.isOverheated(instance);
        float burn = 0.0F;
        if (overheated) {
            burn += (float) (player.getMaxHealth() * CONFIG.overheatHealthDamage);
        } else if (heat >= CONFIG.burnHeat) {
            burn += (float) (player.getMaxHealth() * CONFIG.burnHealthDamage);
        }
        if (phosphor) {
            burn += (float) (player.getMaxHealth() * CONFIG.phosphorHealthDamage);
            float soul = (float) (player.getAttributeValue(TensuraAttributes.MAX_SPIRITUAL_HEALTH) * CONFIG.phosphorSoulHealthDamage);
            if (soul > 0.0F) {
                TensuraDamageHelper.directSpiritualHurt(player, null, soul);
            }
        }
        if (burn > 0.0F) {
            DamageSource source = player.damageSources().source(TensuraDamageTypes.BURN);
            ((TensuraDamageSource) source).tensura$setResistanceBypassLevel(1.0F);
            player.invulnerableTime = 0;
            player.hurt(source, burn);
            if (!phosphor) {
                FlameEffects.burn(level, player, FlameStyle.BLUE, 30);
            }
        }
    }

    static boolean isFlame(DamageSource source) {
        return ((TensuraDamageSource) source).tensura$getElement() == Element.FLAME || TensuraDamageHelper.isFireDamage(source) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(TensuraDamageTypes.FIRE_ELEMENTAL) || source.is(TensuraDamageTypes.HEAT_WAVE) || source.is(TensuraDamageTypes.FLAME_BREATH)
                || source.is(TensuraDamageTypes.BLACK_FLAME) || source.is(TensuraDamageTypes.BURN);
    }

    @SubscribeEvent
    public static void onFlameDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == target || !isFlame(event.getSource())) {
            return;
        }

        ManasSkillInstance instance = getBlueflame(attacker).orElse(null);
        if (instance == null) {
            return;
        }
        boolean phosphor = isPhosphor(attacker);
        if (!phosphor && !((Skill) instance.getSkill()).isInSlot(attacker, instance)) {
            return;
        }

        float soul = (float) (event.getOriginalDamage() * (phosphor ? CONFIG.phosphorSoulDamagePercent : CONFIG.soulDamagePercent));
        if (soul > 0.0F && target.isAlive()) {
            TensuraDamageHelper.directSpiritualHurt(target, attacker, soul);
        }
        FlameEffects.burn(level, target, phosphor ? FlameStyle.PURPLE : FlameStyle.BLUE, 60);
    }

    @SubscribeEvent
    public static void onUserHurt(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSource().getEntity() != null && event.getSource().getEntity() != entity) {
            FlameMoves.onMinefieldUserHurt(entity);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide) {
            getBlueflame(entity).ifPresent(instance -> endPhosphor(instance, entity, true));
        }
    }

    public enum FlameStyle {
        BLUE(0.25F, 0.72F, 1.0F, 1.0F, 1.0F, 1.0F),
        PURPLE(0.68F, 0.3F, 1.0F, 1.0F, 0.55F, 1.0F),
        RED(1.0F, 0.45F, 0.1F, 1.0F, 1.0F, 1.0F);

        public final float red;
        public final float green;
        public final float blue;
        public final float tintRed;
        public final float tintGreen;
        public final float tintBlue;

        FlameStyle(float red, float green, float blue, float tintRed, float tintGreen, float tintBlue) {
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.tintRed = tintRed;
            this.tintGreen = tintGreen;
            this.tintBlue = tintBlue;
        }

        public static FlameStyle byId(int id) {
            FlameStyle[] styles = values();
            return styles[Math.floorMod(id, styles.length)];
        }

        public int color() {
            return 0xFF000000 | Math.round(this.red * 255.0F) << 16 | Math.round(this.green * 255.0F) << 8 | Math.round(this.blue * 255.0F);
        }

        public BlockState block() {
            return switch (this) {
                case BLUE -> Blocks.SOUL_FIRE.defaultBlockState();
                case PURPLE -> TensuraBlocks.BLACK_FIRE.get().defaultBlockState();
                case RED -> Blocks.FIRE.defaultBlockState();
            };
        }

        public ParticleOptions flame() {
            return switch (this) {
                case BLUE -> ParticleTypes.SOUL_FIRE_FLAME;
                case PURPLE -> TensuraParticleTypes.PLASMA_FIRE.get();
                case RED -> ParticleTypes.FLAME;
            };
        }

        public ParticleOptions bigFlame() {
            return switch (this) {
                case BLUE -> ParticleTypes.SOUL_FIRE_FLAME;
                case PURPLE -> TensuraParticleTypes.PLASMA_FIRE.get();
                case RED -> TensuraParticleTypes.RED_FIRE.get();
            };
        }

        public ParticleOptions ember() {
            return switch (this) {
                case BLUE -> ParticleTypes.SOUL;
                case PURPLE -> ParticleTypes.WITCH;
                case RED -> ParticleTypes.LAVA;
            };
        }

        public ParticleOptions glow(float alpha, float scale, int life) {
            return new SimpleAuraParticleOptions(this.red, this.green, this.blue, alpha, scale, 0.0F, life);
        }

        public ParticleOptions ring(float alpha, float scale) {
            return new ShockWaveParticleOptions(this.red, this.green, this.blue, alpha, scale, 0.0F, false);
        }

        public ParticleOptions inwardRing(float alpha, float scale) {
            return new ShockWaveParticleOptions(this.red, this.green, this.blue, alpha, scale, 0.0F, true);
        }

    }

    public static final class FlameHeat {

        public static final double MAX = 100.0D;
        public static final String HEAT_TAG = "Heat";
        public static final String OVERHEATED_TAG = "Overheated";
        private static final String USED_TAG = "HeatUsed";
        private static final String SHOWN_TAG = "HeatShown";
        private static final int SYNC_STEP = 3;

        private FlameHeat() {
        }

        public static double get(@Nullable ManasSkillInstance instance) {
            CompoundTag tag = instance == null ? null : instance.getTag();
            return tag == null ? 0.0D : tag.getDouble(HEAT_TAG);
        }

        public static boolean isOverheated(@Nullable ManasSkillInstance instance) {
            CompoundTag tag = instance == null ? null : instance.getTag();
            return tag != null && tag.getBoolean(OVERHEATED_TAG);
        }

        static void add(ManasSkillInstance instance, LivingEntity entity, double amount) {
            if (amount <= 0.0D || entity.level().isClientSide) {
                return;
            }

            FrostQuirk.warmFromFlame(entity, amount);
            CompoundTag tag = instance.getOrCreateTag();
            double heat = Math.min(MAX, tag.getDouble(HEAT_TAG) + amount);
            tag.putDouble(HEAT_TAG, heat);
            tag.putLong(USED_TAG, entity.level().getGameTime());
            if (heat >= MAX && !tag.getBoolean(OVERHEATED_TAG)) {
                tag.putBoolean(OVERHEATED_TAG, true);
                overheat(entity);
                sync(instance, entity, true);
                return;
            }
            sync(instance, entity, false);
        }

        static void markUsed(ManasSkillInstance instance, LivingEntity entity) {
            instance.getOrCreateTag().putLong(USED_TAG, entity.level().getGameTime());
        }

        static void tick(ManasSkillInstance instance, LivingEntity entity, double lossPerSecond, int coolSeconds, double recoverHeat) {
            CompoundTag tag = instance.getOrCreateTag();
            double heat = tag.getDouble(HEAT_TAG);
            boolean overheated = tag.getBoolean(OVERHEATED_TAG);
            if (heat <= 0.0D && !overheated) {
                return;
            }

            long now = entity.level().getGameTime();
            if (now - tag.getLong(USED_TAG) >= coolSeconds * 20L) {
                heat = Math.max(0.0D, heat - lossPerSecond / 20.0D);
                tag.putDouble(HEAT_TAG, heat);
            }

            if (overheated && heat <= recoverHeat) {
                tag.putBoolean(OVERHEATED_TAG, false);
                if (entity.level() instanceof ServerLevel level) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.FIRE_EXTINGUISH, entity.getSoundSource(), 0.6F, 1.4F);
                }
                sync(instance, entity, true);
                return;
            }
            sync(instance, entity, false);
        }

        static void cool(ManasSkillInstance instance, LivingEntity entity, double amount) {
            CompoundTag tag = instance.getOrCreateTag();
            double heat = tag.getDouble(HEAT_TAG);
            if (heat <= 0.0D) {
                return;
            }
            tag.putDouble(HEAT_TAG, Math.max(0.0D, heat - amount));
            sync(instance, entity, false);
        }

        static void clear(ManasSkillInstance instance, LivingEntity entity) {
            CompoundTag tag = instance.getOrCreateTag();
            if (tag.getDouble(HEAT_TAG) > 0.0D || tag.getBoolean(OVERHEATED_TAG)) {
                tag.remove(HEAT_TAG);
                tag.remove(OVERHEATED_TAG);
                sync(instance, entity, true);
            }
        }

        private static void sync(ManasSkillInstance instance, LivingEntity entity, boolean force) {
            CompoundTag tag = instance.getOrCreateTag();
            int shown = (int) Math.ceil(tag.getDouble(HEAT_TAG));
            int last = tag.getInt(SHOWN_TAG);
            if (force || shown != last && (Math.abs(shown - last) >= SYNC_STEP || shown == 0 || shown >= MAX)) {
                tag.putInt(SHOWN_TAG, shown);
                FlameCombat.dirty(instance, entity);
            }
        }

        private static void overheat(LivingEntity entity) {
            if (!(entity.level() instanceof ServerLevel level)) {
                return;
            }

            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.LAVA_EXTINGUISH, entity.getSoundSource(), 1.0F, 0.6F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY(0.6D), entity.getZ(), 30, entity.getBbWidth() * 0.5D, entity.getBbHeight() * 0.4D, entity.getBbWidth() * 0.5D, 0.06D);
        }

    }

    public static final class FlameCombat {

        private static final double VISUAL_RANGE = 128.0D;

        private FlameCombat() {
        }

        public static void dirty(ManasSkillInstance instance, LivingEntity entity) {
            instance.markDirty();
            SkillAPI.getSkillsFrom(entity).markDirty();
        }

        static void message(LivingEntity entity, Component message) {
            if (entity instanceof Player player) {
                player.displayClientMessage(message, true);
            }
        }

        static void fail(LivingEntity entity, Component message) {
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), TensuraSoundEvents.GENERIC_CAST_FAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            message(entity, message.copy().withStyle(ChatFormatting.RED));
        }

        static void sound(Level level, Vec3 at, SoundEvent sound, float volume, float pitch) {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
        }

        static void send(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(at) <= VISUAL_RANGE * VISUAL_RANGE) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        public static DamageSource flame(ManasSkillInstance instance, LivingEntity user, int mode) {
            DamageSource source = ((Skill) instance.getSkill()).createSource(instance, user, TensuraDamageTypes.FIRE_ELEMENTAL, mode);
            ((TensuraDamageSource) source).tensura$setElement(Element.FLAME);
            return source;
        }

        static DamageSource heat(ManasSkillInstance instance, LivingEntity user, int mode) {
            return ((Skill) instance.getSkill()).createSource(instance, user, TensuraDamageTypes.HEAT_WAVE, mode);
        }

        public static boolean burn(LivingEntity target, DamageSource flame, float flameDamage, @Nullable DamageSource heat, float heatDamage) {
            target.invulnerableTime = 0;
            if (heat == null || heatDamage <= 0.0F) {
                return target.hurt(flame, flameDamage);
            }
            return TensuraDamageHelper.hurtDouble(target, heat, heatDamage, flame, flameDamage);
        }

        public static boolean canHit(LivingEntity user, Entity target) {
            return target instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && HitRules.canHit(user, living);
        }

        static float meleeDamage(LivingEntity user) {
            return user instanceof Player player ? ManasCoreAttributeUtils.getAttackDamage(player) : (float) user.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }

        static DamageSource meleeSource(LivingEntity user) {
            return user instanceof Player player ? user.damageSources().playerAttack(player) : user.damageSources().mobAttack(user);
        }

        static void knock(LivingEntity target, LivingEntity cause, @Nullable ManasSkillInstance instance, Vec3 direction, double blocks, double up) {
            SkillHelper.knockBack(target, cause, instance, direction, blocks * 0.4D, 0.0D, up);
            target.hurtMarked = true;
        }

        private static DamageSource blastSource(ManasSkillInstance instance, LivingEntity owner, int kind) {
            return ((Skill) instance.getSkill()).createSource(instance, owner, owner instanceof Player ? DamageTypes.PLAYER_EXPLOSION : DamageTypes.EXPLOSION, kind);
        }

        static void explode(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, int kind, Vec3 at, double radius, float damage, @Nullable LivingEntity direct, boolean blocks) {
            DamageSource source = blastSource(instance, owner, kind);
            List<LivingEntity> hit = new ArrayList<>();
            if (direct != null && direct.isAlive()) {
                hit.add(direct);
            }
            AABB area = new AABB(at, at).inflate(radius + 1.0D);
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, area, other -> other != direct && canHit(owner, other))) {
                AABB box = other.getBoundingBox();
                double dx = Math.max(Math.max(box.minX - at.x, 0.0D), at.x - box.maxX);
                double dy = Math.max(Math.max(box.minY - at.y, 0.0D), at.y - box.maxY);
                double dz = Math.max(Math.max(box.minZ - at.z, 0.0D), at.z - box.maxZ);
                if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                    hit.add(other);
                }
            }
            if (damage > 0.0F) {
                for (LivingEntity target : hit) {
                    target.invulnerableTime = 0;
                    target.hurt(source, damage);
                }
            }

            if (blocks && TensuraGameRules.canSkillGrief(level)) {
                ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
                    @Override
                    public boolean shouldBlockExplode(Explosion explosion, BlockGetter getter, BlockPos pos, BlockState state, float power) {
                        return super.shouldBlockExplode(explosion, getter, pos, state, power)
                                && !TensuraSkillEvents.SKILL_GRIEF_PRE.invoker().grief(instance, level, owner, pos.getX(), pos.getY(), pos.getZ()).isFalse();
                    }

                    @Override
                    public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                        return false;
                    }

                    @Override
                    public float getKnockbackMultiplier(Entity entity) {
                        return 0.0F;
                    }
                };
                level.explode(owner, source, calculator, at.x, at.y, at.z, (float) radius, false, Level.ExplosionInteraction.BLOCK,
                        ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, SoundEvents.GENERIC_EXPLODE);
            } else {
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.2F + level.getRandom().nextFloat() * 0.2F);
            }
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 8, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.04D);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, radius * 0.3D, radius * 0.3D, radius * 0.3D, 0.05D);
        }

        static @Nullable LivingEntity aimed(LivingEntity user, double range) {
            return ObjectSelectionHelper.getTargetingEntity(user, range, false, true);
        }

        static boolean isMastered(ManasSkillInstance instance, LivingEntity entity) {
            return instance.isMastered(entity);
        }

        static boolean hasMasteryShare(ManasSkillInstance instance, double share) {
            return instance.getMastery() >= instance.getSkill().getMaxMastery() * share;
        }

        public static Vec3 hand(LivingEntity user, float partialTick) {
            Vec3 look = user.getViewVector(partialTick);
            Vec3 right = side(look);
            Vec3 up = right.cross(look).normalize();
            float scale = user.getScale();
            return user.getEyePosition(partialTick).add(look.scale(0.55D * scale)).add(right.scale(0.32D * scale)).subtract(up.scale(0.22D * scale));
        }

        public static Vec3 chest(LivingEntity user, float partialTick) {
            Vec3 look = user.getViewVector(partialTick);
            return user.getPosition(partialTick).add(0.0D, user.getBbHeight() * 0.62D, 0.0D).add(look.scale(0.6D * user.getScale()));
        }

        public static Vec3 side(Vec3 direction) {
            Vec3 right = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
            return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        }

        public static Vec3 beamEnd(Level level, @Nullable Entity user, Vec3 from, Vec3 direction, double range) {
            Vec3 to = from.add(direction.scale(range));
            ClipContext context = user == null
                    ? new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
                    : new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user);
            BlockHitResult hit = level.clip(context);
            return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        }

        static List<LivingEntity> inBeam(Level level, LivingEntity user, Vec3 from, Vec3 to, double radius) {
            Vec3 axis = to.subtract(from);
            double length = axis.length();
            if (length < 1.0E-4D) {
                return List.of();
            }

            Vec3 direction = axis.scale(1.0D / length);
            return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius + 1.0D),
                    target -> canHit(user, target) && touches(target.getBoundingBox(), from, direction, length, radius));
        }

        static boolean touches(AABB bounds, Vec3 from, Vec3 direction, double length, double radius) {
            double along = Mth.clamp(bounds.getCenter().subtract(from).dot(direction), 0.0D, length);
            Vec3 closest = from.add(direction.scale(along));
            double dx = Math.max(Math.max(bounds.minX - closest.x, 0.0D), closest.x - bounds.maxX);
            double dy = Math.max(Math.max(bounds.minY - closest.y, 0.0D), closest.y - bounds.maxY);
            double dz = Math.max(Math.max(bounds.minZ - closest.z, 0.0D), closest.z - bounds.maxZ);
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }

    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class FlamePayloads {

        private static final List<BeamPayload> CLIENT_BEAMS = new ArrayList<>();
        private static final List<ActionPayload> CLIENT_ACTIONS = new ArrayList<>();
        private static final List<ClawPayload> CLIENT_CLAWS = new ArrayList<>();
        private static final List<BurstPayload> CLIENT_BURSTS = new ArrayList<>();
        private static final List<BurnPayload> CLIENT_BURNS = new ArrayList<>();
        private static @Nullable JetPayload clientJet;
        private static @Nullable DashPayload clientDash;
        private static @Nullable HoldPayload clientHold;

        private FlamePayloads() {
        }

        public static List<BeamPayload> getClientBeams() {
            return CLIENT_BEAMS;
        }

        public static List<ActionPayload> getClientActions() {
            return CLIENT_ACTIONS;
        }

        public static List<ClawPayload> getClientClaws() {
            return CLIENT_CLAWS;
        }

        public static List<BurstPayload> getClientBursts() {
            return CLIENT_BURSTS;
        }

        public static List<BurnPayload> getClientBurns() {
            return CLIENT_BURNS;
        }

        public static @Nullable DashPayload takeClientDash() {
            DashPayload dash = clientDash;
            clientDash = null;
            return dash;
        }

        public static @Nullable HoldPayload takeClientHold() {
            HoldPayload hold = clientHold;
            clientHold = null;
            return hold;
        }

        public static @Nullable JetPayload takeClientJet() {
            JetPayload jet = clientJet;
            clientJet = null;
            return jet;
        }

        public static void clearClient() {
            CLIENT_BEAMS.clear();
            CLIENT_ACTIONS.clear();
            CLIENT_CLAWS.clear();
            CLIENT_BURSTS.clear();
            CLIENT_BURNS.clear();
            clientJet = null;
            clientDash = null;
            clientHold = null;
        }

        public record BeamPayload(int userId, int kind, int style, float width, float range, int ticks, Vec3 origin, Vec3 direction) implements CustomPacketPayload {
            public static final int FIST = 0;
            public static final int PROMINENCE = 1;
            public static final int CURTAIN = 2;
            public static final int STORM = 3;
            public static final int GRIP = 4;
            public static final int VANISH = 5;
            public static final Type<BeamPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_beam"));
            public static final StreamCodec<RegistryFriendlyByteBuf, BeamPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.kind());
                buf.writeVarInt(payload.style());
                buf.writeFloat(payload.width());
                buf.writeFloat(payload.range());
                buf.writeVarInt(payload.ticks());
                buf.writeVec3(payload.origin());
                buf.writeVec3(payload.direction());
            }, buf -> new BeamPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVec3(), buf.readVec3()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record ActionPayload(int userId, int action, int style, int ticks, float size) implements CustomPacketPayload {
            public static final int CHARGE = 1;
            public static final int JET = 2;
            public static final int PUNCH = 3;
            public static final int CLAW = 4;
            public static final int ARROW = 5;
            public static final int VOLLEY = 6;
            public static final int FLARE = 7;
            public static final int MINEFIELD = 8;
            public static final int RELEASE = 9;
            public static final int CURTAIN = 10;
            public static final int STORM = 11;
            public static final int GRIP = 12;
            public static final int VANISH = 13;
            public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_action"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.action());
                buf.writeVarInt(payload.style());
                buf.writeVarInt(payload.ticks());
                buf.writeFloat(payload.size());
            }, buf -> new ActionPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record ClawPayload(int userId, int style, Vec3 origin, float yaw, float range, float size, int markTicks) implements CustomPacketPayload {
            public static final Type<ClawPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_claw"));
            public static final StreamCodec<RegistryFriendlyByteBuf, ClawPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.userId());
                buf.writeVarInt(payload.style());
                buf.writeVec3(payload.origin());
                buf.writeFloat(payload.yaw());
                buf.writeFloat(payload.range());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.markTicks());
            }, buf -> new ClawPayload(buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record BurstPayload(Vec3 at, int style, float size, int kind) implements CustomPacketPayload {
            public static final int SPARK = 0;
            public static final int IMPACT = 1;
            public static final int EXPLOSION = 2;
            public static final int ERUPTION = 3;
            public static final Type<BurstPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_burst"));
            public static final StreamCodec<RegistryFriendlyByteBuf, BurstPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeVarInt(payload.style());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.kind());
            }, buf -> new BurstPayload(buf.readVec3(), buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record BurnPayload(int entityId, int style, int ticks) implements CustomPacketPayload {
            public static final Type<BurnPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_burn"));
            public static final StreamCodec<RegistryFriendlyByteBuf, BurnPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeVarInt(payload.style());
                buf.writeVarInt(payload.ticks());
            }, buf -> new BurnPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record JetPayload(int targetId, float speed, int ticks) implements CustomPacketPayload {
            public static final Type<JetPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_jet"));
            public static final StreamCodec<RegistryFriendlyByteBuf, JetPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.targetId());
                buf.writeFloat(payload.speed());
                buf.writeVarInt(payload.ticks());
            }, buf -> new JetPayload(buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record DashPayload(Vec3 velocity, int ticks) implements CustomPacketPayload {
            public static final Type<DashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_dash"));
            public static final StreamCodec<RegistryFriendlyByteBuf, DashPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.velocity());
                buf.writeVarInt(payload.ticks());
            }, buf -> new DashPayload(buf.readVec3(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record HoldPayload(Vec3 at, int ticks) implements CustomPacketPayload {
            public static final Type<HoldPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_hold"));
            public static final StreamCodec<RegistryFriendlyByteBuf, HoldPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeVarInt(payload.ticks());
            }, buf -> new HoldPayload(buf.readVec3(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(DashPayload.TYPE, DashPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientDash = payload));
            registrar.playToClient(HoldPayload.TYPE, HoldPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHold = payload));
            registrar.playToClient(BeamPayload.TYPE, BeamPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_BEAMS.add(payload)));
            registrar.playToClient(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_ACTIONS.add(payload)));
            registrar.playToClient(ClawPayload.TYPE, ClawPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_CLAWS.add(payload)));
            registrar.playToClient(BurstPayload.TYPE, BurstPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_BURSTS.add(payload)));
            registrar.playToClient(BurnPayload.TYPE, BurnPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_BURNS.add(payload)));
            registrar.playToClient(JetPayload.TYPE, JetPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientJet = payload));
        }

    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class FlameEffects {

        private static final int BURN_RESEND = 10;

        private record Burn(int style, long time) {}

        private static final Map<Integer, Burn> SENT_BURNS = new HashMap<>();

        private FlameEffects() {
        }

        public static void burst(ServerLevel level, Vec3 at, FlameStyle style, float size, int kind) {
            FlameCombat.send(level, at, new FlamePayloads.BurstPayload(at, style.ordinal(), size, kind));
        }

        public static void burn(ServerLevel level, Entity target, FlameStyle style, int ticks) {
            if (style == FlameStyle.RED) {
                return;
            }

            long now = level.getGameTime();
            Burn last = SENT_BURNS.get(target.getId());
            if (last != null && last.style() == style.ordinal() && now - last.time() < BURN_RESEND) {
                return;
            }

            SENT_BURNS.put(target.getId(), new Burn(style.ordinal(), now));
            int shown = Math.max(ticks, target.getRemainingFireTicks());
            FlameCombat.send(level, target.position(), new FlamePayloads.BurnPayload(target.getId(), style.ordinal(), shown));
        }

        static void action(ServerLevel level, LivingEntity user, int action, FlameStyle style, int ticks, float size) {
            FlameCombat.send(level, user.position(), new FlamePayloads.ActionPayload(user.getId(), action, style.ordinal(), ticks, size));
        }

        static void beam(ServerLevel level, LivingEntity user, int kind, FlameStyle style, float width, float range, int ticks, Vec3 origin, Vec3 direction) {
            FlameCombat.send(level, origin, new FlamePayloads.BeamPayload(user.getId(), kind, style.ordinal(), width, range, ticks, origin, direction));
        }

        static void jet(LivingEntity user, int targetId, float speed, int ticks) {
            if (user instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new FlamePayloads.JetPayload(targetId, speed, ticks));
            }
        }

        static void prune(long now) {
            SENT_BURNS.values().removeIf(burn -> now - burn.time() > 200L);
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            SENT_BURNS.clear();
        }

    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class FlameMoves {

        private static final int FIST_HIT_TICKS = 5;
        private static final int BEAM_KEEPALIVE = 30;
        private static final int STALE_TICKS = 5;
        private static final int PERSISTENT = 72_000;
        private static final double STRIKE_GAP = 1.2D;

        record Fist(int mode, double damage, double heatDamage, double range, double size, int seconds, double heat, double overHeat, int cooldown) {}

        record Jet(int mode, double range, double damage, double speed, double knockback, double heat, int cooldown) {}

        record Spider(int mode, double damage, double heatDamage, double range, double size, int markSeconds, double heat, int cooldown) {}

        record Prominence(int mode, int chargeSeconds, double damage, double range, double size, double seconds, int regenSeconds, int cooldown) {}

        record Minefield(int mode, double radius, double damage, int pillarSeconds, int interval, double pillarHeight, int pillarCount, double heat, int cooldown) {}

        record Flare(int mode, double range, double damage, double radius, double seconds, double heat, int cooldown) {}

        record Arrow(int mode, double damage, double speed, double heat, int cooldown) {}

        record Volley(int mode, double damage, double speed, int arrows, double heat, int cooldown) {}

        record Vanish(int mode, double damage, double meleePercent, double range, double radius, double size, double heat, int cooldown) {}

        interface Reach {
            void reach(ServerLevel level, ManasSkillInstance instance, LivingEntity user, LivingEntity target, FlameStyle style);
        }

        private static final class FistState {
            private final Fist fist;
            private final ManasSkillInstance instance;
            private FlameStyle style;
            private int held;
            private long lastTick;

            private FistState(Fist fist, ManasSkillInstance instance, FlameStyle style) {
                this.fist = fist;
                this.instance = instance;
                this.style = style;
            }
        }

        private static final class Charge {
            private final Prominence stats;
            private final ManasSkillInstance instance;
            private FlameStyle style;
            private int held;
            private boolean full;
            private long lastTick;

            private Charge(Prominence stats, ManasSkillInstance instance, FlameStyle style) {
                this.stats = stats;
                this.instance = instance;
                this.style = style;
            }
        }

        private static final class Blast {
            private final LivingEntity user;
            private final ManasSkillInstance instance;
            private final Prominence stats;
            private final Vec3 origin;
            private final Vec3 end;
            private final Vec3 direction;
            private final FlameStyle style;
            private final Set<Integer> hit = new HashSet<>();
            private int ticks;

            private Blast(LivingEntity user, ManasSkillInstance instance, Prominence stats, FlameStyle style, Vec3 origin, Vec3 end, Vec3 direction, int ticks) {
                this.user = user;
                this.style = style;
                this.instance = instance;
                this.stats = stats;
                this.origin = origin;
                this.end = end;
                this.direction = direction;
                this.ticks = ticks;
            }
        }

        private static final class Dash {
            private final LivingEntity target;
            private final Jet stats;
            private final ManasSkillInstance instance;
            private final FlameStyle style;
            private final int max;
            private final @Nullable Reach reach;
            private int ticks;

            private Dash(LivingEntity target, Jet stats, ManasSkillInstance instance, FlameStyle style, int max, @Nullable Reach reach) {
                this.target = target;
                this.stats = stats;
                this.instance = instance;
                this.style = style;
                this.max = max;
                this.reach = reach;
            }
        }

        private static final class Field {
            private final Minefield stats;
            private final ManasSkillInstance instance;
            private final List<FlamePillarEntity> pillars = new ArrayList<>();
            private final Map<Integer, Long> struck = new HashMap<>();
            private FlameStyle style;
            private int held;
            private boolean targeted;
            private long lastTick;

            private Field(Minefield stats, ManasSkillInstance instance, FlameStyle style) {
                this.stats = stats;
                this.instance = instance;
                this.style = style;
            }
        }

        private static final class FlareState {
            private final LivingEntity user;
            private final LivingEntity target;
            private final ManasSkillInstance instance;
            private final Flare stats;
            private final FlameStyle style;
            private final Vec3 center;
            private final int total;
            private final List<Entity> parts = new ArrayList<>();
            private int ticks;

            private FlareState(LivingEntity user, LivingEntity target, ManasSkillInstance instance, Flare stats, FlameStyle style, Vec3 center, int total) {
                this.user = user;
                this.target = target;
                this.instance = instance;
                this.stats = stats;
                this.style = style;
                this.center = center;
                this.total = total;
            }
        }

        private static final class VanishState {
            private final ManasSkillInstance instance;
            private final Vanish stats;
            private final FlameStyle style;
            private Vec3 impact = Vec3.ZERO;
            private Vec3 direction = Vec3.ZERO;
            private int travel;
            private int ticks;

            private VanishState(ManasSkillInstance instance, Vanish stats, FlameStyle style) {
                this.instance = instance;
                this.stats = stats;
                this.style = style;
            }
        }

        private static final class VolleyState {
            private final ManasSkillInstance instance;
            private final Volley stats;
            private final FlameStyle style;
            private int fired;
            private int ticks;

            private VolleyState(ManasSkillInstance instance, Volley stats, FlameStyle style) {
                this.instance = instance;
                this.stats = stats;
                this.style = style;
            }
        }

        private static final Map<LivingEntity, FistState> FISTS = new WeakHashMap<>();
        private static final Map<LivingEntity, Charge> CHARGES = new WeakHashMap<>();
        private static final Map<LivingEntity, Dash> DASHES = new WeakHashMap<>();
        private static final Map<LivingEntity, Field> FIELDS = new WeakHashMap<>();
        private static final Map<LivingEntity, VolleyState> VOLLEYS = new WeakHashMap<>();
        private static final Map<LivingEntity, VanishState> VANISHES = new WeakHashMap<>();
        private static final int VANISH_CHARGE = 8;
        private static final double VANISH_SPEED = 2.5D;
        private static final List<Blast> BLASTS = new ArrayList<>();
        private static final List<FlareState> FLARES = new ArrayList<>();

        private FlameMoves() {
        }

        static void forget(ServerLevel level, LivingEntity user) {
            stopFist(level, user, false);
            Charge charge = CHARGES.remove(user);
            if (charge != null) {
                FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, charge.style, 0, 0.0F);
            }
            stopMinefield(level, user, false);
            if (DASHES.remove(user) != null) {
                FlameEffects.jet(user, -1, 0.0F, 0);
            }
            VOLLEYS.remove(user);
            VANISHES.remove(user);
        }

        static void startFist(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Fist fist, FlameStyle style) {
            stopFist(level, user, false);
            if (EnergyHelper.isOutOfEnergy(user, instance, fist.mode())) {
                return;
            }

            FistState state = new FistState(fist, instance, style);
            state.lastTick = level.getGameTime();
            FISTS.put(user, state);
            Vec3 origin = FlameCombat.hand(user, 1.0F);
            FlameEffects.beam(level, user, FlamePayloads.BeamPayload.FIST, style, (float) fist.size(), (float) fist.range(), BEAM_KEEPALIVE, origin, user.getViewVector(1.0F));
            FlameCombat.sound(level, origin, SoundEvents.BLAZE_SHOOT, 1.2F, 0.7F);
            FlameCombat.sound(level, origin, TensuraSoundEvents.BREATH_FIRE.get(), 1.0F, 1.2F);
            FlameHeat.markUsed(instance, user);
            instance.addMasteryPoint(user);
        }

        static boolean holdFist(ServerLevel level, LivingEntity user, FlameStyle style) {
            FistState state = FISTS.get(user);
            if (state == null) {
                return false;
            }

            Fist fist = state.fist;
            boolean restyled = state.style != style;
            state.style = style;
            state.lastTick = level.getGameTime();
            state.held++;

            Vec3 origin = FlameCombat.hand(user, 1.0F);
            Vec3 direction = user.getViewVector(1.0F);
            Vec3 end = FlameCombat.beamEnd(level, user, origin, direction, fist.range());
            boolean over = state.held > fist.seconds() * 20;
            FlameHeat.add(state.instance, user, (over ? fist.overHeat() : fist.heat()) / 20.0D);

            if (state.held % FIST_HIT_TICKS == 0) {
                float share = FIST_HIT_TICKS / 20.0F;
                for (LivingEntity target : FlameCombat.inBeam(level, user, origin, end, fist.size() * 0.5D)) {
                    FlameCombat.burn(target, FlameCombat.flame(state.instance, user, fist.mode()), (float) fist.damage() * share,
                            FlameCombat.heat(state.instance, user, fist.mode()), (float) fist.heatDamage() * share);
                    FlameEffects.burn(level, target, style, 60);
                }
            }

            if (restyled || state.held % 10 == 0) {
                FlameEffects.beam(level, user, FlamePayloads.BeamPayload.FIST, style, (float) fist.size(), (float) fist.range(), BEAM_KEEPALIVE, origin, direction);
            }
            if (state.held % 4 == 0) {
                FlameCombat.sound(level, origin, TensuraSoundEvents.BREATH_FIRE.get(), 0.8F, 1.0F + user.getRandom().nextFloat() * 0.25F);
            }
            if (state.held % 7 == 0) {
                FlameCombat.sound(level, end, SoundEvents.FIRE_AMBIENT, 1.5F, 0.8F);
            }
            if (state.held % 20 == 0) {
                state.instance.addMasteryPoint(user);
            }
            return true;
        }

        static void stopFist(ServerLevel level, LivingEntity user, boolean cooldown) {
            FistState state = FISTS.remove(user);
            if (state == null) {
                return;
            }

            FlameEffects.beam(level, user, FlamePayloads.BeamPayload.FIST, state.style, 0.0F, 0.0F, 0, FlameCombat.hand(user, 1.0F), user.getViewVector(1.0F));
            FlameCombat.sound(level, user.getEyePosition(), SoundEvents.FIRE_EXTINGUISH, 0.5F, 1.5F);
            if (cooldown) {
                state.instance.setCoolDown(state.fist.cooldown(), state.fist.mode());
                FlameCombat.dirty(state.instance, user);
            }
        }

        static void jet(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Jet jet, FlameStyle style) {
            jet(level, instance, user, jet, style, null);
        }

        static void jet(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Jet jet, FlameStyle style, @Nullable Reach reach) {
            LivingEntity target = FlameCombat.aimed(user, jet.range());
            if (target == null) {
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.no_target"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(user, instance, jet.mode())) {
                return;
            }

            double speed = jet.speed() / 20.0D;
            int max = (int) Math.ceil(user.distanceTo(target) / Math.max(0.1D, speed)) + 15;
            DASHES.put(user, new Dash(target, jet, instance, style, max, reach));
            FlameEffects.jet(user, target.getId(), (float) speed, max);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, style, max, 0.0F);
            FlameEffects.burst(level, user.position().add(0.0D, 0.2D, 0.0D), style, 1.0F, FlamePayloads.BurstPayload.SPARK);
            FlameCombat.sound(level, user.position(), SoundEvents.FIRECHARGE_USE, 1.3F, 0.6F);
            FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_SHOOT, 1.0F, 0.5F);
            FlameHeat.add(instance, user, jet.heat());
            instance.setCoolDown(jet.cooldown(), jet.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        private static void tickDashes() {
            Iterator<Map.Entry<LivingEntity, Dash>> iterator = DASHES.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<LivingEntity, Dash> entry = iterator.next();
                LivingEntity user = entry.getKey();
                Dash dash = entry.getValue();
                LivingEntity target = dash.target;
                if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved() || !target.isAlive() || target.level() != user.level() || ++dash.ticks > dash.max) {
                    iterator.remove();
                    FlameEffects.jet(user, -1, 0.0F, 0);
                    if (user.level() instanceof ServerLevel level) {
                        FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, dash.style, 0, 0.0F);
                    }
                    continue;
                }

                user.fallDistance = 0.0F;
                Vec3 between = target.getBoundingBox().getCenter().subtract(user.getBoundingBox().getCenter());
                double gap = between.length() - (target.getBbWidth() + user.getBbWidth()) * 0.5D;
                if (gap <= STRIKE_GAP) {
                    iterator.remove();
                    if (dash.reach != null) {
                        FlameEffects.jet(user, -1, 0.0F, 0);
                        FlameEffects.action(level, user, FlamePayloads.ActionPayload.JET, dash.style, 0, 0.0F);
                        dash.reach.reach(level, dash.instance, user, target, dash.style);
                    } else {
                        strike(level, user, dash, between);
                    }
                    continue;
                }

                if (!(user instanceof Player)) {
                    user.setDeltaMovement(between.normalize().scale(dash.stats.speed() / 20.0D));
                    user.hurtMarked = true;
                }
            }
        }

        private static void strike(ServerLevel level, LivingEntity user, Dash dash, Vec3 between) {
            LivingEntity target = dash.target;
            user.swing(InteractionHand.MAIN_HAND, true);
            target.invulnerableTime = 0;
            TensuraDamageHelper.hurtDouble(target, FlameCombat.flame(dash.instance, user, dash.stats.mode()), (float) dash.stats.damage(), FlameCombat.meleeSource(user), FlameCombat.meleeDamage(user));
            FlameCombat.knock(target, user, dash.instance, between.normalize(), dash.stats.knockback(), 0.25D);
            FlameEffects.burn(level, target, dash.style, 80);
            Vec3 hit = target.getBoundingBox().getCenter().subtract(between.normalize().scale(target.getBbWidth() * 0.5D));
            FlameEffects.burst(level, hit, dash.style, 1.6F, FlamePayloads.BurstPayload.IMPACT);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.PUNCH, dash.style, 8, 0.0F);
            FlameEffects.jet(user, -1, 0.0F, 0);
            FlameCombat.sound(level, hit, SoundEvents.GENERIC_EXPLODE.value(), 0.9F, 1.3F);
            FlameCombat.sound(level, hit, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.7F);
            if (!(user instanceof Player)) {
                user.setDeltaMovement(between.normalize().scale(-0.25D).add(0.0D, 0.2D, 0.0D));
                user.hurtMarked = true;
            }
        }

        static void spider(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Spider spider, FlameStyle style) {
            if (!user.getMainHandItem().isEmpty()) {
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.empty_hand"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(user, instance, spider.mode())) {
                return;
            }

            float yaw = user.getYRot();
            Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
            Vec3 right = FlameCombat.side(forward);
            Vec3 middle = user.position().add(0.0D, user.getBbHeight() * 0.5D, 0.0D);
            AABB area = user.getBoundingBox().inflate(spider.range() + 1.0D, 3.0D, spider.range() + 1.0D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, target -> FlameCombat.canHit(user, target))) {
                Vec3 relative = target.getBoundingBox().getCenter().subtract(middle);
                double ahead = relative.dot(forward);
                double across = Math.abs(relative.dot(right));
                double half = target.getBbWidth() * 0.5D;
                if (ahead < -half || ahead > spider.range() + half || across > spider.size() * 0.5D + half || Math.abs(relative.y) > 2.5D + target.getBbHeight() * 0.5D) {
                    continue;
                }

                FlameCombat.burn(target, FlameCombat.flame(instance, user, spider.mode()), (float) spider.damage(), FlameCombat.heat(instance, user, spider.mode()), (float) spider.heatDamage());
                FlameCombat.knock(target, user, instance, forward, 1.5D, 0.15D);
                FlameEffects.burn(level, target, style, 80);
            }

            user.swing(InteractionHand.MAIN_HAND, true);
            FlameCombat.send(level, user.position(), new FlamePayloads.ClawPayload(user.getId(), style.ordinal(), user.position(), yaw, (float) spider.range(), (float) spider.size(), spider.markSeconds() * 20));
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.CLAW, style, 10, 0.0F);
            FlameCombat.sound(level, user.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
            FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_SHOOT, 0.9F, 1.3F);
            FlameCombat.sound(level, user.position(), SoundEvents.FIRECHARGE_USE, 0.9F, 0.7F);
            FlameHeat.add(instance, user, spider.heat());
            instance.setCoolDown(spider.cooldown(), spider.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        static void startCharge(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Prominence stats, FlameStyle style) {
            Charge charge = new Charge(stats, instance, style);
            charge.lastTick = level.getGameTime();
            CHARGES.put(user, charge);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, style, stats.chargeSeconds() * 20, (float) stats.size());
            FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.0F, 0.6F);
            FlameHeat.markUsed(instance, user);
        }

        static boolean holdCharge(ServerLevel level, LivingEntity user, FlameStyle style) {
            Charge charge = CHARGES.get(user);
            if (charge == null) {
                return false;
            }

            int total = charge.stats.chargeSeconds() * 20;
            charge.lastTick = level.getGameTime();
            charge.held++;
            if (charge.style != style) {
                charge.style = style;
                FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, style, total, (float) charge.stats.size());
            }

            user.fallDistance = 0.0F;
            FlameHeat.markUsed(charge.instance, user);
            if (charge.held < total && charge.held % 10 == 0) {
                float progress = (float) charge.held / total;
                FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_AMBIENT, 0.6F + progress, 0.5F + progress);
                FlameCombat.sound(level, user.position(), SoundEvents.FIRE_AMBIENT, 1.0F + progress * 2.0F, 0.6F + progress * 0.6F);
            }
            if (!charge.full && charge.held >= total) {
                charge.full = true;
                FlameCombat.sound(level, user.position(), SoundEvents.BEACON_POWER_SELECT, 1.5F, 0.6F);
                FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_SHOOT, 1.5F, 0.4F);
                FlameEffects.burst(level, FlameCombat.chest(user, 1.0F), style, 1.2F, FlamePayloads.BurstPayload.SPARK);
                FlameCombat.message(user, Component.translatable("tracadamia.skill.flame.prominence_ready"));
            }
            if (charge.held % 40 == 0) {
                charge.instance.addMasteryPoint(user);
            }
            return true;
        }

        static void releaseCharge(ServerLevel level, LivingEntity user) {
            Charge charge = CHARGES.remove(user);
            if (charge == null) {
                return;
            }

            FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, charge.style, 0, 0.0F);
            if (!charge.full) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, user.getX(), user.getY(0.6D), user.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.04D);
                FlameCombat.sound(level, user.position(), SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.prominence_fizzle"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(user, charge.instance, charge.stats.mode())) {
                return;
            }

            Prominence stats = charge.stats;
            Vec3 direction = user.getViewVector(1.0F);
            Vec3 origin = FlameCombat.chest(user, 1.0F);
            Vec3 end = FlameCombat.beamEnd(level, user, origin, direction, stats.range());
            int ticks = Math.max(10, (int) Math.round(stats.seconds() * 20.0D));
            BLASTS.add(new Blast(user, charge.instance, stats, charge.style, origin, end, direction, ticks));
            FlameEffects.beam(level, user, FlamePayloads.BeamPayload.PROMINENCE, charge.style, (float) stats.size(), (float) origin.distanceTo(end), ticks, origin, direction);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.RELEASE, charge.style, ticks + 8, (float) stats.size());
            FlameEffects.burst(level, end, charge.style, (float) stats.size() * 0.8F, FlamePayloads.BurstPayload.EXPLOSION);
            FlameCombat.sound(level, origin, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
            FlameCombat.sound(level, origin, SoundEvents.BLAZE_SHOOT, 3.0F, 0.4F);
            FlameCombat.sound(level, origin, TensuraSoundEvents.BREATH_FIRE.get(), 3.0F, 0.5F);
            FlameCombat.sound(level, end, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
            Vec3 recoil = direction.scale(-0.6D);
            user.setDeltaMovement(user.getDeltaMovement().add(recoil.x, Math.max(0.0D, recoil.y) + 0.1D, recoil.z));
            user.hurtMarked = true;
            FlameHeat.add(charge.instance, user, FlameHeat.MAX);
            charge.instance.setCoolDown(stats.cooldown(), stats.mode());
            charge.instance.addMasteryPoint(user);
            FlameCombat.dirty(charge.instance, user);
        }

        private static void tickBlasts() {
            Iterator<Blast> iterator = BLASTS.iterator();
            while (iterator.hasNext()) {
                Blast blast = iterator.next();
                if (!(blast.user.level() instanceof ServerLevel level) || blast.user.isRemoved() || --blast.ticks < 0) {
                    iterator.remove();
                    continue;
                }

                for (LivingEntity target : FlameCombat.inBeam(level, blast.user, blast.origin, blast.end, blast.stats.size() * 0.5D)) {
                    if (!blast.hit.add(target.getId())) {
                        continue;
                    }
                    FlameCombat.burn(target, FlameCombat.flame(blast.instance, blast.user, blast.stats.mode()), (float) blast.stats.damage(), null, 0.0F);
                    FlameRegen.overwhelm(target, blast.stats.regenSeconds() * 20);
                    FlameCombat.knock(target, blast.user, blast.instance, blast.direction, 4.0D, 0.3D);
                    FlameEffects.burn(level, target, blast.style, 100);
                }
                if (blast.ticks % 5 == 0) {
                    FlameCombat.sound(level, blast.end, SoundEvents.FIRE_AMBIENT, 3.0F, 0.6F);
                }
            }
        }

        static void startMinefield(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Minefield stats, FlameStyle style) {
            stopMinefield(level, user, false);
            if (!isGrounded(user)) {
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.not_on_ground"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(user, instance, stats.mode())) {
                return;
            }

            Field field = new Field(stats, instance, style);
            field.lastTick = level.getGameTime();
            FIELDS.put(user, field);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.MINEFIELD, style, PERSISTENT, (float) stats.radius());
            FlameEffects.burst(level, user.position().add(0.0D, 0.1D, 0.0D), style, (float) stats.radius() * 0.5F, FlamePayloads.BurstPayload.ERUPTION);
            FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.2F, 0.7F);
            FlameCombat.sound(level, user.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 0.6F);
            FlameHeat.markUsed(instance, user);
            instance.addMasteryPoint(user);
        }

        static boolean holdMinefield(ServerLevel level, LivingEntity user, FlameStyle style) {
            Field field = FIELDS.get(user);
            if (field == null) {
                return false;
            }
            if (!isGrounded(user)) {
                stopMinefield(level, user, true);
                return false;
            }

            Minefield stats = field.stats;
            field.lastTick = level.getGameTime();
            field.held++;
            if (field.style != style) {
                field.style = style;
                FlameEffects.action(level, user, FlamePayloads.ActionPayload.MINEFIELD, style, PERSISTENT, (float) stats.radius());
            }

            FlameHeat.add(field.instance, user, stats.heat() / 20.0D);
            field.pillars.removeIf(Entity::isRemoved);
            if (field.held % Math.max(1, stats.interval()) == 0) {
                if (field.targeted) {
                    eruptOnTargets(level, user, field);
                } else {
                    eruptRandomly(level, user, field);
                }
            }
            if (field.held % 20 == 0) {
                field.instance.addMasteryPoint(user);
            }
            return true;
        }

        static void stopMinefield(ServerLevel level, LivingEntity user, boolean cooldown) {
            Field field = FIELDS.remove(user);
            if (field == null) {
                return;
            }

            FlameEffects.action(level, user, FlamePayloads.ActionPayload.MINEFIELD, field.style, 0, 0.0F);
            if (cooldown) {
                field.instance.setCoolDown(field.stats.cooldown(), field.stats.mode());
                FlameCombat.dirty(field.instance, user);
            }
        }

        static void onMinefieldUserHurt(LivingEntity user) {
            Field field = FIELDS.get(user);
            if (field == null || field.targeted || !(user.level() instanceof ServerLevel level)) {
                return;
            }

            field.targeted = true;
            FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_HURT, 1.2F, 0.5F);
            FlameEffects.burst(level, user.position().add(0.0D, 0.1D, 0.0D), field.style, (float) field.stats.radius(), FlamePayloads.BurstPayload.ERUPTION);
            eruptOnTargets(level, user, field);
        }

        private static void eruptOnTargets(ServerLevel level, LivingEntity user, Field field) {
            Minefield stats = field.stats;
            long now = level.getGameTime();
            int life = stats.pillarSeconds() * 20;
            double radius = stats.radius();
            AABB area = user.getBoundingBox().inflate(radius, 6.0D, radius);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, target -> FlameCombat.canHit(user, target))) {
                if (field.pillars.size() >= stats.pillarCount()) {
                    return;
                }
                if (target.position().subtract(user.position()).horizontalDistanceSqr() > radius * radius) {
                    continue;
                }
                Long last = field.struck.get(target.getId());
                if (last != null && now - last < life) {
                    continue;
                }

                Vec3 ground = findGround(level, target.getX(), target.getY() + 1.0D, target.getZ());
                if (ground != null) {
                    field.struck.put(target.getId(), now);
                    erupt(level, user, field, ground);
                }
            }
        }

        private static void eruptRandomly(ServerLevel level, LivingEntity user, Field field) {
            if (field.pillars.size() >= field.stats.pillarCount()) {
                return;
            }

            RandomSource random = user.getRandom();
            for (int attempt = 0; attempt < 6; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double distance = Math.sqrt(random.nextDouble()) * field.stats.radius();
                if (distance < 1.5D) {
                    continue;
                }
                Vec3 ground = findGround(level, user.getX() + Math.cos(angle) * distance, user.getY(), user.getZ() + Math.sin(angle) * distance);
                if (ground != null) {
                    erupt(level, user, field, ground);
                    return;
                }
            }
        }

        private static void erupt(ServerLevel level, LivingEntity user, Field field, Vec3 ground) {
            Minefield stats = field.stats;
            float size = 1.4F;
            FlamePillarEntity pillar = FlamePillarEntity.create(level, user, field.instance, stats.mode(), field.style, ground,
                    stats.pillarSeconds() * 20, 5, (float) (stats.pillarHeight() / size), size, (float) stats.damage());
            level.addFreshEntity(pillar);
            field.pillars.add(pillar);
            BlockState floor = level.getBlockState(BlockPos.containing(ground.x, ground.y - 0.5D, ground.z));
            if (!floor.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), ground.x, ground.y + 0.1D, ground.z, 16, 0.5D, 0.1D, 0.5D, 0.15D);
            }
            FlameEffects.burst(level, ground.add(0.0D, 0.2D, 0.0D), field.style, 0.9F, FlamePayloads.BurstPayload.ERUPTION);
            FlameCombat.sound(level, ground, SoundEvents.FIRECHARGE_USE, 0.8F, 0.5F + user.getRandom().nextFloat() * 0.3F);
        }

        static @Nullable Vec3 findGround(ServerLevel level, double x, double y, double z) {
            BlockPos start = BlockPos.containing(x, y + 4.0D, z);
            for (int down = 0; down <= 12; down++) {
                BlockPos pos = start.below(down);
                BlockState state = level.getBlockState(pos);
                BlockPos above = pos.above();
                if (state.isFaceSturdy(level, pos, Direction.UP) && level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                    return new Vec3(x, pos.getY() + 1.0D, z);
                }
            }
            return null;
        }

        static boolean isGrounded(LivingEntity user) {
            return user.onGround() || !user.level().noCollision(user, user.getBoundingBox().move(0.0D, -0.2D, 0.0D));
        }

        static void flare(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Flare flare, FlameStyle style) {
            LivingEntity target = FlameCombat.aimed(user, flare.range());
            if (target == null) {
                FlameCombat.fail(user, Component.translatable("tracadamia.skill.flame.no_target"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(user, instance, flare.mode())) {
                return;
            }

            int total = Math.max(10, (int) Math.round(flare.seconds() * 20.0D));
            Vec3 center = target.position();
            FlareState state = new FlareState(user, target, instance, flare, style, center, total);

            float core = Math.max(2.2F, target.getBbWidth() + 1.4F);
            FlamePillarEntity column = FlamePillarEntity.create(level, user, instance, flare.mode(), style, center, total + 4, 8,
                    (float) (Math.max(7.0D, target.getBbHeight() + 4.0D) / core), core, 0.0F);
            level.addFreshEntity(column);
            state.parts.add(column);
            int ring = 8;
            double ringRadius = Math.max(1.6D, core * 0.75D);
            for (int i = 0; i < ring; i++) {
                double angle = Math.PI * 2.0D * i / ring;
                Vec3 at = center.add(Math.cos(angle) * ringRadius, 0.0D, Math.sin(angle) * ringRadius);
                FlamePillarEntity pillar = FlamePillarEntity.create(level, user, instance, flare.mode(), style, at, total + 4, 6 + i % 3 * 2, 5.0F, 0.8F, 0.0F);
                level.addFreshEntity(pillar);
                state.parts.add(pillar);
            }

            FLARES.add(state);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.FLARE, style, total, 0.0F);
            FlameEffects.burst(level, center.add(0.0D, 0.1D, 0.0D), style, (float) flare.radius(), FlamePayloads.BurstPayload.ERUPTION);
            FlameCombat.sound(level, center, TensuraSoundEvents.CAST_FIRE.get(), 1.5F, 0.8F);
            FlameCombat.sound(level, center, SoundEvents.BLAZE_SHOOT, 1.5F, 0.5F);
            FlameHeat.add(instance, user, flare.heat());
            instance.setCoolDown(flare.cooldown(), flare.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        private static void tickFlares() {
            Iterator<FlareState> iterator = FLARES.iterator();
            while (iterator.hasNext()) {
                FlareState flare = iterator.next();
                if (!(flare.user.level() instanceof ServerLevel level) || flare.user.isRemoved()) {
                    flare.parts.forEach(Entity::discard);
                    iterator.remove();
                    continue;
                }

                LivingEntity target = flare.target;
                if (target.isAlive() && target.level() == level) {
                    Vec3 offset = target.position().subtract(flare.center).multiply(1.0D, 0.0D, 1.0D);
                    if (offset.lengthSqr() > 0.64D) {
                        Vec3 back = offset.normalize().scale(-0.35D);
                        target.setDeltaMovement(back.x, Math.min(target.getDeltaMovement().y, 0.1D), back.z);
                        target.hurtMarked = true;
                    }
                }

                if (flare.ticks % 4 == 0) {
                    FlameCombat.sound(level, flare.center, SoundEvents.FIRE_AMBIENT, 2.0F, 0.6F + flare.ticks / (float) flare.total * 0.6F);
                }
                if (++flare.ticks >= flare.total) {
                    explode(level, flare);
                    iterator.remove();
                }
            }
        }

        private static void explode(ServerLevel level, FlareState flare) {
            Flare stats = flare.stats;
            double radius = stats.radius();
            Vec3 blast = flare.center.add(0.0D, 1.0D, 0.0D);
            Set<LivingEntity> hit = new HashSet<>(level.getEntitiesOfClass(LivingEntity.class, new AABB(blast, blast).inflate(radius + 1.0D),
                    target -> FlameCombat.canHit(flare.user, target) && target.getBoundingBox().getCenter().distanceTo(blast) <= radius + target.getBbWidth() * 0.5D));
            if (flare.target.isAlive() && flare.target.level() == level && FlameCombat.canHit(flare.user, flare.target) && flare.target.position().distanceTo(flare.center) <= radius * 2.0D) {
                hit.add(flare.target);
            }
            for (LivingEntity target : hit) {
                FlameCombat.burn(target, FlameCombat.flame(flare.instance, flare.user, stats.mode()), (float) stats.damage(), null, 0.0F);
                Vec3 away = target.position().subtract(flare.center).multiply(1.0D, 0.0D, 1.0D);
                FlameCombat.knock(target, flare.user, flare.instance, away.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : away, 2.5D, 0.6D);
                FlameEffects.burn(level, target, flare.style, 100);
            }

            flare.parts.forEach(Entity::discard);
            FlameEffects.burst(level, blast, flare.style, (float) radius, FlamePayloads.BurstPayload.EXPLOSION);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, blast.x, blast.y, blast.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            FlameCombat.sound(level, blast, SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.8F);
            FlameCombat.sound(level, blast, SoundEvents.FIRECHARGE_USE, 2.0F, 0.5F);
        }

        static void vanish(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Vanish stats, FlameStyle style) {
            if (VANISHES.containsKey(user) || EnergyHelper.isOutOfEnergy(user, instance, stats.mode())) {
                return;
            }

            VANISHES.put(user, new VanishState(instance, stats, style));
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.VANISH, style, VANISH_CHARGE + 12, VANISH_CHARGE);
            FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.2F, 0.9F);
            FlameCombat.sound(level, user.position(), SoundEvents.BLAZE_AMBIENT, 1.0F, 0.7F);
            FlameHeat.add(instance, user, stats.heat());
            instance.setCoolDown(stats.cooldown(), stats.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        private static void tickVanishes() {
            Iterator<Map.Entry<LivingEntity, VanishState>> iterator = VANISHES.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<LivingEntity, VanishState> entry = iterator.next();
                LivingEntity user = entry.getKey();
                VanishState state = entry.getValue();
                if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
                    iterator.remove();
                    continue;
                }

                state.ticks++;
                if (state.ticks < VANISH_CHARGE) {
                    if (state.ticks % 3 == 0) {
                        FlameCombat.sound(level, user.position(), SoundEvents.FIRE_AMBIENT, 1.2F, 0.8F + state.ticks * 0.08F);
                    }
                    FlameHeat.markUsed(state.instance, user);
                    continue;
                }
                if (state.ticks == VANISH_CHARGE) {
                    punch(level, user, state);
                    continue;
                }
                if (state.ticks >= VANISH_CHARGE + state.travel) {
                    iterator.remove();
                    vanishImpact(level, user, state);
                }
            }
        }

        private static void punch(ServerLevel level, LivingEntity user, VanishState state) {
            Vanish stats = state.stats;
            Vec3 origin = FlameCombat.hand(user, 1.0F);
            Vec3 look = user.getViewVector(1.0F);
            LivingEntity target = FlameCombat.aimed(user, stats.range() + 1.0D);
            Vec3 impact;
            if (target != null) {
                Vec3 center = target.getBoundingBox().getCenter();
                impact = center.subtract(center.subtract(origin).normalize().scale(target.getBbWidth() * 0.5D));
            } else {
                impact = FlameCombat.beamEnd(level, user, origin, look, stats.range());
            }

            Vec3 toward = impact.subtract(origin);
            state.impact = impact;
            state.direction = toward.lengthSqr() < 1.0E-4D ? look : toward.normalize();
            state.travel = Math.max(1, (int) Math.ceil(toward.length() / VANISH_SPEED));
            FlameEffects.beam(level, user, FlamePayloads.BeamPayload.VANISH, state.style, (float) stats.size(), (float) toward.length(), state.travel, origin, state.direction);
            user.swing(InteractionHand.MAIN_HAND, true);
            FlameCombat.sound(level, origin, SoundEvents.PLAYER_ATTACK_STRONG, 1.4F, 0.6F);
            FlameCombat.sound(level, origin, SoundEvents.BLAZE_SHOOT, 1.6F, 0.5F);
            FlameCombat.sound(level, origin, TensuraSoundEvents.BREATH_FIRE.get(), 1.2F, 0.6F);
        }

        private static void vanishImpact(ServerLevel level, LivingEntity user, VanishState state) {
            Vanish stats = state.stats;
            Vec3 impact = state.impact;
            double radius = stats.radius();
            float melee = (float) (FlameCombat.meleeDamage(user) * stats.meleePercent());
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(radius + 1.0D),
                    other -> FlameCombat.canHit(user, other) && other.getBoundingBox().inflate(radius).contains(impact))) {
                target.invulnerableTime = 0;
                if (melee > 0.0F) {
                    TensuraDamageHelper.hurtDouble(target, FlameCombat.flame(state.instance, user, stats.mode()), (float) stats.damage(), FlameCombat.meleeSource(user), melee);
                } else {
                    target.hurt(FlameCombat.flame(state.instance, user, stats.mode()), (float) stats.damage());
                }
                FlameCombat.knock(target, user, state.instance, state.direction, 5.0D, 0.45D);
                FlameEffects.burn(level, target, state.style, 80);
            }

            FlameEffects.burst(level, impact, state.style, (float) radius, FlamePayloads.BurstPayload.EXPLOSION);
            FlameEffects.burst(level, impact, state.style, 2.0F, FlamePayloads.BurstPayload.IMPACT);
            Vec3 ground = findGround(level, impact.x, impact.y, impact.z);
            if (ground != null && impact.y - ground.y < radius) {
                FlameEffects.burst(level, ground.add(0.0D, 0.1D, 0.0D), state.style, (float) radius * 1.3F, FlamePayloads.BurstPayload.ERUPTION);
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            FlameCombat.sound(level, impact, SoundEvents.GENERIC_EXPLODE.value(), 2.2F, 0.8F);
            FlameCombat.sound(level, impact, SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
            state.instance.addMasteryPoint(user);
        }

        static void arrow(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Arrow arrow, FlameStyle style) {
            if (EnergyHelper.isOutOfEnergy(user, instance, arrow.mode())) {
                return;
            }

            shoot(level, instance, user, arrow.mode(), style, arrow.damage(), arrow.speed(), 0.0F, 0.0F);
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.ARROW, style, 8, 0.0F);
            FlameCombat.sound(level, user.getEyePosition(), SoundEvents.ARROW_SHOOT, 1.0F, 0.6F);
            FlameHeat.add(instance, user, arrow.heat());
            instance.setCoolDown(arrow.cooldown(), arrow.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        static void volley(ServerLevel level, ManasSkillInstance instance, LivingEntity user, Volley volley, FlameStyle style) {
            if (EnergyHelper.isOutOfEnergy(user, instance, volley.mode())) {
                return;
            }

            VOLLEYS.put(user, new VolleyState(instance, volley, style));
            FlameEffects.action(level, user, FlamePayloads.ActionPayload.VOLLEY, style, volley.arrows() * 2 + 10, 0.0F);
            FlameCombat.sound(level, user.position(), TensuraSoundEvents.CAST_FIRE.get(), 1.0F, 1.2F);
            FlameHeat.add(instance, user, volley.heat());
            instance.setCoolDown(volley.cooldown(), volley.mode());
            instance.addMasteryPoint(user);
            FlameCombat.dirty(instance, user);
        }

        private static void tickVolleys() {
            Iterator<Map.Entry<LivingEntity, VolleyState>> iterator = VOLLEYS.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<LivingEntity, VolleyState> entry = iterator.next();
                LivingEntity user = entry.getKey();
                VolleyState volley = entry.getValue();
                if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
                    iterator.remove();
                    continue;
                }
                if (volley.ticks++ % 2 != 0) {
                    continue;
                }

                int arrows = Math.max(1, volley.stats.arrows());
                float spread = arrows == 1 ? 0.0F : Mth.lerp((float) volley.fired / (arrows - 1), -16.0F, 16.0F);
                float yaw = spread + (user.getRandom().nextFloat() - 0.5F) * 3.0F;
                float pitch = (user.getRandom().nextFloat() - 0.5F) * 6.0F - Math.abs(spread) * 0.1F;
                shoot(level, volley.instance, user, volley.stats.mode(), volley.style, volley.stats.damage(), volley.stats.speed(), yaw, pitch);
                if (++volley.fired >= arrows) {
                    iterator.remove();
                }
            }
        }

        private static void shoot(ServerLevel level, ManasSkillInstance instance, LivingEntity user, int mode, FlameStyle style, double damage, double speed, float yawOffset, float pitchOffset) {
            FlameArrowEntity arrow = FlameArrowEntity.create(level, user, instance, mode, style, (float) damage);
            Vec3 origin = FlameCombat.hand(user, 1.0F);
            arrow.setPos(origin.x, origin.y - arrow.getBbHeight() * 0.5D, origin.z);
            arrow.shootFromRotation(user, user.getXRot() + pitchOffset, user.getYRot() + yawOffset, 0.0F, (float) (speed / 20.0D), 0.0F);
            level.addFreshEntity(arrow);
            FlameCombat.sound(level, origin, SoundEvents.BLAZE_SHOOT, 0.7F, 1.5F + user.getRandom().nextFloat() * 0.3F);
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            tickDashes();
            tickBlasts();
            tickFlares();
            tickVolleys();
            tickVanishes();
            cleanStale();
            long now = event.getServer().overworld().getGameTime();
            if (now % 200L == 0L) {
                FlameEffects.prune(now);
            }
        }

        private static void cleanStale() {
            for (LivingEntity user : List.copyOf(FISTS.keySet())) {
                FistState state = FISTS.get(user);
                if (state != null && user.level() instanceof ServerLevel level && (!user.isAlive() || level.getGameTime() - state.lastTick > STALE_TICKS)) {
                    stopFist(level, user, true);
                }
            }
            for (LivingEntity user : List.copyOf(CHARGES.keySet())) {
                Charge charge = CHARGES.get(user);
                if (charge != null && user.level() instanceof ServerLevel level && (!user.isAlive() || level.getGameTime() - charge.lastTick > STALE_TICKS)) {
                    CHARGES.remove(user);
                    FlameEffects.action(level, user, FlamePayloads.ActionPayload.CHARGE, charge.style, 0, 0.0F);
                }
            }
            for (LivingEntity user : List.copyOf(FIELDS.keySet())) {
                Field field = FIELDS.get(user);
                if (field != null && user.level() instanceof ServerLevel level && (!user.isAlive() || level.getGameTime() - field.lastTick > STALE_TICKS)) {
                    stopMinefield(level, user, true);
                }
            }
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            FISTS.clear();
            CHARGES.clear();
            DASHES.clear();
            FIELDS.clear();
            VOLLEYS.clear();
            VANISHES.clear();
            BLASTS.clear();
            FLARES.clear();
        }

    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class FlameRegen {

        private record Swap(LivingEntity entity, MobEffectInstance effect) {}

        private static final Map<LivingEntity, Long> OVERWHELMED = new WeakHashMap<>();
        private static final List<Swap> SWAPS = new ArrayList<>();
        private static boolean swapping;

        private FlameRegen() {
        }

        private static Holder<MobEffect> getInstant() {
            return TensuraMobEffects.getReference(TensuraMobEffects.INSTANT_REGENERATION);
        }

        public static boolean isOverwhelmed(LivingEntity entity) {
            Long until = OVERWHELMED.get(entity);
            return until != null && !entity.level().isClientSide && entity.level().getGameTime() < until;
        }

        static void overwhelm(LivingEntity target, int ticks) {
            if (ticks <= 0) {
                return;
            }

            OVERWHELMED.put(target, target.level().getGameTime() + ticks);
            MobEffectInstance instant = target.getEffect(getInstant());
            if (instant != null && instant.getAmplifier() >= 1) {
                target.removeEffect(getInstant());
                put(target, lowered(instant));
            }
        }

        private static MobEffectInstance lowered(MobEffectInstance effect) {
            return new MobEffectInstance(getInstant(), effect.getDuration(), 0, effect.isAmbient(), effect.isVisible(), effect.showIcon());
        }

        private static void put(LivingEntity entity, MobEffectInstance effect) {
            swapping = true;
            try {
                entity.addEffect(effect);
            } finally {
                swapping = false;
            }
        }

        @SubscribeEvent
        public static void onRegeneration(MobEffectEvent.Applicable event) {
            LivingEntity entity = event.getEntity();
            MobEffectInstance effect = event.getEffectInstance();
            if (swapping || entity.level().isClientSide || effect.getEffect().value() != TensuraMobEffects.INSTANT_REGENERATION.get() || effect.getAmplifier() < 1 || !isOverwhelmed(entity)) {
                return;
            }

            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            SWAPS.add(new Swap(entity, lowered(effect)));
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (!SWAPS.isEmpty()) {
                List<Swap> pending = List.copyOf(SWAPS);
                SWAPS.clear();
                for (Swap swap : pending) {
                    if (swap.entity().isAlive()) {
                        put(swap.entity(), swap.effect());
                    }
                }
            }
            if (event.getServer().getTickCount() % 100 == 0) {
                OVERWHELMED.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().level().getGameTime() >= entry.getValue());
            }
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            OVERWHELMED.clear();
            SWAPS.clear();
        }

    }

    public static final class FlameBurns {

        private record Burn(FlameStyle style, long until) {}

        private static final Map<Integer, Burn> CLIENT_BURNS = new HashMap<>();

        private FlameBurns() {
        }

        public static void mark(int entityId, FlameStyle style, long until) {
            Burn current = CLIENT_BURNS.get(entityId);
            if (current != null && current.style() == FlameStyle.PURPLE && style != FlameStyle.PURPLE && current.until() >= until) {
                return;
            }
            long keep = current != null && current.style() == style ? Math.max(current.until(), until) : until;
            CLIENT_BURNS.put(entityId, new Burn(style, keep));
        }

        public static @Nullable FlameStyle getStyle(Entity entity) {
            Burn burn = CLIENT_BURNS.get(entity.getId());
            if (burn == null) {
                return null;
            }
            if (burn.until() < entity.level().getGameTime()) {
                CLIENT_BURNS.remove(entity.getId());
                return null;
            }
            return burn.style();
        }

        public static boolean isForced(Entity entity) {
            return !CLIENT_BURNS.isEmpty() && entity.level().isClientSide && getStyle(entity) != null;
        }

        public static void prune(long now) {
            CLIENT_BURNS.values().removeIf(burn -> burn.until() < now);
        }

        public static void clear() {
            CLIENT_BURNS.clear();
        }

    }

}

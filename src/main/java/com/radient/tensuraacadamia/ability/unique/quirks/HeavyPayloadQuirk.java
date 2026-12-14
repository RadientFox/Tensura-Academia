package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.particle.option.SimpleAuraParticleOptions;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class HeavyPayloadQuirk extends Skill {

    private static final QuirkSkillsConfig.HeavyPayload CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).HeavyPayload;

    static final int PHYSICAL_AMP = 0;
    static final int QUIRK_AMP = 1;
    static final int MODES = 2;

    private static final String LEVEL_TAG = "AmpLevel";
    private static final ResourceLocation BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "heavy_payload_boost");
    private static final ResourceLocation ARMOR = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "heavy_payload_armor");

    private record Amp(double bonus, long until) {}

    private record AmpedMove(ManasSkill skill, int mode, double bonus, long until) {}

    private static final Map<LivingEntity, Amp> PENDING = new WeakHashMap<>();
    private static final Map<LivingEntity, AmpedMove> ACTIVE = new WeakHashMap<>();

    public HeavyPayloadQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/heavy_payload.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case PHYSICAL_AMP -> entity.isShiftKeyDown() ? 0.0D : CONFIG.physicalAuraCost;
            case QUIRK_AMP -> CONFIG.quirkAmpAuraCost;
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
            case PHYSICAL_AMP -> "heavy_payload.physical_amp";
            case QUIRK_AMP -> "heavy_payload.quirk_amp";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getHeavyPayload(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.HEAVY_PAYLOAD.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static boolean isAmplifying(LivingEntity entity) {
        return getHeavyPayload(entity).filter(ManasSkillInstance::isToggled).isPresent();
    }

    public static double getWingMultiplier(LivingEntity entity) {
        return isAmplifying(entity) ? CONFIG.wingMultiplier : 1.0D;
    }

    public static double getFatMultiplier(LivingEntity entity) {
        return isAmplifying(entity) ? CONFIG.fatMultiplier : 1.0D;
    }

    public static double getJetMultiplier(LivingEntity entity) {
        return isAmplifying(entity) ? CONFIG.jetMultiplier : 1.0D;
    }

    public static double getGlacierMultiplier(LivingEntity entity) {
        return Math.max(isAmplifying(entity) ? CONFIG.glacierMultiplier : 1.0D, MultiplierQuirk.getGlacierMultiplier(entity));
    }

    public static double getSpringEnergyMultiplier(LivingEntity entity) {
        return Math.max(isAmplifying(entity) ? CONFIG.springEnergyMultiplier : 1.0D, MultiplierQuirk.getSpringEnergyMultiplier(entity));
    }

    static List<Holder<Attribute>> elementBoosts() {
        List<Holder<Attribute>> boosts = new ArrayList<>(List.of(TensuraAttributes.LIGHTNING_BOOST, TensuraAttributes.WATER_BOOST, TensuraAttributes.WIND_BOOST, TensuraAttributes.FLAME_BOOST,
                TensuraAttributes.EARTH_BOOST, TensuraAttributes.GRAVITY_BOOST, TensuraAttributes.SPACE_BOOST, TensuraAttributes.SOUND_BOOST));
        FrostQuirk.coldBoost().ifPresent(boosts::add);
        return boosts;
    }

    static void applyElementBoosts(LivingEntity entity, ResourceLocation id, double added) {
        for (Holder<Attribute> boost : elementBoosts()) {
            AdditiveBoost.apply(entity, boost, id, added);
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
            level.sendParticles(new SimpleAuraParticleOptions(0.95F, 0.55F, 0.15F, 0.8F, 2.0F, 0.0F, 6), entity.getX(), entity.getY(0.5D), entity.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            FlameCombat.sound(level, entity.position(), SoundEvents.BEACON_POWER_SELECT, 1.0F, 0.7F);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        update(instance, entity);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        update(instance, entity);
        if (instance.isToggled() || getLevel(instance) > 0) {
            instance.addMasteryPoint(entity);
        }
    }

    @Override
    public void onRespawn(ManasSkillInstance instance, ServerPlayer owner, boolean conqueredEnd) {
        update(instance, owner);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        applyElementBoosts(entity, BOOST, 0.0D);
        Modifiers.set(entity, Attributes.ARMOR, ARMOR, 0.0D, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void update(ManasSkillInstance instance, LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }
        applyElementBoosts(entity, BOOST, instance.isToggled() && instance.getMastery() >= 0.0D ? CONFIG.elementBoost : 0.0D);
        double armor = getLevel(instance) * (instance.isMastered(entity) ? CONFIG.physicalArmorMastered : CONFIG.physicalArmor);
        Modifiers.set(entity, Attributes.ARMOR, ARMOR, armor, AttributeModifier.Operation.ADD_VALUE);
    }

    private static int getLevel(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(LEVEL_TAG), 0, CONFIG.physicalMaxLevel);
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        if (mode == PHYSICAL_AMP) {
            physicalAmp(level, instance, entity);
        } else if (mode == QUIRK_AMP) {
            quirkAmp(level, instance, entity);
        }
    }

    private static void physicalAmp(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        int current = getLevel(instance);
        int next = Mth.clamp(current + (entity.isShiftKeyDown() ? -1 : 1), 0, CONFIG.physicalMaxLevel);
        if (next > current && EnergyHelper.isOutOfEnergy(entity, instance, PHYSICAL_AMP)) {
            return;
        }

        if (next != current) {
            instance.getOrCreateTag().putInt(LEVEL_TAG, next);
            FlameCombat.dirty(instance, entity);
            update(instance, entity);
            float power = (float) next / Math.max(1, CONFIG.physicalMaxLevel);
            level.sendParticles(new SimpleAuraParticleOptions(0.95F, 0.5F + power * 0.3F, 0.1F, 0.8F, 1.5F + power * 2.0F, 0.0F, 6), entity.getX(), entity.getY(0.5D), entity.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY(0.5D), entity.getZ(), 6 + next * 2, 0.4D, 0.5D, 0.4D, 0.15D);
            FlameCombat.sound(level, entity.position(), next > current ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.8F, 0.8F + power * 0.8F);
            if (next > current) {
                instance.addMasteryPoint(entity);
            }
        }
        FlameCombat.message(entity, Component.translatable("tracadamia.skill.heavy_payload.amp_level", next, CONFIG.physicalMaxLevel).withStyle(ChatFormatting.GOLD));
    }

    private static void quirkAmp(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        LivingEntity target = ObjectSelectionHelper.getTargetingEntity(entity, CONFIG.quirkAmpRange, false, true);
        if (target == null) {
            target = entity;
        }
        if (EnergyHelper.isOutOfEnergy(entity, instance, QUIRK_AMP)) {
            return;
        }

        double bonus = instance.isMastered(entity) ? CONFIG.quirkAmpDamageMastered : CONFIG.quirkAmpDamage;
        PENDING.put(target, new Amp(bonus, level.getGameTime() + CONFIG.quirkAmpSeconds * 20L));
        Vec3 center = target.getBoundingBox().getCenter();
        level.sendParticles(new SimpleAuraParticleOptions(1.0F, 0.7F, 0.2F, 0.9F, 2.5F, 0.0F, 8), center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 20, target.getBbWidth() * 0.5D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.5D, 0.05D);
        if (target != entity) {
            Vec3 from = entity.getEyePosition();
            Vec3 step = center.subtract(from);
            for (int i = 1; i <= 12; i++) {
                Vec3 at = from.add(step.scale(i / 12.0D));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
        FlameCombat.sound(level, center, SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.4F);
        FlameCombat.sound(level, center, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F);
        FlameCombat.message(target, Component.translatable("tracadamia.skill.heavy_payload.quirk_amped").withStyle(ChatFormatting.GOLD));
        if (target != entity) {
            FlameCombat.message(entity, Component.translatable("tracadamia.skill.heavy_payload.quirk_amp_given", target.getDisplayName()).withStyle(ChatFormatting.GOLD));
        }
        instance.setCoolDown(CONFIG.quirkAmpCooldown, QUIRK_AMP);
        instance.addMasteryPoint(entity);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAmplifiedHit(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F || !(source.getEntity() instanceof LivingEntity attacker) || attacker == event.getEntity()) {
            return;
        }

        float amount = event.getAmount();
        ManasSkillInstance payload = getHeavyPayload(attacker).orElse(null);
        int level = getLevel(payload);
        ManasSkillInstance ability = ((TensuraDamageSource) source).tensura$getAbilityInstance();
        boolean quirk = ability != null && TensuraAcadamia.MODID.equals(ability.getSkill().getRegistryName().getNamespace());
        if (payload != null && level > 0 && quirk) {
            amount *= (float) (1.0D + level * (payload.isMastered(attacker) ? CONFIG.physicalDamageMastered : CONFIG.physicalDamage));
        }

        if (ability != null) {
            if (payload != null && payload.isToggled() && ability.getSkill() == QuirkSkills.HELL_FLAME.get()) {
                amount *= (float) CONFIG.hellflameDamageMultiplier;
            }
            AmpedMove move = ACTIVE.get(attacker);
            Amp amp = PENDING.get(attacker);
            if ((move == null || attacker.level().getGameTime() > move.until()) && amp != null && ability.getSkill() != QuirkSkills.HEAVY_PAYLOAD.get()
                    && TensuraAcadamia.MODID.equals(ability.getSkill().getRegistryName().getNamespace()) && attacker.level() instanceof ServerLevel server) {
                PENDING.remove(attacker);
                move = new AmpedMove(ability.getSkill(), ((TensuraDamageSource) source).tensura$getAbilityMode(), amp.bonus(), server.getGameTime() + CONFIG.quirkAmpMoveSeconds * 20L);
                ACTIVE.put(attacker, move);
                server.sendParticles(new SimpleAuraParticleOptions(1.0F, 0.75F, 0.25F, 0.9F, 2.0F, 0.0F, 6), attacker.getX(), attacker.getY(0.5D), attacker.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                FlameCombat.sound(server, attacker.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
            }
            if (move != null && move.skill() == ability.getSkill() && move.mode() == ((TensuraDamageSource) source).tensura$getAbilityMode() && attacker.level().getGameTime() <= move.until()) {
                amount *= (float) (1.0D + move.bonus());
            }
        }
        if (amount != event.getAmount()) {
            event.setAmount(amount);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty() && ACTIVE.isEmpty()) {
            return;
        }
        PENDING.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().level().getGameTime() > entry.getValue().until());
        ACTIVE.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().level().getGameTime() > entry.getValue().until());
        for (LivingEntity entity : PENDING.keySet()) {
            if (entity.tickCount % 6 == 0 && entity.level() instanceof ServerLevel level) {
                level.sendParticles(new SimpleAuraParticleOptions(1.0F, 0.7F, 0.2F, 0.6F, 0.8F, 0.0F, 8), entity.getX() + level.getRandom().nextGaussian() * 0.3D, entity.getY() + level.getRandom().nextDouble() * entity.getBbHeight(),
                        entity.getZ() + level.getRandom().nextGaussian() * 0.3D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
        ACTIVE.clear();
    }

}

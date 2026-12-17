package com.radient.tensuraacadamia.ability.extra;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.neworder.NewOrderPayloads;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.particle.option.ShockWaveParticleOptions;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class PlusUltraSkill extends Skill {

    private static final QuirkSkillsConfig.PlusUltra CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).PlusUltra;

    static final int PLUS_ULTRA = 0;

    public static final String METER_TAG = "Meter";
    public static final String ACTIVE_TAG = "Active";
    public static final String TIER_TAG = "Tier";
    private static final String SHOWN_TAG = "MeterShown";
    private static final String PAID_TAG = "AuraPaid";
    private static final double MAX = 100.0D;
    private static final int CHECK_TICKS = 100;
    private static final double CALLOUT_RANGE = 48.0D;
    public static final int COLOR = 0xFFD42A;
    private static final ResourceLocation BARRIER = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "plus_ultra_barrier");

    public PlusUltraSkill() {
        super(Skill.SkillType.EXTRA);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/extra/plus_ultra.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return "plus_ultra.plus_ultra";
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return 0.0D;
    }

    @Override
    public int getAcquirementMastery(LivingEntity entity) {
        return 0;
    }

    @Override
    public boolean checkAcquiringRequirement(Player player, double newEP) {
        return hasQuirk(player) && canPay(player);
    }

    public static Optional<ManasSkillInstance> getPlusUltra(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.PLUS_ULTRA.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static boolean isActive(LivingEntity entity) {
        CompoundTag tag = getPlusUltra(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag != null && tag.getBoolean(ACTIVE_TAG);
    }

    public static double getMeter(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(METER_TAG);
    }

    public static void setMeter(ManasSkillInstance instance, LivingEntity entity, double meter) {
        CompoundTag tag = instance.getOrCreateTag();
        tag.putDouble(METER_TAG, Mth.clamp(meter, 0.0D, MAX));
        if (tag.getBoolean(ACTIVE_TAG) && meter <= 0.0D) {
            end(instance, entity, false);
            return;
        }
        sync(instance, entity, true);
    }

    public static int getTier(LivingEntity entity) {
        CompoundTag tag = getPlusUltra(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag == null || !tag.getBoolean(ACTIVE_TAG) ? 0 : tag.getInt(TIER_TAG);
    }

    private static boolean isQuirk(@Nullable ManasSkill skill) {
        return skill != null && skill != QuirkSkills.PLUS_ULTRA.get() && TensuraAcadamia.MODID.equals(skill.getRegistryName().getNamespace());
    }

    private static boolean hasQuirk(LivingEntity entity) {
        for (ManasSkillInstance instance : SkillAPI.getSkillsFrom(entity).getLearnedSkills()) {
            if (instance.getMastery() >= 0.0D && !instance.isTemporarySkill() && isQuirk(instance.getSkill())) {
                return true;
            }
        }
        return false;
    }

    private static boolean canPay(LivingEntity entity) {
        AttributeInstance aura = entity.getAttribute(TensuraAttributes.MAX_AURA);
        return aura != null && aura.getBaseValue() > CONFIG.auraAcquirement;
    }

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        if (entity.level().isClientSide || instance.isTemporarySkill() || instance.getMastery() < 0.0D || entity.hasInfiniteMaterials()) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getBoolean(PAID_TAG)) {
            return;
        }
        AttributeInstance aura = entity.getAttribute(TensuraAttributes.MAX_AURA);
        if (aura != null) {
            aura.setBaseValue(Math.max(0.0D, aura.getBaseValue() - CONFIG.auraAcquirement));
            IExistence existence = TensuraStorages.getExistenceFrom(entity);
            existence.setAura(Math.min(existence.getAura(), aura.getValue()));
            existence.markDirty();
        }
        tag.putBoolean(PAID_TAG, true);
        dirty(instance, entity);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        Modifiers.set(entity, TensuraAttributes.MULTILAYER_BARRIER, BARRIER, 0.0D, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void dirty(ManasSkillInstance instance, LivingEntity entity) {
        instance.markDirty();
        SkillAPI.getSkillsFrom(entity).markDirty();
    }

    private static void sync(ManasSkillInstance instance, LivingEntity entity, boolean force) {
        CompoundTag tag = instance.getOrCreateTag();
        int shown = (int) Math.floor(tag.getDouble(METER_TAG) * 2.0D);
        if (force || shown != tag.getInt(SHOWN_TAG)) {
            tag.putInt(SHOWN_TAG, shown);
            dirty(instance, entity);
        }
    }

    private static double tierValue(List<Double> values, int tier) {
        if (values.isEmpty()) {
            return 0.0D;
        }
        return values.get(Mth.clamp(tier / 10 - 1, 0, values.size() - 1));
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getBoolean(ACTIVE_TAG)) {
            fail(entity, Component.translatable("tracadamia.skill.plus_ultra.active"));
            return;
        }
        double meter = tag.getDouble(METER_TAG);
        if (meter < CONFIG.activationMeter) {
            fail(entity, Component.translatable("tracadamia.skill.plus_ultra.low", (int) CONFIG.activationMeter));
            return;
        }

        int tier = Mth.clamp((int) Math.floor(meter / 10.0D) * 10, 10, 100);
        tag.putBoolean(ACTIVE_TAG, true);
        tag.putInt(TIER_TAG, tier);
        surge(level, entity, tier);
        instance.addMasteryPoint(entity);
        sync(instance, entity, true);
    }

    private static void surge(ServerLevel level, LivingEntity entity, int tier) {
        entity.heal((float) (entity.getMaxHealth() * tierValue(CONFIG.healPercents, tier)));
        double soul = tierValue(CONFIG.soulHealPercents, tier);
        if (soul > 0.0D) {
            IExistence existence = TensuraStorages.getExistenceFrom(entity);
            double max = entity.getAttributeValue(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
            existence.setSpiritualHealth(Math.min(max, existence.getSpiritualHealth() + max * soul));
            existence.markDirty();
        }
        double barrier = tierValue(CONFIG.barrierPercents, tier);
        Modifiers.set(entity, TensuraAttributes.MULTILAYER_BARRIER, BARRIER, entity.getMaxHealth() * barrier, AttributeModifier.Operation.ADD_VALUE);

        Vec3 center = entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        float power = tier / 100.0F;
        NewOrderPayloads.CalloutPayload callout = new NewOrderPayloads.CalloutPayload(entity.position().add(0.0D, entity.getBbHeight() + 0.5D, 0.0D), entity.getId(),
                Component.translatable("tracadamia.skill.plus_ultra.callout").withStyle(ChatFormatting.BOLD), COLOR);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= CALLOUT_RANGE * CALLOUT_RANGE) {
                PacketDistributor.sendToPlayer(player, callout);
            }
        }
        level.sendParticles(new ShockWaveParticleOptions(1.0F, 0.85F, 0.29F, 1.0F, 2.5F + power * 4.0F, 0.0F, false), center.x, entity.getY() + 0.1D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        if (tier >= 50) {
            double width = entity.getBbWidth();
            level.sendParticles(TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get(), center.x, center.y, center.z, tier / 10, width, entity.getBbHeight() * 0.4D, width, 0.05D);
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TensuraSoundEvents.BUFF_ACTIVATE.get(), SoundSource.PLAYERS, 1.5F, 0.8F);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F + power * 0.6F, 1.4F - power * 0.5F);
    }

    private static void end(ManasSkillInstance instance, LivingEntity entity, boolean died) {
        CompoundTag tag = instance.getOrCreateTag();
        if (!tag.getBoolean(ACTIVE_TAG)) {
            return;
        }

        tag.putBoolean(ACTIVE_TAG, false);
        tag.remove(TIER_TAG);
        Modifiers.set(entity, TensuraAttributes.MULTILAYER_BARRIER, BARRIER, 0.0D, AttributeModifier.Operation.ADD_VALUE);
        sync(instance, entity, true);
        if (!died && entity.level() instanceof ServerLevel level) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TensuraSoundEvents.BUFF_DEACTIVATE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY(0.5D), entity.getZ(), 12, 0.3D, 0.5D, 0.3D, 0.05D);
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("tracadamia.skill.plus_ultra.ended").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    private static void fail(LivingEntity entity, Component message) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), TensuraSoundEvents.GENERIC_CAST_FAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (entity instanceof Player player) {
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
        }
    }

    private static void gain(LivingEntity entity, double amount) {
        ManasSkillInstance instance = getPlusUltra(entity).orElse(null);
        if (instance == null || amount <= 0.0D) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getBoolean(ACTIVE_TAG)) {
            return;
        }
        double meter = tag.getDouble(METER_TAG);
        if (meter >= MAX) {
            return;
        }
        tag.putDouble(METER_TAG, Math.min(MAX, meter + amount));
        sync(instance, entity, false);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D && !(entity instanceof Player);
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        drain(instance, entity, CHECK_TICKS);
    }

    private static void drain(ManasSkillInstance instance, LivingEntity entity, int ticks) {
        CompoundTag tag = instance.getOrCreateTag();
        if (!tag.getBoolean(ACTIVE_TAG)) {
            return;
        }

        double meter = Math.max(0.0D, tag.getDouble(METER_TAG) - CONFIG.drainPerSecond * ticks / 20.0D);
        tag.putDouble(METER_TAG, meter);
        if (meter <= 0.0D) {
            end(instance, entity, false);
            return;
        }
        sync(instance, entity, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ManasSkillInstance instance = getPlusUltra(player).orElse(null);
        if (instance == null) {
            if (player.tickCount % CHECK_TICKS == 0 && SkillAPI.getSkillsFrom(player).getSkill(QuirkSkills.PLUS_ULTRA.get()).isEmpty() && hasQuirk(player) && canPay(player)) {
                SkillHelper.learnSkill(player, QuirkSkills.PLUS_ULTRA.get().createDefaultInstance());
            }
            return;
        }

        drain(instance, player, 1);
        if (instance.getOrCreateTag().getBoolean(ACTIVE_TAG) && player.tickCount % 400 == 0) {
            instance.addMasteryPoint(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getNewDamage() <= 0.0F) {
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != target) {
            gain(attacker, CONFIG.hitGain);
        }
        gain(target, CONFIG.hurtGain);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onQuirkAttack(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity().level().isClientSide || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }

        int tier = getTier(attacker);
        if (tier <= 0) {
            return;
        }
        ManasSkillInstance ability = ((TensuraDamageSource) source).tensura$getAbilityInstance();
        if (ability != null && isQuirk(ability.getSkill())) {
            event.setAmount((float) (event.getAmount() * (1.0D + tierValue(CONFIG.damagePercents, tier))));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide) {
            getPlusUltra(entity).ifPresent(instance -> end(instance, entity, true));
        }
    }

}

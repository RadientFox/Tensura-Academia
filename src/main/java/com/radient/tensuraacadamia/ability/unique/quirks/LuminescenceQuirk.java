package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.LightLanceEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.effect.template.TensuraMobEffect;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.EnergyHelper;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class LuminescenceQuirk extends Skill {

    private static final QuirkSkillsConfig.Luminescence CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Luminescence;

    public static final int FLASH_BURST = 0;
    public static final int LIGHT_LANCE = 1;
    public static final int PURE_LIGHT = 2;
    static final int MODES = 3;

    public static final String LIGHT_TAG = "Light";
    private static final String SHOWN_TAG = "LightShown";
    private static final String CHARGING_TAG = "LightCharging";
    private static final String CHARGE_TAG = "LightCharge";
    public static final String PURE_TAG = "PureLight";
    private static final int SYNC_STEP = 10;

    private static final ResourceLocation GLOW_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "luminescence_light_boost");
    private static final ResourceLocation PURE_GRAVITY = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "luminescence_pure_gravity");

    private record Mark(long until, double percent) {}

    private static final Map<LivingEntity, Mark> AFTERGLOW = new WeakHashMap<>();
    private static final Set<LivingEntity> PURE = Collections.newSetFromMap(new WeakHashMap<>());

    public LuminescenceQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/luminescence.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case FLASH_BURST -> CONFIG.flashAuraCost;
            case LIGHT_LANCE -> CONFIG.lanceAuraCost;
            case PURE_LIGHT -> CONFIG.pureAuraCost;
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
            case FLASH_BURST -> "luminescence.flash_burst";
            case LIGHT_LANCE -> "luminescence.light_lance";
            case PURE_LIGHT -> "luminescence.pure_light";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getLuminescence(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.LUMINESCENCE.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        updateGlow(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FlameCombat.sound(level, entity.position(), TensuraSoundEvents.CAST_LIGHT.get(), 1.0F, 1.3F);
            level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY(0.5D), entity.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.05D);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateGlow(instance, entity);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (!(entity instanceof ServerPlayer)) {
            updateGlow(instance, entity);
            absorbSun(instance, entity, 100);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        AdditiveBoost.apply(entity, TensuraAttributes.LIGHT_BOOST, GLOW_BOOST, 0.0D);
        if (entity.level() instanceof ServerLevel level) {
            stopPure(level, instance, entity, false);
        }
    }

    private static void updateGlow(ManasSkillInstance instance, LivingEntity entity) {
        AdditiveBoost.apply(entity, TensuraAttributes.LIGHT_BOOST, GLOW_BOOST, instance.isToggled() ? CONFIG.glowBoost : 0.0D);
    }

    public static boolean isGlowing(LivingEntity entity) {
        return getLuminescence(entity).filter(ManasSkillInstance::isToggled).isPresent();
    }

    public static boolean isPureLight(LivingEntity entity) {
        CompoundTag tag = getLuminescence(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag != null && tag.getBoolean(PURE_TAG);
    }

    public static double getLight(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(LIGHT_TAG);
    }

    public static double getMaxLight() {
        return Math.max(1.0D, CONFIG.maxLight);
    }

    public static boolean isCharging(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag != null && tag.getInt(CHARGING_TAG) > 0;
    }

    private static void setLight(ManasSkillInstance instance, LivingEntity entity, double light) {
        CompoundTag tag = instance.getOrCreateTag();
        double clamped = Math.max(0.0D, Math.min(getMaxLight(), light));
        tag.putDouble(LIGHT_TAG, clamped);
        int shown = (int) Math.floor(clamped / SYNC_STEP);
        if (shown != tag.getInt(SHOWN_TAG)) {
            tag.putInt(SHOWN_TAG, shown);
            FlameCombat.dirty(instance, entity);
        }
    }

    private static boolean inSun(LivingEntity entity) {
        return entity.level().isDay() && !entity.level().isRaining() && entity.level().canSeeSky(BlockPos.containing(entity.getEyePosition()));
    }

    private static void absorbSun(ManasSkillInstance instance, LivingEntity entity, int ticks) {
        if (instance.isMastered(entity) && inSun(entity)) {
            setLight(instance, entity, getLight(instance) + CONFIG.sunLight * ticks / 20.0D);
        }
    }

    public static boolean isLight(DamageSource source) {
        if (TensuraDamageHelper.isLightDamage(source) || ((TensuraDamageSource) source).tensura$getElement() == Element.LIGHT) {
            return true;
        }
        String id = source.getMsgId();
        return id.contains("light") && !id.contains("lightning");
    }

    public static DamageSource lightSource(ManasSkillInstance instance, LivingEntity entity, int mode) {
        DamageSource source = ((Skill) instance.getSkill()).createSource(instance, entity, TensuraDamageTypes.LIGHT_ELEMENTAL, mode);
        ((TensuraDamageSource) source).tensura$setElement(Element.LIGHT);
        return source;
    }

    private static boolean canHold(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isMastered(entity) && getLight(instance) >= 1.0D;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case FLASH_BURST, LIGHT_LANCE -> {
                if (EnergyHelper.isOutOfEnergy(entity, instance, mode)) {
                    return;
                }
                if (canHold(instance, entity)) {
                    CompoundTag tag = instance.getOrCreateTag();
                    tag.putInt(CHARGING_TAG, mode + 1);
                    tag.putDouble(CHARGE_TAG, 0.0D);
                    FlameCombat.dirty(instance, entity);
                    FlameCombat.sound(level, entity.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.8F);
                    return;
                }
                fire(level, instance, entity, mode, 0.0D);
            }
            case PURE_LIGHT -> startPure(level, instance, entity);
            default -> {
            }
        }
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }

        if (mode == PURE_LIGHT) {
            return holdPure(level, instance, entity, heldTicks);
        }
        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getInt(CHARGING_TAG) != mode + 1) {
            return false;
        }
        double taken = Math.min(getLight(instance), CONFIG.heldLight / 20.0D);
        if (taken > 0.0D) {
            setLight(instance, entity, getLight(instance) - taken);
            tag.putDouble(CHARGE_TAG, tag.getDouble(CHARGE_TAG) + taken);
        }
        if (heldTicks % 4 == 0) {
            Vec3 hand = FlameCombat.hand(entity, 1.0F);
            double size = Math.min(1.2D, 0.2D + tag.getDouble(CHARGE_TAG) * 0.01D);
            level.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 3, size * 0.4D, size * 0.4D, size * 0.4D, 0.02D);
            level.sendParticles(TensuraParticleTypes.SOLAR_FLASH.get(), hand.x, hand.y, hand.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (heldTicks % 20 == 0) {
            FlameCombat.message(entity, Component.translatable("tracadamia.skill.luminescence.charge", (int) Math.round(tag.getDouble(CHARGE_TAG)), (int) Math.round(getLight(instance))));
        }
        return true;
    }

    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        if (mode == PURE_LIGHT) {
            stopPure(level, instance, entity, true);
            return;
        }
        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getInt(CHARGING_TAG) == mode + 1) {
            double charge = tag.getDouble(CHARGE_TAG);
            tag.putInt(CHARGING_TAG, 0);
            tag.putDouble(CHARGE_TAG, 0.0D);
            FlameCombat.dirty(instance, entity);
            fire(level, instance, entity, mode, charge);
        }
    }

    private static void fire(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, int mode, double charge) {
        if (mode == FLASH_BURST) {
            flashBurst(level, instance, entity, charge);
            instance.setCoolDown(CONFIG.flashCooldown, FLASH_BURST);
        } else {
            lightLance(level, instance, entity, charge);
            instance.setCoolDown(CONFIG.lanceCooldown, LIGHT_LANCE);
        }
        instance.addMasteryPoint(entity);
    }

    private static void flashBurst(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, double charge) {
        Vec3 center = entity.getBoundingBox().getCenter();
        double radius = CONFIG.flashRadius + Math.min(4.0D, charge * 0.02D);
        float damage = (float) ((instance.isMastered(entity) ? CONFIG.flashDamageMastered : CONFIG.flashDamage) + charge);
        DamageSource source = lightSource(instance, entity, FLASH_BURST);
        int blind = Math.max(1, CONFIG.flashBlindSeconds) * 20;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius), target -> FlameCombat.canHit(entity, target)
                && target.distanceToSqr(center) <= radius * radius)) {
            target.invulnerableTime = 0;
            target.hurt(source, damage);
            TensuraMobEffect.addEffect(target, new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.FLASHED_BLINDNESS), blind, 0, false, false, true), entity, instance.getSkill(), FLASH_BURST);
        }
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 2, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 60, 0.2D, 0.2D, 0.2D, radius * 0.08D);
        level.sendParticles(TensuraParticleTypes.SOLAR_FLASH.get(), center.x, center.y, center.z, 6, radius * 0.3D, radius * 0.3D, radius * 0.3D, 0.0D);
        FlameCombat.send(level, center, new LightPayloads.FlashPayload(center, (float) radius, charge > 0.0D));
        FlameCombat.sound(level, center, TensuraSoundEvents.CAST_LIGHT.get(), 1.5F, 1.4F);
        FlameCombat.sound(level, center, SoundEvents.FIREWORK_ROCKET_BLAST, 1.5F, 1.6F);
    }

    private static void lightLance(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, double charge) {
        Vec3 look = entity.getLookAngle();
        Vec3 from = entity.getEyePosition().add(look.scale(0.8D)).subtract(0.0D, 0.15D, 0.0D);
        LightLanceEntity lance = LightLanceEntity.create(level, entity, instance, (float) (CONFIG.lanceDamage + charge), (float) Math.min(2.2D, 1.0D + charge * 0.004D));
        lance.setPos(from.x, from.y - lance.getBbHeight() * 0.5D, from.z);
        lance.launch(look.scale(CONFIG.lanceSpeed));
        lance.setLife((int) Math.ceil(CONFIG.lanceRange / Math.max(0.2D, CONFIG.lanceSpeed)));
        level.addFreshEntity(lance);
        entity.swing(InteractionHand.MAIN_HAND, true);
        FlameCombat.sound(level, from, TensuraSoundEvents.CAST_LIGHT.get(), 1.2F, 0.9F);
        FlameCombat.sound(level, from, SoundEvents.TRIDENT_THROW.value(), 1.2F, 1.4F);
    }

    @SubscribeEvent
    public static void onLanceHit(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LightLanceEntity) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0.0F);
        }
    }

    private static void startPure(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        if (EnergyHelper.isOutOfEnergy(entity, instance, PURE_LIGHT)) {
            return;
        }
        PURE.add(entity);
        instance.getOrCreateTag().putBoolean(PURE_TAG, true);
        FlameCombat.dirty(instance, entity);
        Modifiers.set(entity, Attributes.GRAVITY, PURE_GRAVITY, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new LightPayloads.PurePayload(true, (float) CONFIG.pureSpeed));
        }
        Vec3 center = entity.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 30, 0.3D, 0.5D, 0.3D, 0.15D);
        FlameCombat.sound(level, center, TensuraSoundEvents.CAST_LIGHT.get(), 1.4F, 1.8F);
        FlameCombat.sound(level, center, SoundEvents.BEACON_POWER_SELECT, 1.0F, 2.0F);
        instance.addMasteryPoint(entity);
    }

    private static boolean holdPure(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, int heldTicks) {
        if (!PURE.contains(entity)) {
            return false;
        }
        if (heldTicks > 0 && heldTicks % 20 == 0 && EnergyHelper.isOutOfEnergy(entity, CONFIG.pureFlyingAuraCost, 0.0D)) {
            stopPure(level, instance, entity, true);
            return false;
        }

        Vec3 look = entity.getLookAngle();
        entity.fallDistance = 0.0F;
        if (!(entity instanceof ServerPlayer)) {
            entity.setDeltaMovement(look.scale(CONFIG.pureSpeed));
            entity.hurtMarked = true;
        }
        AABB box = entity.getBoundingBox();
        boolean wall = heldTicks > 2 && !level.noCollision(entity, box.move(look.scale(0.8D)).move(0.0D, 0.2D, 0.0D).deflate(0.05D));
        List<LivingEntity> touched = level.getEntitiesOfClass(LivingEntity.class, box.inflate(0.5D).expandTowards(look.scale(0.5D)), target -> FlameCombat.canHit(entity, target));
        if (wall || !touched.isEmpty()) {
            Vec3 at = touched.isEmpty() ? entity.getBoundingBox().getCenter().add(look.scale(0.6D)) : touched.get(0).getBoundingBox().getCenter();
            FlameCombat.explode(level, entity, instance, PURE_LIGHT, at, CONFIG.pureSize * 0.5D, (float) CONFIG.pureDamage, touched.isEmpty() ? null : touched.get(0), true);
            level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 2, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 50, 0.2D, 0.2D, 0.2D, 0.35D);
            FlameCombat.send(level, at, new LightPayloads.FlashPayload(at, (float) (CONFIG.pureSize * 0.5D + 1.0D), true));
            stopPure(level, instance, entity, true);
            return false;
        }
        if (heldTicks % 2 == 0) {
            Vec3 center = box.getCenter();
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 4, 0.2D, 0.2D, 0.2D, 0.01D);
        }
        return true;
    }

    private static void stopPure(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, boolean cooldown) {
        boolean was = PURE.remove(entity);
        CompoundTag tag = instance.getOrCreateTag();
        if (tag.getBoolean(PURE_TAG)) {
            tag.putBoolean(PURE_TAG, false);
            FlameCombat.dirty(instance, entity);
        }
        Modifiers.set(entity, Attributes.GRAVITY, PURE_GRAVITY, 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new LightPayloads.PurePayload(false, 0.0F));
        }
        entity.fallDistance = 0.0F;
        if (was) {
            entity.setDeltaMovement(entity.getDeltaMovement().scale(0.2D));
            entity.hurtMarked = true;
            Vec3 center = entity.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 20, 0.3D, 0.5D, 0.3D, 0.1D);
            FlameCombat.sound(level, center, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.8F);
            if (cooldown) {
                instance.setCoolDown(CONFIG.pureCooldown, PURE_LIGHT);
            }
        }
    }

    @SubscribeEvent
    public static void onMeleeHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target.level().isClientSide || event.getNewDamage() <= 0.0F) {
            return;
        }

        getLuminescence(target).filter(instance -> instance.isMastered(target) && isLight(source)).ifPresent(instance ->
                setLight(instance, target, getLight(instance) + event.getNewDamage() * CONFIG.lightDamagePercent));

        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker || ((TensuraDamageSource) source).tensura$getAbilityInstance() != null) {
            return;
        }
        getLuminescence(attacker).filter(ManasSkillInstance::isToggled).ifPresent(instance -> {
            int ticks = Math.max(1, CONFIG.afterglowSeconds) * 20;
            AFTERGLOW.put(target, new Mark(target.level().getGameTime() + ticks, instance.isMastered(attacker) ? CONFIG.afterglowDamagePercentMastered : CONFIG.afterglowDamagePercent));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false, true));
            if (target.level() instanceof ServerLevel level) {
                FlameCombat.send(level, target.position(), new LightPayloads.AfterglowPayload(target.getId(), ticks));
                Vec3 at = target.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.02D);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onGlowingHurt(LivingIncomingDamageEvent event) {
        Mark mark = AFTERGLOW.get(event.getEntity());
        if (mark != null && event.getEntity().level().getGameTime() < mark.until()) {
            event.setAmount((float) (event.getAmount() * (1.0D + mark.percent())));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ManasSkillInstance instance = getLuminescence(player).orElse(null);
        if (instance == null) {
            return;
        }
        absorbSun(instance, player, 1);
        if (player.tickCount % 20 == 0) {
            updateGlow(instance, player);
            if (!PURE.contains(player) && instance.getOrCreateTag().getBoolean(PURE_TAG)) {
                stopPure(player.serverLevel(), instance, player, false);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!AFTERGLOW.isEmpty()) {
            AFTERGLOW.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().level().getGameTime() >= entry.getValue().until());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            getLuminescence(event.getEntity()).ifPresent(instance -> stopPure(level, instance, event.getEntity(), false));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        AFTERGLOW.clear();
        PURE.clear();
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class LightPayloads {

        private static final List<FlashPayload> CLIENT_FLASHES = new ArrayList<>();
        private static final List<AfterglowPayload> CLIENT_AFTERGLOWS = new ArrayList<>();
        private static @Nullable PurePayload clientPure;

        private LightPayloads() {
        }

        public static List<FlashPayload> getClientFlashes() {
            return CLIENT_FLASHES;
        }

        public static List<AfterglowPayload> getClientAfterglows() {
            return CLIENT_AFTERGLOWS;
        }

        public static @Nullable PurePayload takeClientPure() {
            PurePayload payload = clientPure;
            clientPure = null;
            return payload;
        }

        public static void clearClient() {
            CLIENT_FLASHES.clear();
            CLIENT_AFTERGLOWS.clear();
            clientPure = null;
        }

        public record FlashPayload(Vec3 at, float radius, boolean charged) implements CustomPacketPayload {
            public static final Type<FlashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "luminescence_flash"));
            public static final StreamCodec<RegistryFriendlyByteBuf, FlashPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeFloat(payload.radius());
                buf.writeBoolean(payload.charged());
            }, buf -> new FlashPayload(buf.readVec3(), buf.readFloat(), buf.readBoolean()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record AfterglowPayload(int entityId, int ticks) implements CustomPacketPayload {
            public static final Type<AfterglowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "luminescence_afterglow"));
            public static final StreamCodec<RegistryFriendlyByteBuf, AfterglowPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeVarInt(payload.ticks());
            }, buf -> new AfterglowPayload(buf.readVarInt(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record PurePayload(boolean active, float speed) implements CustomPacketPayload {
            public static final Type<PurePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "luminescence_pure"));
            public static final StreamCodec<RegistryFriendlyByteBuf, PurePayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeBoolean(payload.active());
                buf.writeFloat(payload.speed());
            }, buf -> new PurePayload(buf.readBoolean(), buf.readFloat()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_FLASHES.add(payload)));
            registrar.playToClient(AfterglowPayload.TYPE, AfterglowPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_AFTERGLOWS.add(payload)));
            registrar.playToClient(PurePayload.TYPE, PurePayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientPure = payload));
        }

    }

}

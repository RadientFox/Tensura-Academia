package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.entity.projectile.magic.WindBladeProjectile;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class AirCannonQuirk extends Skill {

    private static final QuirkSkillsConfig.AirCannon CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).AirCannon;

    static final int BURST = 0;
    static final int WIND_BLADE = 1;
    static final int MODES = 2;

    private static final int BURST_WINDUP = 3;
    private static final int BURST_SPREAD = 6;

    private static final class Burst {
        private final ManasSkillInstance instance;
        private final float damage;
        private final double range;
        private final Set<Integer> hit = new HashSet<>();
        private Vec3 origin = Vec3.ZERO;
        private Vec3 direction = Vec3.ZERO;
        private Vec3 right = Vec3.ZERO;
        private Vec3 up = Vec3.ZERO;
        private int age;

        private Burst(ManasSkillInstance instance, float damage, double range) {
            this.instance = instance;
            this.damage = damage;
            this.range = range;
        }
    }

    private static final Map<LivingEntity, Burst> BURSTS = new WeakHashMap<>();

    public AirCannonQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/air_cannon.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case BURST -> CONFIG.burstAuraCost;
            case WIND_BLADE -> CONFIG.bladeAuraCost;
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
            case BURST -> "air_cannon.burst";
            case WIND_BLADE -> "air_cannon.wind_blade";
            default -> super.getModeId(instance, mode);
        };
    }

    private static boolean owns(LivingEntity entity, ManasSkill skill) {
        return SkillAPI.getSkillsFrom(entity).getSkill(skill).filter(instance -> instance.getMastery() >= 0.0D).isPresent();
    }

    public static double getDamageMultiplier(LivingEntity entity) {
        double multiplier = 1.0D;
        if (owns(entity, QuirkSkills.SPRINGLIKE_LIMBS.get())) {
            multiplier *= CONFIG.springlikeDamageMultiplier;
        }
        if (owns(entity, QuirkSkills.KINETIC_BOOSTER.get())) {
            multiplier *= CONFIG.kineticDamageMultiplier;
        }
        if (owns(entity, QuirkSkills.HEAVY_PAYLOAD.get())) {
            multiplier *= CONFIG.payloadDamageMultiplier;
        }
        return multiplier;
    }

    public static double getRangeMultiplier(LivingEntity entity) {
        double multiplier = 1.0D;
        if (owns(entity, QuirkSkills.SPRINGLIKE_LIMBS.get())) {
            multiplier *= CONFIG.springlikeRangeMultiplier;
        }
        if (owns(entity, QuirkSkills.KINETIC_BOOSTER.get())) {
            multiplier *= CONFIG.kineticRangeMultiplier;
        }
        if (owns(entity, QuirkSkills.HEAVY_PAYLOAD.get())) {
            multiplier *= CONFIG.payloadRangeMultiplier;
        }
        return multiplier;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        if (mode == BURST) {
            burst(level, instance, entity);
        } else if (mode == WIND_BLADE) {
            blade(level, instance, entity);
        }
    }

    private static void burst(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (BURSTS.containsKey(user) || EnergyHelper.isOutOfEnergy(user, instance, BURST)) {
            return;
        }

        BURSTS.put(user, new Burst(instance, (float) (CONFIG.burstDamage * getDamageMultiplier(user)), CONFIG.burstRange * getRangeMultiplier(user)));
        SpringlikeLimbsQuirk.SpringPayloads.action(level, user, SpringlikeLimbsQuirk.SpringPayloads.ActionPayload.CANNON, BURST_WINDUP + 10, BURST_WINDUP);
        FlameCombat.sound(level, user.position(), SoundEvents.BREEZE_INHALE, 1.2F, 0.8F);
        instance.setCoolDown(CONFIG.burstCooldown, BURST);
        instance.addMasteryPoint(user);
    }

    private static boolean tickBurst(LivingEntity user, Burst burst) {
        if (!(user.level() instanceof ServerLevel level) || !user.isAlive() || user.isRemoved()) {
            return true;
        }

        burst.age++;
        if (burst.age < BURST_WINDUP) {
            return false;
        }
        if (burst.age == BURST_WINDUP) {
            burst.direction = user.getLookAngle();
            burst.right = FlameCombat.side(burst.direction);
            burst.up = burst.right.cross(burst.direction).normalize();
            burst.origin = FlameCombat.hand(user, 1.0F);
            user.swing(InteractionHand.MAIN_HAND, true);
            SpringlikeLimbsQuirk.SpringPayloads.wave(level, burst.origin, burst.direction, (float) burst.range, BURST_SPREAD, SpringlikeLimbsQuirk.SpringPayloads.WavePayload.CANNON);
            level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, burst.origin.x, burst.origin.y, burst.origin.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            FlameCombat.sound(level, burst.origin, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.0F, 0.6F);
            FlameCombat.sound(level, burst.origin, SoundEvents.WIND_CHARGE_BURST.value(), 2.0F, 0.5F);
            FlameCombat.sound(level, burst.origin, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.2F);
        }

        double front = burst.range * Math.min(1.0D, (double) (burst.age - BURST_WINDUP + 1) / BURST_SPREAD);
        Vec3 end = burst.origin.add(burst.direction.scale(front));
        AABB area = new AABB(burst.origin, end).inflate(burst.range * 0.5D + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, other -> other != user && FlameCombat.canHit(user, other) && !burst.hit.contains(other.getId()))) {
            Vec3 relative = target.getBoundingBox().getCenter().subtract(burst.origin);
            double along = relative.dot(burst.direction);
            double half = target.getBbWidth() * 0.5D;
            double width = Math.max(2.5D, burst.range * (0.2D + 0.8D * Math.min(1.0D, Math.max(0.0D, along) / burst.range)));
            if (along < -half || along > front + half || Math.abs(relative.dot(burst.right)) > width * 0.5D + half
                    || Math.abs(relative.dot(burst.up)) > width * 0.3D + target.getBbHeight() * 0.5D) {
                continue;
            }
            burst.hit.add(target.getId());
            DamageSource source = ((TensuraDamageSource) ((Skill) burst.instance.getSkill()).createSource(burst.instance, user, TensuraDamageTypes.WIND_ELEMENTAL, BURST)).tensura$setElement(Element.WIND);
            target.invulnerableTime = 0;
            target.hurt(source, burst.damage);
            SkillHelper.knockBack(target, user, burst.instance, burst.direction, CONFIG.burstKnockback * Math.sqrt(getRangeMultiplier(user)), 0.0D, 0.5D);
            target.hurtMarked = true;
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.GUST, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        return burst.age >= BURST_WINDUP + BURST_SPREAD;
    }

    private static void blade(ServerLevel level, ManasSkillInstance instance, LivingEntity user) {
        if (EnergyHelper.isOutOfEnergy(user, instance, WIND_BLADE)) {
            return;
        }

        double rangeMultiplier = getRangeMultiplier(user);
        float speed = (float) CONFIG.bladeSpeed;
        WindBladeProjectile blade = new WindBladeProjectile(level, user);
        blade.setSpeed(speed);
        blade.setDamage((float) (CONFIG.bladeDamage * getDamageMultiplier(user)));
        blade.setKnockForce((float) (CONFIG.bladeKnockback * Math.sqrt(rangeMultiplier)));
        blade.setSize((float) (CONFIG.bladeSize * Math.sqrt(rangeMultiplier)));
        blade.setLife(Math.max(10, (int) Math.ceil(CONFIG.bladeRange * rangeMultiplier / Math.max(0.1F, speed))));
        blade.setPiercingEntity(true);
        blade.setSkill(user, instance, (TensuraSkill) instance.getSkill(), WIND_BLADE);
        blade.setNoGravity(true);
        blade.setPos(user.getEyePosition().add(0.0D, -0.25D, 0.0D).add(user.getLookAngle().normalize()));
        blade.shootFromRot(user.getLookAngle());

        level.addFreshEntity(blade);
        user.swing(InteractionHand.MAIN_HAND, true);
        Vec3 hand = FlameCombat.hand(user, 1.0F);

        level.sendParticles(ParticleTypes.GUST, hand.x, hand.y, hand.z, 2, 0.3D, 0.3D, 0.3D, 0.0D);
        FlameCombat.sound(level, hand, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
        FlameCombat.sound(level, hand, SoundEvents.BREEZE_SHOOT, 1.6F, 0.7F);

        instance.setCoolDown(CONFIG.bladeCooldown, WIND_BLADE);
        instance.addMasteryPoint(user);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!BURSTS.isEmpty()) {
            BURSTS.entrySet().removeIf(entry -> tickBurst(entry.getKey(), entry.getValue()));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BURSTS.clear();
    }

}

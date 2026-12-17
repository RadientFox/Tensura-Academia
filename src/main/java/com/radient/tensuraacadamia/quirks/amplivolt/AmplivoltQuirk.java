package com.radient.tensuraacadamia.quirks.amplivolt;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.shared.BeamGeometry;
import com.radient.tensuraacadamia.quirks.shared.CloseCombat;
import com.radient.tensuraacadamia.regestry.MHASounds;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class AmplivoltQuirk extends Skill {
    private static final int SHOCK = 0, VOLTAGE = 1, THUNDERNET = 2;
    private static final int MAX_MASTERY = 2500;
    public static final int MAX_STATIC = 1000;
    private static final int SHOCK_TICKS = 8, FIELD_TICKS = 300, NET_WINDUP = 10;
    private static final double SHOCK_RANGE = 16;
    static final double FIELD_HALF_WIDTH = 7.5, NET_LENGTH = 20, NET_HALF_WIDTH = 25;
    static final double NET_VERTICAL_FLARE = 3;
    private static final String STATIC = "AmplivoltStatic", ACTIVE = "tracadamia_amplivolt_active";
    private static final ResourceKey<DamageType> ELECTRIC = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "amplivolt"));
    private static final ResourceKey<DamageType> VOLTAGE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "amplivolt_voltage"));
    private static final Map<LivingEntity, Activity> ACTIVITIES = new WeakHashMap<>();

    private static final class Activity {
        private final ResourceKey<Level> dimension;
        private Vec3 lastPosition;
        private int shock, field, windup;

        private Activity(ServerLevel level, Vec3 position) {
            this.dimension = level.dimension();
            this.lastPosition = position;
        }

        private boolean casting() { return shock > 0 || field > 0 || windup > 0; }
    }

    public AmplivoltQuirk() { super(SkillType.UNIQUE); }
    @Override public int getMaxMastery() { return MAX_MASTERY; }
    @Override public double getDefaultAcquiringMagiculeCost() { return 0; }
    @Override public boolean checkAcquiringRequirement(Player player, double cost) { return false; }
    @Override public boolean canBeToggled(ManasSkillInstance skill, LivingEntity owner) { return true; }
    @Override public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "textures/skill/unique/amplivolt.png");
    }
    @Override public MutableComponent getSkillDescription() { return Component.translatable("tracadamia.skill.amplivolt.description"); }
    @Override public int getModes(ManasSkillInstance skill) {
        return skill.getMastery() >= MAX_MASTERY ? 3 : skill.getMastery() >= MAX_MASTERY * 0.5 ? 2 : 1;
    }
    @Override public String getModeId(ManasSkillInstance skill, int mode) {
        return switch (mode) {
            case VOLTAGE -> "amplivolt.voltage";
            case THUNDERNET -> "amplivolt.thundernet";
            default -> "amplivolt.shock";
        };
    }
    @Override public int nextMode(LivingEntity owner, ManasSkillInstance skill, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), getModes(skill));
    }

    public static double storedStatic(ManasSkillInstance skill) {
        return skill.getTag() == null ? 0 : Math.clamp(skill.getTag().getDouble(STATIC), 0, MAX_STATIC);
    }

    @Override
    public void onToggleOn(ManasSkillInstance skill, LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        if (!canUse(skill, owner)) {
            skill.setToggled(false);
            skill.markDirty();
            return;
        }
        activity(level, owner).lastPosition = owner.position();
        displayStatic(owner, skill);
    }

    @Override
    public void onToggleOff(ManasSkillInstance skill, LivingEntity owner) {
        if (owner.level() instanceof ServerLevel) {
            displayStatic(owner, skill);
            Activity activity = ACTIVITIES.get(owner);
            if (activity == null || !activity.casting()) clear(owner);
        }
    }

    @Override public void onForgetSkill(ManasSkillInstance skill, LivingEntity owner) {
        if (!owner.level().isClientSide) clear(owner);
    }

    @Override public void onRespawn(ManasSkillInstance skill, ServerPlayer owner, boolean conqueredEnd) {
        clear(owner);
        if (skill.isToggled()) onToggleOn(skill, owner);
    }

    @Override
    public void onPressed(ManasSkillInstance skill, LivingEntity owner, int key, int mode) {
        if (!(owner.level() instanceof ServerLevel level) || !canUse(skill, owner)
                || mode < 0 || mode >= getModes(skill)) return;
        Activity activity = ACTIVITIES.get(owner);
        if (activity != null && !activity.dimension.equals(level.dimension())) {
            clear(owner);
            activity = null;
        }
        if (activity != null && switch (mode) {
            case SHOCK -> activity.shock > 0 || activity.windup > 0;
            case VOLTAGE -> activity.field > 0;
            default -> activity.windup > 0 || activity.shock > 0;
        }) return;
        int cost = switch (mode) { case SHOCK -> 10; case VOLTAGE -> 5; default -> 200; };
        if (!spendStatic(skill, owner, cost)) return;
        activity = activity(level, owner);
        switch (mode) {
            case SHOCK -> {
                activity.shock = SHOCK_TICKS;
                owner.swing(InteractionHand.MAIN_HAND, true);
                sound(level, owner, 0.48F, 1.7F);
                skill.addMasteryPoint(owner);
            }
            case VOLTAGE -> {
                activity.field = FIELD_TICKS;
                sound(level, owner, 0.65F, 0.84F);
                skill.addMasteryPoint(owner);
            }
            case THUNDERNET -> {
                activity.windup = NET_WINDUP;
                AmplivoltVisualPayload.send(level, owner, AmplivoltVisualPayload.CHARGE, owner.position(), owner.getLookAngle());
                sound(level, owner, 0.83F, 0.72F);
            }
        }
        displayStatic(owner, skill);
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity owner) || !(owner.level() instanceof ServerLevel level)
                || !owner.getPersistentData().getBoolean(ACTIVE)) return;
        AmplivoltQuirk quirk = QuirkSkills.AMPLIVOLT.get();
        var skill = SkillAPI.getSkillsFrom(owner).getSkill(quirk).orElse(null);
        if (skill == null || !owner.isAlive()) {
            clear(owner);
            return;
        }
        quirk.tickActive(level, owner, skill);
    }

    private void tickActive(ServerLevel level, LivingEntity owner, ManasSkillInstance skill) {
        Activity activity = activity(level, owner);
        Vec3 movement = owner.position().subtract(activity.lastPosition);
        activity.lastPosition = owner.position();
        if (!canUse(skill, owner)) {
            activity.shock = activity.field = activity.windup = 0;
        } else {
            if (skill.isToggled()) chargeStatic(level, owner, skill, movement);
            if (activity.shock > 0) tickShock(level, owner, skill, activity.shock--);
            if (activity.field > 0) {
                int elapsed = FIELD_TICKS - activity.field;
                if (elapsed > 0 && elapsed % 20 == 0 && !spendStatic(skill, owner, 5)) activity.field = 0;
                else {
                    tickField(level, owner, skill, elapsed);
                    activity.field--;
                }
            }
            if (activity.windup > 0 && --activity.windup == 0) fireNet(level, owner, skill);
        }
        if (!skill.isToggled() && !activity.casting()) clear(owner);
    }

    private static Activity activity(ServerLevel level, LivingEntity owner) {
        owner.getPersistentData().putBoolean(ACTIVE, true);
        Activity activity = ACTIVITIES.get(owner);
        if (activity != null && activity.dimension.equals(level.dimension())) return activity;
        activity = new Activity(level, owner.position());
        ACTIVITIES.put(owner, activity);
        return activity;
    }

    private static void clear(LivingEntity owner) {
        ACTIVITIES.remove(owner);
        owner.getPersistentData().remove(ACTIVE);
    }

    private static boolean canUse(ManasSkillInstance skill, LivingEntity owner) {
        return owner.isAlive() && !owner.isSpectator() && skill.getMastery() >= 0
                && !owner.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.ANTI_SKILL));
    }

    private static void chargeStatic(ServerLevel level, LivingEntity owner, ManasSkillInstance skill, Vec3 step) {
        double previous = storedStatic(skill), distance = step.horizontalDistance();
        if (previous < MAX_STATIC && distance > 0.002 && step.lengthSqr() <= 9 && owner.onGround()
                && !owner.isPassenger() && !owner.isInLiquid() && !(owner instanceof Player player && player.getAbilities().flying)) {
            double charged = Math.min(MAX_STATIC, previous + distance);
            skill.getOrCreateTag().putDouble(STATIC, charged);
            if ((int) previous != (int) charged) skill.markDirty();
            if (owner.tickCount % 9 == 0) {
                AmplivoltVisualPayload.send(level, owner, AmplivoltVisualPayload.STEP, owner.position(), step.normalize());
            }
        }
        if (owner.tickCount % 15 == 0) displayStatic(owner, skill);
    }

    private static boolean spendStatic(ManasSkillInstance skill, LivingEntity owner, int cost) {
        double stored = storedStatic(skill);
        if (stored < cost) {
            if (owner instanceof Player player) player.displayClientMessage(
                    Component.translatable("tracadamia.skill.amplivolt.need_static", cost, (int) stored), true);
            return false;
        }
        skill.getOrCreateTag().putDouble(STATIC, stored - cost);
        skill.markDirty();
        return true;
    }

    private void tickShock(ServerLevel level, LivingEntity owner, ManasSkillInstance skill, int remaining) {
        Vec3 forward = owner.getLookAngle();
        double side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 eyes = owner.getEyePosition();
        Vec3 origin = eyes.add(BeamGeometry.perpendicular(forward).scale(side * owner.getBbWidth() * 0.59))
                .add(0, -owner.getBbHeight() * 0.19, 0);
        Vec3 end = eyes.add(forward.scale(SHOCK_RANGE));
        var hit = CloseCombat.rayTarget(level, owner, eyes, end, 0.11F);
        if (hit != null && hit.getEntity() instanceof LivingEntity target && CloseCombat.hasClearPath(level, owner, origin, hit.getLocation())) {
            target.hurt(createSource(skill, owner, ELECTRIC, SHOCK), 5);
            end = hit.getLocation();
        } else {
            end = CloseCombat.clip(level, owner, origin, hit == null ? CloseCombat.clip(level, owner, eyes, end) : hit.getLocation());
        }
        if (remaining % 2 == 0) AmplivoltVisualPayload.send(level, owner, AmplivoltVisualPayload.SHOCK, origin, end);
    }

    private void tickField(ServerLevel level, LivingEntity owner, ManasSkillInstance skill, int elapsed) {
        Vec3 center = owner.position();
        double floor = VoltageTerrain.underCaster(level, center);
        if (Double.isNaN(floor)) return;
        AABB field = new AABB(center.x - FIELD_HALF_WIDTH, floor - VoltageTerrain.STEP_DOWN, center.z - FIELD_HALF_WIDTH,
                center.x + FIELD_HALF_WIDTH, floor + VoltageTerrain.STEP_UP + VoltageTerrain.CONTACT_HEIGHT,
                center.z + FIELD_HALF_WIDTH);
        var damage = createSource(skill, owner, VOLTAGE_DAMAGE, VOLTAGE);
        var paralysis = TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, field,
                victim -> CloseCombat.canHit(level, owner, victim))) {
            double surface = VoltageTerrain.surface(level, target.getX(), target.getZ(), floor);
            double clearance = target.getY() - surface;
            if (!(clearance >= -0.06 && clearance <= VoltageTerrain.CONTACT_HEIGHT)) continue;
            target.hurt(damage, 3);
            var effect = target.getEffect(paralysis);
            if ((effect == null || effect.getDuration() <= 5)
                    && target.addEffect(new MobEffectInstance(paralysis, 12, 0, false, false, true), owner)) {
                // Briefly stop foot movement on contact and each paralysis refresh.
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 6, false, false, false), owner);
            }
        }
        if (elapsed % 6 == 0) AmplivoltVisualPayload.send(level, owner, AmplivoltVisualPayload.FIELD, center, Vec3.ZERO);
        if (elapsed % 30 == 0) sound(level, owner, 0.38F, 1.24F);
    }

    private void fireNet(ServerLevel level, LivingEntity owner, ManasSkillInstance skill) {
        Vec3 origin = owner.position().add(0, owner.getBbHeight() * 0.65, 0);
        Vec3 forward = owner.getLookAngle().normalize();
        Vec3 right = BeamGeometry.perpendicular(forward);
        Vec3 up = right.cross(forward);
        Vec3 end = origin.add(forward.scale(NET_LENGTH));
        AABB area = new AABB(origin, end).minmax(new AABB(end.add(right.scale(-NET_HALF_WIDTH)),
                end.add(right.scale(NET_HALF_WIDTH)))).inflate(4);
        var damage = createSource(skill, owner, ELECTRIC, THUNDERNET);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                victim -> CloseCombat.canHit(level, owner, victim))) {
            AABB box = target.getBoundingBox();
            Vec3 relative = box.getCenter().subtract(origin);
            double depth = relative.dot(forward);
            double radius = Math.max(box.getXsize(), box.getZsize()) * 0.5;
            double fraction = Math.clamp((depth + radius) / NET_LENGTH, 0, 1);
            if (depth >= -radius && depth <= NET_LENGTH + radius
                    && Math.abs(relative.dot(right)) <= 0.45 + NET_HALF_WIDTH * fraction + radius
                    && Math.abs(relative.dot(up)) <= 0.65 + NET_VERTICAL_FLARE * fraction + box.getYsize() * 0.5
                    && CloseCombat.hasClearPath(level, owner, origin, box.getCenter())) {
                target.hurt(damage, 40);
            }
        }
        AmplivoltVisualPayload.send(level, owner, AmplivoltVisualPayload.NET, origin, forward);
        owner.swing(InteractionHand.MAIN_HAND, true);
        sound(level, owner, 1.05F, 0.95F);
        level.playSound(null, owner.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.8F, 1.45F);
        skill.addMasteryPoint(owner);
    }

    private static void sound(ServerLevel level, LivingEntity owner, float volume, float pitch) {
        level.playSound(null, owner.blockPosition(), MHASounds.ELECTRIFICATION.get(), SoundSource.PLAYERS, volume, pitch);
    }

    private static void displayStatic(LivingEntity owner, ManasSkillInstance skill) {
        if (owner instanceof Player player) player.displayClientMessage(
                Component.translatable("tracadamia.skill.amplivolt.static", (int) storedStatic(skill), MAX_STATIC), true);
    }
}

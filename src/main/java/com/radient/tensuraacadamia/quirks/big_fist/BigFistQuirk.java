package com.radient.tensuraacadamia.quirks.big_fist;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.MultiArms;
import com.radient.tensuraacadamia.quirks.shared.CloseCombat;
import com.radient.tensuraacadamia.quirks.shared.QuirkCastCosts;
import com.radient.tensuraacadamia.regestry.MHAEffects;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class BigFistQuirk extends Skill {
    private static final int GRASP = 0, CATCH = 1, WIND = 2, HIDDEN = 3;
    private static final double AURA_PER_TICK = 10.0 / 20;
    private static final double DASH_RANGE = 15, DASH_STEP = 3;
    private static final String ACTIVE = "tracadamia_big_fist_active";
    private static final String HELD = "BigFistTarget", HOLD_END = "BigFistHoldUntil";
    private static final String DASH = "BigFistDashRemaining", DASH_X = "BigFistDashX", DASH_Z = "BigFistDashZ",
            DASH_WORLD = "BigFistDashWorld", DASH_END = "BigFistDashUntil";
    private static final String PUNCH_TARGET = "BigFistPunchTarget", PUNCH_AT = "BigFistPunchAt";
    private static final ResourceKey<DamageType> SQUEEZE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "big_fist_squeeze"));

    public BigFistQuirk() { super(SkillType.UNIQUE); }
    @Override public int getMaxMastery() { return 2500; }
    @Override public double getDefaultAcquiringMagiculeCost() { return 0; }
    @Override public boolean checkAcquiringRequirement(Player player, double cost) { return false; }
    @Override public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "textures/skill/unique/big_fist.png");
    }
    @Override public MutableComponent getSkillDescription() {
        return Component.translatable("tracadamia.skill.big_fist.description");
    }
    @Override public boolean canBeToggled(ManasSkillInstance skill, LivingEntity owner) { return true; }
    @Override public int getModes(ManasSkillInstance skill) { return 4; }
    @Override public String getModeId(ManasSkillInstance skill, int mode) {
        return switch (mode) {
            case CATCH -> "big_fist.catch";
            case WIND -> "big_fist.wind_pressure";
            case HIDDEN -> "big_fist.hidden_fist";
            default -> "big_fist.firm_grasp";
        };
    }
    @Override public int nextMode(LivingEntity owner, ManasSkillInstance skill, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), 4);
    }
    @Override public double getAuraCost(LivingEntity owner, ManasSkillInstance skill, int mode) {
        return switch (mode) {
            case GRASP -> skill.getTag() != null && skill.getTag().hasUUID(HELD) ? 30 : 0;
            case CATCH -> 100;
            case WIND -> 200;
            case HIDDEN -> 1000;
            default -> 0;
        };
    }

    @Override
    public void onToggleOn(ManasSkillInstance skill, LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        if (!owner.isAlive() || owner.isSpectator() || skill.getMastery() < 0 || !QuirkCastCosts.hasAura(owner, AURA_PER_TICK)) {
            skill.setToggled(false);
            skill.markDirty();
            return;
        }
        owner.removeEffect(MHAEffects.BIG_HAND);
        owner.addEffect(new MobEffectInstance(MHAEffects.BIG_HAND, -1, 0, false, false, false));
        owner.getPersistentData().putBoolean(ACTIVE, true);
        level.playSound(null, owner.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.9F, 0.74F);
    }

    @Override
    public void onToggleOff(ManasSkillInstance skill, LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel)) return;
        if (hasBigHands(owner)) owner.removeEffect(MHAEffects.BIG_HAND);
        release(skill, owner);
        stopTrackingIfIdle(skill, owner);
    }

    @Override
    public boolean canTick(ManasSkillInstance skill, LivingEntity owner) {
        return false;
    }

    @SubscribeEvent
    public static void tickHands(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity owner) || owner.level().isClientSide
                || !owner.getPersistentData().getBoolean(ACTIVE)) return;
        BigFistQuirk fist = QuirkSkills.BIG_FIST.get();
        var skill = SkillAPI.getSkillsFrom(owner).getSkill(fist).orElse(null);
        if (skill != null) {
            fist.onTick(skill, owner);
        } else {
            owner.getPersistentData().remove(ACTIVE);
            owner.removeEffect(MHAEffects.BIG_HAND);
        }
    }

    private static void stopTrackingIfIdle(ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        if (!skill.isToggled() && !tag.contains(DASH) && !tag.contains(PUNCH_TARGET)) {
            owner.getPersistentData().remove(ACTIVE);
        }
    }

    @Override
    public void onTick(ManasSkillInstance skill, LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        var tag = skill.getOrCreateTag();
        if (skill.isToggled()) {
            if (!owner.isAlive() || !hasBigHands(owner)
                    || TensuraStorages.getExistenceFrom(owner).getAura() < AURA_PER_TICK) {
                skill.setToggled(false);
                skill.markDirty();
                onToggleOff(skill, owner);
            } else {
                QuirkCastCosts.spendAura(owner, AURA_PER_TICK);
            }
        }

        if (tag.hasUUID(HELD)) {
            LivingEntity target = held(skill, owner);
            if (target == null || !skill.isToggled() || owner.isShiftKeyDown() || target.isShiftKeyDown()
                    || level.getGameTime() >= tag.getLong(HOLD_END) || !CloseCombat.canHit(level, owner, target)
                    || !canGrasp(skill, target)
                    || !positionHeld(level, owner, target)) {
                release(skill, owner);
            }
        }
        if (tag.contains(DASH)) tickDash(level, skill, owner);
        if (tag.hasUUID(PUNCH_TARGET) && level.getGameTime() >= tag.getLong(PUNCH_AT)) finishPunch(level, skill, owner);
        stopTrackingIfIdle(skill, owner);
    }

    @Override public void onForgetSkill(ManasSkillInstance skill, LivingEntity owner) {
        if (owner.level() instanceof ServerLevel) {
            onToggleOff(skill, owner);
            owner.removeEffect(MHAEffects.BIG_HAND);
            owner.getPersistentData().remove(ACTIVE);
            endDash(skill);
            clearPunch(skill);
        }
    }
    @Override public void onRespawn(ManasSkillInstance skill, net.minecraft.server.level.ServerPlayer owner, boolean conqueredEnd) {
        if (!conqueredEnd) {
            skill.setToggled(false);
            onForgetSkill(skill, owner);
            skill.markDirty();
        }
    }

    @Override
    public void onPressed(ManasSkillInstance skill, LivingEntity owner, int key, int mode) {
        if (!(owner.level() instanceof ServerLevel level) || !owner.isAlive() || owner.isSpectator()
                || skill.getMastery() < 0 || mode < 0 || mode >= getModes(skill) || skill.onCoolDown(mode)) return;
        if (mode != HIDDEN && (!skill.isToggled() || !hasBigHands(owner))) {
            message(owner, "tracadamia.skill.big_fist.need_hand");
            return;
        }
        switch (mode) {
            case GRASP -> grasp(level, skill, owner);
            case CATCH -> castCatch(level, skill, owner);
            case WIND -> wind(level, skill, owner);
            case HIDDEN -> startDash(level, skill, owner);
        }
    }

    private void grasp(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        LivingEntity target = held(skill, owner);
        if (owner.isShiftKeyDown()) {
            release(skill, owner);
            return;
        }
        if (target != null && level.getGameTime() < skill.getOrCreateTag().getLong(HOLD_END)
                && !target.isShiftKeyDown() && CloseCombat.canHit(level, owner, target) && canGrasp(skill, target)) {
            if (!QuirkCastCosts.hasAura(owner, 30)) return;
            QuirkCastCosts.spendAura(owner, 30);
            strike(skill, owner, target, 15, GRASP);
            return;
        }
        release(skill, owner);
        double reach = owner instanceof Player ? Math.max(3.5, owner.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)) : 3.5;
        Vec3 from = owner.getEyePosition();
        var hit = CloseCombat.rayTarget(level, owner, from, from.add(owner.getLookAngle().scale(reach)), 0.25F);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity victim)) return;
        if (!canGrasp(skill, victim)) {
            message(owner, "tracadamia.skill.big_fist.boss_grasp_mastery");
            return;
        }
        if (!positionHeld(level, owner, victim)) return;
        var tag = skill.getOrCreateTag();
        tag.putUUID(HELD, victim.getUUID());
        tag.putLong(HOLD_END, level.getGameTime() + 200);
        skill.markDirty();
        owner.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, owner.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1, 0.68F);
        skill.addMasteryPoint(owner);
    }

    private boolean canGrasp(ManasSkillInstance skill, LivingEntity target) {
        return MultiArms.canGrab(target) || skill.getMastery() > getMaxMastery() * 0.75;
    }

    private static boolean positionHeld(ServerLevel level, LivingEntity owner, LivingEntity target) {
        if (!MultiArms.canHold(owner, target)) return false;
        Vec3 hand = new Vec3(owner.getBbWidth() * (owner.getMainArm() == HumanoidArm.RIGHT ? 0.95 : -0.95),
                Math.max(0.08, owner.getBbHeight() * 0.60 - target.getBbHeight() * 0.42),
                Math.max(owner.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 0.18, 0.9));
        Vec3 point = MultiArms.getHoldPos(owner, hand, MultiArms.HOLD_BODY, 1.0F);
        if (!level.hasChunkAt(BlockPos.containing(point)) || !level.getWorldBorder().isWithinBounds(BlockPos.containing(point))
                || level.getBlockCollisions(target, target.getBoundingBox().move(point.subtract(target.position())).deflate(0.01))
                .iterator().hasNext()) return false;
        target.stopRiding();
        MultiArms.holdAt(owner, target, hand, MultiArms.HOLD_BODY, true);
        return true;
    }

    private void castCatch(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        LivingEntity target = held(skill, owner);
        if (target == null || owner.isShiftKeyDown() || target.isShiftKeyDown() || !CloseCombat.canHit(level, owner, target)
                || !canGrasp(skill, target)
                || level.getGameTime() >= skill.getOrCreateTag().getLong(HOLD_END)) {
            release(skill, owner);
            message(owner, "tracadamia.skill.big_fist.need_grasp");
            return;
        }
        if (!QuirkCastCosts.hasAura(owner, 100)) return;
        double max = skill.getMastery() >= getMaxMastery() ? 50 : 25;
        Vec3 eye = owner.getEyePosition();
        Vec3 aim = CloseCombat.clip(level, owner, eye, eye.add(owner.getLookAngle().scale(max)));
        Vec3 delta = aim.subtract(target.position());
        Vec3 flat = delta.multiply(1, 0, 1);
        Vec3 direction = flat.horizontalDistanceSqr() < 0.01 ? CloseCombat.forward(owner) : flat.normalize();
        double distance = Math.max(0.5, Math.min(max, flat.horizontalDistance()));
        // Solve the trajectory to the cursor, with a short arc to clear the caster's hand.
        double ticks = Math.max(8, Math.sqrt(distance / MultiArms.THROW_GRAVITY) * 1.65);
        double vertical = Mth.clamp(delta.y / ticks + MultiArms.THROW_GRAVITY * ticks / 2, 0.20, 2.6);
        release(skill, owner);
        QuirkCastCosts.spendAura(owner, 100);
        MultiArms.throwWithinRange(skill, owner, target, direction.scale(distance / ticks).add(0, vertical, 0),
                CATCH, Mth.ceil(ticks) + 22, distance);
        QuirkCastCosts.cooldown(skill, CATCH, 3, 4);
        owner.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, owner.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.7F);
        skill.addMasteryPoint(owner);
    }

    private void wind(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        if (!QuirkCastCosts.hasAura(owner, 200)) return;
        QuirkCastCosts.spendAura(owner, 200);
        Vec3 point = owner.position();
        AABB square = new AABB(point.add(-5, -2, -5), point.add(5, 3, 5));
        LivingEntity held = held(skill, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, square,
                victim -> victim != held && CloseCombat.canHit(level, owner, victim)
                        && CloseCombat.hasClearPath(level, owner, owner.getEyePosition(), victim.getBoundingBox().getCenter()))) {
            Vec3 away = target.position().subtract(point).multiply(1, 0, 1).normalize();
            if (away.lengthSqr() < 0.001) away = CloseCombat.forward(owner);
            CloseCombat.move(target, away.scale(1.25).add(0, 0.25, 0));
        }
        for (int i = 0; i < 20; i++) {
            double angle = Math.TAU * i / 20;
            Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 ring = point.add(direction.scale(4.6)).add(0, 0.95, 0);
            level.sendParticles(ParticleTypes.CLOUD, ring.x, ring.y, ring.z, 0, direction.x, 0.10, direction.z, 0.32);
        }
        level.playSound(null, owner.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1, 0.77F);
        owner.swing(InteractionHand.MAIN_HAND, true);
        skill.addMasteryPoint(owner);
    }

    private void startDash(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        if (tag.contains(DASH) || tag.contains(PUNCH_TARGET) || owner.isPassenger() || !QuirkCastCosts.hasAura(owner, 1000)) return;
        QuirkCastCosts.spendAura(owner, 1000);
        QuirkCastCosts.cooldown(skill, HIDDEN, 20, 4);
        Vec3 direction = CloseCombat.forward(owner);
        tag.putDouble(DASH, DASH_RANGE);
        tag.putDouble(DASH_X, direction.x);
        tag.putDouble(DASH_Z, direction.z);
        tag.putString(DASH_WORLD, level.dimension().location().toString());
        tag.putLong(DASH_END, level.getGameTime() + 7);
        owner.getPersistentData().putBoolean(ACTIVE, true);
        skill.markDirty();
        level.playSound(null, owner.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.9F, 1.12F);
        tickDash(level, skill, owner);
    }

    private void tickDash(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        if (!owner.isAlive() || owner.isPassenger() || level.getGameTime() > tag.getLong(DASH_END)
                || !tag.getString(DASH_WORLD).equals(level.dimension().location().toString())) {
            endDash(skill);
            return;
        }
        double desired = Math.min(DASH_STEP, tag.getDouble(DASH));
        Vec3 forward = new Vec3(tag.getDouble(DASH_X), 0, tag.getDouble(DASH_Z));
        Vec3 start = owner.position();
        if (!level.hasChunkAt(BlockPos.containing(start.add(forward.scale(desired))))
                || !level.getWorldBorder().isWithinBounds(BlockPos.containing(start.add(forward.scale(desired))))) {
            endDash(skill);
            return;
        }
        Vec3 step = Entity.collideBoundingBox(owner, forward.scale(desired), owner.getBoundingBox(), level, List.of());
        double traveled = Math.max(0, step.dot(forward));
        Vec3 from = start.add(0, owner.getBbHeight() * 0.64, 0);
        var hit = CloseCombat.rayTarget(level, owner, from, from.add(forward.scale(traveled + 0.75)), 0.55F);
        Vec3 destination = start.add(step);
        if (hit != null) {
            double approach = Mth.clamp(hit.getLocation().subtract(from).dot(forward) - 0.65, 0, traveled);
            destination = start.add(step.scale(traveled > 0 ? approach / traveled : 0));
        }
        if (destination.distanceToSqr(start) > 0.0001) {
            owner.teleportTo(destination.x, destination.y, destination.z);
            owner.setDeltaMovement(Vec3.ZERO);
            Vec3 trail = start.lerp(destination, 0.35).add(0, 0.18, 0);
            level.sendParticles(ParticleTypes.CLOUD, trail.x, trail.y, trail.z, 4, 0.4, 0.10, 0.4, 0.03);
        }
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            if (!hasBigHands(owner)) owner.addEffect(new MobEffectInstance(MHAEffects.BIG_HAND, 10, 1, false, false, false));
            endDash(skill);
            tag.putUUID(PUNCH_TARGET, target.getUUID());
            tag.putLong(PUNCH_AT, level.getGameTime() + 2);
            skill.markDirty();
        } else if (traveled < desired - 0.01 || tag.getDouble(DASH) <= traveled + 0.01) {
            endDash(skill);
        } else {
            tag.putDouble(DASH, tag.getDouble(DASH) - traveled);
            skill.markDirty();
        }
    }

    private void finishPunch(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        Entity target = level.getEntity(tag.getUUID(PUNCH_TARGET));
        clearPunch(skill);
        if (!(target instanceof LivingEntity victim) || !owner.isAlive() || owner.isSpectator()
                || !CloseCombat.canHit(level, owner, victim)) return;
        Vec3 chest = owner.position().add(0, owner.getBbHeight() * 0.64, 0);
        if (victim.getBoundingBox().distanceToSqr(chest) <= 2.75 * 2.75
                && CloseCombat.hasClearPath(level, owner, chest, victim.getBoundingBox().getCenter())) {
            strike(skill, owner, victim, (float) (15 * MultiArms.getArmDamage(owner, ItemStack.EMPTY)), HIDDEN);
        }
    }

    private void strike(ManasSkillInstance skill, LivingEntity owner, LivingEntity target, float damage, int mode) {
        owner.swing(InteractionHand.MAIN_HAND, true);
        if (target.hurt(createSource(skill, owner, mode == GRASP ? SQUEEZE : DamageTypes.MOB_ATTACK, mode), damage)) {
            owner.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 1.3F, mode == HIDDEN ? 0.58F : 0.88F);
            skill.addMasteryPoint(owner);
        }
    }

    private static void clearPunch(ManasSkillInstance skill) {
        var tag = skill.getOrCreateTag();
        if (!tag.contains(PUNCH_TARGET)) return;
        tag.remove(PUNCH_TARGET);
        tag.remove(PUNCH_AT);
        skill.markDirty();
    }

    private static void endDash(ManasSkillInstance skill) {
        var tag = skill.getOrCreateTag();
        if (!tag.contains(DASH)) return;
        tag.remove(DASH);
        tag.remove(DASH_X);
        tag.remove(DASH_Z);
        tag.remove(DASH_WORLD);
        tag.remove(DASH_END);
        skill.markDirty();
    }

    private static LivingEntity held(ManasSkillInstance skill, LivingEntity owner) {
        return MultiArms.getHeldTarget(skill, owner, HELD);
    }

    private static void release(ManasSkillInstance skill, LivingEntity owner) {
        MultiArms.clearHeld(skill, owner, HELD);
        var tag = skill.getOrCreateTag();
        if (!tag.contains(HOLD_END)) return;
        tag.remove(HOLD_END);
        skill.markDirty();
    }

    public static boolean hasBigHands(LivingEntity owner) {
        var effect = owner.getEffect(MHAEffects.BIG_HAND);
        return effect != null && effect.getAmplifier() == 0;
    }

    @SubscribeEvent
    public static void onFistHit(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (event.getEntity().level() instanceof ServerLevel && source.getEntity() instanceof LivingEntity owner
                && owner == source.getDirectEntity() && owner.getMainHandItem().isEmpty() && hasBigHands(owner)
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                && (!(source instanceof TensuraDamageSource typed) || typed.tensura$getAbilityInstance() == null
                    && typed.tensura$getSkillType() == null && typed.tensura$getMagicType() == null)) {
            event.setAmount(event.getAmount() * 5);
        }
    }

    private static void message(LivingEntity owner, String key) {
        if (owner instanceof Player player) player.displayClientMessage(Component.translatable(key), true);
    }
}

package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.entity.DecayCrumbleEntity;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DecayQuirk extends Skill {
    private static final ResourceLocation DECAY =
            ResourceLocation.fromNamespaceAndPath("tracadamia", "decay");
    private static final ResourceLocation DECAY_HP =
            ResourceLocation.fromNamespaceAndPath("tracadamia", "decay_hp");

    private static final double DEGRADATION_BONUS = 5.0D;
    private static final double DECAY_DAMAGE_PERCENT = 0.25D;
    private static final long DECAY_DURATION_TICKS = 20L * 120;
    private static final int PETRIFY_TICKS = DecayCrumbleEntity.STATUE_TICKS;
    private static final String TAG_ERODE = "ErodeActivated";
    private static final ResourceLocation DECAY_SHP =
            ResourceLocation.fromNamespaceAndPath("tracadamia", "decay_shp");

    private static final Map<UUID, Long> DECAY_EXPIRY = new HashMap<>();
    private static final Map<UUID, Petrified> PETRIFIED = new HashMap<>();
    private static final Set<UUID> FINISHING = new HashSet<>();
    private static final Map<UUID, Long> FORCE_REMOVE = new HashMap<>();

    private record Petrified(UUID killer, long endTick) {}

    public DecayQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    private static boolean isBareHanded(LivingEntity entity) {
        return entity.getMainHandItem().isEmpty();
    }

    @Override
    public int getMaxMastery() {
        return 2500;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity owner) {
        return true;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return true;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        AttributeInstance degrade = entity.getAttribute(TensuraAttributes.RESISTANCE_DEGRADATION);
        if (degrade != null) {
            degrade.addOrReplacePermanentModifier(
                    new AttributeModifier(DECAY, DEGRADATION_BONUS, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        AttributeInstance degrade = entity.getAttribute(TensuraAttributes.RESISTANCE_DEGRADATION);
        if (degrade != null) {
            degrade.removeModifier(DECAY);
        }
    }

    @Override
    public boolean onDamageEntity(ManasSkillInstance instance, LivingEntity attacker, LivingEntity target,
                                  DamageSource source, Changeable<Float> amount) {
        if (!this.isInSlot(attacker, instance)) return true;
        if (!isBareHanded(attacker)) return true;
        if (FINISHING.contains(target.getUUID())) return true;
        if (FORCE_REMOVE.containsKey(target.getUUID())) return true;

        if (target.level() instanceof ServerLevel level) {
            tryPetrify(level, attacker, target, amount);
        }

        if (!instance.isToggled()) return true;
        if (!instance.isMastered(attacker)) return true;

        AttributeInstance barrier = target.getAttribute(TensuraAttributes.MULTILAYER_BARRIER);
        if (barrier != null && !barrier.getModifiers().isEmpty()) {
            barrier.removeModifiers();
            target.level().playSound(null, target.blockPosition(),
                    TensuraSoundEvents.BARRIER_BREAK.get(), TensuraSkill.ABILITY_SOUND, 1.0F, 1.0F);
        }
        return true;
    }

    private void tryPetrify(ServerLevel level, LivingEntity attacker, LivingEntity target, Changeable<Float> amount) {
        if (target.getHealth() <= 0.0F || target.isDeadOrDying()) return;
        if (FORCE_REMOVE.containsKey(target.getUUID())) return;

        AttributeInstance hp = target.getAttribute(Attributes.MAX_HEALTH);
        if (hp == null || hp.getModifier(DECAY_HP) == null) return;

        if (PETRIFIED.containsKey(target.getUUID())) {
            amount.set(0.0F);
            return;
        }

        if (amount.get() < target.getHealth() + target.getAbsorptionAmount()) return;

        amount.set(0.0F);
        PETRIFIED.put(target.getUUID(), new Petrified(attacker.getUUID(), level.getGameTime() + PETRIFY_TICKS));

        if (target instanceof Mob mob) {
            mob.setNoAi(true);
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PETRIFY_TICKS + 5, 255, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, PETRIFY_TICKS + 5, 128, false, false, false));

        DecayCrumbleEntity.spawnFor(level, target);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    private void tickPetrified(ServerLevel level, LivingEntity owner, ManasSkillInstance instance) {
        if (PETRIFIED.isEmpty()) return;

        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Petrified>> it = PETRIFIED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Petrified> entry = it.next();
            if (!entry.getValue().killer().equals(owner.getUUID())) continue;

            Entity found = level.getEntity(entry.getKey());
            if (!(found instanceof LivingEntity victim) || victim.isRemoved()) {
                it.remove();
                continue;
            }

            if (now >= entry.getValue().endTick()) {
                it.remove();
                crumble(level, victim, owner, instance);
            }
        }
    }

    private void crumble(ServerLevel level, LivingEntity victim, LivingEntity killer, ManasSkillInstance instance) {
        double x = victim.getX();
        double y = victim.getY() + victim.getBbHeight() * 0.5D;
        double z = victim.getZ();

        level.playSound(null, x, y, z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, x, y, z, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);

        victim.setInvisible(true);

        FINISHING.add(victim.getUUID());
        FORCE_REMOVE.put(victim.getUUID(), level.getGameTime() + 10L);
        try {
            victim.invulnerableTime = 0;
            DamageSource damageSource = this.createSource(instance, killer, DamageTypes.MOB_ATTACK, 0);
            victim.hurt(damageSource, Float.MAX_VALUE);
            if (!victim.isRemoved()) {
                victim.setHealth(0.0F);
                victim.die(damageSource);
            }
        } finally {
            FINISHING.remove(victim.getUUID());
        }
    }

    private void tickForceRemove(ServerLevel level) {
        if (FORCE_REMOVE.isEmpty()) return;

        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = FORCE_REMOVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            Entity found = level.getEntity(entry.getKey());
            if (found == null || found.isRemoved() || found instanceof Player) {
                it.remove();
                continue;
            }
            if (now >= entry.getValue()) {
                found.remove(Entity.RemovalReason.KILLED);
                it.remove();
            }
        }
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (mode != 0) return;
        if (entity.level().isClientSide()) return;

        CompoundTag tag = instance.getOrCreateTag();
        boolean activated = tag.getBoolean(TAG_ERODE);
        tag.putBoolean(TAG_ERODE, !activated);
        instance.markDirty();

        entity.swing(InteractionHand.MAIN_HAND, true);
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                activated ? TensuraSoundEvents.BUFF_DEACTIVATE.get() : TensuraSoundEvents.BUFF_ACTIVATE.get(),
                TensuraSkill.ABILITY_SOUND, 1.0F, 1.0F);
    }

    @Override
    public boolean onTouchEntity(ManasSkillInstance instance, LivingEntity entity, LivingEntity target,
                                 DamageSource source, Changeable<Float> amount) {
        if (!this.isInSlot(entity, instance)) return true;
        if (!isBareHanded(entity)) return true;

        CompoundTag tag = instance.getOrCreateTag();
        if (!tag.getBoolean(TAG_ERODE)) return true;
        if (instance.onCoolDown(0)) return true;

        AttributeInstance health = target.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return true;

        double reduction = amount.get() * DECAY_DAMAGE_PERCENT;

        AttributeModifier existing = health.getModifier(DECAY_HP);
        if (existing != null) {
            reduction += -existing.amount();
            health.removeModifier(DECAY_HP);
        }

        double base = health.getBaseValue();
        reduction = Math.min(reduction, Math.max(0.0D, base - 1.0D));

        if (reduction > 0.0D) {
            health.addTransientModifier(
                    new AttributeModifier(DECAY_HP, -reduction, AttributeModifier.Operation.ADD_VALUE));
            DECAY_EXPIRY.put(target.getUUID(), target.level().getGameTime() + DECAY_DURATION_TICKS);
        }

        if (!instance.isMastered(entity)) {
            tag.putBoolean(TAG_ERODE, false);
        }

        instance.addMasteryPoint(entity);
        instance.setCoolDown(1, 0);
        instance.markDirty();
        entity.level().playSound(null, target.blockPosition(),
                TensuraSoundEvents.DEBUFF_ACTIVATE.get(), TensuraSkill.ABILITY_SOUND, 0.5F, 1.0F);
        return true;
    }

    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;

        tickPetrified(level, entity, instance);
        tickForceRemove(level);

        if (entity.tickCount % 20 != 0) return;
        if (DECAY_EXPIRY.isEmpty()) return;

        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = DECAY_EXPIRY.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            if (now < e.getValue()) continue;

            Entity found = level.getEntity(e.getKey());
            if (found instanceof LivingEntity living) {
                AttributeInstance hp = living.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) hp.removeModifier(DECAY_HP);
                AttributeInstance shp = shpAttribute(living);
                if (shp != null) shp.removeModifier(DECAY_SHP);
            }
            it.remove();
        }
    }

    private static AttributeInstance shpAttribute(LivingEntity entity) {
        return entity.getAttribute(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
    }


    private static void applyShpDecay(LivingEntity target, double reduction) {
        AttributeInstance shp = shpAttribute(target);
        if (shp == null) return;

        AttributeModifier existing = shp.getModifier(DECAY_SHP);
        if (existing != null) {
            reduction += -existing.amount();
            shp.removeModifier(DECAY_SHP);
        }

        reduction = Math.min(reduction, Math.max(0.0D, shp.getBaseValue() - 1.0D));
        if (reduction > 0.0D) {
            shp.addTransientModifier(
                    new AttributeModifier(DECAY_SHP, -reduction, AttributeModifier.Operation.ADD_VALUE));
        }
    }


    @Override
    public int getModes(ManasSkillInstance instance) {
        return 2;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case 0 -> "decay.erode";
            case 1 -> "decay.ground_decay";
            default -> super.getModeId(instance, mode);
        };
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        if (reverse) {
            return mode == 0 ? 1 : mode - 1;
        }
        return mode == 1 ? 0 : mode + 1;
    }
}
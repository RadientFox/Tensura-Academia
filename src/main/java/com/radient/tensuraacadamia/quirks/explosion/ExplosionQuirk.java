package com.radient.tensuraacadamia.quirks.explosion;

import com.radient.tensuraacadamia.quirks.smokescreen.SmokescreenQuirk;

import com.radient.tensuraacadamia.quirks.all_for_one.AllForOneTheme;
import com.radient.tensuraacadamia.quirks.all_for_one.ButterflyEffectTheme;
import com.radient.tensuraacadamia.quirks.shared.vfx.ExplosionVfxPayload;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.skill.ResistanceSkills;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import com.radient.tensuraacadamia.regestry.MHAGameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public final class ExplosionQuirk extends Skill {
    private static final int MAX_MASTERY = 8_000;
    private static final int HOWITZER_DURATION = 300;
    private static final double MELEE_EXPLOSION_RADIUS = 2.5D;
    private static final double PULT_MAX_LAUNCH_DISTANCE = 150.0D;
    private static final double PULT_LAUNCH_SPEED = 7.5D;
    private static final String SCATTERSHOT = "explosion_scattershot";
    private static final String CLUSTER_ENABLED = "explosion_cluster";
    private static final String AIR_TICKS = "explosion_air_ticks";
    private static final String COOLDOWN_SECONDS_MIGRATED = "explosion_cooldown_seconds_migrated";
    private static final int FINAL_BOSS_COOLDOWN_TICKS = 300 * 20;
    private static final int FINAL_BOSS_WINDUP = 60;
    private static final int FINAL_BOSS_LIFT_TICKS = 10;
    private static final double FINAL_BOSS_LIFT = 3.0D;
    private static final double FINAL_BOSS_GAP_START = 4.0D;
    private static final double FINAL_BOSS_GAP_END = 1.5D;
    private static final int CLUSTER_PULSES = 3;
    private static final int CLUSTER_CHAIN_BLASTS = 6;
    private static final float CLUSTER_WAVE_DAMAGE = 80.0F;
    private static final float LAND_MINE_DAMAGE = 50.0F;
    private static final int WIDE_EXPLOSION_MASTERY = 65;
    private static final int WIDE_EXPLOSION_CHARGE_TICKS = 16;
    private static final double WIDE_EXPLOSION_RANGE = 28.0D;
    private static final double WIDE_EXPLOSION_RANGE_CLUSTER = 44.0D;
    private static final double WIDE_EXPLOSION_HALF_ANGLE = Math.toRadians(55.0D);
    private static final double WIDE_EXPLOSION_BLAST_SPACING = 9.0D;
    private static final int WIDE_EXPLOSION_MAX_ACROSS = 2;
    private static final int WIDE_EXPLOSION_CLUSTER_WAVES = 3;
    private static final int WIDE_EXPLOSION_CLUSTER_BOMBS = 4;
    private static final float WIDE_EXPLOSION_CLUSTER_BOMB_DAMAGE = 500.0F;
    private static final float WIDE_EXPLOSION_DAMAGE = 1_500.0F;
    private static final float WIDE_EXPLOSION_DAMAGE_CLUSTER = 2_500.0F;
    private static final ExplosionDamageCalculator BLOCKS_ONLY = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return 0.0F;
        }
    };
    private static final int PULT_CLUSTER_FOLLOWUPS = 3;
    private static final float PULT_CLUSTER_DAMAGE = 60.0F;
    private static final Map<UUID, Rush> RUSHES = new HashMap<>();
    private static final Map<UUID, PultLaunch> PULT_LAUNCHES = new HashMap<>();
    private static final Map<UUID, Howitzer> HOWITZERS = new HashMap<>();
    private static final Map<UUID, Long> SPEED_READY_AT = new HashMap<>();
    private static final Map<UUID, Long> FINAL_BOSS_COOLDOWN = new HashMap<>();
    private static final List<ClusterBurst> CLUSTER_BURSTS = new ArrayList<>();
    private static final List<ScheduledExplosion> SCHEDULED_EXPLOSIONS = new ArrayList<>();
    private static final List<Delayed> DELAYED = new ArrayList<>();

    private record Delayed(LivingEntity owner, long at, Runnable action) {}

    private static final class ClusterBurst {
        final LivingEntity owner;
        final Vec3 center;
        final float damage;
        int delay = 2;
        int remaining = 2;

        ClusterBurst(LivingEntity owner, Vec3 center, float damage) {
            this.owner = owner;
            this.center = center;
            this.damage = damage;
        }
    }
    
    private static final class ScheduledExplosion {
        final ServerPlayer attacker;
        final LivingEntity target;
        final Vec3 targetPos;
        int remainingTicks = FINAL_BOSS_WINDUP; // 3 second windup
        final Vec3 attackerStart;
        final Vec3 targetStart;
        final Vec3 targetHover;
        final Vec3 approach;
        final boolean attackerHadNoGravity;
        final boolean targetHadNoGravity;

        ScheduledExplosion(ServerPlayer attacker, LivingEntity target, Vec3 targetPos) {
            this.attacker = attacker;
            this.target = target;
            this.attackerStart = attacker.position();
            this.targetStart = target.position();
            this.targetHover = targetPos.add(0.0D, FINAL_BOSS_LIFT, 0.0D);
            Vec3 toTarget = new Vec3(targetPos.x - attacker.getX(), 0.0D, targetPos.z - attacker.getZ());
            this.approach = toTarget.lengthSqr() < 1.0E-4D ? horizontalDirection(attacker) : toTarget.normalize();
            this.targetPos = targetHover;
            this.attackerHadNoGravity = attacker.isNoGravity();
            this.targetHadNoGravity = target.isNoGravity();
        }

        Vec3 attackerHover(double progress) {
            double gap = FINAL_BOSS_GAP_START + (FINAL_BOSS_GAP_END - FINAL_BOSS_GAP_START) * progress;
            return targetHover.subtract(approach.scale(gap));
        }

        void release() {
            attacker.setNoGravity(attackerHadNoGravity);
            target.setNoGravity(targetHadNoGravity);
        }
    }

    private record Rush(LivingEntity owner, Vec3 origin, Vec3 direction, int ticks,
                        double maxDistance, boolean pult, double speed, boolean cluster) {
        Rush nextTick() { return new Rush(owner, origin, direction, ticks + 1, maxDistance, pult, speed, cluster); }
        boolean finished() {
            return ticks >= 20 || owner.position().distanceToSqr(origin) >= maxDistance * maxDistance;
        }
    }

    private static final class PultLaunch {
        private final LivingEntity target;
        private final Vec3 origin;
        private final Vec3 direction;
        private final long expiresAt;

        private PultLaunch(LivingEntity target, Vec3 origin, Vec3 direction, long expiresAt) {
            this.target = target;
            this.origin = origin;
            this.direction = direction;
            this.expiresAt = expiresAt;
        }
    }

    private static final class Howitzer {
        final ServerPlayer owner;
        final double initialPower;
        final boolean cluster;
        int ticks;

        Howitzer(ServerPlayer owner, double initialPower, boolean cluster) {
            this.owner = owner;
            this.initialPower = initialPower;
            this.cluster = cluster;
        }

        double power() {
            return Math.clamp(Math.max(initialPower, ticks / (double) HOWITZER_DURATION), 0.0D, 1.0D);
        }

        double flightRamp() {
            double progress = Math.clamp(ticks / (double) HOWITZER_DURATION, 0.0D, 1.0D);
            return progress * progress;
        }
    }

    public ExplosionQuirk() {
        super(SkillType.UNIQUE);
    }

    @Override
    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/explosion.png");
    }

    @Override
    public int getMaxMastery() {
        return MAX_MASTERY;
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return 500_000.0D;
    }

    @Override
    public boolean checkAcquiringRequirement(Player player, double cost) {
        return false;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return true;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.explosion.attacks_on"), true);
        }
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return true;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (entity.level().isClientSide) return;
        ensureCooldownSlots(instance, getModes(instance));
        var tag = instance.getOrCreateTag();
        int ticks = entity.onGround() || entity.isInWaterOrBubble() ? 0
                : Math.min(12_000, tag.getInt(AIR_TICKS) + 1);
        tag.putInt(AIR_TICKS, ticks);
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        int mastery = percent(instance);
        if (mastery >= 90) return 8;
        if (mastery >= 75) return 7;
        if (mastery >= WIDE_EXPLOSION_MASTERY) return 6;
        if (mastery >= 50) return 5;
        if (mastery >= 40) return 4;
        if (mastery >= 25) return 3;
        if (mastery >= 10) return 2;
        return 1;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), getModes(instance));
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case 0 -> "explosion.explosive_speed";
            case 1 -> "explosion.stun_grenade";
            case 2 -> percent(instance) >= 50 && instance.getOrCreateTag().getBoolean(SCATTERSHOT)
                    ? "explosion.scattershot" : "explosion.ap_shot";
            case 3 -> "explosion.explode_a_pult";
            case 4 -> "explosion.land_mine_blast";
            case 5 -> "explosion.wide_explosion";
            case 6 -> "explosion.howitzer_impact";
            case 7 -> "explosion.cluster";
            default -> super.getModeId(instance, mode);
        };
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        boolean cluster = cluster(instance);
        return switch (mode) {
            case 0 -> cluster ? 30.0D : 20.0D;
            case 1 -> cluster ? 800.0D : 500.0D;
            case 2 -> cluster ? 3_000.0D : 2_000.0D;
            case 3 -> cluster ? 4_500.0D : 3_000.0D;
            case 4 -> cluster ? 7_500.0D : 5_000.0D;
            case 5 -> cluster ? 60_000.0D : 30_000.0D;
            case 6 -> cluster && instance.isMastered(entity) ? 100_000.0D : 50_000.0D;
            default -> 0.0D;
        };
    }

    @Override
    public boolean onBeingDamaged(ManasSkillInstance instance, LivingEntity owner, DamageSource source, float amount) {
        return resist(owner, (skill, passive) -> skill.onBeingDamaged(passive, owner, source, amount));
    }

    @Override
    public boolean onTakenDamage(ManasSkillInstance instance, LivingEntity owner, DamageSource source,
                                 Changeable<Float> amount) {
        return resist(owner, (skill, passive) -> skill.onTakenDamage(passive, owner, source, amount));
    }

    @Override
    public boolean onEffectAdded(ManasSkillInstance instance, LivingEntity owner, Entity source,
                                 Changeable<MobEffectInstance> effect) {
        return resist(owner, (skill, passive) -> skill.onEffectAdded(passive, owner, source, effect));
    }

    @Override
    public boolean onDamageEntity(ManasSkillInstance instance, LivingEntity owner, LivingEntity target,
                                  DamageSource source, Changeable<Float> amount) {
        if (owner.level().isClientSide || source.getDirectEntity() != owner) return true;
        
        if (!instance.isToggled() || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(TensuraDamageTypes.HEAT_WAVE)) return true;
        
        float bonus = percent(instance);
        if (bonus <= 0) return true;
        boolean cluster = cluster(instance);
        float perBurst = cluster ? bonus * 0.5F : bonus;
        ServerLevel level = (ServerLevel) owner.level();
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        meleeExplosion(level, owner, center, perBurst, cluster);
        if (cluster) {
            CLUSTER_BURSTS.add(new ClusterBurst(owner, center, perBurst));
        }
        instance.addMasteryPoint(owner);
        return true;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity instanceof ServerPlayer player)) return;
        int modes = getModes(instance);
        ensureCooldownSlots(instance, modes);
        if (mode < 0 || mode >= modes) return;
        var tag = instance.getOrCreateTag();
        if (mode == 2 && player.isCrouching() && percent(instance) >= 50) {
            boolean scatter = !tag.getBoolean(SCATTERSHOT);
            tag.putBoolean(SCATTERSHOT, scatter);
            instance.markDirty();
            player.displayClientMessage(Component.translatable(scatter
                    ? "tracadamia.skill.explosion.scattershot_selected"
                    : "tracadamia.skill.explosion.ap_shot_selected"), true);
            return;
        }
        if (mode == 7) {
            boolean enabled = !tag.getBoolean(CLUSTER_ENABLED);
            tag.putBoolean(CLUSTER_ENABLED, enabled);
            instance.markDirty();
            player.displayClientMessage(Component.translatable(enabled
                    ? "tracadamia.skill.explosion.cluster_on"
                    : "tracadamia.skill.explosion.cluster_off"), true);
            return;
        }
        if (mode == 0 && player.serverLevel().getGameTime()
                < SPEED_READY_AT.getOrDefault(player.getUUID(), 0L)) return;
        double auraCost = getAuraCost(player, instance, mode);
        if (instance.onCoolDown(mode) || !payAura(player, auraCost)) return;

        boolean used = switch (mode) {
            case 0 -> explosiveSpeed(instance, player);
            case 1 -> stunGrenade(instance, player);
            case 2 -> apShot(instance, player);
            case 3 -> explodeAPult(instance, player);
            case 4 -> landMine(instance, player);
            case 5 -> wideExplosion(instance, player);
            case 6 -> howitzer(instance, player);
            default -> false;
        };
        if (used) instance.addMasteryPoint(player);
        else refundAura(player, auraCost);
    }

    private static boolean explosiveSpeed(ManasSkillInstance instance, ServerPlayer player) {
        boolean cluster = cluster(instance);
        ServerLevel level = player.serverLevel();
        java.util.UUID playerId = player.getUUID();
        Vec3 playerPosition = player.position();
        Vec3 direction = player.getLookAngle().normalize();
        RUSHES.put(playerId, new Rush(player, playerPosition, direction, 0,
                cluster ? 20.0D : 5.0D, false, cluster ? 5.0D : 1.5D, cluster));
        Vec3 exhaust = playerPosition.add(0.0D, player.getBbHeight() * 0.45D, 0.0D)
                .subtract(direction.scale(0.8D));
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.THRUST, variant(cluster), exhaust,
                direction.scale(-1.0D), cluster ? 1.8D : 1.0D);
        playExplosionSound(level, exhaust, 1.1D);
        boolean mastered = percent(instance) >= 100;
        if (cluster && !mastered) {
            instance.setCoolDown(1, 0);
            SPEED_READY_AT.remove(playerId);
        } else if (!cluster && mastered) {
            instance.setCoolDown(0, 0);
            SPEED_READY_AT.remove(playerId);
        } else {
            instance.setCoolDown(0, 0);
            SPEED_READY_AT.put(playerId, level.getGameTime() + 10L);
        }
        return true;
    }
    
    private static boolean isAFOUserWithTheme(LivingEntity entity) {
        if (!AllForOneTheme.isPlaying(entity.getUUID())) return false;
        
        var instance = SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.ALL_FOR_ONE.get().getRegistryName());
        return instance.isPresent() && instance.get().isToggled();
    }
    
    private static boolean triggerFinalBossAttack(ServerPlayer player, LivingEntity afoTarget) {
        long now = player.serverLevel().getGameTime();
        if (FINAL_BOSS_COOLDOWN.getOrDefault(player.getUUID(), 0L) > now) {
            player.displayClientMessage(Component.literal("Final Boss on cooldown: " + 
                    ((FINAL_BOSS_COOLDOWN.get(player.getUUID()) - now) / 20) + " seconds"), true);
            return false;
        }
        
        Vec3 targetPos = afoTarget.position();
        
        // swap afo theme for butterfly effect for a minute
        AllForOneTheme.silence(afoTarget, ButterflyEffectTheme.DURATION_TICKS);
        ButterflyEffectTheme.play(player);
        
        // freeze both players until impact
        afoTarget.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS), FINAL_BOSS_WINDUP, 2));
        player.setDeltaMovement(Vec3.ZERO);
        afoTarget.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        afoTarget.hurtMarked = true;
        
        // explode after the windup
        SCHEDULED_EXPLOSIONS.add(new ScheduledExplosion(player, afoTarget, targetPos));
        
        FINAL_BOSS_COOLDOWN.put(player.getUUID(), now + FINAL_BOSS_COOLDOWN_TICKS);
        return true;
    }

    private static void hover(LivingEntity entity, Vec3 goal) {
        entity.setNoGravity(true);
        entity.setDeltaMovement(goal.subtract(entity.position()).scale(0.5D));
        entity.hurtMarked = true;
        entity.resetFallDistance();
    }

    private static void finalBossWindup(ServerLevel level, ScheduledExplosion scheduled, int elapsed, double progress) {
        ServerPlayer attacker = scheduled.attacker;
        if (elapsed == FINAL_BOSS_LIFT_TICKS) {
            ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, ExplosionVfxPayload.CLUSTER,
                    scheduled.targetHover.subtract(0.0D, FINAL_BOSS_LIFT, 0.0D), Vec3.ZERO, 3.0D);
            playExplosionSound(level, attacker.position(), 4.0D);
        }
        if (elapsed % 2 == 0) {
            Vec3 hands = attacker.position().add(0.0D, attacker.getBbHeight() * 0.55D, 0.0D)
                    .add(scheduled.approach.scale(0.6D));
            ExplosionVfxPayload.send(level, ExplosionVfxPayload.THRUST, ExplosionVfxPayload.CLUSTER, hands,
                    scheduled.approach.scale(-1.0D), 0.4D + progress * 0.9D);
        }
        if (elapsed % 4 == 0) {
            ExplosionVfxPayload.send(level, attacker, ExplosionVfxPayload.SPIRAL, ExplosionVfxPayload.CLUSTER,
                    attacker.position(), scheduled.approach.scale(-1.0D), progress);
        }
        if (elapsed % 10 == 0) {
            float pitch = 0.5F + (float) progress * 0.4F;
            level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.WARDEN_HEARTBEAT,
                    SoundSource.PLAYERS, 1.6F, pitch);
            level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.FIRECHARGE_USE,
                    SoundSource.PLAYERS, 0.6F, 0.5F + (float) progress * 0.3F);
        }
    }

    private static boolean stunGrenade(ManasSkillInstance instance, ServerPlayer player) {
        boolean mastered = instance.isMastered(player);
        if (!cluster(instance)) {
            stunPulse(player, mastered, 1.0F, false, 0.0D);
        } else {
            for (int pulse = 0; pulse < CLUSTER_PULSES; pulse++) {
                double push = pulse * 1.5D;
                later(player, pulse * 4, () -> stunPulse(player, mastered, 0.75F, true, push));
            }
        }
        instance.setCoolDown(3, 1);
        return true;
    }

    private static void stunPulse(ServerPlayer player, boolean mastered, float damageScale, boolean cluster, double push) {
        ServerLevel level = player.serverLevel();
        Vec3 forward = horizontalDirection(player);
        Vec3 base = player.position().add(forward.scale(push));
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        AABB search = new AABB(base, base).inflate(6.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive())) {
            AABB bounds = target.getBoundingBox();
            if (!intersectsForwardBox(bounds, base, forward, right, 0.0D, 5.0D, 2.5D, 0.0D, 5.0D)) continue;
            boolean direct = intersectsForwardBox(bounds, base, forward, right,
                    0.0D, 1.0D, 0.5D, 0.0D, 1.0D);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            target.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS),
                    60, direct ? 2 : 1));
            hit(level, player, target, (direct ? 40.0F : 20.0F) * (mastered ? 3.0F : 1.0F) * damageScale);
        }
        stunGrenadeVisual(level, base, forward, right, cluster);
    }

    private static boolean apShot(ManasSkillInstance instance, ServerPlayer player) {
        boolean scatter = percent(instance) >= 50 && instance.getOrCreateTag().getBoolean(SCATTERSHOT);
        if (scatter) return scatterShot(instance, player);

        ServerLevel level = player.serverLevel();
        boolean cluster = cluster(instance);
        Vec3 origin = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        double range = 20.0D;
        double halfWidth = 0.8D;
        Vec3 end = origin.add(forward.scale(range));
        float damage = instance.isMastered(player) ? 300.0F : 150.0F;
        AABB search = player.getBoundingBox().expandTowards(forward.scale(range)).inflate(halfWidth);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive())) {
            if (target.getBoundingBox().inflate(halfWidth).clip(origin, end).isPresent()) {
                hit(level, player, target, damage);
            }
        }
        Vec3 muzzle = origin.add(forward.scale(0.6D)).add(0.0D, -0.25D, 0.0D);
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.BEAM, variant(cluster), muzzle, forward,
                muzzle.distanceTo(end));
        playExplosionSound(level, origin.add(forward.scale(Math.min(3.0D, range))), 3.0D);
        playExplosionSound(level, end, 1.6D);
        breakBlocks(level, player, end, 2.5D);
        if (cluster) {
            for (int i = 1; i <= CLUSTER_CHAIN_BLASTS; i++) {
                Vec3 point = origin.add(forward.scale(range * i / CLUSTER_CHAIN_BLASTS));
                later(player, i * 2, () -> clusterBlast(player, point, 2.0D, damage * 0.3F));
            }
        }
        instance.setCoolDown(5, 2);
        return true;
    }

    private static void clusterBlast(LivingEntity owner, Vec3 center, double radius, float damage) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        double radiusSquared = radius * radius;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                target -> target != owner && target.isAlive()
                        && target.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSquared)) {
            hit(level, owner, target, damage);
        }
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, ExplosionVfxPayload.CLUSTER, center, Vec3.ZERO, radius);
        playExplosionSound(level, center, radius);
        breakBlocks(level, owner, center, radius * 0.8D);
    }

    private static boolean scatterShot(ManasSkillInstance instance, ServerPlayer player) {
        float damage = instance.isMastered(player) ? 200.0F : 100.0F;
        if (!cluster(instance)) {
            scatterVolley(player, damage, false);
        } else {
            for (int volley = 0; volley < CLUSTER_PULSES; volley++) {
                later(player, volley * 4, () -> scatterVolley(player, damage * 0.9F, true));
            }
        }
        instance.setCoolDown(5, 2);
        return true;
    }

    private static void scatterVolley(ServerPlayer player, float damage, boolean cluster) {
        ServerLevel level = player.serverLevel();
        Vec3 base = player.position();
        Vec3 forward = horizontalDirection(player);
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        AABB search = player.getBoundingBox().expandTowards(forward.scale(5.0D)).inflate(1.5D, 1.0D, 1.5D);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive())) {
            if (intersectsForwardBox(target.getBoundingBox(), base, forward, right,
                    0.0D, 5.0D, 1.5D, 0.0D, 3.0D)) {
                hit(level, player, target, damage);
            }
        }

        Vec3 muzzle = base.add(forward.scale(0.5D)).add(0.0D, 1.0D, 0.0D);
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.THRUST, variant(cluster), muzzle, forward, 3.2D);
        Vec3 center = base.add(forward.scale(2.5D)).add(0.0D, 1.0D, 0.0D);
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, variant(cluster), center, forward, 1.5D);
        playExplosionSound(level, center, 1.5D);
        breakBlocks(level, player, center, 1.5D);
    }

    private static boolean explodeAPult(ManasSkillInstance instance, ServerPlayer player) {
        boolean cluster = cluster(instance);
        Vec3 direction = player.getLookAngle().normalize();
        double speed = cluster ? 2.2D : 1.5D;
        player.setDeltaMovement(direction.scale(speed));
        player.hurtMarked = true;
        player.resetFallDistance();
        RUSHES.put(player.getUUID(), new Rush(player, player.position(), direction, 0, cluster ? 8.0D : 5.0D,
                true, speed, cluster));
        instance.setCoolDown(10, 3);
        orangeExplosion(player.serverLevel(), player, player.position().subtract(direction), cluster ? 1.8D : 1.2D, false);
        return true;
    }

    private static boolean landMine(ManasSkillInstance instance, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        boolean cluster = cluster(instance);
        landMineWave(player, center, 5.0D, cluster ? CLUSTER_WAVE_DAMAGE : LAND_MINE_DAMAGE, cluster);
        if (cluster) {
            for (int wave = 1; wave < CLUSTER_PULSES; wave++) {
                double radius = 5.0D + wave * 3.0D;
                later(player, wave * 6, () -> landMineWave(player, center, radius, CLUSTER_WAVE_DAMAGE, true));
            }
        }
        SmokescreenQuirk.disableInArea(level, center, 5.0D, 100);
        instance.setCoolDown(20, 4);
        return true;
    }

    private static void landMineWave(ServerPlayer player, Vec3 center, double radius, float damage, boolean cluster) {
        ServerLevel level = player.serverLevel();
        AABB area = new AABB(center.x - radius, center.y, center.z - radius,
                center.x + radius, center.y + 1.0D, center.z + radius);
        for (Entity target : level.getEntities(player, area,
                target -> target.isAlive() && (target instanceof LivingEntity || target instanceof Projectile))) {
            Vec3 movement = target.getDeltaMovement();
            target.setDeltaMovement(movement.x * 0.35D, target instanceof Projectile ? 2.0D : (cluster ? 1.2D : 1.5D),
                    movement.z * 0.35D);
            target.hurtMarked = true;
            if (damage > 0 && target instanceof LivingEntity living) hit(level, player, living, damage);
        }
        groundExplosionField(level, player, center, radius, cluster);
    }

    private static boolean wideExplosion(ManasSkillInstance instance, ServerPlayer player) {
        boolean cluster = cluster(instance);
        double range = cluster ? WIDE_EXPLOSION_RANGE_CLUSTER : WIDE_EXPLOSION_RANGE;
        float damage = cluster ? WIDE_EXPLOSION_DAMAGE_CLUSTER : WIDE_EXPLOSION_DAMAGE;
        for (int tick = 0; tick < WIDE_EXPLOSION_CHARGE_TICKS; tick += 2) {
            double charge = tick / (double) WIDE_EXPLOSION_CHARGE_TICKS;
            later(player, tick, () -> wideExplosionCharge(player, charge));
        }
        later(player, WIDE_EXPLOSION_CHARGE_TICKS, () -> wideExplosionDetonate(player, range, damage, cluster));
        instance.setCoolDown(cluster ? 150 : 90, 5);
        return true;
    }

    private static Vec3 wideExplosionHands(ServerPlayer player) {
        return player.getEyePosition().add(0.0D, -0.4D, 0.0D).add(player.getLookAngle().normalize().scale(0.7D));
    }

    private static void wideExplosionCharge(ServerPlayer player, double charge) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 side = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 hands = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D).add(look.scale(0.3D));
        for (int hand = -1; hand <= 1; hand += 2) {
            Vec3 palm = hands.add(side.scale(0.45D * hand));
            level.sendParticles(ParticleTypes.SMALL_FLAME, palm.x, palm.y, palm.z, 1 + (int) (charge * 3.0D),
                    0.06D, 0.06D, 0.06D, 0.01D);
            level.sendParticles(ParticleTypes.SMOKE, palm.x, palm.y, palm.z, 1, 0.05D, 0.05D, 0.05D, 0.005D);
        }
        level.playSound(null, hands.x, hands.y, hands.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS,
                0.15F + (float) charge * 0.2F, 1.2F + (float) charge * 0.6F);
    }

    private static boolean inWideCone(Vec3 origin, Vec3 forward, double range, double cosLimit, LivingEntity target) {
        Vec3 offset = target.getBoundingBox().getCenter().subtract(origin);
        double distance = offset.length();
        if (distance > range + target.getBbWidth()) return false;
        return distance <= 1.5D || offset.normalize().dot(forward) >= cosLimit;
    }

    private static void wideExplosionDetonate(ServerPlayer player, double range, float damage, boolean cluster) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = wideExplosionHands(player);
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 flat = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        Vec3 side = flat.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : flat.normalize();
        Vec3 up = side.cross(forward).normalize();
        double cosLimit = Math.cos(WIDE_EXPLOSION_HALF_ANGLE);
        double spread = Math.tan(WIDE_EXPLOSION_HALF_ANGLE);
        AABB search = new AABB(origin, origin.add(forward.scale(range))).inflate(range * spread + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive())) {
            if (!inWideCone(origin, forward, range, cosLimit, target)) continue;
            double distance = target.getBoundingBox().getCenter().distanceTo(origin);
            hit(level, player, target, damage);
            double falloff = 1.0D - Math.min(1.0D, distance / range);
            Vec3 push = forward.scale(1.8D + falloff * 2.5D);
            target.setDeltaMovement(push.x, Math.max(push.y, 0.0D) + 0.5D + falloff * 0.8D, push.z);
            target.hurtMarked = true;
        }
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.THRUST, variant(cluster), origin, forward, 6.0D);
        int rows = (int) Math.ceil(range / WIDE_EXPLOSION_BLAST_SPACING);
        for (int row = 1; row <= rows; row++) {
            double along = range * row / rows;
            double halfWidth = along * spread;
            int across = Math.min(WIDE_EXPLOSION_MAX_ACROSS, (int) Math.round(halfWidth / WIDE_EXPLOSION_BLAST_SPACING));
            double size = Math.min(10.0D, 3.0D + along * 0.2D);
            int delay = Math.max(1, row);
            for (int column = -across; column <= across; column++) {
                double lateral = across == 0 ? 0.0D : halfWidth * column / across;
                double lift = level.random.nextDouble() * 2.0D - 1.0D;
                Vec3 point = origin.add(forward.scale(along)).add(side.scale(lateral)).add(up.scale(lift));
                boolean core = column == 0 || Math.abs(column) == across;
                double blastSize = column == 0 ? size : Math.min(12.0D, size * 1.25D);
                int look = column == 0 ? variant(cluster) : ExplosionVfxPayload.NORMAL;
                later(player, delay, () -> {
                    ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, look, point, forward, blastSize);
                    if (core) breakBlocks(level, player, point, size);
                });
            }
            if (row % 2 == 1) later(player, delay, () -> playExplosionSound(level, origin.add(forward.scale(along)),
                    Math.min(12.0D, along * 0.5D)));
        }
        playExplosionSound(level, origin.add(forward.scale(range * 0.5D)), range);
        if (cluster) {
            for (int wave = 1; wave <= WIDE_EXPLOSION_CLUSTER_WAVES; wave++) {
                later(player, rows + wave * 6, () -> wideClusterWave(player, origin, forward, side, up, range,
                        spread));
            }
        }
    }

    private static void wideClusterWave(ServerPlayer player, Vec3 origin, Vec3 forward, Vec3 side, Vec3 up,
                                        double range, double spread) {
        for (int bomb = 0; bomb < WIDE_EXPLOSION_CLUSTER_BOMBS; bomb++) {
            double along = range * (0.2D + player.getRandom().nextDouble() * 0.8D);
            double lateral = (player.getRandom().nextDouble() * 2.0D - 1.0D) * along * spread;
            double lift = player.getRandom().nextDouble() * 3.0D - 1.0D;
            Vec3 point = origin.add(forward.scale(along)).add(side.scale(lateral)).add(up.scale(lift));
            later(player, player.getRandom().nextInt(4), () -> clusterBlast(player, point, 5.0D,
                    WIDE_EXPLOSION_CLUSTER_BOMB_DAMAGE));
        }
    }

    private static void breakBlocks(ServerLevel level, LivingEntity owner, Vec3 center, double radius) {
        if (!level.getGameRules().getBoolean(MHAGameRules.EXPLOSION_BREAKS_BLOCKS)) return;
        float power = (float) Math.min(16.0D, radius * 0.8D);
        if (power < 0.5F) return;
        level.explode(owner, null, BLOCKS_ONLY, center.x, center.y, center.z, power, false,
                Level.ExplosionInteraction.TNT, ParticleTypes.SMOKE, ParticleTypes.SMOKE,
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EMPTY));
    }

    private static void later(LivingEntity owner, int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
            return;
        }
        DELAYED.add(new Delayed(owner, owner.level().getGameTime() + ticks, action));
    }

    private static void runDelayed() {
        if (DELAYED.isEmpty()) return;
        List<Delayed> due = new ArrayList<>();
        Iterator<Delayed> iterator = DELAYED.iterator();
        while (iterator.hasNext()) {
            Delayed delayed = iterator.next();
            if (!delayed.owner().isAlive() || delayed.owner().isRemoved()) {
                iterator.remove();
            } else if (delayed.owner().level().getGameTime() >= delayed.at()) {
                due.add(delayed);
                iterator.remove();
            }
        }
        due.forEach(delayed -> delayed.action().run());
    }

    private static boolean howitzer(ManasSkillInstance instance, ServerPlayer player) {
        boolean cluster = cluster(instance) && instance.isMastered(player);
        double height = heightAboveGround(player, cluster ? 110 : 40);
        double required = cluster ? 100.0D : 30.0D;
        if (height < required) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.explosion.too_low", (int) required), true);
            return false;
        }
        int airTicks = instance.getOrCreateTag().getInt(AIR_TICKS);
        double heightScale = Math.clamp((height - required) / (cluster ? 50.0D : 70.0D), 0.0D, 1.0D);
        double timeScale = Math.clamp(airTicks / 200.0D, 0.0D, 1.0D);
        double power = Math.max(heightScale, timeScale);
        HOWITZERS.put(player.getUUID(), new Howitzer(player, power, cluster));
        player.startAutoSpinAttack(HOWITZER_DURATION, 0.0F, ItemStack.EMPTY);
        instance.setCoolDown(cluster ? 240 : 120, 6);
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        runDelayed();
        // tick pending final boss explosions
        Iterator<ScheduledExplosion> explosionIterator = SCHEDULED_EXPLOSIONS.iterator();
        while (explosionIterator.hasNext()) {
            ScheduledExplosion scheduled = explosionIterator.next();
            
            if (!scheduled.attacker.isAlive() || !scheduled.target.isAlive() 
                    || !(scheduled.attacker.level() instanceof ServerLevel level)) {
                scheduled.release();
                explosionIterator.remove();
                continue;
            }
            
            if (scheduled.remainingTicks > 0) {
                scheduled.remainingTicks--;
                int elapsed = FINAL_BOSS_WINDUP - scheduled.remainingTicks;
                double lift = 1.0D - Math.pow(1.0D - Math.min(1.0D, elapsed / (double) FINAL_BOSS_LIFT_TICKS), 3);
                double progress = elapsed / (double) FINAL_BOSS_WINDUP;
                hover(scheduled.attacker, scheduled.attackerStart.lerp(scheduled.attackerHover(progress), lift));
                hover(scheduled.target, scheduled.targetStart.lerp(scheduled.targetHover, lift));
                finalBossWindup(level, scheduled, elapsed, progress);
                // countdown vfx
                if (scheduled.remainingTicks % 20 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, 
                            scheduled.target.getX(), scheduled.target.getY() + 0.5, scheduled.target.getZ(),
                            1, 0.5, 0.5, 0.5, 0.02);
                }
                continue;
            }
            
            // release both players on impact
            scheduled.release();
            scheduled.attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            scheduled.target.removeEffect(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS));
            scheduled.target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));

            // direct hit
            hit(level, scheduled.attacker, scheduled.target, 1000.0F);
            
            // splash behind the target
            Vec3 behindDirection = scheduled.target.getLookAngle().scale(-1.0D);
            Vec3 areaCenter = scheduled.target.position().add(behindDirection.scale(15.0D));
            double radius = 15.0D;
            
            for (LivingEntity affected : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(areaCenter, areaCenter).inflate(radius), target -> target != scheduled.target && target.isAlive())) {
                hit(level, scheduled.attacker, affected, 50.0F);
                Vec3 away = affected.position().subtract(areaCenter).normalize();
                affected.setDeltaMovement(away.x * 3.0, 2.0, away.z * 3.0);
                affected.hurtMarked = true;
            }
            
            impactExplosionField(level, scheduled.attacker, scheduled.targetPos, 15.0D, true);
            ExplosionVfxPayload.send(level, ExplosionVfxPayload.FLASHBANG, ExplosionVfxPayload.CLUSTER,
                    scheduled.targetPos.add(0.0D, 1.0D, 0.0D), Vec3.ZERO, 8.0D);
            
            scheduled.attacker.displayClientMessage(Component.literal("I'M THE FINAL BOSS!!"), true);
            explosionIterator.remove();
        }
        
        Iterator<ClusterBurst> clusterIterator = CLUSTER_BURSTS.iterator();
        while (clusterIterator.hasNext()) {
            ClusterBurst burst = clusterIterator.next();
            if (!burst.owner.isAlive() || !(burst.owner.level() instanceof ServerLevel level)) {
                clusterIterator.remove();
                continue;
            }
            if (--burst.delay > 0) continue;
            meleeExplosion(level, burst.owner, burst.center, burst.damage, true);
            if (--burst.remaining == 0) clusterIterator.remove();
            else burst.delay = 2;
        }

        Iterator<Map.Entry<UUID, Rush>> rushIterator = RUSHES.entrySet().iterator();
        while (rushIterator.hasNext()) {
            Map.Entry<UUID, Rush> entry = rushIterator.next();
            Rush rush = entry.getValue();
            if (!rush.owner.isAlive() || !(rush.owner.level() instanceof ServerLevel level) || rush.finished()) {
                rushIterator.remove();
                continue;
            }
            
            // trigger final boss when passing an afo user during cluster speed
            if (rush.cluster && rush.ticks > 0) {
                var instance = SkillAPI.getSkillsFrom(rush.owner).getSkill(QuirkSkills.EXPLOSION.get().getRegistryName());
                if (instance.isPresent()) {
                    AABB sweptPath = rush.owner.getBoundingBox().expandTowards(rush.direction.scale(rush.speed())).inflate(3.0D);
                    boolean finalBossTriggered = false;
                    for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class,
                            sweptPath, target -> target != rush.owner && target.isAlive())) {
                        if (rush.owner instanceof ServerPlayer player && isAFOUserWithTheme(nearby)) {
                            if (triggerFinalBossAttack(player, nearby)) {
                                rushIterator.remove();
                                finalBossTriggered = true;
                                break;
                            }
                        }
                    }
                    if (finalBossTriggered) continue;
                }
            }
            
            rush.owner.setDeltaMovement(rush.direction.scale(rush.speed()));
            rush.owner.hurtMarked = true;
            rush.owner.resetFallDistance();
            if (rush.ticks % 2 == 0) {
                Vec3 trail = rush.owner.position().add(0.0D, rush.owner.getBbHeight() * 0.45D, 0.0D)
                        .subtract(rush.direction.scale(0.8D));
                ExplosionVfxPayload.send(level, ExplosionVfxPayload.THRUST, variant(rush.cluster()), trail,
                        rush.direction.scale(-1.0D), rush.cluster() ? 1.0D : 0.6D);
            }
            if (!rush.pult()) {
                entry.setValue(rush.nextTick());
                continue;
            }
            LivingEntity nearest = nearestLiving(level, rush.owner, rush.owner.getBoundingBox().inflate(1.5));
            if (nearest != null) {
                hit(level, rush.owner, nearest, 5.0F);
                Vec3 launch = rush.direction.add(0.0, 0.5, 0.0).normalize()
                        .scale(rush.cluster() ? PULT_LAUNCH_SPEED * 1.3D : PULT_LAUNCH_SPEED);
                nearest.setDeltaMovement(launch);
                nearest.hurtMarked = true;
                PULT_LAUNCHES.put(nearest.getUUID(), new PultLaunch(nearest, nearest.position(), launch.normalize(),
                        level.getGameTime() + 100L));
                orangeExplosion(level, rush.owner, nearest.position(), rush.cluster() ? 3.0D : 2.0D, false);
                if (rush.cluster()) {
                    LivingEntity owner = rush.owner();
                    LivingEntity launched = nearest;
                    for (int i = 1; i <= PULT_CLUSTER_FOLLOWUPS; i++) {
                        later(owner, i * 5, () -> {
                            if (launched.isAlive()) clusterBlast(owner, launched.getBoundingBox().getCenter(), 2.0D,
                                    PULT_CLUSTER_DAMAGE);
                        });
                    }
                }
                rushIterator.remove();
            } else {
                entry.setValue(rush.nextTick());
            }
        }

        // cap knockback so motion modifiers cant carry the target too far
        Iterator<PultLaunch> pultIterator = PULT_LAUNCHES.values().iterator();
        while (pultIterator.hasNext()) {
            PultLaunch launch = pultIterator.next();
            if (!launch.target.isAlive() || launch.target.isRemoved()
                    || !(launch.target.level() instanceof ServerLevel level)
                    || level.getGameTime() >= launch.expiresAt) {
                pultIterator.remove();
                continue;
            }
            if (launch.target.position().distanceToSqr(launch.origin) >= PULT_MAX_LAUNCH_DISTANCE * PULT_MAX_LAUNCH_DISTANCE) {
                Vec3 cappedPosition = launch.origin.add(launch.direction.scale(PULT_MAX_LAUNCH_DISTANCE));
                launch.target.setPos(cappedPosition.x, cappedPosition.y, cappedPosition.z);
                launch.target.setDeltaMovement(Vec3.ZERO);
                launch.target.hurtMarked = true;
                pultIterator.remove();
            } else if (launch.target.onGround() || launch.target.horizontalCollision
                    || launch.target.getDeltaMovement().dot(launch.direction) <= 0.1D) {
                pultIterator.remove();
            }
        }

        Iterator<Howitzer> howitzerIterator = HOWITZERS.values().iterator();
        while (howitzerIterator.hasNext()) {
            Howitzer attack = howitzerIterator.next();
            if (!attack.owner.isAlive() || attack.owner.isRemoved()
                    || !(attack.owner.level() instanceof ServerLevel level)) {
                howitzerIterator.remove();
                continue;
            }
            attack.ticks++;
            if (attack.ticks < HOWITZER_DURATION && !attack.owner.onGround() && !attack.owner.horizontalCollision) {
                if (!attack.owner.isAutoSpinAttack()) {
                    attack.owner.startAutoSpinAttack(HOWITZER_DURATION - attack.ticks, 0.0F, ItemStack.EMPTY);
                }
                Vec3 look = attack.owner.getLookAngle().normalize();
                double flightRamp = attack.flightRamp();
                double speed = (attack.cluster ? 0.55D : 0.4D)
                        + flightRamp * (attack.cluster ? 5.0D : 3.85D);
                Vec3 desired = look.scale(speed);
                desired = new Vec3(desired.x, Math.min(-0.08D, desired.y - 0.06D), desired.z);
                double steering = 0.22D + flightRamp * 0.38D;
                Vec3 motion = attack.owner.getDeltaMovement().scale(1.0D - steering).add(desired.scale(steering));
                attack.owner.setDeltaMovement(motion);
                attack.owner.hurtMarked = true;
                attack.owner.resetFallDistance();
                howitzerTrail(level, attack.owner, look, attack.ticks, flightRamp, attack.cluster);
                continue;
            }
            double power = attack.power();
            double size = attack.cluster ? 20.0 + 30.0 * power : 10.0 + 20.0 * power;
            float damage = (float) (attack.cluster ? 500.0 + 4_500.0 * power : 300.0 + 2_700.0 * power);
            Vec3 center = attack.owner.position();
            double radius = size / 2.0;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(radius), target -> target != attack.owner && target.isAlive())) {
                hit(level, attack.owner, target, damage);
                Vec3 away = target.position().subtract(center).normalize();
                target.setDeltaMovement(away.x * 2.0, 2.5, away.z * 2.0);
                target.hurtMarked = true;
            }
            if (attack.owner.isAutoSpinAttack()) {
                attack.owner.startAutoSpinAttack(1, 0.0F, ItemStack.EMPTY);
            }
            impactExplosionField(level, attack.owner, center, radius, attack.cluster);
            howitzerIterator.remove();
        }
    }

    private static int percent(ManasSkillInstance instance) {
        return Math.clamp((int) Math.floor(instance.getMastery() / 80.0D), 0, 100);
    }

    private static void ensureCooldownSlots(ManasSkillInstance instance, int required) {
        List<Integer> current = instance.getCooldownList();
        var tag = instance.getOrCreateTag();
        if (current.size() >= required && tag.getBoolean(COOLDOWN_SECONDS_MIGRATED)) return;
        List<Integer> expanded = new ArrayList<>(current);
        boolean changed = false;
        while (expanded.size() < required) expanded.add(0);
        if (expanded.size() != current.size()) changed = true;

        if (!tag.getBoolean(COOLDOWN_SECONDS_MIGRATED)) {
            int[] maximumSeconds = {1, 3, 5, 10, 20,
                    cluster(instance) && percent(instance) >= 100 ? 240 : 120, 0};
            for (int mode = 0; mode < expanded.size() && mode < maximumSeconds.length; mode++) {
                if (expanded.get(mode) > maximumSeconds[mode]) {
                    expanded.set(mode, maximumSeconds[mode]);
                    changed = true;
                }
            }
            tag.putBoolean(COOLDOWN_SECONDS_MIGRATED, true);
            changed = true;
        }
        if (changed) {
            instance.setCoolDownList(expanded);
            instance.markDirty();
        }
    }

    private static boolean cluster(ManasSkillInstance instance) {
        return percent(instance) >= 90 && instance.getOrCreateTag().getBoolean(CLUSTER_ENABLED);
    }

    private static ManasSkillInstance passiveInstance(ResistSkill skill) {
        ManasSkillInstance passive = new TensuraSkillInstance(skill);
        passive.setMastery(0);
        passive.setToggled(true);
        return passive;
    }

    private static boolean alreadyResistant(LivingEntity owner, ResistSkill skill) {
        return SkillUtils.isSkillToggled(owner, skill);
    }

    private static boolean resist(LivingEntity owner,
                                  java.util.function.BiFunction<ResistSkill, ManasSkillInstance, Boolean> call) {
        ResistSkill heatNull = ResistanceSkills.HEAT_NULLIFICATION.get();
        ResistSkill flame = ResistanceSkills.FLAME_ATTACK_RESISTANCE.get();
        if (!alreadyResistant(owner, heatNull) && !call.apply(heatNull, passiveInstance(heatNull))) return false;
        if (!alreadyResistant(owner, flame) && !call.apply(flame, passiveInstance(flame))) return false;
        return true;
    }

    private static boolean payAura(LivingEntity entity, double cost) {
        var existence = TensuraStorages.getExistenceFrom(entity);
        if (existence.getAura() < cost) {
            if (entity instanceof Player player)
                player.displayClientMessage(Component.translatable("tracadamia.skill.explosion.not_enough_aura", (long) cost), true);
            return false;
        }
        existence.setAura(existence.getAura() - cost);
        existence.markDirty();
        return true;
    }

    private static void refundAura(LivingEntity entity, double cost) {
        var existence = TensuraStorages.getExistenceFrom(entity);
        existence.setAura(existence.getAura() + cost);
        existence.markDirty();
    }

    private static DamageSource explosionSource(ServerLevel level, LivingEntity owner) {
        DamageSource source = level.damageSources().source(DamageTypes.EXPLOSION, owner);
        TensuraDamageSource tensuraSource = (TensuraDamageSource) source;
        tensuraSource.tensura$setSkillType(SkillType.UNIQUE);
        tensuraSource.tensura$setResistanceBypassLevel(1.0F);
        return source;
    }

    private static DamageSource heatSource(ServerLevel level, LivingEntity owner) {
        DamageSource source = level.damageSources().source(TensuraDamageTypes.HEAT_WAVE, owner);
        TensuraDamageSource tensuraSource = (TensuraDamageSource) source;
        tensuraSource.tensura$setSkillType(SkillType.UNIQUE);
        tensuraSource.tensura$setElement(Element.FLAME);
        return source;
    }

    // closest valid target without building a stream every tick
    private static LivingEntity nearestLiving(ServerLevel level, LivingEntity owner, AABB bounds) {
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds,
                candidate -> candidate != owner && candidate.isAlive())) {
            double distance = target.distanceToSqr(owner);
            if (distance < nearestDistance) {
                nearest = target;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static void hit(ServerLevel level, LivingEntity owner, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        target.hurt(explosionSource(level, owner), damage);
    }

    private static void heatHit(ServerLevel level, LivingEntity owner, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        target.hurt(heatSource(level, owner), damage);
    }

    private static void meleeExplosion(ServerLevel level, LivingEntity owner, Vec3 center,
                                       float damage, boolean cluster) {
        double radiusSquared = MELEE_EXPLOSION_RADIUS * MELEE_EXPLOSION_RADIUS;
        AABB area = new AABB(center, center).inflate(MELEE_EXPLOSION_RADIUS);
        for (LivingEntity affected : level.getEntitiesOfClass(LivingEntity.class, area,
                affected -> affected != owner && affected.isAlive()
                        && affected.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSquared)) {
            heatHit(level, owner, affected, damage);
        }
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, variant(cluster), center, Vec3.ZERO,
                MELEE_EXPLOSION_RADIUS * 0.8D);
        playExplosionSound(level, center, MELEE_EXPLOSION_RADIUS);
        breakBlocks(level, owner, center, MELEE_EXPLOSION_RADIUS * 0.6D);
    }

    private static Vec3 horizontalDirection(LivingEntity entity) {
        Vec3 look = entity.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 1.0E-5D) {
            double yaw = Math.toRadians(entity.getYRot());
            horizontal = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        }
        return horizontal.normalize();
    }

    private static boolean intersectsForwardBox(AABB bounds, Vec3 base, Vec3 forward, Vec3 right,
                                                double minimumDepth, double maximumDepth, double halfWidth,
                                                double minimumHeight, double maximumHeight) {
        Vec3 center = bounds.getCenter();
        Vec3 relative = center.subtract(base);
        double halfX = bounds.getXsize() * 0.5D;
        double halfZ = bounds.getZsize() * 0.5D;
        double depth = relative.dot(forward);
        double lateral = relative.dot(right);
        double depthExtent = Math.abs(forward.x) * halfX + Math.abs(forward.z) * halfZ;
        double lateralExtent = Math.abs(right.x) * halfX + Math.abs(right.z) * halfZ;
        return depth + depthExtent >= minimumDepth && depth - depthExtent <= maximumDepth
                && Math.abs(lateral) <= halfWidth + lateralExtent
                && bounds.maxY >= base.y + minimumHeight && bounds.minY <= base.y + maximumHeight;
    }

    private static void stunGrenadeVisual(ServerLevel level, Vec3 base, Vec3 forward, Vec3 right, boolean cluster) {
        Vec3 center = base.add(forward.scale(2.0D)).add(0.0D, 1.6D, 0.0D);
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.FLASHBANG, variant(cluster), center, forward, 5.0D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 2.0F, 0.6F);
        playExplosionSound(level, center, 2.0D);
    }

    private static void howitzerTrail(ServerLevel level, ServerPlayer player, Vec3 look, int ticks,
                                      double ramp, boolean cluster) {
        if (ticks % 2 == 0) {
            ExplosionVfxPayload.send(level, player, ExplosionVfxPayload.SPIRAL, variant(cluster),
                    player.position(), look, ramp);
        }
        if (ticks % 6 == 0) {
            Vec3 body = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
            Vec3 side = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
            side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
            double back = 2.5D + ramp * 3.5D;
            double size = 2.0D + ramp * (cluster ? 5.0D : 4.0D);
            Vec3 behind = body.subtract(look.scale(back));
            ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, variant(cluster), behind, look.scale(-1.0D), size);
            if (cluster) {
                double width = 2.0D + ramp * 3.5D;
                for (int flank = -1; flank <= 1; flank += 2) {
                    Vec3 point = behind.subtract(look.scale(1.5D)).add(side.scale(width * flank));
                    ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, ExplosionVfxPayload.CLUSTER, point,
                            look.scale(-1.0D), size * 0.8D);
                }
            }
        }
        int intensity = Math.clamp((int) Math.floor(ramp * 5.0D), 0, 5);
        int soundInterval = Math.max(4, 16 - intensity * 2);
        if (ticks % soundInterval == 0) {
            Vec3 exhaust = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D)
                    .subtract(look.scale(0.9D + ramp * 1.35D));
            playExplosionSound(level, exhaust, 0.8D + ramp * 1.4D);
        }
    }

    private static int variant(boolean cluster) {
        return cluster ? ExplosionVfxPayload.CLUSTER : ExplosionVfxPayload.NORMAL;
    }

    private static void orangeExplosion(ServerLevel level, LivingEntity owner, Vec3 center, double radius, boolean large) {
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.BLAST, ExplosionVfxPayload.NORMAL, center, Vec3.ZERO,
                large ? radius * 1.5D : radius);
        playExplosionSound(level, center, radius);
        breakBlocks(level, owner, center, radius);
    }

    private static void playExplosionSound(ServerLevel level, Vec3 center, double radius) {
        float jitter = level.random.nextFloat() * 0.2F;
        if (radius < 2.0D) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE,
                    SoundSource.PLAYERS, 0.7F, 1.3F + jitter);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, 0.5F, 1.5F + jitter);
        } else if (radius < 8.0D) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, Math.min(4.0F, 0.8F + (float) radius * 0.15F), 0.9F + jitter);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE,
                    SoundSource.PLAYERS, 0.8F, 0.8F + jitter);
        } else {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, 4.0F, 0.6F + jitter * 0.5F);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_IMPACT,
                    SoundSource.PLAYERS, 2.0F, 0.5F);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER,
                    SoundSource.PLAYERS, Math.min(6.0F, (float) radius * 0.3F), 0.5F + jitter * 0.5F);
        }
    }

    private static void groundExplosionField(ServerLevel level, LivingEntity owner, Vec3 center, double halfSize, boolean cluster) {
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.GROUND_FIELD, variant(cluster), center,
                Vec3.ZERO, halfSize);
        playExplosionSound(level, center, halfSize);
        breakBlocks(level, owner, center, halfSize * 0.5D);
    }

    private static void impactExplosionField(ServerLevel level, LivingEntity owner, Vec3 center, double radius, boolean cluster) {
        ExplosionVfxPayload.send(level, ExplosionVfxPayload.IMPACT, variant(cluster), center, Vec3.ZERO, radius);
        playExplosionSound(level, center, radius);
        breakBlocks(level, owner, center, radius * 0.6D);
    }

    private static double heightAboveGround(LivingEntity entity, int max) {
        int x = entity.getBlockX();
        int z = entity.getBlockZ();
        int start = entity.getBlockY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, start - 1, z);
        for (int y = start - 1; y >= Math.max(entity.level().getMinBuildHeight(), start - max); y--) {
            pos.setY(y);
            if (!entity.level().getBlockState(pos).getCollisionShape(entity.level(), pos).isEmpty())
                return entity.getY() - y - 1.0D;
        }
        return max;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RUSHES.clear();
        PULT_LAUNCHES.clear();
        HOWITZERS.clear();
        SPEED_READY_AT.clear();
        CLUSTER_BURSTS.clear();
        FINAL_BOSS_COOLDOWN.clear();
        SCHEDULED_EXPLOSIONS.forEach(ScheduledExplosion::release);
        SCHEDULED_EXPLOSIONS.clear();
        DELAYED.clear();
    }
}

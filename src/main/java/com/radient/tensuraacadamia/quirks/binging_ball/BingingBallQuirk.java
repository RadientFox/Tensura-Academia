package com.radient.tensuraacadamia.quirks.binging_ball;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.homing.HomingQuirk;
import com.radient.tensuraacadamia.quirks.shared.QuirkCastCosts;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class BingingBallQuirk extends Skill {
    static final int MAX_MASTERY = 2500;
    private static final double CAST_RANGE = 32;

    enum Mode {
        BINGE("binge", 5, 30, 20, 20, 5, 0.20F, 25, 2),
        FEAST("feast", 3, 6, 15, 20, 14, 0.32F, 60, 5),
        BANQUET("banquet", 1, 1, 15, 40, 40, 0.55F, 120, 8);

        private static final Mode[] BY_INDEX = values();
        final String id;
        final int count, targetCap, latchTicks, biteInterval, damage, auraCost, cooldown;
        final float radius;

        Mode(String id, int count, int targetCap, int latchSeconds, int biteInterval, int damage,
             float radius, int auraCost, int cooldown) {
            this.id = id;
            this.count = count;
            this.targetCap = targetCap;
            this.latchTicks = latchSeconds * 20;
            this.biteInterval = biteInterval;
            this.damage = damage;
            this.radius = radius;
            this.auraCost = auraCost;
            this.cooldown = cooldown;
        }

        static Mode byIndex(int index) {
            return BY_INDEX[index];
        }
    }

    public BingingBallQuirk() {
        super(SkillType.UNIQUE);
    }

    @Override public int getMaxMastery() { return MAX_MASTERY; }
    @Override public double getDefaultAcquiringMagiculeCost() { return 0; }
    @Override public boolean checkAcquiringRequirement(Player player, double cost) { return false; }

    @Override public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "textures/skill/unique/binging_ball.png");
    }

    @Override public MutableComponent getSkillDescription() {
        return Component.translatable("tracadamia.skill.binging_ball.description");
    }

    @Override public int getModes(ManasSkillInstance instance) {
        double mastery = instance.getMastery();
        return mastery >= MAX_MASTERY ? 3 : mastery >= MAX_MASTERY / 2.0 ? 2 : 1;
    }

    @Override public int nextMode(LivingEntity owner, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), getModes(instance));
    }

    @Override public String getModeId(ManasSkillInstance instance, int mode) {
        return mode >= 0 && mode < 3 ? "binging_ball." + Mode.byIndex(mode).id : super.getModeId(instance, mode);
    }

    @Override public double getAuraCost(LivingEntity owner, ManasSkillInstance instance, int mode) {
        return mode >= 0 && mode < 3 ? Mode.byIndex(mode).auraCost : 0;
    }

    @Override public void onPressed(ManasSkillInstance instance, LivingEntity owner, int key, int modeIndex) {
        if (!(owner.level() instanceof ServerLevel level) || !owner.isAlive() || owner.isSpectator()
                || instance.getMastery() < 0 || modeIndex < 0 || modeIndex >= getModes(instance)
                || instance.onCoolDown(modeIndex)) return;

        Mode mode = Mode.byIndex(modeIndex);
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        Vec3 end = eye.add(look.scale(CAST_RANGE));
        Vec3 unobstructedEnd = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, owner, eye, unobstructedEnd,
                owner.getBoundingBox().expandTowards(unobstructedEnd.subtract(eye)).inflate(1),
                entity -> entity instanceof LivingEntity target && entity.isPickable() && isEnemy(level, owner, target), 0);
        LivingEntity target = hit == null ? null : (LivingEntity) hit.getEntity();
        if (mode != Mode.BINGE && target == null) {
            if (owner instanceof Player player) player.displayClientMessage(
                    Component.translatable("tracadamia.skill.binging_ball.no_target"), true);
            return;
        }
        if (!QuirkCastCosts.hasAura(owner, mode.auraCost)) return;

        Vec3 aim = (hit == null ? unobstructedEnd : hit.getLocation()).add(look.scale(0.25));
        int masteryTier = (int) Math.clamp(instance.getMastery() / (MAX_MASTERY / 5.0), 0, 5);
        boolean spawned = false;
        for (int i = 0; i < mode.count; i++) {
            BingingBall ball = new BingingBall(level, owner, mode, masteryTier, i, aim, target);
            spawned |= level.addFreshEntity(ball);
        }
        if (!spawned) return;
        level.playSound(null, owner.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS,
                0.65F, mode == Mode.BANQUET ? 0.6F : 1.35F);
        QuirkCastCosts.spendAura(owner, mode.auraCost);
        QuirkCastCosts.cooldown(instance, modeIndex, mode.cooldown, 3);
        instance.addMasteryPoint(owner);
    }

    static boolean isEnemy(ServerLevel level, LivingEntity owner, LivingEntity target) {
        if (!HomingQuirk.isEnemy(owner, target)) return false;
        return !(owner instanceof Player player && target instanceof Player victim)
                || (level.getServer().isPvpAllowed() && player.canHarmPlayer(victim));
    }
}

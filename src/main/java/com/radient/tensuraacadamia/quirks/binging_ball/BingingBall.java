package com.radient.tensuraacadamia.quirks.binging_ball;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.binging_ball.BingingBallQuirk.Mode;
import com.radient.tensuraacadamia.quirks.homing.HomingSteering;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.UUID;

public final class BingingBall extends Projectile {
    static final int FORMING = 0, FLYING = 1, LATCHED = 2;
    static final byte CHOMP = 60, DRAIN = 61;
    static final int DRAIN_TICKS = 16;
    private static final int JAW_CLOSE_TICKS = 2;
    private static final int FORM_TICKS = 10;
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private static final ResourceKey<DamageType> BITE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "binging_ball_bite"));
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(BingingBall.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(BingingBall.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CASTER_ID =
            SynchedEntityData.defineId(BingingBall.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHEW_INTERVAL =
            SynchedEntityData.defineId(BingingBall.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> PHASE_START =
            SynchedEntityData.defineId(BingingBall.class, EntityDataSerializers.LONG);

    private Vec3 aim = Vec3.ZERO;
    private int masteryTier, index, latchSlot;
    private UUID preyId;
    private BlockPos chewingBlock;
    BingingBallMining.Work miningWork;
    private Vec3 renderDestination = Vec3.ZERO;
    private float renderYaw, renderPitch;
    private int interpolationSteps;
    private int closedJawTicks, drainTicks;

    public BingingBall(EntityType<? extends BingingBall> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    BingingBall(ServerLevel level, LivingEntity owner, Mode mode, int masteryTier, int index, Vec3 aim, LivingEntity prey) {
        this(BingingBallEntities.BALL.get(), level);
        setOwner(owner);
        entityData.set(CASTER_ID, owner.getId());
        entityData.set(MODE, mode.ordinal());
        this.masteryTier = masteryTier;
        this.index = index;
        this.aim = aim;
        this.preyId = prey == null || mode == Mode.BINGE ? null : prey.getUUID();
        entityData.set(PHASE_START, level.getGameTime());
        formAbove(level, owner, 0);
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MODE, 0).define(PHASE, FORMING).define(CASTER_ID, -1)
                .define(CHEW_INTERVAL, 0).define(PHASE_START, 0L);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key)) refreshDimensions();
    }

    @Override public EntityDimensions getDimensions(Pose pose) {
        float diameter = mode().radius * 2;
        return EntityDimensions.fixed(diameter, diameter);
    }

    Mode mode() { return Mode.byIndex(entityData.get(MODE)); }
    int phase() { return entityData.get(PHASE); }
    int masteryTier() { return masteryTier; }
    BlockPos chewingBlock() { return chewingBlock; }
    long phaseAge() { return Math.max(0, level().getGameTime() - entityData.get(PHASE_START)); }
    int chewInterval() { return entityData.get(CHEW_INTERVAL); }
    LivingEntity clientCaster() {
        return level().getEntity(entityData.get(CASTER_ID)) instanceof LivingEntity living ? living : null;
    }
    boolean snapJawClosed() { return closedJawTicks > 0; }
    int drainTicks() { return drainTicks; }

    @Override public void handleEntityEvent(byte event) {
        if (event == CHOMP || event == DRAIN) {
            closedJawTicks = JAW_CLOSE_TICKS;
            if (event == DRAIN) drainTicks = DRAIN_TICKS;
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        renderDestination = new Vec3(x, y, z);
        renderYaw = yaw;
        renderPitch = pitch;
        interpolationSteps = 2;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            if (interpolationSteps > 0) {
                float fraction = 1.0F / interpolationSteps--;
                setPos(position().lerp(renderDestination, fraction));
                setRot(Mth.rotLerp(fraction, getYRot(), renderYaw), Mth.lerp(fraction, getXRot(), renderPitch));
            }
            if (closedJawTicks > 0) closedJawTicks--;
            if (drainTicks > 0) drainTicks--;
            return;
        }

        if (!(getOwner() instanceof LivingEntity owner) || !owner.isAlive() || owner.isSpectator()
                || owner.level() != server) {
            discard();
            return;
        }
        long elapsed = phaseAge();
        switch (phase()) {
            case FORMING -> {
                formAbove(server, owner, elapsed);
                if (elapsed >= FORM_TICKS + index) beginPhase(server, FLYING);
            }
            case FLYING -> fly(server, owner, elapsed);
            case LATCHED -> {
                if (elapsed > mode().latchTicks) discard();
                else if (chewingBlock == null) chewPrey(server, owner, elapsed);
                else BingingBallMining.chew(server, this, owner, elapsed);
            }
            default -> discard();
        }
    }

    private void formAbove(ServerLevel level, LivingEntity owner, long elapsed) {
        double angle = index * Math.TAU / mode().count + elapsed * 0.21;
        double orbit = mode().count == 1 ? 0 : 0.42 + Math.min(10, elapsed) * 0.032;
        Vec3 center = owner.getEyePosition().add(0, 0.48 + mode().radius, 0);
        Vec3 desired = center.add(Math.cos(angle) * orbit, Math.sin(angle * 2) * 0.12, Math.sin(angle) * orbit);
        Vec3 eyes = owner.getEyePosition();
        var obstruction = level.clip(new ClipContext(eyes, desired, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        setPos(obstruction.getType() == HitResult.Type.MISS ? desired
                : obstruction.getLocation().lerp(eyes, 0.8));
        face(aim.subtract(position()));
    }

    private void fly(ServerLevel level, LivingEntity owner, long elapsed) {
        Mode mode = mode();
        if (elapsed > (mode == Mode.BINGE ? 45 : 200)) {
            discard();
            return;
        }
        LivingEntity target = prey(level, owner);
        if (mode != Mode.BINGE && target == null) {
            discard();
            return;
        }

        Vec3 goal = target == null ? aim : target.getBoundingBox().getCenter();
        Vec3 remaining = goal.subtract(position());
        double speed = Math.min(mode == Mode.BINGE ? 1.45 : 1.05, remaining.length());
        if (speed < 0.01) {
            discard();
            return;
        }

        Vec3 step = remaining.normalize().scale(speed);
        if (target != null) {
            step = HomingSteering.steer(this, step, goal).velocity();
            if (step.lengthSqr() < 1e-6) return;
        }

        Vec3 start = position();
        Vec3 end = start.add(step);
        if (!level.hasChunkAt(BlockPos.containing(end)) || !level.getWorldBorder().isWithinBounds(BlockPos.containing(end))) {
            discard();
            return;
        }
        var wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        var hit = ProjectileUtil.getEntityHitResult(level, this, start, wall.getLocation(),
                new AABB(start, wall.getLocation()).inflate(mode.radius + 0.5),
                entity -> entity instanceof LivingEntity living && entity.isPickable()
                        && (target == null ? BingingBallQuirk.isEnemy(level, owner, living) : target == living), mode.radius);
        if (hit != null) {
            if (!EventHooks.onProjectileImpact(this, hit) && !isRemoved()) {
                latchToPrey(level, (LivingEntity) hit.getEntity());
            } else if (!isRemoved()) {
                discard();
            }
            return;
        }
        if (wall.getType() == HitResult.Type.BLOCK) {
            if (mode == Mode.BINGE) {
                if (EventHooks.onProjectileImpact(this, wall) || !BingingBallMining.attach(level, this, owner, wall)) discard();
            }
            return;
        }
        setDeltaMovement(step);
        setPos(end);
        face(step);
    }

    private LivingEntity prey(ServerLevel level, LivingEntity owner) {
        return preyId != null && level.getEntity(preyId) instanceof LivingEntity target
                && BingingBallQuirk.isEnemy(level, owner, target) ? target : null;
    }

    private void latchToPrey(ServerLevel level, LivingEntity target) {
        int cap = mode().targetCap;
        boolean[] occupied = new boolean[cap];
        for (var ball : level.getEntitiesOfClass(BingingBall.class, target.getBoundingBox().inflate(2),
                other -> other != this && other.phase() == LATCHED && other.chewingBlock == null
                        && other.mode() == mode() && target.getUUID().equals(other.preyId))) {
            occupied[ball.latchSlot] = true;
        }
        for (int slot = 0; slot < cap; slot++) {
            if (occupied[slot]) continue;
            latchSlot = slot;
            preyId = target.getUUID();
            entityData.set(CHEW_INTERVAL, mode().biteInterval);
            beginPhase(level, LATCHED);
            clingTo(target);
            return;
        }
        discard();
    }

    private void clingTo(LivingEntity target) {
        double angle = latchSlot * GOLDEN_ANGLE + mode().ordinal() * Math.PI / 3;
        double height = Math.max(mode().radius * 1.14 + 0.025,
                target.getBbHeight() * (0.36 + (latchSlot * 0.382 % 1) * 0.52));
        Vec3 contact = target.position().add(0, height, 0);
        Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        double reach = target.getBbWidth() * 0.5 / Math.max(Math.abs(radial.x), Math.abs(radial.z));
        setPos(contact.add(radial.scale(reach + mode().radius * 1.07)));
        face(radial.reverse());
    }

    void latchToBlock(ServerLevel level, BlockHitResult hit, int slot) {
        chewingBlock = hit.getBlockPos().immutable();
        Vec3 latchFacing = Vec3.atLowerCornerOf(hit.getDirection().getNormal()).reverse();
        Vec3 side = latchFacing.cross(Math.abs(latchFacing.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0));
        Vec3 up = latchFacing.cross(side);
        double angle = slot * GOLDEN_ANGLE;
        double radius = 0.1 * Math.sqrt(slot);
        Vec3 latchPoint = hit.getLocation().add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
        setPos(latchPoint.subtract(latchFacing.scale(mode().radius)));
        face(latchFacing);
        entityData.set(CHEW_INTERVAL, BingingBallMining.CHEW_INTERVAL);
        beginPhase(level, LATCHED);
    }

    private void chewPrey(ServerLevel level, LivingEntity owner, long elapsed) {
        LivingEntity target = prey(level, owner);
        if (target == null) {
            discard();
            return;
        }
        clingTo(target);
        Mode mode = mode();
        if (!isChewTick(elapsed, chewInterval())) return;
        float damage = mode.damage + (mode == Mode.BINGE ? masteryTier : 0);
        boolean hit = target.hurt(level.damageSources().source(BITE_DAMAGE, this, owner), damage);
        if (!hit) return;
        if (mode != Mode.BINGE) drain(target, owner);
        level.broadcastEntityEvent(this, mode == Mode.BINGE ? CHOMP : DRAIN);
        if (latchSlot % 3 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.FOX_BITE,
                    SoundSource.PLAYERS, 0.45F, 1.45F - mode.ordinal() * 0.33F);
        }
    }

    static boolean isChewTick(long elapsed, int interval) {
        return elapsed > 0 && elapsed % interval == 0;
    }

    private void drain(LivingEntity target, LivingEntity owner) {
        double fraction = mode() == Mode.BANQUET ? 0.01 : masteryTier == 5 ? 0.005 : 0.0025;
        var victim = TensuraStorages.getExistenceFrom(target);
        var caster = TensuraStorages.getExistenceFrom(owner);
        double aura = Math.max(0, victim.getAura()) * fraction;
        double magicules = Math.max(0, victim.getMagicule()) * fraction;
        if (aura > 0 || magicules > 0) {
            victim.setAura(victim.getAura() - aura);
            victim.setMagicule(victim.getMagicule() - magicules);
            caster.setAura(caster.getAura() + Math.min(aura, Math.max(0, EnergyHelper.getMaxAura(owner) - caster.getAura())));
            caster.setMagicule(caster.getMagicule() + Math.min(magicules,
                    Math.max(0, EnergyHelper.getMaxMagicule(owner) - caster.getMagicule())));
            victim.markDirty();
            caster.markDirty();
        }
        if (mode() == Mode.BANQUET) {
            var skills = SkillAPI.getSkillsFrom(target).getLearnedSkills().stream()
                    .filter(skill -> !skill.isTemporarySkill() && skill.getMastery() > 0).toList();
            if (!skills.isEmpty()) {
                var skill = skills.get(random.nextInt(skills.size()));
                skill.setMastery(Math.max(0, skill.getMastery() - (2 + random.nextInt(2))));
                skill.markDirty();
            }
        }
    }

    private void beginPhase(ServerLevel level, int phase) {
        entityData.set(PHASE, phase);
        entityData.set(PHASE_START, level.getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }

    private void face(Vec3 direction) {
        if (direction.lengthSqr() > 1e-6) {
            setRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)),
                    (float) Math.toDegrees(Math.atan2(-direction.y, direction.horizontalDistance())));
        }
    }
}

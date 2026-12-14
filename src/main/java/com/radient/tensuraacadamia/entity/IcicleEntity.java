package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.FrostQuirk;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class IcicleEntity extends Projectile {

    public static final DeferredHolder<EntityType<?>, EntityType<IcicleEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_icicle"));

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(IcicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> RISE = SynchedEntityData.defineId(IcicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RISEN = SynchedEntityData.defineId(IcicleEntity.class, EntityDataSerializers.INT);
    private static final QuirkSkillsConfig.Frost CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Frost;
    private static final int LIFE = 80;

    private @Nullable ManasSkillInstance instance;
    private int mode;
    private float damage;
    private boolean chill;
    private @Nullable LivingEntity target;
    private Vec3 base = Vec3.ZERO;
    private double riseHeight;
    private double speed;
    private int age;

    public IcicleEntity(EntityType<? extends IcicleEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<IcicleEntity>of(IcicleEntity::new, MobCategory.MISC)
                .sized(0.4F, 0.4F)
                .clientTrackingRange(16)
                .updateInterval(1)
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static IcicleEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, int mode, float damage, boolean chill, float size) {
        IcicleEntity icicle = new IcicleEntity(TYPE.get(), level);
        icicle.setOwner(owner);
        icicle.instance = instance;
        icicle.mode = mode;
        icicle.damage = damage;
        icicle.chill = chill;
        icicle.entityData.set(SIZE, size);
        return icicle;
    }

    public void launch(Vec3 velocity) {
        this.setDeltaMovement(velocity);
        this.face(velocity);
    }

    public void home(@Nullable LivingEntity target) {
        this.target = target;
    }

    public void rise(Vec3 base, int ticks, double height, @Nullable LivingEntity target, double speed) {
        this.base = base;
        this.riseHeight = height;
        this.target = target;
        this.speed = speed;
        this.entityData.set(RISE, ticks);
        this.entityData.set(RISEN, 0);
        this.face(new Vec3(0.0D, 1.0D, 0.0D));
    }

    private void face(Vec3 direction) {
        double flat = direction.horizontalDistance();
        this.setYRot((float) (Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG));
        this.setXRot((float) (Mth.atan2(direction.y, flat) * Mth.RAD_TO_DEG));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 0.5F);
        builder.define(RISE, 0);
        builder.define(RISEN, 0);
    }

    public float getSize() {
        return this.entityData.get(SIZE);
    }

    public float getRiseProgress(float partialTick) {
        int rise = this.entityData.get(RISE);
        return rise <= 0 ? 1.0F : Mth.clamp((this.entityData.get(RISEN) + partialTick) / rise, 0.0F, 1.0F);
    }

    public boolean isRising() {
        return this.entityData.get(RISEN) < this.entityData.get(RISE);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    private Vec3 aim() {
        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        if (this.target != null && this.target.isAlive()) {
            return this.target.getBoundingBox().getCenter().subtract(center).normalize();
        }
        if (this.getOwner() instanceof LivingEntity owner) {
            Vec3 look = owner.getViewVector(1.0F);
            Vec3 end = FlameCombat.beamEnd(this.level(), owner, owner.getEyePosition(), look, CONFIG.cryoRange);
            return end.subtract(center).normalize();
        }
        return new Vec3(0.0D, 0.0D, 1.0D);
    }

    @Override
    public void tick() {
        Vec3 before = this.position();
        super.tick();
        if (!this.level().isClientSide && (this.instance == null || ++this.age > LIFE + this.entityData.get(RISE))) {
            this.breakApart(this.position(), 0.4F);
            return;
        }

        if (this.isRising()) {
            if (!this.level().isClientSide) {
                int risen = this.entityData.get(RISEN) + 1;
                this.entityData.set(RISEN, risen);
                float progress = Mth.clamp((float) risen / this.entityData.get(RISE), 0.0F, 1.0F);
                float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
                this.setPos(this.base.x, this.base.y - this.getSize() + (this.riseHeight + this.getSize()) * eased, this.base.z);
                Vec3 aim = this.aim();
                float turn = Mth.clamp((progress - 0.35F) / 0.65F, 0.0F, 1.0F);
                Vec3 facing = new Vec3(0.0D, 1.0D, 0.0D).lerp(aim, turn * turn * (3.0F - 2.0F * turn));
                this.face(facing.lengthSqr() < 1.0E-4D ? aim : facing.normalize());
                this.setDeltaMovement(Vec3.ZERO);
                if (risen >= this.entityData.get(RISE)) {
                    this.launch(aim.scale(this.speed));
                    FrostQuirk.sound(this.level(), this.position(), SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, 1.6F);
                    FrostQuirk.sound(this.level(), this.position(), SoundEvents.SNOW_GOLEM_SHOOT, 1.0F, 0.6F);
                }
            } else if (this.random.nextInt(2) == 0) {
                this.level().addParticle(TensuraParticleTypes.SNOWFLAKE.get(), this.getX() + this.random.nextGaussian() * 0.2D, this.getY(), this.getZ() + this.random.nextGaussian() * 0.2D, 0.0D, 0.05D, 0.0D);
            }
            return;
        }

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hit)) {
            this.hitTargetOrDeflectSelf(hit);
        }
        if (this.isRemoved()) {
            return;
        }

        Vec3 motion = this.getDeltaMovement();
        if (!this.level().isClientSide && this.target != null && this.target.isAlive()) {
            Vec3 toward = this.target.getBoundingBox().getCenter().subtract(this.position()).normalize().scale(motion.length());
            motion = motion.lerp(toward, 0.2D);
            this.setDeltaMovement(motion);
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        if (motion.lengthSqr() > 1.0E-4D) {
            this.face(motion);
        }
        if (this.level().isClientSide) {
            this.trail(before);
        }
    }

    private void trail(Vec3 before) {
        RandomSource random = this.random;
        Vec3 after = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        Vec3 from = before.add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        Vec3 step = after.subtract(from);
        int points = Math.max(2, (int) (step.length() * 2.0D));
        for (int point = 0; point < points; point++) {
            Vec3 at = from.add(step.scale((double) point / points));
            this.level().addParticle(point % 2 == 0 ? TensuraParticleTypes.SNOWFLAKE.get() : ParticleTypes.WHITE_ASH, at.x + random.nextGaussian() * 0.05D, at.y + random.nextGaussian() * 0.05D, at.z + random.nextGaussian() * 0.05D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && this.getOwner() instanceof LivingEntity owner && FlameCombat.canHit(owner, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(this.level() instanceof ServerLevel) || this.instance == null || !(this.getOwner() instanceof LivingEntity owner) || !(result.getEntity() instanceof LivingEntity target)) {
            return;
        }

        FrostQuirk.iceHit(owner, this.instance, this.mode, target, this.damage, this.chill);
        this.breakApart(result.getLocation(), this.getSize() * 1.4F);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel level) {
            FrostQuirk.frostPatch(level, result.getLocation(), this.getSize() * 2.2F, 30);
        }
        this.breakApart(result.getLocation(), this.getSize() * 1.2F);
    }

    private void breakApart(Vec3 at, float size) {
        if (this.level() instanceof ServerLevel level) {
            FrostQuirk.shatter(level, at, size);
            FrostQuirk.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9F, 1.2F + this.random.nextFloat() * 0.3F);
            FrostQuirk.sound(level, at, SoundEvents.GLASS_BREAK, 0.6F, 1.4F);
        }
        this.discard();
    }

}

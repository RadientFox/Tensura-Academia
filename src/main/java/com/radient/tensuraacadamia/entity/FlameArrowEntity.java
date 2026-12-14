package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameEffects;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlamePayloads;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameStyle;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
public class FlameArrowEntity extends Projectile {

    public static final DeferredHolder<EntityType<?>, EntityType<FlameArrowEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_arrow"));

    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(FlameArrowEntity.class, EntityDataSerializers.INT);
    private static final int LIFE = 50;

    private @Nullable ManasSkillInstance instance;
    private int mode;
    private float damage;
    private int age;

    public FlameArrowEntity(EntityType<? extends FlameArrowEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<FlameArrowEntity>of(FlameArrowEntity::new, MobCategory.MISC)
                .sized(0.35F, 0.35F)
                .clientTrackingRange(16)
                .updateInterval(1)
                .fireImmune()
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static FlameArrowEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, int mode, FlameStyle style, float damage) {
        FlameArrowEntity arrow = new FlameArrowEntity(TYPE.get(), level);
        arrow.setOwner(owner);
        arrow.instance = instance;
        arrow.mode = mode;
        arrow.damage = damage;
        arrow.entityData.set(STYLE, style.ordinal());
        return arrow;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STYLE, FlameStyle.RED.ordinal());
    }

    public FlameStyle getStyle() {
        return FlameStyle.byId(this.entityData.get(STYLE));
    }

    @Override
    public boolean displayFireAnimation() {
        return true;
    }

    @Override
    public boolean isOnFire() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        Vec3 before = this.position();
        super.tick();
        if (!this.level().isClientSide && (this.instance == null || ++this.age > LIFE)) {
            this.fizzle();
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
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.updateRotation();
        if (this.level().isClientSide) {
            this.trail(before);
        }
    }

    private void trail(Vec3 before) {
        FlameStyle style = this.getStyle();
        RandomSource random = this.random;
        Vec3 after = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        Vec3 from = before.add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        Vec3 step = after.subtract(from);
        int points = Math.max(2, (int) (step.length() * 3.0D));
        for (int point = 0; point < points; point++) {
            Vec3 at = from.add(step.scale((double) point / points));
            this.level().addParticle(style.flame(), at.x + random.nextGaussian() * 0.04D, at.y + random.nextGaussian() * 0.04D, at.z + random.nextGaussian() * 0.04D, 0.0D, 0.01D, 0.0D);
            if (point % 3 == 0) {
                this.level().addParticle(style.glow(0.6F, 0.6F, 4), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            }
        }
        if (random.nextInt(2) == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, from.x, from.y, from.z, 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && this.getOwner() instanceof LivingEntity owner && FlameCombat.canHit(owner, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(this.level() instanceof ServerLevel level) || this.instance == null || !(this.getOwner() instanceof LivingEntity owner) || !(result.getEntity() instanceof LivingEntity target)) {
            return;
        }

        FlameCombat.burn(target, FlameCombat.flame(this.instance, owner, this.mode), this.damage, null, 0.0F);
        FlameEffects.burn(level, target, this.getStyle(), 40);
        FlameEffects.burst(level, result.getLocation(), this.getStyle(), 0.8F, FlamePayloads.BurstPayload.SPARK);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FIRECHARGE_USE, owner.getSoundSource(), 0.7F, 1.5F);
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel level) {
            FlameEffects.burst(level, result.getLocation(), this.getStyle(), 0.6F, FlamePayloads.BurstPayload.SPARK);
            level.playSound(null, result.getLocation().x, result.getLocation().y, result.getLocation().z, SoundEvents.FIRE_EXTINGUISH, this.getSoundSource(), 0.4F, 1.6F);
        }
        this.discard();
    }

    private void fizzle() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 6, 0.1D, 0.1D, 0.1D, 0.02D);
        }
        this.discard();
    }

}

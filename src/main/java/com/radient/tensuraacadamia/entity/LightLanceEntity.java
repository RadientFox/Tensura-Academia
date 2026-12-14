package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.LuminescenceQuirk;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class LightLanceEntity extends Projectile {

    public static final DeferredHolder<EntityType<?>, EntityType<LightLanceEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "light_lance"));

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(LightLanceEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable ManasSkillInstance instance;
    private final Set<Integer> hit = new HashSet<>();
    private float damage;
    private int life = 30;
    private int age;

    public LightLanceEntity(EntityType<? extends LightLanceEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<LightLanceEntity>of(LightLanceEntity::new, MobCategory.MISC)
                .sized(0.5F, 0.5F)
                .clientTrackingRange(16)
                .updateInterval(1)
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static LightLanceEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, float damage, float size) {
        LightLanceEntity lance = new LightLanceEntity(TYPE.get(), level);
        lance.setOwner(owner);
        lance.instance = instance;
        lance.damage = damage;
        lance.entityData.set(SIZE, size);
        return lance;
    }

    public void launch(Vec3 velocity) {
        this.setDeltaMovement(velocity);
        this.face(velocity);
    }

    public void setLife(int life) {
        this.life = life;
    }

    public float getSize() {
        return this.entityData.get(SIZE);
    }

    private void face(Vec3 direction) {
        this.setYRot((float) (Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG));
        this.setXRot((float) (Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1.0F);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();
        if (this.level().isClientSide) {
            this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            return;
        }
        if (this.instance == null || !(this.getOwner() instanceof LivingEntity owner) || !(this.level() instanceof ServerLevel level) || ++this.age > this.life) {
            this.discard();
            return;
        }

        Vec3 from = this.getBoundingBox().getCenter();
        Vec3 to = from.add(motion);
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }

        DamageSource source = LuminescenceQuirk.lightSource(this.instance, owner, LuminescenceQuirk.LIGHT_LANCE);
        double reach = 0.5D * this.getSize();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(reach + 0.5D), target -> !this.hit.contains(target.getId()) && FlameCombat.canHit(owner, target))) {
            AABB box = target.getBoundingBox().inflate(reach);
            if (box.contains(from) || box.clip(from, to).isPresent()) {
                this.hit.add(target.getId());
                target.invulnerableTime = 0;
                target.hurt(source, this.damage);
                Vec3 at = target.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 16, 0.2D, 0.3D, 0.2D, 0.15D);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.6F);
            }
        }

        if (wall.getType() != HitResult.Type.MISS) {
            Vec3 at = wall.getLocation();
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 24, 0.1D, 0.1D, 0.1D, 0.2D);
            level.sendParticles(TensuraParticleTypes.SOLAR_FLASH.get(), at.x, at.y, at.z, 2, 0.1D, 0.1D, 0.1D, 0.0D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 1.4F);
            this.discard();
            return;
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

}

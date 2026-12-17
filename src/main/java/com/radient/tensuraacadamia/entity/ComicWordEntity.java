package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.ComicQuirk;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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
public class ComicWordEntity extends Projectile {

    public static final DeferredHolder<EntityType<?>, EntityType<ComicWordEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "comic_word"));

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ComicWordEntity.class, EntityDataSerializers.INT);

    private @Nullable ManasSkillInstance instance;
    private int life = 40;
    private int age;

    public ComicWordEntity(EntityType<? extends ComicWordEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<ComicWordEntity>of(ComicWordEntity::new, MobCategory.MISC)
                .sized(0.8F, 0.8F)
                .clientTrackingRange(16)
                .updateInterval(1)
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static ComicWordEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, int kind) {
        ComicWordEntity word = new ComicWordEntity(TYPE.get(), level);
        word.setOwner(owner);
        word.instance = instance;
        word.entityData.set(KIND, kind);
        return word;
    }

    public void launch(Vec3 velocity) {
        this.setDeltaMovement(velocity);
    }

    public void setLife(int life) {
        this.life = life;
    }

    public int getKind() {
        return this.entityData.get(KIND);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, ComicQuirk.KA_BOOM);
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
        if (this.instance == null || !(this.getOwner() instanceof LivingEntity owner) || !(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }

        if (++this.age > this.life) {
            if (this.getKind() == ComicQuirk.KA_BOOM) {
                ComicQuirk.wordHit(level, this, owner, this.instance, null, this.getBoundingBox().getCenter());
            }
            this.discard();
            return;
        }

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hit)) {
            this.hitTargetOrDeflectSelf(hit);
        }
        if (this.isRemoved()) {
            return;
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && this.getOwner() instanceof LivingEntity owner && FlameCombat.canHit(owner, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level() instanceof ServerLevel level && this.instance != null && this.getOwner() instanceof LivingEntity owner && result.getEntity() instanceof LivingEntity target) {
            ComicQuirk.wordHit(level, this, owner, this.instance, target, result.getLocation());
        }
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel level && this.instance != null && this.getOwner() instanceof LivingEntity owner) {
            Vec3 back = this.getDeltaMovement().normalize().scale(0.3D);
            ComicQuirk.wordHit(level, this, owner, this.instance, null, result.getLocation().subtract(back));
        }
        this.discard();
    }

}

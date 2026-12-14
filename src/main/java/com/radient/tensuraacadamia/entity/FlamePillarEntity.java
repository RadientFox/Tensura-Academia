package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameStyle;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.entity.magic.spike.PillarEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class FlamePillarEntity extends PillarEntity {

    public static final DeferredHolder<EntityType<?>, EntityType<FlamePillarEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "flame_pillar"));

    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(FlamePillarEntity.class, EntityDataSerializers.INT);

    public FlamePillarEntity(EntityType<? extends FlamePillarEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
        this.setElementalAttack(true);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<FlamePillarEntity>of(FlamePillarEntity::new, MobCategory.MISC)
                .sized(1.0F, 1.0F)
                .clientTrackingRange(16)
                .fireImmune()
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static FlamePillarEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, int mode, FlameStyle style, Vec3 at,
                                    int life, int rise, float height, float size, float damage) {
        FlamePillarEntity pillar = new FlamePillarEntity(TYPE.get(), level);
        pillar.setOwner(owner);
        pillar.setStyle(style);
        pillar.setBlockState(style.block());
        pillar.setPos(at);
        pillar.setLife(life);
        pillar.setExtendingTick(Math.max(1, rise));
        pillar.setHeight(height);
        pillar.setSize(size);
        pillar.setHealth(owner.getMaxHealth());
        pillar.setDamage(damage);
        pillar.setContactDamage(damage);
        pillar.setContactInterval(20);
        pillar.setContactRange(0.35F);
        pillar.setSkill(owner, instance, (TensuraSkill) instance.getSkill(), mode);
        pillar.setElement(Element.FLAME);
        return pillar;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STYLE, FlameStyle.BLUE.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Style", this.getStyle().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setStyle(FlameStyle.byId(tag.getInt("Style")));
    }

    public FlameStyle getStyle() {
        return FlameStyle.byId(this.entityData.get(STYLE));
    }

    void setStyle(FlameStyle style) {
        this.entityData.set(STYLE, style.ordinal());
    }

    @Override
    public boolean canCollideWith(@NotNull Entity entity) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldTakeDamage(DamageSource source) {
        return false;
    }

    @Override
    public ResourceKey<DamageType> getDamageType() {
        return TensuraDamageTypes.FIRE_ELEMENTAL;
    }

    @Override
    public ResourceKey<DamageType> getContactDamageType() {
        return TensuraDamageTypes.FIRE_ELEMENTAL;
    }

    @Override
    public DamageSource getDamageSource(ResourceKey<DamageType> type, float costMultiplier) {
        DamageSource source = super.getDamageSource(type, costMultiplier);
        ((TensuraDamageSource) source).tensura$setDodgeBypass();
        ((TensuraDamageSource) source).tensura$setElement(Element.FLAME);
        return source;
    }

    @Override
    public boolean applyBlockParticle() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount % 3 == 0 && !this.level().isClientSide) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.2F, 0.7F + this.random.nextFloat() * 0.3F);
        }

        if (!this.level().isClientSide) {
            return;
        }

        FlameStyle style = this.getStyle();
        RandomSource random = this.getRandom();
        float height = this.getBbHeight();
        float size = this.getVisualSize();
        for (int i = 0; i < 3; i++) {
            double x = this.getX() + random.nextGaussian() * 0.3D * size;
            double y = this.getY() + random.nextDouble() * Math.max(0.5F, height);
            double z = this.getZ() + random.nextGaussian() * 0.3D * size;
            this.level().addParticle(style.flame(), x, y, z, 0.0D, 0.04D + random.nextDouble() * 0.12D, 0.0D);
        }
        if (random.nextInt(3) == 0) {
            this.level().addParticle(style.ember(), this.getX() + random.nextGaussian() * 0.4D, this.getY() + height, this.getZ() + random.nextGaussian() * 0.4D, 0.0D, 0.08D, 0.0D);
        }
        if (this.getAge() < this.getExtendingTick() && random.nextInt(2) == 0) {
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + random.nextGaussian() * 0.5D, this.getY() + 0.1D, this.getZ() + random.nextGaussian() * 0.5D, 0.0D, 0.05D, 0.0D);
        }
    }

}

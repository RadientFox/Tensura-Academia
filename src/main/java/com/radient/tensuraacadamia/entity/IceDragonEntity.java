package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.ability.unique.quirks.FrostQuirk;
import com.radient.tensuraacadamia.ability.unique.quirks.IcePlyQuirk;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;
import java.util.Comparator;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class IceDragonEntity extends Projectile {

    public static final DeferredHolder<EntityType<?>, EntityType<IceDragonEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "ice_ply_dragon"));

    private static final QuirkSkillsConfig.IcePly CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).IcePly;
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(IceDragonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> HOVER = SynchedEntityData.defineId(IceDragonEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable ManasSkillInstance instance;
    private float damage;
    private float bonus = 1.0F;
    private @Nullable LivingEntity target;
    private Vec3 direction = new Vec3(0.0D, 1.0D, 0.0D);
    private @Nullable Vec3 aimPoint;
    private double traveled;
    private double orbit;
    private int flight;

    public IceDragonEntity(EntityType<? extends IceDragonEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<IceDragonEntity>of(IceDragonEntity::new, MobCategory.MISC)
                .sized(0.6F, 0.6F)
                .clientTrackingRange(16)
                .updateInterval(1)
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static IceDragonEntity create(Level level, LivingEntity owner, ManasSkillInstance instance, int length, float bonus) {
        IceDragonEntity dragon = new IceDragonEntity(TYPE.get(), level);
        dragon.setOwner(owner);
        dragon.instance = instance;
        dragon.bonus = bonus;
        dragon.entityData.set(LENGTH, (float) Math.max(1, length));
        dragon.entityData.set(HOVER, true);
        dragon.orbit = owner.getYRot() * Mth.DEG_TO_RAD;
        IcePlyQuirk.face(dragon, new Vec3(0.0D, 1.0D, 0.0D));
        return dragon;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LENGTH, 8.0F);
        builder.define(HOVER, true);
    }

    public float getLength() {
        return this.entityData.get(LENGTH);
    }

    public float getWidth() {
        return Mth.clamp(0.45F + this.getLength() * 0.03F, 0.45F, 2.4F);
    }

    public float getBonus() {
        return this.bonus;
    }

    public boolean isHovering() {
        return this.entityData.get(HOVER);
    }

    public int shrink(int wanted) {
        int length = (int) this.getLength();
        int taken = Math.min(wanted, length);
        if (taken >= length) {
            if (this.level() instanceof ServerLevel level) {
                FrostQuirk.shatter(level, this.position(), this.getWidth() * 1.5F);
            }
            this.discard();
        } else {
            this.entityData.set(LENGTH, (float) (length - taken));
        }
        return taken;
    }

    public void launch(@Nullable LivingEntity target, float damage) {
        this.target = target;
        this.damage = damage;
        this.flight = 0;
        this.traveled = 0.0D;
        if (this.getOwner() instanceof LivingEntity owner) {
            Vec3 aim = target != null ? target.getBoundingBox().getCenter() : FlameCombat.beamEnd(this.level(), owner, owner.getEyePosition(), owner.getLookAngle(), CONFIG.dragonRange);
            this.direction = this.direction.lerp(aim.subtract(this.position()).normalize(), 0.5D).normalize();
            if (target == null) {
                this.aimPoint = aim;
            }
        }
        this.entityData.set(HOVER, false);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.instance == null || !(this.getOwner() instanceof LivingEntity owner) || !(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }

        float width = this.getWidth();
        if (this.isHovering()) {
            if (!owner.isAlive() || owner.level() != level || owner.distanceToSqr(this) > 4096.0D) {
                FrostQuirk.shatter(level, this.position(), width * 1.5F);
                this.discard();
                return;
            }
            double radius = 3.0D + this.getLength() * 0.12D;
            this.orbit += 0.45D / radius;
            Vec3 wanted = owner.position().add(Math.cos(this.orbit) * radius, owner.getBbHeight() + 2.0D + Math.sin(this.orbit * 0.7D) * 1.5D, Math.sin(this.orbit) * radius);
            Vec3 step = wanted.subtract(this.position()).scale(this.tickCount < 10 ? 0.15D : 0.35D);
            if (step.lengthSqr() > 1.0E-5D) {
                this.direction = step.normalize();
                IcePlyQuirk.face(this, step);
            }
            this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
            if (this.tickCount % 4 == 0) {
                level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), this.getX(), this.getY(), this.getZ(), 2, width * 0.4D, width * 0.4D, width * 0.4D, 0.02D);
            }
            return;
        }

        this.flight++;
        double speed = CONFIG.dragonSpeed / 20.0D;
        Vec3 desired;
        if (this.target != null && this.target.isAlive() && this.target.level() == level) {
            desired = this.target.getBoundingBox().getCenter().subtract(this.position());
        } else if (this.aimPoint != null) {
            desired = this.aimPoint.subtract(this.position());
        } else {
            desired = this.direction;
        }
        if (desired.lengthSqr() > 1.0E-6D) {
            this.direction = this.direction.lerp(desired.normalize(), 0.25D).normalize();
        }
        Vec3 side = FlameCombat.side(this.direction);
        Vec3 weave = side.scale(Math.sin(this.flight * 0.45D) * 0.25D);
        Vec3 step = this.direction.add(weave).normalize().scale(speed);

        double reach = width * 0.7D;
        LivingEntity struck = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().expandTowards(step).inflate(reach),
                other -> FlameCombat.canHit(owner, other)).stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(this))).orElse(null);
        if (struck != null) {
            this.crash(level, owner, struck.getBoundingBox().getCenter());
            return;
        }
        BlockHitResult block = level.clip(new ClipContext(this.position(), this.position().add(step.add(this.direction.scale(reach))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() == HitResult.Type.BLOCK) {
            this.crash(level, owner, block.getLocation());
            return;
        }
        if (this.traveled >= CONFIG.dragonRange + 16.0D || this.flight > 200) {
            this.crash(level, owner, this.position());
            return;
        }

        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
        this.traveled += step.length();
        IcePlyQuirk.face(this, step);
        if (this.flight % 3 == 0) {
            level.sendParticles(TensuraParticleTypes.SNOWFLAKE.get(), this.getX(), this.getY(), this.getZ(), 3, width * 0.4D, width * 0.4D, width * 0.4D, 0.02D);
        }
        if (this.flight % 12 == 0) {
            FrostQuirk.sound(level, this.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.6F);
        }
    }

    private void crash(ServerLevel level, LivingEntity owner, Vec3 at) {
        float width = this.getWidth();
        IcePlyQuirk.impact(level, owner, this.instance, IcePlyQuirk.ICE_DRAGON, at, width * 1.6D + 1.5D, this.damage, this.direction, width * 1.8F);
        FrostQuirk.sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, 0.6F, 1.8F);
        this.discard();
    }

}

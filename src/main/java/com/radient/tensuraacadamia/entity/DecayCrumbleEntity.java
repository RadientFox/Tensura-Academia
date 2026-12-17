package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.regestry.DecayCrumbleEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class DecayCrumbleEntity extends Entity {
    public static final int STATUE_TICKS = 30;
    public static final int CRUMBLE_TICKS = 60;
    public static final int SPAN = STATUE_TICKS + CRUMBLE_TICKS;
    public static final int CREEP_TICKS = 15;

    public static final Set<Integer> HIDDEN = ConcurrentHashMap.newKeySet();
    public static volatile boolean CAPTURING = false;

    public List<float[]> shape;
    public boolean captureTried;

    private static final EntityDataAccessor<Float> BOX_WIDTH =
            SynchedEntityData.defineId(DecayCrumbleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BOX_HEIGHT =
            SynchedEntityData.defineId(DecayCrumbleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> VICTIM_ID =
            SynchedEntityData.defineId(DecayCrumbleEntity.class, EntityDataSerializers.INT);

    public DecayCrumbleEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void spawnFor(ServerLevel level, LivingEntity victim) {
        DecayCrumbleEntity statue = new DecayCrumbleEntity(DecayCrumbleEntities.DECAY_CRUMBLE.get(), level);
        statue.setPos(victim.getX(), victim.getY(), victim.getZ());
        statue.entityData.set(BOX_WIDTH, victim.getBbWidth());
        statue.entityData.set(BOX_HEIGHT, victim.getBbHeight());
        statue.entityData.set(VICTIM_ID, victim.getId());
        level.addFreshEntity(statue);
    }

    public float getBoxWidth() {
        return this.entityData.get(BOX_WIDTH);
    }

    public float getBoxHeight() {
        return this.entityData.get(BOX_HEIGHT);
    }

    public int getVictimId() {
        return this.entityData.get(VICTIM_ID);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOX_WIDTH, 0.6F);
        builder.define(BOX_HEIGHT, 1.8F);
        builder.define(VICTIM_ID, -1);
    }

    private boolean forced;

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.tickCount >= CREEP_TICKS && this.shape != null) {
                HIDDEN.add(this.entityData.get(VICTIM_ID));
            }
            return;
        }

        if (!forced && this.tickCount >= STATUE_TICKS + 12) {
            forced = true;
            Entity victim = ((ServerLevel) this.level()).getEntity(getVictimId());
            if (victim instanceof LivingEntity && !(victim instanceof Player) && !victim.isRemoved()) {
                victim.remove(Entity.RemovalReason.KILLED);
            }
        }

        if (this.tickCount > SPAN + 2) {
            this.discard();
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        HIDDEN.remove(this.entityData.get(VICTIM_ID));
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
package com.radient.tensuraacadamia.quirks.shared;

import com.radient.tensuraacadamia.quirks.homing.HomingQuirk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CloseCombat {
    private CloseCombat() {}

    public static boolean canHit(ServerLevel level, LivingEntity owner, LivingEntity target) {
        return HomingQuirk.isEnemy(owner, target) && (!(owner instanceof Player player && target instanceof Player victim)
                || (level.getServer().isPvpAllowed() && player.canHarmPlayer(victim)));
    }

    public static Vec3 forward(LivingEntity owner) {
        return Vec3.directionFromRotation(0, owner.getYRot());
    }

    public static Vec3 clip(ServerLevel level, Entity owner, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
    }

    public static boolean hasClearPath(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner))
                .getType() == HitResult.Type.MISS;
    }

    public static EntityHitResult rayTarget(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to, float margin) {
        Vec3 end = clip(level, owner, from, to);
        return ProjectileUtil.getEntityHitResult(level, owner, from, end,
                new AABB(from, end).inflate(margin + 0.5),
                entity -> entity instanceof LivingEntity target && target.isPickable() && canHit(level, owner, target),
                margin);
    }

    public static void move(LivingEntity entity, Vec3 vector) {
        entity.setDeltaMovement(vector);
        entity.hurtMarked = true;
    }
}

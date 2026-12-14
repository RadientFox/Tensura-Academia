package com.radient.tensuraacadamia.mixin;

import com.radient.tensuraacadamia.ability.unique.quirks.AirWalkQuirk;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(Entity.class)
public abstract class AirWalkCollisionMixin {

    @Unique
    private static final ThreadLocal<Boolean> tracadamia$airFloor = ThreadLocal.withInitial(() -> false);

    @Inject(method = "collideBoundingBox", at = @At("HEAD"), cancellable = true)
    private static void tracadamia$airFloor(@Nullable Entity entity, Vec3 movement, AABB box, Level level, List<VoxelShape> shapes, CallbackInfoReturnable<Vec3> cir) {
        if (entity == null || tracadamia$airFloor.get()) {
            return;
        }
        VoxelShape floor = AirWalkQuirk.floorShape(entity, movement, box);
        if (floor == null) {
            return;
        }

        List<VoxelShape> extended = new ArrayList<>(shapes.size() + 1);
        extended.addAll(shapes);
        extended.add(floor);
        tracadamia$airFloor.set(true);
        try {
            cir.setReturnValue(Entity.collideBoundingBox(entity, movement, box, level, extended));
        } finally {
            tracadamia$airFloor.set(false);
        }
    }

}

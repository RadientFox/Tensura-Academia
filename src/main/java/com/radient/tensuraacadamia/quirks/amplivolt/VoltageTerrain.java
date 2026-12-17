package com.radient.tensuraacadamia.quirks.amplivolt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class VoltageTerrain {
    static final double CONTACT_HEIGHT = 0.55;
    static final double STEP_UP = 1.25;
    static final double STEP_DOWN = 2.0;

    private VoltageTerrain() {}

    static double underCaster(Level level, Vec3 feet) {
        return floor(level, feet.x, feet.z, feet.y + 0.08, feet.y - 3);
    }

    static double surface(Level level, double x, double z, double base) {
        return floor(level, x, z, base + STEP_UP, base - STEP_DOWN);
    }

    private static double floor(Level level, double x, double z, double top, double bottom) {
        Vec3 from = new Vec3(x, top, z);
        if (!level.hasChunkAt(BlockPos.containing(from))) return Double.NaN;
        var hit = level.clip(new ClipContext(from, new Vec3(x, bottom, z), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP && !hit.isInside()
                ? hit.getLocation().y : Double.NaN;
    }
}

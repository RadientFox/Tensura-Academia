package com.radient.tensuraacadamia.ability.extra.cloning;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;


public class IncubationFluidType extends FluidType {

    public IncubationFluidType() {
        super(FluidType.Properties.create()
                .fallDistanceModifier(0.0F)
                .canExtinguish(true)
                .canConvertToSource(false)
                .supportsBoating(false)
                .canDrown(false)
                .canHydrate(false)
                .pathType(PathType.WATER)
                .adjacentPathType(null)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
    }

}

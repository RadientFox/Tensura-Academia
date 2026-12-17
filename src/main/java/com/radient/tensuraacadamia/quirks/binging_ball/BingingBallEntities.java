package com.radient.tensuraacadamia.quirks.binging_ball;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BingingBallEntities {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TensuraAcadamia.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<BingingBall>> BALL = TYPES.register(
            "binging_ball", () -> EntityType.Builder.<BingingBall>of(BingingBall::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build("tracadamia:binging_ball"));

    private BingingBallEntities() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}

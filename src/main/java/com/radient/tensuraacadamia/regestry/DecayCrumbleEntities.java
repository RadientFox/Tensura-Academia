package com.radient.tensuraacadamia.regestry;

import com.radient.tensuraacadamia.entity.DecayCrumbleEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DecayCrumbleEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "tracadamia");

    public static final DeferredHolder<EntityType<?>, EntityType<DecayCrumbleEntity>> DECAY_CRUMBLE = ENTITIES.register("decay_crumble",
            () -> EntityType.Builder.<DecayCrumbleEntity>of(DecayCrumbleEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .noSummon()
                    .noSave()
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build("tracadamia:decay_crumble"));

    private DecayCrumbleEntities() { }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
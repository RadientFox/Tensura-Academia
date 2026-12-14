package com.radient.tensuraacadamia.race;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.config.race.NomuConfig;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.config.race.RaceConfig;
import io.github.manasmods.tensura.event.TensuraEntityEvents;
import io.github.manasmods.tensura.race.template.DefaultRace;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class NomuRace extends DefaultRace {

    public static final DeferredHolder<ManasRace, ManasRace> NOMU = DeferredHolder.create(RaceAPI.getRaceRegistryKey(), ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "nomu"));

    public NomuRace() {
        super(Difficulty.HARD);
        applyDefaultAttributeModifiers();
    }

    @Override
    public RaceConfig.Default getDefaultConfig() {
        return ConfigRegistry.getConfig(NomuConfig.class).Nomu;
    }

    @Override
    public ManasRace getDefaultEvolution(ManasRaceInstance instance, LivingEntity entity) {
        return null;
    }

    @Override
    public ManasRace getHarvestFestivalEvolution(ManasRaceInstance instance, LivingEntity entity) {
        return null;
    }

    @Override
    public List<ManasRace> getNextEvolutions(ManasRaceInstance instance, LivingEntity entity) {
        return new ArrayList<>();
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(RaceAPI.getRaceRegistryKey(), NOMU.getId(), NomuRace::new);
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        TensuraEntityEvents.AWAKENING_EVENT.register((entity, demonLord) -> isNomu(entity) ? EventResult.interruptFalse() : EventResult.pass());
        TensuraEntityEvents.ENTER_HARVEST_FESTIVAL_EVENT.register((entity, ticks, souls) -> isNomu(entity) ? EventResult.interruptFalse() : EventResult.pass());
    }

    public static boolean isNomu(LivingEntity entity) {
        return NOMU.isBound() && RaceAPI.getRaceFrom(entity).getRace().map(race -> race.getRace() == NOMU.get()).orElse(false);
    }


    public static boolean turn(LivingEntity entity) {
        if (isNomu(entity)) {
            return false;
        }
        return RaceAPI.getRaceFrom(entity).evolveRace(NOMU.get(), Component.translatable("tracadamia.race.nomu.turned").withStyle(ChatFormatting.DARK_RED));
    }

}

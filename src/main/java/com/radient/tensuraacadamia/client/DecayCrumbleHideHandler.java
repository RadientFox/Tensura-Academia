package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.entity.DecayCrumbleEntity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class DecayCrumbleHideHandler {
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<LivingEntity, ?> event) {
        if (DecayCrumbleEntity.CAPTURING) return;
        if (DecayCrumbleEntity.HIDDEN.contains(event.getEntity().getId())) {
            event.setCanceled(true);
        }
    }
}
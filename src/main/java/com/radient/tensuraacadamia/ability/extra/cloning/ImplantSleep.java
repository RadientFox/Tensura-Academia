package com.radient.tensuraacadamia.ability.extra.cloning;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlamePayloads;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class ImplantSleep {

    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "implant_sleep");
    private static final List<Holder<Attribute>> STOPPED = List.of(Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE);
    private static final Set<UUID> ASLEEP = new HashSet<>();

    private ImplantSleep() {
    }

    public static boolean isAsleep(LivingEntity entity) {
        return !entity.level().isClientSide && ASLEEP.contains(entity.getUUID());
    }

    public static void sleep(Player player, Vec3 at) {
        if (ASLEEP.add(player.getUUID())) {
            stop(player, true);
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new CloningPayloads.AsleepPayload(true));
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new FlamePayloads.HoldPayload(at, 3));
        }
        player.fallDistance = 0.0F;
    }

    public static void wake(@Nullable Player player) {
        if (player == null) {
            return;
        }
        ASLEEP.remove(player.getUUID());
        stop(player, false);
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new CloningPayloads.AsleepPayload(false));
            PacketDistributor.sendToPlayer(serverPlayer, new FlamePayloads.HoldPayload(player.position(), 0));
        }
    }

    private static void stop(Player player, boolean on) {
        for (Holder<Attribute> attribute : STOPPED) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            instance.removeModifier(ID);
            if (on) {
                instance.addTransientModifier(new AttributeModifier(ID, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static EventResult blockSkill(LivingEntity entity) {
        return isAsleep(entity) ? EventResult.interruptFalse() : EventResult.pass();
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SkillEvents.ACTIVATE_SKILL.register((instance, entity, keyNumber, mode) -> blockSkill(entity));
            SkillEvents.TOGGLE_SKILL.register((instance, entity) -> blockSkill(entity));
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ASLEEP.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ASLEEP.clear();
    }

}

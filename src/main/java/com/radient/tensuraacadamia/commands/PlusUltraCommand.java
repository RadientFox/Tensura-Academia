package com.radient.tensuraacadamia.commands;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.extra.PlusUltraSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class PlusUltraCommand {

    private PlusUltraCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tra")
                .then(Commands.literal("plusultra")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .then(Commands.argument("percent", DoubleArgumentType.doubleArg(0.0D, 100.0D))
                                                .executes(context -> setMeter(context.getSource(), EntityArgument.getEntities(context, "targets"), DoubleArgumentType.getDouble(context, "percent"))))))));
    }

    private static int setMeter(CommandSourceStack source, Collection<? extends Entity> targets, double percent) {
        int count = 0;

        for (Entity target : targets) {
            if (!(target instanceof LivingEntity living)) {
                continue;
            }

            ManasSkillInstance instance = PlusUltraSkill.getPlusUltra(living).orElse(null);
            if (instance == null) {
                continue;
            }

            PlusUltraSkill.setMeter(instance, living, percent);
            count++;
        }

        if (count == 0) {
            source.sendFailure(Component.literal("Target doesn't have Plus Ultra"));
            return 0;
        }

        int total = count;
        source.sendSuccess(() -> Component.literal("Set Plus Ultra to " + percent + "% for " + total + " target"), true);
        return count;
    }

}

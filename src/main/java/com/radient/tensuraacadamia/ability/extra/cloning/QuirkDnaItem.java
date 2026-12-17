package com.radient.tensuraacadamia.ability.extra.cloning;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class QuirkDnaItem extends Item {

    public QuirkDnaItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResourceLocation quirk) {
        ItemStack stack = new ItemStack(CloningRegistry.QUIRK_DNA.get());
        stack.set(CloningRegistry.QUIRK.get(), quirk);
        return stack;
    }

    public static @Nullable ResourceLocation getQuirk(ItemStack stack) {
        return stack.is(CloningRegistry.QUIRK_DNA.get()) ? stack.get(CloningRegistry.QUIRK.get()) : null;
    }

    public static Component quirkName(@Nullable ResourceLocation quirk) {
        ManasSkill skill = quirk == null ? null : SkillAPI.getSkillRegistry().get(quirk);
        return skill == null ? Component.translatable("item.tracadamia.quirk_dna.unknown") : skill.getName();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tracadamia.quirk_dna.type", quirkName(getQuirk(stack))).withStyle(ChatFormatting.GRAY));
    }

}

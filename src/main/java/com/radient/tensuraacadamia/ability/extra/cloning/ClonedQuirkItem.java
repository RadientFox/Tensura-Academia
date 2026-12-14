package com.radient.tensuraacadamia.ability.extra.cloning;

import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class ClonedQuirkItem extends Item {

    private static final QuirkSkillsConfig.QuirkCloning CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).QuirkCloning;

    public ClonedQuirkItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResourceLocation quirk) {
        ItemStack stack = new ItemStack(CloningRegistry.CLONED_QUIRK.get());
        stack.set(CloningRegistry.QUIRK.get(), quirk);
        return stack;
    }

    public static @Nullable ResourceLocation getQuirk(ItemStack stack) {
        return stack.is(CloningRegistry.CLONED_QUIRK.get()) ? stack.get(CloningRegistry.QUIRK.get()) : null;
    }

    private static boolean hasAllForOne(Player player) {
        return SkillAPI.getSkillsFrom(player).getSkill(QuirkSkills.ALL_FOR_ONE.get()).isPresent();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (getQuirk(stack) == null || !hasAllForOne(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.use_sequencer").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return Math.max(1, (int) Math.round(CONFIG.stockpileSeconds * 20.0D));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ResourceLocation quirk = getQuirk(stack);
        if (quirk != null && entity instanceof ServerPlayer player && QuirkCloningSkill.stockpile(player, quirk)) {
            stack.consume(1, player);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tracadamia.cloned_quirk.type", QuirkDnaItem.quirkName(getQuirk(stack))).withStyle(ChatFormatting.GRAY));
    }

}

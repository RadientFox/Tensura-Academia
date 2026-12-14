package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.extra.PlusUltraSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.particle.option.SimpleAuraParticleOptions;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class PlusUltraClient {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("boss_bar/yellow_background");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("boss_bar/yellow_progress");
    private static final ResourceLocation FLASH = ResourceLocation.withDefaultNamespace("boss_bar/white_progress");
    private static final int BAR_WIDTH = 60;
    private static final RandomSource RANDOM = RandomSource.create();

    private PlusUltraClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }

        for (Player player : level.players()) {
            int tier = PlusUltraSkill.getTier(player);
            if (tier > 0 && !player.isInvisible()) {
                aura(level, player, tier / 100.0F);
            }
        }
    }

    private static void aura(ClientLevel level, Player player, float power) {
        for (int i = 0; i < 1 + Math.round(power * 2.0F); i++) {
            level.addParticle(new SimpleAuraParticleOptions(1.0F, 0.85F, 0.29F, 0.7F, 0.9F + power * 0.7F, 0.0F, 10), player.getRandomX(0.6D), player.getRandomY(), player.getRandomZ(0.6D), 0.0D, 0.08D + power * 0.06D, 0.0D);
        }
        if (power >= 0.5F && RANDOM.nextFloat() < power * 0.15F) {
            level.addParticle(TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get(), player.getRandomX(0.8D), player.getRandomY(), player.getRandomZ(0.8D), 0.0D, 0.0D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.level == null) {
            return;
        }

        ManasSkillInstance instance = PlusUltraSkill.getPlusUltra(player).orElse(null);
        double meter = PlusUltraSkill.getMeter(instance);
        boolean active = PlusUltraSkill.getTier(player) > 0;
        if (!showsMeter(player, instance)) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 91 + 6;
        int y = graphics.guiHeight() - 13 - 8 * (FlameClient.getHeatBars(player) + FrostClient.getColdBars(player));
        graphics.blitSprite(BACKGROUND, 182, 5, 0, 0, x, y, BAR_WIDTH - 3, 5);
        graphics.blitSprite(BACKGROUND, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, 3, 5);
        int fill = Mth.clamp((int) Math.round(BAR_WIDTH * meter / 100.0D), 0, BAR_WIDTH);
        ResourceLocation progress = active && minecraft.level.getGameTime() / 6L % 2L == 0L ? FLASH : PROGRESS;
        if (fill > 0) {
            graphics.blitSprite(progress, 182, 5, 0, 0, x, y, Math.min(fill, BAR_WIDTH - 3), 5);
            if (fill > BAR_WIDTH - 3) {
                graphics.blitSprite(progress, 182, 5, 179, 0, x + BAR_WIDTH - 3, y, fill - (BAR_WIDTH - 3), 5);
            }
        }
        for (int mark = 1; mark < 10; mark++) {
            int at = x + BAR_WIDTH * mark / 10;
            graphics.fill(at, y + 1, at + 1, y + 4, 0x66000000);
        }
    }

    private static boolean showsMeter(Player player, @Nullable ManasSkillInstance instance) {
        return instance != null && (PlusUltraSkill.getMeter(instance) > 0.0D || PlusUltraSkill.getTier(player) > 0);
    }

    public static int getUltraBars(Player player) {
        return showsMeter(player, PlusUltraSkill.getPlusUltra(player).orElse(null)) ? 1 : 0;
    }

}

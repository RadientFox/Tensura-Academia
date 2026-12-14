package com.radient.tensuraacadamia.client;

import com.radient.tensuraacadamia.ability.unique.quirks.WarpingQuirk;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

//Im probaly gonna reuse this for another quirk
public class WarpWheelScreen extends WheelScreen {

    private static final int NAME_WIDTH = 120;

    private final int wheel;
    private final List<WarpingQuirk.WheelEntry> entries;
    private final @Nullable UUID chosen;
    private @Nullable WarpingQuirk.WheelEntry first;

    public WarpWheelScreen(WarpingQuirk.WheelPayload payload) {
        super(Component.translatable(switch (payload.wheel()) {
            case WarpingQuirk.WHEEL_GOOP -> "tracadamia.skill.mode.warping.goop_defense";
            case WarpingQuirk.WHEEL_EMERGENCY -> "tracadamia.skill.mode.warping.emergency_exit";
            default -> "tracadamia.skill.mode.warping.warping";
        }));
        this.wheel = payload.wheel();
        this.entries = payload.entries();
        this.chosen = payload.chosen().orElse(null);
    }

    private Component getName(WarpingQuirk.WheelEntry entry) {
        return entry.kind() == WarpingQuirk.SELF ? Component.translatable("tracadamia.skill.warping.you") : Component.literal(entry.name());
    }

    @Override
    protected int getCount() {
        return this.entries.size();
    }

    @Override
    protected Component getName(int index) {
        return Component.literal(this.font.plainSubstrByWidth(getName(this.entries.get(index)).getString(), NAME_WIDTH));
    }

    @Override
    protected Shade getShade(int index) {
        WarpingQuirk.WheelEntry entry = this.entries.get(index);
        return entry.equals(this.first) ? Shade.PICKED : entry.id().equals(this.chosen) ? Shade.CHOSEN : Shade.PLAIN;
    }

    @Override
    protected List<FormattedCharSequence> getInfo(int hovered) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (int line = 0; line < 2; line++) {
            Component hint = getHint(line);
            if (hint != null) {
                lines.add((line == 0 ? hint : hint.copy().withStyle(ChatFormatting.GRAY)).getVisualOrderText());
            }
        }
        if (getCount() > PER_RING && hovered >= 0) {
            lines.add(nameLine(hovered));
        } else {
            lines.addAll(listNames(hovered, getCount() <= PER_RING));
        }
        return lines;
    }

    private @Nullable Component getHint(int line) {
        return switch (this.wheel) {
            case WarpingQuirk.WHEEL_GOOP -> line == 0 ? Component.translatable("tracadamia.skill.warping.pick_goop") : Component.translatable("tracadamia.skill.warping.pick_goop_random");
            case WarpingQuirk.WHEEL_EMERGENCY -> line == 0 ? Component.translatable("tracadamia.skill.warping.pick_emergency") : null;
            default -> this.first == null
                    ? line == 0 ? Component.translatable("tracadamia.skill.warping.pick_subject") : null
                    : line == 0 ? Component.translatable("tracadamia.skill.warping.pick_destination", getName(this.first)) : Component.translatable("tracadamia.skill.warping.back");
        };
    }

    @Override
    protected void drawCore(GuiGraphics graphics, int x, int y, int size) {
        if (this.first != null) {
            drawFace(graphics, this.first, x, y, size);
        }
    }

    @Override
    protected void drawIcon(GuiGraphics graphics, int index, int x, int y, int size) {
        drawFace(graphics, this.entries.get(index), x, y, size);
    }

    private void drawFace(GuiGraphics graphics, WarpingQuirk.WheelEntry entry, int x, int y, int size) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entry.kind() != WarpingQuirk.CREATURE) {
            ClientPacketListener connection = minecraft.getConnection();
            PlayerInfo info = connection == null ? null : connection.getPlayerInfo(entry.id());
            PlayerSkin skin = info == null ? DefaultPlayerSkin.get(entry.id()) : info.getSkin();
            PlayerFaceRenderer.draw(graphics, skin, x, y, size);
            return;
        }

        if (minecraft.level != null && minecraft.level.getEntity(entry.entityId()) instanceof LivingEntity living) {
            int scale = Math.max(2, (int) (size * 0.8F / Math.max(living.getBbHeight(), living.getBbWidth())));
            InventoryScreen.renderEntityInInventoryFollowsAngle(graphics, x, y, x + size, y + size, scale, 0.0F, 0.6F, 0.0F, living);
            return;
        }

        graphics.drawCenteredString(this.font, entry.name().isEmpty() ? "?" : entry.name().substring(0, 1).toUpperCase(), x + size / 2, y + size / 2 - 4, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && this.first != null) {
            this.first = null;
            click(0.8F);
            return true;
        }

        int index = getHovered(mouseX, mouseY);
        if (button != 0 || index < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        WarpingQuirk.WheelEntry entry = this.entries.get(index);
        if (this.wheel != WarpingQuirk.WHEEL_WARP) {
            choose(entry.id(), entry.id());
        } else if (this.first == null) {
            this.first = entry;
            click(1.2F);
        } else if (this.first.id().equals(entry.id())) {
            this.first = null;
            click(0.8F);
        } else {
            choose(this.first.id(), entry.id());
        }
        return true;
    }

    private void choose(UUID first, UUID second) {
        PacketDistributor.sendToServer(new WarpingQuirk.WheelChoicePayload(this.wheel, first, second));
        click(1.0F);
        this.onClose();
    }

}

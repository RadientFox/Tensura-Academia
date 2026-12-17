package com.radient.tensuraacadamia.client.cloning;

import com.radient.tensuraacadamia.ability.extra.cloning.CloningPayloads;
import com.radient.tensuraacadamia.ability.extra.cloning.QuirkDnaItem;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class ClonesScreen extends Screen {

    private static final int WIDTH = 260;
    private static final int ROW = 26;
    private static final int TOP = 44;

    private List<CloningPayloads.Entry> entries;
    private int scroll;

    public ClonesScreen(List<CloningPayloads.Entry> entries) {
        super(Component.translatable("tracadamia.gui.quirk_cloning.title"));
        this.entries = new ArrayList<>(entries);
    }

    public void setEntries(List<CloningPayloads.Entry> entries) {
        this.entries = new ArrayList<>(entries);
        rebuild();
    }

    private int visibleRows() {
        return Math.max(3, (this.height - TOP - 16) / ROW);
    }

    private int left() {
        return (this.width - WIDTH) / 2;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.entries.size() - visibleRows()));
        int rows = Math.min(visibleRows(), this.entries.size() - this.scroll);
        for (int row = 0; row < rows; row++) {
            CloningPayloads.Entry entry = this.entries.get(this.scroll + row);
            Button button = Button.builder(Component.translatable("tracadamia.gui.quirk_cloning.clone"), pressed -> PacketDistributor.sendToServer(new CloningPayloads.ClonePayload(entry.quirk(), entry.recipe())))
                    .bounds(left() + WIDTH - 56, TOP + row * ROW + 4, 50, 18)
                    .build();
            button.active = entry.ready();
            addRenderableWidget(button);
        }
    }

    private static Component needs(CloningPayloads.Entry entry) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < entry.needs().size(); i++) {
            CloningPayloads.Need need = entry.needs().get(i);
            if (i > 0) {
                text.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            MutableComponent part = need.have() < 0
                    ? Component.translatable("tracadamia.gui.quirk_cloning.yours", QuirkDnaItem.quirkName(need.dna()))
                    : Component.translatable("tracadamia.gui.quirk_cloning.amount", QuirkDnaItem.quirkName(need.dna()), need.have(), need.amount());
            text.append(part.withStyle(need.met() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        return text;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = left();
        int rows = Math.min(visibleRows(), this.entries.size() - this.scroll);
        int bottom = TOP + Math.max(1, rows) * ROW + 6;
        graphics.fill(left - 4, TOP - 34, left + WIDTH + 4, bottom, 0xD0101010);
        graphics.renderOutline(left - 4, TOP - 34, WIDTH + 8, bottom - TOP + 34, 0xFF5A5A5A);

        if (this.entries.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("tracadamia.gui.quirk_cloning.empty"), this.width / 2, TOP + 9, 0xA0A0A0);
            return;
        }
        for (int row = 0; row < rows; row++) {
            CloningPayloads.Entry entry = this.entries.get(this.scroll + row);
            int y = TOP + row * ROW;
            if (row % 2 == 0) {
                graphics.fill(left, y, left + WIDTH, y + ROW, 0x30FFFFFF);
            }
            ManasSkill skill = SkillAPI.getSkillRegistry().get(entry.quirk());
            ResourceLocation icon = skill == null ? null : skill.getSkillIcon();
            if (icon != null) {
                graphics.blit(icon, left + 4, y + 5, 0, 0, 16, 16, 16, 16);
            }
            graphics.drawString(this.font, QuirkDnaItem.quirkName(entry.quirk()), left + 24, y + 4, 0xFFFFFF);
            graphics.drawString(this.font, needs(entry), left + 24, y + 15, 0xFFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, TOP - 28, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.translatable("tracadamia.gui.quirk_cloning.hint"), this.width / 2, TOP - 16, 0x909090);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D) {
            this.scroll -= (int) Math.signum(scrollY);
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}

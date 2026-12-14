package com.radient.tensuraacadamia.client.cloning;

import com.radient.tensuraacadamia.ability.extra.cloning.CloningPayloads;
import com.radient.tensuraacadamia.ability.extra.cloning.DnaSequencerBlockEntity;
import com.radient.tensuraacadamia.ability.extra.cloning.DnaSequencerMenu;
import com.radient.tensuraacadamia.ability.extra.cloning.QuirkDnaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


public class DnaSequencerScreen extends AbstractContainerScreen<DnaSequencerMenu> {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/horse.png");
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int INFO_X = 82;
    private static final int INFO_WIDTH = 86;
    private static final int TEXT = 0x404040;

    public DnaSequencerScreen(DnaSequencerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private @Nullable CloningPayloads.SequencerPayload status() {
        return CloningPayloads.clientStatus(this.menu.containerId);
    }

    private @Nullable LivingEntity subject(@Nullable CloningPayloads.SequencerPayload status) {
        if (status == null || status.subjectId() < 0 || this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        Entity entity = this.minecraft.level.getEntity(status.subjectId());
        return entity instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        graphics.blitSprite(SLOT, this.leftPos + 7, this.topPos + 17, 18, 18);

        CloningPayloads.SequencerPayload status = status();
        LivingEntity subject = subject(status);
        if (subject != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, this.leftPos + 26, this.topPos + 18, this.leftPos + 78, this.topPos + 70, 17, 0.25F, mouseX, mouseY, subject);
        }
        if (status != null && status.code() == DnaSequencerBlockEntity.RUNNING) {
            int x = this.leftPos + INFO_X;
            int y = this.topPos + 63;
            int filled = (int) (INFO_WIDTH * Math.min(1.0F, status.progress() / (float) Math.max(1, status.duration())));
            graphics.fill(x, y, x + INFO_WIDTH, y + 5, 0xFF2B2B2B);
            graphics.fill(x, y, x + filled, y + 5, 0xFF4FD64A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        CloningPayloads.SequencerPayload status = status();
        if (status == null) {
            return;
        }

        boolean hasSubject = status.subjectId() >= 0;
        Component name = hasSubject ? Component.literal(status.subjectName()) : Component.translatable("tracadamia.gui.dna_sequencer.no_subject");
        graphics.drawString(this.font, this.font.plainSubstrByWidth(name.getString(), INFO_WIDTH), INFO_X, 19, TEXT, false);
        graphics.drawString(this.font, Component.translatable("tracadamia.gui.dna_sequencer.success", hasSubject ? status.success() + "%" : "-"), INFO_X, 29, 0x2E7D32, false);
        graphics.drawString(this.font, Component.translatable("tracadamia.gui.dna_sequencer.nomu", hasSubject ? status.nomu() + "%" : "-"), INFO_X, 39, 0x8E1F1F, false);
        if (hasSubject) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(quirkList(status).getString(), INFO_WIDTH), INFO_X, 49, TEXT, false);
        }

        if (status.code() != DnaSequencerBlockEntity.RUNNING) {
            graphics.pose().pushPose();
            graphics.pose().translate(INFO_X, 62, 0.0F);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.drawString(this.font, statusText(status), 0, 0, status.code() == DnaSequencerBlockEntity.READY ? 0x2E7D32 : 0x8E1F1F, false);
            graphics.pose().popPose();
        }
    }

    private static Component quirkList(CloningPayloads.SequencerPayload status) {
        if (status.quirks().isEmpty()) {
            return Component.translatable("tracadamia.gui.dna_sequencer.quirks", Component.translatable("tracadamia.gui.dna_sequencer.none"));
        }
        List<String> names = new ArrayList<>();
        for (ResourceLocation quirk : status.quirks()) {
            names.add(QuirkDnaItem.quirkName(quirk).getString());
        }
        return Component.translatable("tracadamia.gui.dna_sequencer.quirks", String.join(", ", names));
    }

    private static Component statusText(CloningPayloads.SequencerPayload status) {
        return Component.translatable(switch (status.code()) {
            case DnaSequencerBlockEntity.NO_CLONE -> "tracadamia.gui.dna_sequencer.no_clone";
            case DnaSequencerBlockEntity.NO_VAT -> "tracadamia.gui.dna_sequencer.no_vat";
            case DnaSequencerBlockEntity.NO_SUBJECT -> "tracadamia.gui.dna_sequencer.no_subject_vat";
            case DnaSequencerBlockEntity.HAS_QUIRK -> "tracadamia.gui.dna_sequencer.has_quirk";
            default -> "tracadamia.gui.dna_sequencer.ready";
        });
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        CloningPayloads.SequencerPayload status = status();
        int x = mouseX - this.leftPos;
        int y = mouseY - this.topPos;
        if (status != null && status.subjectId() >= 0 && x >= 26 && x < 170 && y >= 18 && y < 71) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(status.subjectName()));
            lines.add(Component.translatable("tracadamia.gui.dna_sequencer.quirks", status.quirks().isEmpty() ? Component.translatable("tracadamia.gui.dna_sequencer.none") : Component.empty()).withStyle(ChatFormatting.GRAY));
            for (ResourceLocation quirk : status.quirks()) {
                lines.add(Component.literal(" ").append(QuirkDnaItem.quirkName(quirk)).withStyle(ChatFormatting.GRAY));
            }
            if (status.code() == DnaSequencerBlockEntity.RUNNING) {
                lines.add(Component.translatable("tracadamia.gui.dna_sequencer.running", status.progress() * 100 / Math.max(1, status.duration())).withStyle(ChatFormatting.GREEN));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

}

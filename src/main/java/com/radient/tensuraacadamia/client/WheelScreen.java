package com.radient.tensuraacadamia.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public abstract class WheelScreen extends Screen {

    protected static final int PER_RING = 8;
    protected static final int INFO_WIDTH = 280;
    private static final int PER_PAGE = PER_RING * 3;
    private static final float CORE = 20.0F;
    private static final float GAP = 4.0F;
    private static final float WEDGE_START = 23.0F;
    private static final float WEDGE_END = 70.0F;
    private static final float RING_START = 28.0F;
    private static final float RING_WIDTH = 22.0F;
    private static final float TOP = -90.0F;
    private static final float TRIM = 1.5F;
    private static final float ARC_STEP = 5.0F;
    private static final float MIN_SCALE = 0.5F;
    private static final float GROWTH = 4.0F / 3.0F;
    private static final int CORE_ICON = 24;
    private static final int LARGE_ICON = 24;
    private static final int ICON = 18;
    private static final int RING_ICON = 12;
    private static final int LARGE_COUNT = 4;
    private static final int TITLE_ROOM = 14;
    private static final int MARGIN = 4;
    private static final int INFO_GAP = 6;
    private static final int INFO_BOTTOM = 26;
    private static final int LINE = 11;
    private static final int MIN_LINES = 5;
    private static final int MESSAGE_Y = 74;
    private static final int HIGHLIGHT = 0x969CD5F5;
    private static final String SEPARATOR = "  |  ";

    protected enum Shade {
        PLAIN(0x8E000000, 0xAAAAAA),
        CHOSEN(0x8E404040, 0xFFAA00),
        PICKED(0x5A9CD5F5, 0x9CD5F5),
        LOCKED(0xBD000000, 0x555555);

        private final int fill;
        private final int text;

        Shade(int fill, int text) {
            this.fill = fill;
            this.text = text;
        }
    }

    private record Slice(float inner, float outer, float start, float size) {

        private float getMiddle() {
            return (this.start + this.size / 2.0F) * Mth.DEG_TO_RAD;
        }

        private boolean contains(double distance, double angle) {
            return distance > this.inner - GAP / 2.0F && distance <= this.outer + GAP / 2.0F && Mth.positiveModulo(angle - this.start, 360.0D) < this.size;
        }

    }

    private float scale = 1.0F;
    private int page;
    private float bottom;

    protected WheelScreen(Component title) {
        super(title);
    }

    protected abstract int getCount();

    protected abstract Component getName(int index);

    protected abstract Shade getShade(int index);

    protected abstract List<FormattedCharSequence> getInfo(int hovered);

    protected abstract void drawIcon(GuiGraphics graphics, int index, int x, int y, int size);

    protected void drawCore(GuiGraphics graphics, int x, int y, int size) {
    }

    @Override
    protected void init() {
        arrange();
    }

    protected void arrange() {
        if (this.font == null) {
            return;
        }

        this.page = Mth.clamp(this.page, 0, getPages() - 1);
        int lines = MIN_LINES;
        for (int index = -1; index < getCount(); index++) {
            lines = Math.max(lines, getInfo(index).size());
        }
        if (getPages() > 1) {
            lines++;
        }
        float reach = getReach(Math.min(PER_PAGE, getCount()));
        float above = (this.height / 2.0F - MARGIN) / (reach + TITLE_ROOM);
        float below = (this.height / 2.0F - INFO_BOTTOM) / (reach + INFO_GAP + lines * LINE);
        this.scale = Mth.clamp(Math.min(above, below), MIN_SCALE, 1.0F);
    }

    private boolean hasRings() {
        return getCount() > PER_RING;
    }

    private int getPages() {
        return Math.max(1, Mth.positiveCeilDiv(getCount(), PER_PAGE));
    }

    private int getShown() {
        return Math.min(PER_PAGE, getCount() - this.page * PER_PAGE);
    }

    private float getReach(int shown) {
        return hasRings() ? RING_START + Mth.positiveCeilDiv(shown, PER_RING) * (RING_WIDTH + GAP) - GAP : WEDGE_END;
    }

    private Slice getSlice(int slot) {
        if (!hasRings()) {
            float size = 360.0F / getShown();
            return new Slice(WEDGE_START, WEDGE_END, TOP + (slot - 0.5F) * size, size);
        }

        int ring = slot / PER_RING;
        float size = 360.0F / Math.min(PER_RING, getShown() - ring * PER_RING);
        float inner = RING_START + ring * (RING_WIDTH + GAP);
        return new Slice(inner, inner + RING_WIDTH, TOP + slot % PER_RING * size, size);
    }

    protected int getHovered(double mouseX, double mouseY) {
        double x = mouseX - this.width / 2.0D;
        double y = mouseY - this.height / 2.0D;
        double distance = Math.sqrt(x * x + y * y) / this.scale;
        double angle = Math.toDegrees(Math.atan2(y, x));
        for (int slot = 0; slot < getShown(); slot++) {
            if (getSlice(slot).contains(distance, angle)) {
                return this.page * PER_PAGE + slot;
            }
        }
        return -1;
    }

    protected List<FormattedCharSequence> listNames(int hovered, boolean all) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        MutableComponent line = Component.empty();
        int gap = this.font.width(SEPARATOR);
        int used = 0;
        for (int index = 0; index < getCount(); index++) {
            Shade shade = getShade(index);
            if (!all && shade != Shade.CHOSEN) {
                continue;
            }

            Component name = getName(index).copy().withColor(index == hovered ? 0xFFFFFF : shade.text);
            int width = this.font.width(name);
            if (used > 0 && used + gap + width > INFO_WIDTH) {
                lines.add(line.getVisualOrderText());
                line = Component.empty();
                used = 0;
            }
            if (used > 0) {
                line.append(Component.literal(SEPARATOR).withStyle(ChatFormatting.DARK_GRAY));
                used += gap;
            }
            line.append(name);
            used += width;
        }
        if (used > 0) {
            lines.add(line.getVisualOrderText());
        }
        return lines;
    }

    protected FormattedCharSequence nameLine(int index) {
        return getName(index).copy().append(Component.literal(" (" + (index + 1) + " / " + getCount() + ")").withStyle(ChatFormatting.GRAY)).getVisualOrderText();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int hovered = getHovered(mouseX, mouseY);
        int first = this.page * PER_PAGE;
        drawArc(graphics, 0.0F, CORE, 0.0F, 360.0F, Shade.PLAIN.fill);
        for (int slot = 0; slot < getShown(); slot++) {
            Slice slice = getSlice(slot);
            Shade shade = getShade(first + slot);
            int color = first + slot != hovered ? shade.fill : shade == Shade.LOCKED ? Shade.PICKED.fill : HIGHLIGHT;
            drawArc(graphics, slice.inner(), slice.outer(), slice.start() + TRIM, slice.start() + slice.size() - TRIM, color);
        }
        graphics.flush();

        int core = Math.round(CORE_ICON * this.scale);
        drawCore(graphics, (this.width - core) / 2, (this.height - core) / 2, core);
        int icon = hasRings() ? RING_ICON : getShown() <= LARGE_COUNT ? LARGE_ICON : ICON;
        for (int slot = 0; slot < getShown(); slot++) {
            Slice slice = getSlice(slot);
            float distance = (slice.inner() + slice.outer()) / 2.0F * this.scale;
            int size = Math.round(icon * this.scale * (first + slot == hovered ? GROWTH : 1.0F));
            int x = Math.round(this.width / 2.0F + Mth.cos(slice.getMiddle()) * distance - size / 2.0F);
            int y = Math.round(this.height / 2.0F + Mth.sin(slice.getMiddle()) * distance - size / 2.0F);
            drawIcon(graphics, first + slot, x, y, size);
        }

        List<FormattedCharSequence> lines = new ArrayList<>(getInfo(hovered));
        if (getPages() > 1) {
            lines.add(Component.translatable("tracadamia.gui.wheel.page", this.page + 1, getPages()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
        }
        int reach = Mth.ceil(getReach(getShown()));
        graphics.pose().pushPose();
        graphics.pose().translate(this.width / 2, this.height / 2, 0.0F);
        graphics.pose().scale(this.scale, this.scale, 1.0F);
        graphics.drawCenteredString(this.font, this.title, 0, -reach - TITLE_ROOM, 0xFFFFFF);
        for (int line = 0; line < lines.size(); line++) {
            graphics.drawCenteredString(this.font, lines.get(line), 0, reach + INFO_GAP + line * LINE, 0xFFFFFF);
        }
        graphics.pose().popPose();
        this.bottom = this.height / 2.0F + (reach + INFO_GAP + lines.size() * LINE) * this.scale;
    }

    private void drawArc(GuiGraphics graphics, float inner, float outer, float start, float end, int color) {
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        int steps = Math.max(2, Mth.ceil((end - start) / ARC_STEP));
        for (int step = 0; step < steps; step++) {
            float from = Mth.lerp(step / (float) steps, start, end) * Mth.DEG_TO_RAD;
            float to = Mth.lerp((step + 1) / (float) steps, start, end) * Mth.DEG_TO_RAD;
            addPoint(buffer, pose, from, inner, color);
            addPoint(buffer, pose, to, inner, color);
            addPoint(buffer, pose, to, outer, color);
            addPoint(buffer, pose, from, outer, color);
        }
    }

    private void addPoint(VertexConsumer buffer, Matrix4f pose, float angle, float distance, int color) {
        buffer.addVertex(pose, this.width / 2.0F + Mth.cos(angle) * distance * this.scale, this.height / 2.0F + Mth.sin(angle) * distance * this.scale, 0.0F).setColor(color);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0.0D || getPages() <= 1) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        this.page = Math.floorMod(this.page - Mth.sign(scrollY), getPages());
        return true;
    }

    protected static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (!(Minecraft.getInstance().screen instanceof WheelScreen wheel)) {
            return;
        }

        boolean covered = event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE) && wheel.bottom > wheel.height - MESSAGE_Y;
        if (covered || event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

}

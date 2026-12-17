package com.radient.tensuraacadamia.client.neworder;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.neworder.NewOrderPayloads;
import com.radient.tensuraacadamia.ability.unique.quirks.neworder.NewOrderRule;
import com.radient.tensuraacadamia.ability.unique.quirks.neworder.NewOrderRules;
import com.radient.tensuraacadamia.client.WheelScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class NewOrderWheelScreen extends WheelScreen {

    private static final int ITEM = 16;
    private static final int KEYS = 10;

    private record Entry(NewOrderRule rule, int slot) {}

    private NewOrderPayloads.RulesPayload state;
    private final List<Entry> entries = new ArrayList<>();
    private long received;

    public NewOrderWheelScreen(NewOrderPayloads.RulesPayload state) {
        super(Component.translatable("tracadamia.skill.new_order"));
        update(state);
    }

    public void update(NewOrderPayloads.RulesPayload state) {
        this.state = state;
        Minecraft minecraft = Minecraft.getInstance();
        this.received = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        this.entries.clear();
        if (state.kind() == NewOrderRule.NONE) {
            for (int slot = 0; slot < state.rules().size(); slot++) {
                this.entries.add(new Entry(getRule(state.rules().get(slot)), slot));
            }
        } else {
            for (NewOrderRule rule : NewOrderRule.values()) {
                if (rule.getKind() == state.kind()) {
                    this.entries.add(new Entry(rule, getSlot(rule)));
                }
            }
        }
        arrange();
    }

    private static NewOrderRule getRule(NewOrderPayloads.RuleEntry entry) {
        NewOrderRule rule = NewOrderRule.byIndex(entry.rule());
        return rule == null ? NewOrderRule.ENHANCE : rule;
    }

    private int getSlot(NewOrderRule rule) {
        int found = -1;
        for (int slot = 0; slot < this.state.rules().size(); slot++) {
            NewOrderPayloads.RuleEntry entry = this.state.rules().get(slot);
            if (getRule(entry) != rule) {
                continue;
            }
            if (rule.getKind() != NewOrderRule.ENTITY || entry.target().getString().equals(this.state.name().getString())) {
                return slot;
            }
            if (found < 0) {
                found = slot;
            }
        }
        return rule.getKind() == NewOrderRule.ENTITY ? -1 : found;
    }

    private static ResourceLocation getIcon(NewOrderRule rule) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "new_order/" + rule.getId());
    }

    private Item getBlockItem() {
        ResourceLocation id = ResourceLocation.tryParse(this.state.block());
        Item item = id == null ? Items.AIR : BuiltInRegistries.BLOCK.get(id).asItem();
        return item == Items.AIR ? Items.DIRT : item;
    }

    private @Nullable Component getBlocker(Entry entry) {
        if (this.state.kind() == NewOrderRule.NONE) {
            return Component.translatable("tracadamia.skill.new_order.no_name");
        }
        if ((entry.rule() == NewOrderRule.REBEL || entry.rule() == NewOrderRule.WILL_DIE) && !this.state.mastered()) {
            return Component.translatable("tracadamia.skill.new_order.needs_mastery");
        }
        if (entry.slot() >= 0) {
            return Component.translatable("tracadamia.skill.new_order.already", entry.rule().getName());
        }
        return null;
    }

    private boolean canRevoke(Entry entry) {
        return entry.slot() >= 0 && (entry.rule() != NewOrderRule.REBEL || this.state.rules().get(entry.slot()).rebelTicks() < 0);
    }

    private long getRebelSeconds(NewOrderPayloads.RuleEntry entry) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? this.received : minecraft.level.getGameTime();
        return (Math.max(0L, entry.rebelTicks() - (now - this.received)) + 19L) / 20L;
    }

    private Component describe(NewOrderPayloads.RuleEntry entry) {
        NewOrderRule rule = getRule(entry);
        MutableComponent text = rule.getKind() == NewOrderRule.ENTITY ? Component.translatable("tracadamia.skill.new_order.rule_on", rule.getName(), entry.target()) : rule.getName().copy();
        if (entry.rebelTicks() >= 0) {
            text = Component.translatable("tracadamia.skill.new_order.seconds", text, getRebelSeconds(entry));
        }
        return text;
    }

    @Override
    protected int getCount() {
        return this.entries.size();
    }

    @Override
    protected Component getName(int index) {
        Entry entry = this.entries.get(index);
        return entry.slot() >= 0 ? describe(this.state.rules().get(entry.slot())) : entry.rule().getName();
    }

    @Override
    protected Shade getShade(int index) {
        Entry entry = this.entries.get(index);
        return entry.slot() >= 0 ? Shade.CHOSEN : getBlocker(entry) == null ? Shade.PLAIN : Shade.LOCKED;
    }

//    private Component getInEffect() {
//        if (this.state.rules().isEmpty()) {
//            return Component.translatable("tracadamia.skill.new_order.in_effect_none");
//        }
//
//        MutableComponent rules = Component.empty();
//        for (int slot = 0; slot < this.state.rules().size(); slot++) {
//            if (slot > 0) {
//                rules.append(", ");
//            }
//            rules.append(describe(this.state.rules().get(slot)));
//        }
//        return Component.translatable("tracadamia.skill.new_order.in_effect", rules);
//    }

    @Override
    protected List<FormattedCharSequence> getInfo(int hovered) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (hovered < 0) {
            boolean named = this.state.kind() != NewOrderRule.NONE;
            lines.add(Component.translatable(named ? "tracadamia.skill.new_order.pick" : "tracadamia.skill.new_order.no_name", this.state.name()).getVisualOrderText());
            lines.addAll(listNames(hovered, getCount() <= PER_RING));
            return lines;
        }

        Entry entry = this.entries.get(hovered);
        lines.add(nameLine(hovered));
        lines.addAll(this.font.split(entry.rule().getDescription().withStyle(ChatFormatting.GRAY), INFO_WIDTH));
        Component blocker = getBlocker(entry);
        if (blocker != null && entry.slot() < 0) {
            lines.addAll(this.font.split(blocker.copy().withStyle(ChatFormatting.RED), INFO_WIDTH));
        }
        if (entry.slot() >= 0) {
            lines.addAll(this.font.split(Component.translatable(canRevoke(entry) ? "tracadamia.skill.new_order.revoke_hint" : "tracadamia.skill.new_order.rebel_locked")
                    .withStyle(canRevoke(entry) ? ChatFormatting.YELLOW : ChatFormatting.RED), INFO_WIDTH));
        }
        return lines;
    }

    @Override
    protected void drawIcon(GuiGraphics graphics, int index, int x, int y, int size) {
        graphics.blitSprite(getIcon(this.entries.get(index).rule()), x, y, size, size);
    }

    @Override
    protected void drawCore(GuiGraphics graphics, int x, int y, int size) {
        Minecraft minecraft = Minecraft.getInstance();
        switch (this.state.kind()) {
            case NewOrderRule.NONE -> {
            }
            case NewOrderRule.USER -> {
                if (minecraft.player != null) {
                    PlayerFaceRenderer.draw(graphics, minecraft.player.getSkin(), x, y, size);
                }
            }
            case NewOrderRule.ENTITY -> {
                if (minecraft.level != null && minecraft.level.getEntity(this.state.entityId()) instanceof LivingEntity living) {
                    PlayerInfo info = living instanceof Player player && minecraft.getConnection() != null ? minecraft.getConnection().getPlayerInfo(player.getUUID()) : null;
                    if (info != null) {
                        PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y, size);
                    } else {
                        int scale = Math.max(2, (int) (size * 0.8F / Math.max(living.getBbHeight(), living.getBbWidth())));
                        InventoryScreen.renderEntityInInventoryFollowsAngle(graphics, x, y, x + size, y + size, scale, 0.0F, 0.6F, 0.0F, living);
                    }
                }
            }
            case NewOrderRule.GROUND -> drawItem(graphics, getBlockItem(), x, y, size);
            default -> drawItem(graphics, Items.WIND_CHARGE, x, y, size);
        }
    }

    private void drawItem(GuiGraphics graphics, Item item, int x, int y, int size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(size / (float) ITEM, size / (float) ITEM, 1.0F);
        graphics.renderItem(new ItemStack(item), 0, 0);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = getHovered(mouseX, mouseY);
        if (index < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        Entry entry = this.entries.get(index);
        if (button == 1) {
            revoke(entry);
        } else if (button == 0) {
            choose(entry);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int index = keyCode == GLFW.GLFW_KEY_0 ? KEYS - 1 : keyCode - GLFW.GLFW_KEY_1;
        if (index >= 0 && index < Math.min(KEYS, this.entries.size())) {
            choose(this.entries.get(index));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void choose(Entry entry) {
        if (getBlocker(entry) != null) {
            click(0.6F);
            return;
        }

        PacketDistributor.sendToServer(new NewOrderPayloads.RuleChoicePayload(NewOrderRules.MAKE, entry.rule().ordinal()));
        click(1.0F);
        this.onClose();
    }

    private void revoke(Entry entry) {
        if (!canRevoke(entry)) {
            click(0.6F);
            return;
        }

        PacketDistributor.sendToServer(new NewOrderPayloads.RuleChoicePayload(NewOrderRules.REVOKE, entry.slot()));
        click(0.8F);
    }

}

package com.radient.tensuraacadamia.ability.extra.cloning;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;


public class DnaSequencerMenu extends AbstractContainerMenu {

    private static final int STATUS_TICKS = 10;

    private final @Nullable DnaSequencerBlockEntity sequencer;
    private final Player player;
    private final BlockPos pos;
    private int ticks;

    public DnaSequencerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(1), null, buf.readBlockPos());
    }

    public DnaSequencerMenu(int id, Inventory inventory, DnaSequencerBlockEntity sequencer) {
        this(id, inventory, sequencer.getItems(), sequencer, sequencer.getBlockPos());
    }

    private DnaSequencerMenu(int id, Inventory inventory, Container items, @Nullable DnaSequencerBlockEntity sequencer, BlockPos pos) {
        super(CloningRegistry.DNA_SEQUENCER_MENU.get(), id);
        this.sequencer = sequencer;
        this.player = inventory.player;
        this.pos = pos;

        addSlot(new Slot(items, 0, 8, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ClonedQuirkItem.getQuirk(stack) != null;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isRunning();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public boolean isRunning() {
        if (this.sequencer != null) {
            return this.sequencer.isRunning();
        }
        CloningPayloads.SequencerPayload status = CloningPayloads.clientStatus(this.containerId);
        return status != null && status.code() == DnaSequencerBlockEntity.RUNNING;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.sequencer != null && this.player instanceof ServerPlayer serverPlayer && this.ticks++ % STATUS_TICKS == 0) {
            PacketDistributor.sendToPlayer(serverPlayer, this.sequencer.payload(this.containerId));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (ClonedQuirkItem.getQuirk(stack) == null || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.sequencer == null || Container.stillValidBlockEntity(this.sequencer, player);
    }

}

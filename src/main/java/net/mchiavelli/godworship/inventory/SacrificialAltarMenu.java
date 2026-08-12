package net.mchiavelli.godworship.inventory;

import net.mchiavelli.godworship.block.entity.SacrificialAltarBlockEntity;
import net.mchiavelli.godworship.init.ModBlocks;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Container menu for the Sacrificial Altar.
 * Single slot for placing sacrifice items. Sacrifice is triggered by
 * sneaking within 10 blocks of the altar (handled by block entity tick).
 */
public class SacrificialAltarMenu extends AbstractContainerMenu {
    private final SacrificialAltarBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    // Single centered sacrifice slot
    private static final int SLOT_X = 80;
    private static final int SLOT_Y = 35;

    // Client-side constructor (from network)
    public SacrificialAltarMenu(int windowId, Inventory playerInv, FriendlyByteBuf data) {
        this(windowId, playerInv, getBlockEntity(playerInv, data));
    }

    // Server-side constructor
    public SacrificialAltarMenu(int windowId, Inventory playerInv, SacrificialAltarBlockEntity blockEntity) {
        super(ModMenuTypes.SACRIFICIAL_ALTAR.get(), windowId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        IItemHandler handler = blockEntity.getItemHandler();

        // Single sacrifice slot (centered)
        this.addSlot(new SlotItemHandler(handler, 0, SLOT_X, SLOT_Y));

        // Add player inventory (3 rows of 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // Add hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }
    }

    private static SacrificialAltarBlockEntity getBlockEntity(Inventory playerInv, FriendlyByteBuf data) {
        var be = playerInv.player.level().getBlockEntity(data.readBlockPos());
        if (be instanceof SacrificialAltarBlockEntity altar) {
            return altar;
        }
        throw new IllegalStateException("Block entity is not a SacrificialAltarBlockEntity");
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            if (index < SacrificialAltarBlockEntity.SLOT_COUNT) {
                if (!this.moveItemStackTo(slotStack, SacrificialAltarBlockEntity.SLOT_COUNT,
                        SacrificialAltarBlockEntity.SLOT_COUNT + 36, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(slotStack, 0, SacrificialAltarBlockEntity.SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SACRIFICIAL_ALTAR.get());
    }

    public SacrificialAltarBlockEntity getBlockEntity() {
        return blockEntity;
    }
}

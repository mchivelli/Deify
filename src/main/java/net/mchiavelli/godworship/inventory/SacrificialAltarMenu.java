package net.mchiavelli.godworship.inventory;

import net.mchiavelli.godworship.block.entity.SacrificialAltarBlockEntity;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.init.ModBlocks;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

import java.util.Optional;

/**
 * Container menu for the Sacrificial Altar.
 * Sacrifice items to earn worship points (scaled by god multiplier and rank).
 */
public class SacrificialAltarMenu extends AbstractContainerMenu {
    private final SacrificialAltarBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    // Slot positions for sacrifice slots (cross pattern)
    private static final int[][] SLOT_POSITIONS = {
            { 80, 17 }, // Top
            { 53, 35 }, // Left
            { 80, 35 }, // Center
            { 107, 35 }, // Right
            { 80, 53 }, // Bottom
    };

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

        // Add sacrifice slots
        for (int i = 0; i < SacrificialAltarBlockEntity.SLOT_COUNT; i++) {
            this.addSlot(new SlotItemHandler(handler, i, SLOT_POSITIONS[i][0], SLOT_POSITIONS[i][1]));
        }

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
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == 0 && player instanceof ServerPlayer serverPlayer) {
            return performSacrifice(serverPlayer);
        }
        return false;
    }

    /**
     * Performs the sacrifice ritual — consumes items, calculates WP with god
     * multiplier,
     * awards points, and applies dynamic buffs.
     */
    private boolean performSacrifice(ServerPlayer player) {
        // Check if there are any items to sacrifice
        boolean hadItems = false;
        int totalItemCount = 0;

        for (int i = 0; i < SacrificialAltarBlockEntity.SLOT_COUNT; i++) {
            ItemStack stack = blockEntity.getItemHandler().getStackInSlot(i);
            if (!stack.isEmpty()) {
                hadItems = true;
                totalItemCount += stack.getCount();
            }
        }

        if (!hadItems) {
            return false;
        }

        // Calculate WP award
        int baseWP = totalItemCount * 5; // 5 WP per item sacrificed
        double multiplier = 1.0;
        String godId = "";

        // Check player's dedication for multipliers
        var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY);
        if (capOpt.isPresent()) {
            var cap = capOpt.resolve().orElseThrow();
            godId = cap.getDedicatedGod();

            if (!godId.isEmpty()) {
                Optional<GodData> godOpt = GodRegistry.getGod(godId);
                if (godOpt.isPresent()) {
                    GodData god = godOpt.get();
                    multiplier = god.getSacrificeMultiplier();

                    // Rank multiplier
                    multiplier *= EffectHelper.getRankMultiplier(god, cap.getWorshipPoints(godId));
                }
            }
        }

        int finalWP = (int) Math.ceil(baseWP * multiplier);

        // Consume all items
        for (int i = 0; i < SacrificialAltarBlockEntity.SLOT_COUNT; i++) {
            blockEntity.getItemHandler().setStackInSlot(i, ItemStack.EMPTY);
        }

        // Award WP
        if (!godId.isEmpty()) {
            String targetGod = godId;
            capOpt.ifPresent(cap -> {
                cap.addWorshipPoints(targetGod, finalWP);
                CapabilityEvents.syncCapabilityToClient(player);
            });
        }

        // Apply dynamic buffs from the god (if dedicated)
        if (!godId.isEmpty()) {
            GodRegistry.getGod(godId).ifPresent(god -> {
                EffectHelper.applyBuffs(player, god.getActiveBuffs());
            });
        }

        // Sound and feedback
        player.level().playSound(null, blockEntity.getBlockPos(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.sendSystemMessage(Component.translatable("message.godworship.sacrifice_success", finalWP));

        blockEntity.setChanged();
        return true;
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

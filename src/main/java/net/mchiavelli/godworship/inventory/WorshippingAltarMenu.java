package net.mchiavelli.godworship.inventory;

import net.mchiavelli.godworship.block.entity.WorshippingAltarBlockEntity;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.init.ModBlocks;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/**
 * Container menu for the Worshipping Altar.
 * Players offer items to earn worship points for their dedicated god.
 * Required items are validated against the god's JSON definition.
 */
public class WorshippingAltarMenu extends AbstractContainerMenu {
    private final WorshippingAltarBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    // Client-side constructor (from network)
    public WorshippingAltarMenu(int windowId, Inventory playerInv, FriendlyByteBuf data) {
        this(windowId, playerInv, getBlockEntity(playerInv, data));
    }

    // Server-side constructor
    public WorshippingAltarMenu(int windowId, Inventory playerInv, WorshippingAltarBlockEntity blockEntity) {
        super(ModMenuTypes.WORSHIPPING_ALTAR.get(), windowId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        IItemHandler handler = blockEntity.getItemHandler();

        // Add offering slot (centered)
        this.addSlot(new SlotItemHandler(handler, 0, 80, 35));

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

    private static WorshippingAltarBlockEntity getBlockEntity(Inventory playerInv, FriendlyByteBuf data) {
        var be = playerInv.player.level().getBlockEntity(data.readBlockPos());
        if (be instanceof WorshippingAltarBlockEntity altar) {
            return altar;
        }
        throw new IllegalStateException("Block entity is not a WorshippingAltarBlockEntity");
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == 0 && player instanceof ServerPlayer serverPlayer) {
            return performOffering(serverPlayer);
        }
        return false;
    }

    /**
     * Performs the offering ritual — validates item against god requirements,
     * awards WP, and applies dedication buffs.
     */
    private boolean performOffering(ServerPlayer player) {
        ItemStack offering = blockEntity.getItemHandler().getStackInSlot(0);
        if (offering.isEmpty()) {
            return false;
        }

        // Check dedication
        var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY);
        if (capOpt.isPresent()) {
            var cap = capOpt.resolve().orElseThrow();

            if (!cap.hasDedication()) {
                player.sendSystemMessage(Component.translatable("message.godworship.not_dedicated"));
                return false;
            }

            String godId = cap.getDedicatedGod();
            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty()) {
                player.sendSystemMessage(Component.translatable("message.godworship.god_not_found", godId));
                return false;
            }

            GodData god = godOpt.get();

            // Validate offering item against god's required items
            ResourceLocation offeringId = ForgeRegistries.ITEMS.getKey(offering.getItem());
            boolean isValidOffering = god.getRequiredItems().isEmpty(); // If no items defined, accept anything

            if (!god.getRequiredItems().isEmpty() && offeringId != null) {
                for (ResourceLocation required : god.getRequiredItems()) {
                    if (required.equals(offeringId)) {
                        isValidOffering = true;
                        break;
                    }
                }
            }

            if (!isValidOffering) {
                player.sendSystemMessage(Component.translatable("message.godworship.invalid_offering",
                        god.getDisplayName()));
                return false;
            }

            // Calculate WP: base per item * god multiplier * rank multiplier
            int baseWP = offering.getCount() * 10; // 10 WP per valid offering item
            double multiplier = god.getSacrificeMultiplier()
                    * EffectHelper.getRankMultiplier(god, cap.getWorshipPoints(godId));
            int finalWP = (int) Math.ceil(baseWP * multiplier);

            // Consume offering
            blockEntity.getItemHandler().setStackInSlot(0, ItemStack.EMPTY);

            // Award WP
            cap.addWorshipPoints(godId, finalWP);

            // Sound and feedback
            player.level().playSound(null, blockEntity.getBlockPos(),
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.2F);
            player.sendSystemMessage(Component.translatable("message.godworship.offering_success",
                    finalWP, god.getDisplayName()));

            // Sync
            CapabilityEvents.syncCapabilityToClient(player);
            blockEntity.setChanged();
            return true;
        }

        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            if (index < WorshippingAltarBlockEntity.SLOT_COUNT) {
                if (!this.moveItemStackTo(slotStack, WorshippingAltarBlockEntity.SLOT_COUNT,
                        WorshippingAltarBlockEntity.SLOT_COUNT + 36, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(slotStack, 0, WorshippingAltarBlockEntity.SLOT_COUNT, false)) {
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
        return stillValid(access, player, ModBlocks.WORSHIPPING_ALTAR.get());
    }

    public WorshippingAltarBlockEntity getBlockEntity() {
        return blockEntity;
    }
}

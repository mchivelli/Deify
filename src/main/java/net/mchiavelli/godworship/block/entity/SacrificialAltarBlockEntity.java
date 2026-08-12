package net.mchiavelli.godworship.block.entity;

import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.init.ModBlockEntities;
import net.mchiavelli.godworship.inventory.SacrificialAltarMenu;
import net.mchiavelli.godworship.util.EffectHelper;
import net.mchiavelli.godworship.util.OfferingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class SacrificialAltarBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_COUNT = 1;
    private static final int SACRIFICE_RADIUS = 10;
    private static final int SACRIFICE_COOLDOWN = 100; // 5 seconds in ticks
    private static final int CHECK_INTERVAL = 20; // Check every second
    private static final int ENTITY_WP_BASE = 25;
    private static final int ITEM_WP_BASE = 5;
    private static final float REJECTION_DAMAGE = 12.0F; // 6 hearts

    private final ItemStackHandler itemHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.of(() -> itemHandler);

    private @Nullable UUID ropedEntityUUID = null;
    private int sacrificeCooldown = 0;
    private int checkTimer = 0;

    public SacrificialAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SACRIFICIAL_ALTAR.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.godworship.sacrificial_altar");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInv, Player player) {
        return new SacrificialAltarMenu(windowId, playerInv, this);
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    // ── Roped Entity Management ─────────────────────────────────────────

    public void setRopedEntity(@Nullable UUID entityUUID) {
        this.ropedEntityUUID = entityUUID;
        setChanged();
    }

    public @Nullable UUID getRopedEntityUUID() {
        return ropedEntityUUID;
    }

    public boolean hasRopedEntity() {
        return ropedEntityUUID != null;
    }

    public @Nullable Entity findRopedEntity() {
        if (ropedEntityUUID == null || level == null || level.isClientSide()) return null;
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getEntity(ropedEntityUUID);
        }
        return null;
    }

    // ── Tick Logic ──────────────────────────────────────────────────────

    public static void tick(Level level, BlockPos pos, BlockState state, SacrificialAltarBlockEntity be) {
        if (level.isClientSide()) return;

        // Cooldown
        if (be.sacrificeCooldown > 0) {
            be.sacrificeCooldown--;
            return;
        }

        // Only check periodically to save performance
        be.checkTimer++;
        if (be.checkTimer < CHECK_INTERVAL) return;
        be.checkTimer = 0;

        // Check if there's something to sacrifice
        boolean hasItem = !be.itemHandler.getStackInSlot(0).isEmpty();
        boolean hasEntity = false;

        // Validate roped entity still exists and is nearby
        if (be.hasRopedEntity()) {
            Entity roped = be.findRopedEntity();
            if (roped == null || !roped.isAlive()
                    || roped.distanceToSqr(Vec3.atCenterOf(pos)) > (SACRIFICE_RADIUS * SACRIFICE_RADIUS * 4)) {
                be.ropedEntityUUID = null;
                be.setChanged();
            } else {
                hasEntity = true;
            }
        }

        if (!hasItem && !hasEntity) return;

        // Find sneaking player within radius
        AABB searchBox = new AABB(pos).inflate(SACRIFICE_RADIUS);
        var players = level.getEntitiesOfClass(ServerPlayer.class, searchBox,
                p -> p.isShiftKeyDown() && p.isAlive());

        if (players.isEmpty()) return;

        // Use the closest sneaking player
        ServerPlayer sacrificer = players.stream()
                .min((a, b) -> Double.compare(
                        a.distanceToSqr(Vec3.atCenterOf(pos)),
                        b.distanceToSqr(Vec3.atCenterOf(pos))))
                .orElse(null);

        if (sacrificer == null) return;

        // Perform sacrifice
        be.performSacrifice(sacrificer, hasItem, hasEntity);
        be.sacrificeCooldown = SACRIFICE_COOLDOWN;
    }

    private void performSacrifice(ServerPlayer player, boolean hasItem, boolean hasEntity) {
        if (level == null) return;
        ServerLevel serverLevel = (ServerLevel) level;

        // Check player dedication
        var capOpt = player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).resolve();
        boolean hasDedication = capOpt.isPresent() && capOpt.get().hasDedication();

        if (!hasDedication) {
            // Rejected — no god dedication, strike the player
            strikeWithLightning(serverLevel, player.position());
            player.hurt(player.damageSources().lightningBolt(), REJECTION_DAMAGE);
            player.sendSystemMessage(Component.translatable("message.godworship.sacrifice_rejected"));
            return;
        }

        var cap = capOpt.get();
        String godId = cap.getDedicatedGod();
        Optional<GodData> godOpt = GodRegistry.getGod(godId);

        if (godOpt.isEmpty()) {
            strikeWithLightning(serverLevel, player.position());
            player.hurt(player.damageSources().lightningBolt(), REJECTION_DAMAGE);
            player.sendSystemMessage(Component.translatable("message.godworship.sacrifice_rejected"));
            return;
        }

        GodData god = godOpt.get();
        double multiplier = god.getSacrificeMultiplier()
                * EffectHelper.getRankMultiplier(god, cap.getWorshipPoints(godId));

        int totalWP = 0;
        boolean invalidItemOffering = false;

        // Handle entity sacrifice
        if (hasEntity) {
            Entity ropedEntity = findRopedEntity();
            if (ropedEntity != null && ropedEntity.isAlive()) {
                // Strike the entity with lightning (kills it)
                strikeWithLightning(serverLevel, ropedEntity.position());
                if (ropedEntity instanceof LivingEntity living) {
                    living.hurt(player.damageSources().lightningBolt(), Float.MAX_VALUE);
                } else {
                    ropedEntity.kill();
                }
                totalWP += (int) Math.ceil(ENTITY_WP_BASE * multiplier);
                ropedEntityUUID = null;
            }
        }

        // Handle item sacrifice
        if (hasItem) {
            ItemStack stack = itemHandler.getStackInSlot(0);
            if (OfferingHelper.isValidOffering(stack, god.getRequiredItems())) {
                int itemCount = stack.getCount();
                totalWP += (int) Math.ceil(itemCount * ITEM_WP_BASE * multiplier);
                itemHandler.setStackInSlot(0, ItemStack.EMPTY);
            } else {
                invalidItemOffering = true;
            }
        }

        if (totalWP > 0) {
            cap.addWorshipPoints(godId, totalWP);
            CapabilityEvents.syncCapabilityToClient(player);

            // Apply buffs
            EffectHelper.applyBuffs(player, god.getActiveBuffs());

            // Strike lightning at altar for dramatic effect
            strikeWithLightning(serverLevel, Vec3.atCenterOf(worldPosition));

            player.sendSystemMessage(
                    Component.translatable("message.godworship.sacrifice_success", totalWP));
        } else if (invalidItemOffering && !hasEntity) {
            player.sendSystemMessage(Component.translatable("message.godworship.invalid_offering",
                    god.getDisplayName()));
        }

        setChanged();
    }

    private void strikeWithLightning(ServerLevel level, Vec3 position) {
        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
        if (lightning != null) {
            lightning.moveTo(position);
            lightning.setVisualOnly(true);
            level.addFreshEntity(lightning);
        }
    }

    // ── Drop & Serialization ────────────────────────────────────────────

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), itemHandler.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", itemHandler.serializeNBT());
        if (ropedEntityUUID != null) {
            tag.putUUID("RopedEntity", ropedEntityUUID);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("inventory"));
        }
        if (tag.hasUUID("RopedEntity")) {
            ropedEntityUUID = tag.getUUID("RopedEntity");
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
    }
}

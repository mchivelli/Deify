package net.mchiavelli.godworship.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Capability provider that attaches {@link PlayerGodCapability} to player
 * entities.
 */
public class PlayerGodCapabilityProvider implements ICapabilitySerializable<CompoundTag> {

    public static final Capability<PlayerGodCapability> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });

    private final PlayerGodCapabilityImpl instance = new PlayerGodCapabilityImpl();
    private final LazyOptional<PlayerGodCapability> lazyOptional = LazyOptional.of(() -> instance);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == CAPABILITY) {
            return lazyOptional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return instance.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        instance.deserializeNBT(tag);
    }

    public void invalidate() {
        lazyOptional.invalidate();
    }
}

package net.mchiavelli.godworship.init;

import net.mchiavelli.godworship.GodWorship;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GodWorship.MOD_ID);

    public static final RegistryObject<CreativeModeTab> GOD_WORSHIP_TAB = CREATIVE_TABS.register("godworship_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + GodWorship.MOD_ID))
                    .icon(() -> new ItemStack(ModBlocks.SACRIFICIAL_ALTAR.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.SACRIFICIAL_ALTAR.get());
                        output.accept(ModItems.WORSHIPPING_ALTAR.get());
                    })
                    .build());
}

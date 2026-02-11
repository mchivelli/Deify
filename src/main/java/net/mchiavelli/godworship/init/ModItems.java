package net.mchiavelli.godworship.init;

import net.mchiavelli.godworship.GodWorship;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GodWorship.MOD_ID);

    public static final RegistryObject<Item> SACRIFICIAL_ALTAR = ITEMS.register("sacrificial_altar",
            () -> new BlockItem(ModBlocks.SACRIFICIAL_ALTAR.get(), new Item.Properties()));

    public static final RegistryObject<Item> WORSHIPPING_ALTAR = ITEMS.register("worshipping_altar",
            () -> new BlockItem(ModBlocks.WORSHIPPING_ALTAR.get(), new Item.Properties()));
}

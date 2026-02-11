package net.mchiavelli.godworship.init;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.block.SacrificialAltarBlock;
import net.mchiavelli.godworship.block.WorshippingAltarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, GodWorship.MOD_ID);

    public static final RegistryObject<Block> SACRIFICIAL_ALTAR = BLOCKS.register("sacrificial_altar",
            () -> new SacrificialAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F)
                    .noOcclusion()
                    .sound(SoundType.STONE)));

    public static final RegistryObject<Block> WORSHIPPING_ALTAR = BLOCKS.register("worshipping_altar",
            () -> new WorshippingAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F)
                    .noOcclusion()
                    .sound(SoundType.STONE)));
}

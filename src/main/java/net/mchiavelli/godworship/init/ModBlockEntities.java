package net.mchiavelli.godworship.init;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.block.entity.SacrificialAltarBlockEntity;
import net.mchiavelli.godworship.block.entity.WorshippingAltarBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, GodWorship.MOD_ID);

    public static final RegistryObject<BlockEntityType<SacrificialAltarBlockEntity>> SACRIFICIAL_ALTAR =
            BLOCK_ENTITIES.register("sacrificial_altar",
                    () -> BlockEntityType.Builder.of(SacrificialAltarBlockEntity::new,
                            ModBlocks.SACRIFICIAL_ALTAR.get()).build(null));

    public static final RegistryObject<BlockEntityType<WorshippingAltarBlockEntity>> WORSHIPPING_ALTAR =
            BLOCK_ENTITIES.register("worshipping_altar",
                    () -> BlockEntityType.Builder.of(WorshippingAltarBlockEntity::new,
                            ModBlocks.WORSHIPPING_ALTAR.get()).build(null));
}

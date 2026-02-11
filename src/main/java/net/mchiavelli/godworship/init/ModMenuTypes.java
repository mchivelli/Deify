package net.mchiavelli.godworship.init;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.inventory.SacrificialAltarMenu;
import net.mchiavelli.godworship.inventory.WorshippingAltarMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, GodWorship.MOD_ID);

    public static final RegistryObject<MenuType<SacrificialAltarMenu>> SACRIFICIAL_ALTAR =
            MENUS.register("sacrificial_altar",
                    () -> IForgeMenuType.create(SacrificialAltarMenu::new));

    public static final RegistryObject<MenuType<WorshippingAltarMenu>> WORSHIPPING_ALTAR =
            MENUS.register("worshipping_altar",
                    () -> IForgeMenuType.create(WorshippingAltarMenu::new));
}

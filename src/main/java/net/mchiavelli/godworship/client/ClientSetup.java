package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.SACRIFICIAL_ALTAR.get(), SacrificialAltarScreen::new);
            MenuScreens.register(ModMenuTypes.WORSHIPPING_ALTAR.get(), WorshippingAltarScreen::new);
        });
    }
}

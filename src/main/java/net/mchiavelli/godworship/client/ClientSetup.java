package net.mchiavelli.godworship.client;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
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

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ModKeyBindings.OPEN_DEVOTION);
    }

    /**
     * Handles client tick keybind presses.
     * Registered on the FORGE event bus (see {@link ClientTickHandler}).
     */
    @Mod.EventBusSubscriber(modid = GodWorship.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientTickHandler {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;

            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            while (ModKeyBindings.OPEN_DEVOTION.consumeClick()) {
                if (mc.screen == null) {
                    mc.setScreen(new DevotionScreen());
                }
            }
        }
    }
}

package net.mchiavelli.godworship.command;

import net.mchiavelli.godworship.GodWorship;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registers all god worship commands on server startup.
 */
@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        DedicateCommand.register(event.getDispatcher());
        WorshipCommand.register(event.getDispatcher());
        InfoCommand.register(event.getDispatcher());
        PrayCommand.register(event.getDispatcher());
    }
}

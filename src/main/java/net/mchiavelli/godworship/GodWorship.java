package net.mchiavelli.godworship;

import com.mojang.logging.LogUtils;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.effect.ModEffects;
import net.mchiavelli.godworship.init.ModBlockEntities;
import net.mchiavelli.godworship.init.ModBlocks;
import net.mchiavelli.godworship.init.ModCreativeTab;
import net.mchiavelli.godworship.init.ModItems;
import net.mchiavelli.godworship.init.ModMenuTypes;
import net.mchiavelli.godworship.invocation.InvocationRegistry;
import net.mchiavelli.godworship.network.ModNetworking;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Main entry point for the God Worship Mod.
 * <p>
 * Registers all deferred registries, networking channels, and the
 * god data reload listener for the data-driven divine progression system.
 * </p>
 */
@Mod(GodWorship.MOD_ID)
public class GodWorship {
    public static final String MOD_ID = "godworship";
    private static final Logger LOGGER = LogUtils.getLogger();

    private final GodRegistry godRegistry;

    public GodWorship() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // ── Deferred Registries ─────────────────────────────────────────
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        ModCreativeTab.CREATIVE_TABS.register(modEventBus);
        ModEffects.register(modEventBus);

        // ── Networking ──────────────────────────────────────────────────
        ModNetworking.register();
        InvocationRegistry.init();

        // ── God Registry (reload listener) ──────────────────────────────
        this.godRegistry = new GodRegistry();

        // ── Event Bus ───────────────────────────────────────────────────
        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("[GodWorship] Divine progression system initialized");
    }

    /**
     * Register the god data reload listener so gods are loaded from
     * {@code data/godworship/gods/*.json} and reloaded on {@code /reload}.
     */
    @SubscribeEvent
    public void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(godRegistry);
        LOGGER.debug("[GodWorship] Registered god data reload listener");
    }
}

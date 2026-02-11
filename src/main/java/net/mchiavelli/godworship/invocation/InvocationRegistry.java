package net.mchiavelli.godworship.invocation;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.handlers.*;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry for mapping string handler IDs (from JSON) to InvocationHandler
 * instances.
 */
public class InvocationRegistry {
    private static final Map<String, InvocationHandler> HANDLERS = new HashMap<>();

    public static void register(String id, InvocationHandler handler) {
        HANDLERS.put(id, handler);
    }

    public static InvocationHandler get(String id) {
        return HANDLERS.get(id);
    }

    /**
     * Registers all standard invocation handlers.
     * Called during mod initialization.
     */
    public static void init() {
        register("weather", new WeatherHandler());
        register("smite", new SmiteHandler());
        register("buff", new BuffHandler());
        register("summon", new SummonHandler());
        // register("terrain", new TerrainHandler());
        register("targeted_effect", new TargetedEffectHandler());
    }
}

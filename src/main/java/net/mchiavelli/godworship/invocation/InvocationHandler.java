package net.mchiavelli.godworship.invocation;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.minecraft.server.level.ServerPlayer;

/**
 * Interface for executing a specific type of divine invocation.
 */
@FunctionalInterface
public interface InvocationHandler {
    /**
     * Executes the invocation logic.
     * 
     * @param player The player casting the invocation
     * @param god    The god granting the power
     * @param params Custom parameters from the god's JSON definition
     * @return true if successful (consumes WP/cooldown), false if failed (no cost)
     */
    boolean execute(ServerPlayer player, GodData god, JsonObject params);
}

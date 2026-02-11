package net.mchiavelli.godworship.invocation.handlers;

import com.google.gson.JsonObject;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.invocation.InvocationHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Handler for controlling weather (clear, rain, thunder).
 * Params:
 * - "weather" (string): "clear", "rain", "thunder"
 * - "duration_ticks" (int): duration (default 6000)
 */
public class WeatherHandler implements InvocationHandler {

    @Override
    public boolean execute(ServerPlayer player, GodData god, JsonObject params) {
        String weatherType = params.has("weather") ? params.get("weather").getAsString() : "clear";
        int duration = params.has("duration_ticks") ? params.get("duration_ticks").getAsInt() : 6000;

        ServerLevel level = player.serverLevel();

        switch (weatherType.toLowerCase()) {
            case "rain" -> level.setWeatherParameters(0, duration, true, false);
            case "thunder" -> level.setWeatherParameters(0, duration, true, true);
            case "clear" -> level.setWeatherParameters(duration, 0, false, false);
            default -> {
                return false; // Invalid type
            }
        }

        player.displayClientMessage(Component.translatable("message.godworship.weather_changed", weatherType), true);
        return true;
    }
}

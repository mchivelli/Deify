package net.mchiavelli.godworship.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.*;

/**
 * Server-side registry that loads and caches all god definitions from JSON.
 * <p>
 * Gods are loaded from {@code data/godworship/gods/*.json} and are reloaded
 * on {@code /reload}. Invalid definitions are logged and skipped.
 * </p>
 */
public class GodRegistry extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DIRECTORY = "gods";

    private static GodRegistry INSTANCE;

    private Map<String, GodData> gods = Collections.emptyMap();

    public GodRegistry() {
        super(GSON, DIRECTORY);
        INSTANCE = this;
    }

    // ── Static Access ───────────────────────────────────────────────────

    public static GodRegistry getInstance() {
        return INSTANCE;
    }

    public static Optional<GodData> getGod(String id) {
        if (INSTANCE == null)
            return Optional.empty();
        return Optional.ofNullable(INSTANCE.gods.get(id));
    }

    public static Collection<GodData> getAllGods() {
        if (INSTANCE == null)
            return Collections.emptyList();
        return Collections.unmodifiableCollection(INSTANCE.gods.values());
    }

    public static Set<String> getAllGodIds() {
        if (INSTANCE == null)
            return Collections.emptySet();
        return Collections.unmodifiableSet(INSTANCE.gods.keySet());
    }

    // ── Reload Logic ────────────────────────────────────────────────────

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager resourceManager,
            ProfilerFiller profiler) {
        Map<String, GodData> loaded = new LinkedHashMap<>();
        int errors = 0;

        for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
            ResourceLocation location = entry.getKey();
            JsonElement element = entry.getValue();

            if (!element.isJsonObject()) {
                LOGGER.warn("[GodWorship] Skipping non-object god definition: {}", location);
                errors++;
                continue;
            }

            JsonObject json = element.getAsJsonObject();
            GodData god = GodData.fromJson(json);

            if (god == null) {
                LOGGER.error("[GodWorship] Failed to parse god definition: {} — check JSON structure", location);
                errors++;
                continue;
            }

            if (loaded.containsKey(god.getId())) {
                LOGGER.warn("[GodWorship] Duplicate god ID '{}' from {} — overwriting previous definition", god.getId(),
                        location);
            }

            loaded.put(god.getId(), god);
            LOGGER.debug("[GodWorship] Loaded god: {} ({})", god.getDisplayName(), god.getId());
        }

        this.gods = loaded;

        if (errors > 0) {
            LOGGER.warn("[GodWorship] God registry loaded with {} error(s). {} god(s) registered successfully.", errors,
                    loaded.size());
        } else {
            LOGGER.info("[GodWorship] God registry loaded successfully. {} god(s) registered.", loaded.size());
        }
    }
}

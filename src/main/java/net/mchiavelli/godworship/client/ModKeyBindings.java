package net.mchiavelli.godworship.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.mchiavelli.godworship.GodWorship;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Registers keybindings for the God Worship mod.
 */
public class ModKeyBindings {

    public static final String CATEGORY = "key.categories." + GodWorship.MOD_ID;

    public static final KeyMapping OPEN_DEVOTION = new KeyMapping(
            "key." + GodWorship.MOD_ID + ".open_devotion",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            CATEGORY
    );
}

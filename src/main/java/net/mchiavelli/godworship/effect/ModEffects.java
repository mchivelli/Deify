package net.mchiavelli.godworship.effect;

import net.mchiavelli.godworship.GodWorship;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,
            GodWorship.MOD_ID);

    public static final RegistryObject<MobEffect> SILENCE = EFFECTS.register("silence",
            () -> new CurseEffect(MobEffectCategory.HARMFUL, 0x333333)); // Dark Grey

    public static final RegistryObject<MobEffect> MISFORTUNE = EFFECTS.register("misfortune",
            () -> new CurseEffect(MobEffectCategory.HARMFUL, 0x8B0000)); // Dark Red

    public static final RegistryObject<MobEffect> WEAKENED_SOUL = EFFECTS.register("weakened_soul",
            () -> new CurseEffect(MobEffectCategory.HARMFUL, 0x4B0082)); // Indigo

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }

    /**
     * Base class for curses. Undispellable by milk by default.
     */
    public static class CurseEffect extends MobEffect {
        protected CurseEffect(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        public List<ItemStack> getCurativeItems() {
            return new ArrayList<>(); // Empty list = Not curable by milk
        }
    }
}

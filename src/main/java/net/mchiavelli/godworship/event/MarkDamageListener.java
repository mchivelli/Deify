package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.invocation.handlers.MarkHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Multiplies incoming damage to entities that have been marked by MarkHandler.
 * The mark stores its data in the entity's persistent NBT data.
 */
@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class MarkDamageListener {

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;

        long expiry = target.getPersistentData().getLong(MarkHandler.KEY_MARK_EXPIRY);
        if (expiry == 0) return;

        long now = target.level().getGameTime();

        // Mark has expired — clear it
        if (now > expiry) {
            target.getPersistentData().remove(MarkHandler.KEY_MARK_MULT);
            target.getPersistentData().remove(MarkHandler.KEY_MARK_EXPIRY);
            return;
        }

        // Apply damage multiplier
        float mult = target.getPersistentData().getFloat(MarkHandler.KEY_MARK_MULT);
        if (mult > 0) {
            event.setAmount(event.getAmount() * mult);
        }
    }
}

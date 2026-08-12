package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.capability.CapabilityEvents;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.mchiavelli.godworship.data.GodData;
import net.mchiavelli.godworship.data.GodRegistry;
import net.mchiavelli.godworship.util.EffectHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class CombatWPHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof ServerPlayer player))
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty())
                return;

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            int wpGain = 0;
            Entity target = event.getEntity();

            // ── Player kills ──────────────────────────────────────────────
            if (target instanceof Player targetPlayer) {
                wpGain = 10;
                Optional<String> targetGod = targetPlayer.getCapability(PlayerGodCapabilityProvider.CAPABILITY)
                        .map(c -> c.getDedicatedGod());

                if (targetGod.isPresent() && !targetGod.get().isEmpty()) {
                    if (god.isRival(targetGod.get())) {
                        wpGain += 20; // Bonus for killing rival worshiper
                        player.displayClientMessage(Component.translatable("message.godworship.rival_killed", 20),
                                true);
                    } else if (targetGod.get().equals(godId)) {
                        wpGain = -50; // Penalty for killing ally!
                        player.displayClientMessage(Component.translatable("message.godworship.betrayal", -50), true);
                    }
                }
            }
            // ── Boss kills ────────────────────────────────────────────────
            else if (target instanceof WitherBoss || target instanceof EnderDragon) {
                wpGain = 50;
            }
            // ── Kill targets from JSON ────────────────────────────────────
            else if (!god.getKillTargets().isEmpty()) {
                ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
                if (entityId != null) {
                    String entityIdStr = entityId.toString();
                    for (String killTarget : god.getKillTargets()) {
                        if (killTarget.equals(entityIdStr)) {
                            wpGain = 5; // Base WP for targeted kills
                            break;
                        }
                    }
                }
            }
            // ── Generic enemy kills ───────────────────────────────────────
            else if (target instanceof Enemy) {
                wpGain = 1;
            }

            if (wpGain != 0) {
                cap.addWorshipPoints(godId, wpGain);
                CapabilityEvents.syncCapabilityToClient(player);

                // Update attribute modifiers whenever WP changes
                int newWp = cap.getWorshipPoints(godId);
                EffectHelper.updateAttributeModifiers(player, god, newWp);

                // Update XP level for Xerion
                if (god.getXpPerPoint() > 0) {
                    player.setExperienceLevels(newWp * god.getXpPerPoint());
                }

                if (Math.abs(wpGain) >= 5) {
                    player.displayClientMessage(Component.translatable("message.godworship.combat_wp", wpGain), true);
                }
            }
        });
    }

    /**
     * Handles the player's own death — resets WP if the god has reset_on_death,
     * and removes attribute modifiers.
     */
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty())
                return;

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            if (god.isResetOnDeath()) {
                // Remove attribute modifiers before resetting
                EffectHelper.removeAttributeModifiers(player, god);
                cap.resetWorshipPoints(godId);
                CapabilityEvents.syncCapabilityToClient(player);
                player.displayClientMessage(Component.translatable("message.godworship.wp_reset_on_death"), true);
            }
        });
    }

    /**
     * Handles Wither Touch — if the attacker worships a god with wither_touch,
     * apply Wither to the target. Duration scales with WP.
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();

        if (!(attacker instanceof ServerPlayer player))
            return;
        if (!(event.getEntity() instanceof LivingEntity))
            return;
        LivingEntity target = (LivingEntity) event.getEntity();

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            String godId = cap.getDedicatedGod();
            if (godId.isEmpty())
                return;

            Optional<GodData> godOpt = GodRegistry.getGod(godId);
            if (godOpt.isEmpty())
                return;
            GodData god = godOpt.get();

            if (!god.hasWitherTouch())
                return;

            int wp = cap.getWorshipPoints(godId);
            if (wp <= 0)
                return;

            // Duration scales: 1 second base + 2 ticks per WP, capped at 30s
            int durationTicks = Math.min(20 + (wp * 2), 600);
            int amplifier = Math.min(wp / 20, 2); // Wither I at 0-19 WP, II at 20-39, III at 40+

            target.addEffect(new MobEffectInstance(MobEffects.WITHER, durationTicks, amplifier, false, true, true));
        });
    }
}

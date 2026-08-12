package net.mchiavelli.godworship.event;

import net.mchiavelli.godworship.GodWorship;
import net.mchiavelli.godworship.capability.PlayerGodCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = GodWorship.MOD_ID)
public class DivineBlessingHandler {

    private static final UUID SANGUINAR_ATTACK_UUID = UUID.fromString("7a7b7181-3f11-4f63-94c8-f5cf98d5e4a7");
    private static final UUID LUMINARA_HEALTH_UUID = UUID.fromString("a895f08e-22d0-4468-a201-48d47cdd245f");
    private static final UUID FORGRIM_REACH_UUID = UUID.fromString("f1223d94-03db-48fd-925f-af5ba4fd7673");

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }

        player.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            removeModifier(player, Attributes.ATTACK_DAMAGE, SANGUINAR_ATTACK_UUID);
            removeModifier(player, Attributes.MAX_HEALTH, LUMINARA_HEALTH_UUID);
            removeModifier(player, ForgeMod.BLOCK_REACH.get(), FORGRIM_REACH_UUID);

            if (!cap.hasDedication()) {
                return;
            }

            String godId = cap.getDedicatedGod();
            int wp = cap.getWorshipPoints(godId);

            switch (godId) {
                case "sanguinar" -> {
                    double amount = Math.min(40.0D, wp * 0.1D);
                    applyModifier(player, Attributes.ATTACK_DAMAGE, SANGUINAR_ATTACK_UUID,
                            "godworship.sanguinar.attack", amount);
                }
                case "luminara" -> {
                    double amount = Math.min(40.0D, wp * 1.0D);
                    applyModifier(player, Attributes.MAX_HEALTH, LUMINARA_HEALTH_UUID,
                            "godworship.luminara.health", amount);
                    float maxHealth = player.getMaxHealth();
                    if (player.getHealth() > maxHealth) {
                        player.setHealth(maxHealth);
                    }
                }
                case "forgrim" -> {
                    int hasteAmp = Math.min(4, wp / 5);
                    int jumpAmp = Math.min(3, wp / 10);
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, hasteAmp, true, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, jumpAmp, true, false, true));

                    double reachAmount = Math.min(3.0D, wp * 0.1D);
                    applyModifier(player, ForgeMod.BLOCK_REACH.get(), FORGRIM_REACH_UUID,
                            "godworship.forgrim.reach", reachAmount);
                }
                case "xerion" -> {
                    int targetLevels = Math.min(1000, wp * 5);
                    if (player.experienceLevel < targetLevels) {
                        player.giveExperienceLevels(targetLevels - player.experienceLevel);
                    }
                }
                default -> {
                }
            }
        });
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer defender) {
            defender.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
                if (!"imperius".equals(cap.getDedicatedGod())) {
                    return;
                }
                int wp = cap.getWorshipPoints("imperius");
                if (wp <= 0) {
                    return;
                }
                float reduction = Math.min(0.8F, wp * 0.04F);
                event.setAmount(event.getAmount() * (1.0F - reduction));
            });
        }

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }

        attacker.getCapability(PlayerGodCapabilityProvider.CAPABILITY).ifPresent(cap -> {
            if (!"mortanis".equals(cap.getDedicatedGod())) {
                return;
            }
            LivingEntity target = event.getEntity();
            if (target == attacker) {
                return;
            }

            int wp = cap.getWorshipPoints("mortanis");
            if (wp <= 0) {
                return;
            }

            int duration = Math.min(400, 40 + (wp * 20));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, duration, 0));
        });
    }

    private static void applyModifier(ServerPlayer player, Attribute attribute, UUID modifierId,
            String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(modifierId);
        if (amount > 0.0D) {
            instance.addTransientModifier(new AttributeModifier(modifierId, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }

    private static void removeModifier(ServerPlayer player, Attribute attribute, UUID modifierId) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(modifierId);
        }
    }
}

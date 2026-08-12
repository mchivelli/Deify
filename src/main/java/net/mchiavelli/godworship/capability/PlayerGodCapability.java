package net.mchiavelli.godworship.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;
import java.util.Map;

/**
 * Capability interface for tracking a player's divine progression.
 * All authoritative data lives server-side; clients receive synced snapshots.
 */
public interface PlayerGodCapability {

    // ── Dedication ──────────────────────────────────────────────────────

    /**
     * Returns the ID of the god this player is dedicated to, or empty string if
     * none.
     */
    String getDedicatedGod();

    /** Sets the player's dedicated god. Server-side only. */
    void setDedicatedGod(String godId);

    /** Returns true if the player is dedicated to any god. */
    boolean hasDedication();

    // ── Worship Points ──────────────────────────────────────────────────

    /** Returns worship points for a specific god. */
    int getWorshipPoints(String godId);

    /** Adds worship points for a specific god. Cannot go below 0. */
    void addWorshipPoints(String godId, int amount);

    /** Sets worship points for a specific god directly. */
    void setWorshipPoints(String godId, int amount);

    /** Resets worship points for a specific god to 0. */
    void resetWorshipPoints(String godId);

    /** Returns the full WP map (unmodifiable). */
    Map<String, Integer> getAllWorshipPoints();

    /**
     * Performs a worship action, updating timestamps and potentially other logic.
     */
    void performWorship(String godId, long time);

    // ── Cooldowns ───────────────────────────────────────────────────────

    /** Returns the game time (world ticks) of the last worship action. */
    long getLastWorshipTime();

    /** Sets the last worship time. */
    void setLastWorshipTime(long time);

    /** Returns the game time of the last dedication change. */
    long getLastDedicationTime();

    /** Sets the last dedication change time. */
    void setLastDedicationTime(long time);

    // ── Invocation Cooldowns ────────────────────────────────────────────

    /** Returns the game tick when the given invocation was last used (0 if never). */
    long getInvocationCooldown(String invocationId);

    /** Records the game tick when an invocation was used. */
    void setInvocationCooldown(String invocationId, long tick);

    // ── Persistent Effects (Curses) ─────────────────────────────────────

    void addPersistentEffect(MobEffectInstance instance);

    List<MobEffectInstance> getPersistentEffects();

    void clearPersistentEffects();

    void setPersistentEffects(List<MobEffectInstance> effects);

    // ── Serialization ───────────────────────────────────────────────────

    /** Serializes the entire capability to NBT. */
    CompoundTag serializeNBT();

    /** Deserializes the capability from NBT. */
    void deserializeNBT(CompoundTag tag);

    /**
     * Copies all data from another capability instance (used on player
     * clone/respawn).
     */
    void copyFrom(PlayerGodCapability other);
}

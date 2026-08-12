package net.mchiavelli.godworship.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default implementation of {@link PlayerGodCapability}.
 * Stores dedication, worship points, cooldown timestamps, and persistent
 * effects.
 */
public class PlayerGodCapabilityImpl implements PlayerGodCapability {

    private String dedicatedGod = "";
    private final Map<String, Integer> worshipPoints = new HashMap<>();
    private long lastWorshipTime = 0;
    private long lastDedicationTime = 0;
    private final List<MobEffectInstance> persistentEffects = new ArrayList<>();
    private final Map<String, Long> invocationCooldowns = new HashMap<>();

    // ── Dedication ──────────────────────────────────────────────────────

    @Override
    public String getDedicatedGod() {
        return dedicatedGod;
    }

    @Override
    public void setDedicatedGod(String godId) {
        this.dedicatedGod = godId != null ? godId : "";
    }

    @Override
    public boolean hasDedication() {
        return !dedicatedGod.isEmpty();
    }

    // ── Worship Points ──────────────────────────────────────────────────

    @Override
    public int getWorshipPoints(String godId) {
        return worshipPoints.getOrDefault(godId, 0);
    }

    @Override
    public void addWorshipPoints(String godId, int amount) {
        int current = getWorshipPoints(godId);
        int newValue = Math.max(0, current + amount);
        worshipPoints.put(godId, newValue);
    }

    @Override
    public void setWorshipPoints(String godId, int amount) {
        worshipPoints.put(godId, Math.max(0, amount));
    }

    @Override
    public void resetWorshipPoints(String godId) {
        worshipPoints.put(godId, 0);
    }

    @Override
    public Map<String, Integer> getAllWorshipPoints() {
        return Collections.unmodifiableMap(worshipPoints);
    }

    @Override
    public void performWorship(String godId, long time) {
        setLastWorshipTime(time);
        // Might add other logic here later
    }

    // ── Cooldowns ───────────────────────────────────────────────────────

    @Override
    public long getLastWorshipTime() {
        return lastWorshipTime;
    }

    @Override
    public void setLastWorshipTime(long time) {
        this.lastWorshipTime = time;
    }

    @Override
    public long getLastDedicationTime() {
        return lastDedicationTime;
    }

    @Override
    public void setLastDedicationTime(long time) {
        this.lastDedicationTime = time;
    }

    // ── Invocation Cooldowns ────────────────────────────────────────────

    @Override
    public long getInvocationCooldown(String invocationId) {
        return invocationCooldowns.getOrDefault(invocationId, 0L);
    }

    @Override
    public void setInvocationCooldown(String invocationId, long tick) {
        invocationCooldowns.put(invocationId, tick);
    }

    // ── Persistent Effects (Curses) ─────────────────────────────────────

    @Override
    public void addPersistentEffect(MobEffectInstance instance) {
        // Remove existing of same type to avoid duplicates?
        persistentEffects.removeIf(e -> e.getEffect() == instance.getEffect());
        persistentEffects.add(instance);
    }

    @Override
    public List<MobEffectInstance> getPersistentEffects() {
        return new ArrayList<>(persistentEffects); // Return copy
    }

    @Override
    public void clearPersistentEffects() {
        persistentEffects.clear();
    }

    @Override
    public void setPersistentEffects(List<MobEffectInstance> effects) {
        persistentEffects.clear();
        persistentEffects.addAll(effects);
    }

    // ── Serialization ───────────────────────────────────────────────────

    private static final String TAG_DEDICATED_GOD = "DedicatedGod";
    private static final String TAG_WORSHIP_POINTS = "WorshipPoints";
    private static final String TAG_LAST_WORSHIP = "LastWorshipTime";
    private static final String TAG_LAST_DEDICATION = "LastDedicationTime";
    private static final String TAG_PERSISTENT_EFFECTS = "PersistentEffects";
    private static final String TAG_INVOCATION_COOLDOWNS = "InvocationCooldowns";

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_DEDICATED_GOD, dedicatedGod);
        tag.putLong(TAG_LAST_WORSHIP, lastWorshipTime);
        tag.putLong(TAG_LAST_DEDICATION, lastDedicationTime);

        CompoundTag wpTag = new CompoundTag();
        for (Map.Entry<String, Integer> entry : worshipPoints.entrySet()) {
            wpTag.putInt(entry.getKey(), entry.getValue());
        }
        tag.put(TAG_WORSHIP_POINTS, wpTag);

        ListTag effectsList = new ListTag();
        for (MobEffectInstance effect : persistentEffects) {
            CompoundTag effectTag = new CompoundTag();
            effect.save(effectTag);
            effectsList.add(effectTag);
        }
        tag.put(TAG_PERSISTENT_EFFECTS, effectsList);

        CompoundTag invCooldownTag = new CompoundTag();
        for (Map.Entry<String, Long> entry : invocationCooldowns.entrySet()) {
            invCooldownTag.putLong(entry.getKey(), entry.getValue());
        }
        tag.put(TAG_INVOCATION_COOLDOWNS, invCooldownTag);

        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.dedicatedGod = tag.getString(TAG_DEDICATED_GOD);
        this.lastWorshipTime = tag.getLong(TAG_LAST_WORSHIP);
        this.lastDedicationTime = tag.getLong(TAG_LAST_DEDICATION);

        this.worshipPoints.clear();
        if (tag.contains(TAG_WORSHIP_POINTS)) {
            CompoundTag wpTag = tag.getCompound(TAG_WORSHIP_POINTS);
            for (String key : wpTag.getAllKeys()) {
                this.worshipPoints.put(key, wpTag.getInt(key));
            }
        }

        this.persistentEffects.clear();
        if (tag.contains(TAG_PERSISTENT_EFFECTS)) {
            ListTag list = tag.getList(TAG_PERSISTENT_EFFECTS, 10); // 10 = CompoundTag
            for (int i = 0; i < list.size(); i++) {
                CompoundTag effectTag = list.getCompound(i);
                MobEffectInstance effect = MobEffectInstance.load(effectTag);
                if (effect != null) {
                    this.persistentEffects.add(effect);
                }
            }
        }

        this.invocationCooldowns.clear();
        if (tag.contains(TAG_INVOCATION_COOLDOWNS)) {
            CompoundTag invTag = tag.getCompound(TAG_INVOCATION_COOLDOWNS);
            for (String key : invTag.getAllKeys()) {
                this.invocationCooldowns.put(key, invTag.getLong(key));
            }
        }
    }

    @Override
    public void copyFrom(PlayerGodCapability other) {
        CompoundTag data = other.serializeNBT();
        this.deserializeNBT(data);
    }
}

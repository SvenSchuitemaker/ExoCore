package com.svenschuitemaker.exocore.player;

import java.util.UUID;

public final class PlayerProfile {

    private final UUID uuid;
    private String lastName;
    private int miningLevel;
    private long miningExperience;
    private long credits;
    private boolean dirty;

    public PlayerProfile(UUID uuid, String lastName, int miningLevel, long miningExperience, long credits) {
        this.uuid = uuid;
        this.lastName = lastName;
        this.miningLevel = Math.max(1, miningLevel);
        this.miningExperience = Math.max(0, miningExperience);
        this.credits = Math.max(0, credits);
    }

    public UUID uuid() { return uuid; }
    public String lastName() { return lastName; }
    public int miningLevel() { return miningLevel; }
    public long miningExperience() { return miningExperience; }
    public long credits() { return credits; }
    public boolean dirty() { return dirty; }

    public void setLastName(String lastName) {
        if (!this.lastName.equals(lastName)) {
            this.lastName = lastName;
            this.dirty = true;
        }
    }

    public void addExperience(long amount) {
        miningExperience += Math.max(0, amount);
        recalculateLevel();
        dirty = true;
    }

    public void addCredits(long amount) {
        credits = Math.max(0, credits + amount);
        dirty = true;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public long experienceRequiredForNextLevel() {
        return totalExperienceForLevel(miningLevel + 1) - miningExperience;
    }

    public static long totalExperienceForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        return Math.round(100.0 * Math.pow(level - 1, 1.55));
    }

    private void recalculateLevel() {
        int calculated = miningLevel;
        while (miningExperience >= totalExperienceForLevel(calculated + 1)) {
            calculated++;
        }
        miningLevel = calculated;
    }
}

package com.yppowers.config;

/** Configuration for world artifacts (Grimoire of Light & Gauntlet of Darkness). */
public final class ArtifactConfig {
    public boolean autoSpawnEnabled = true;
    public int spawnRadiusMin = 300;
    public int spawnRadiusMax = 2500;
    public int respawnDelayMinutes = 30;

    // Grimoire of Light
    public double grimoireBeamRange = 36.0;
    public double grimoireBeamDamagePerPulse = 2.5;
    public int grimoireBeamPulseTicks = 10;
    public double grimoireBeamEnergyPerSecond = 8.0;
    public double grimoireFlightEnergyPerSecond = 2.0;
    public boolean grimoireBeamBreaksBlocks = false;

    // Gauntlet of Darkness
    public double gauntletInfluenceRadius = 24.0;
    public int gauntletMaxBlackenedMobsPerTick = 20;
    public double gauntletDamageBonusMultiplier = 1.25;

    // Gauntlet of Darkness — Power Copy (right-click)
    public boolean gauntletCopyEnabled = true;
    public double gauntletCopyRange = 32.0;
    public int gauntletCopyCooldownSeconds = 300;
    public double gauntletCopyEnergyCost = 40.0;

    public void validate() {
        spawnRadiusMin = ConfigMath.clamp(spawnRadiusMin, 50, 10000, 300);
        spawnRadiusMax = ConfigMath.clamp(spawnRadiusMax, spawnRadiusMin + 50, 20000, 2500);
        respawnDelayMinutes = ConfigMath.clamp(respawnDelayMinutes, 1, 1440, 30);
        grimoireBeamRange = ConfigMath.clamp(grimoireBeamRange, 8.0, 96.0, 36.0);
        grimoireBeamDamagePerPulse = ConfigMath.clamp(grimoireBeamDamagePerPulse, 0.5, 40.0, 2.5);
        grimoireBeamPulseTicks = ConfigMath.clamp(grimoireBeamPulseTicks, 2, 40, 10);
        grimoireBeamEnergyPerSecond = ConfigMath.clamp(grimoireBeamEnergyPerSecond, 0.0, 50.0, 8.0);
        grimoireFlightEnergyPerSecond = ConfigMath.clamp(grimoireFlightEnergyPerSecond, 0.0, 50.0, 2.0);
        gauntletInfluenceRadius = ConfigMath.clamp(gauntletInfluenceRadius, 6.0, 128.0, 24.0);
        gauntletMaxBlackenedMobsPerTick = ConfigMath.clamp(gauntletMaxBlackenedMobsPerTick, 1, 100, 20);
        gauntletDamageBonusMultiplier = ConfigMath.clamp(gauntletDamageBonusMultiplier, 1.0, 4.0, 1.25);
        gauntletCopyRange = ConfigMath.clamp(gauntletCopyRange, 4.0, 256.0, 32.0);
        gauntletCopyCooldownSeconds = ConfigMath.clamp(gauntletCopyCooldownSeconds, 0, 86400, 300);
        gauntletCopyEnergyCost = ConfigMath.clamp(gauntletCopyEnergyCost, 0.0, 10000.0, 40.0);
    }
}

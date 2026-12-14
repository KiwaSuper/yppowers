package com.yppowers.config;

/** Configuration for Awakening ultimates, cooldowns, confirmations, and destructive caps (rebalanced v3.0). */
public final class AwakeningConfig {
    public boolean enabled = true;
    public int confirmationTimeoutSeconds = 12;

    // Serious Punch — Omni-Punch
    public int omniPunchCooldownSeconds = 180;
    public int omniPunchLength = 32;
    public int omniPunchRadius = 3;
    public double omniPunchDamage = 18.0;

    // Fire God — Wither Ascendance
    public int witherAscendanceCooldownSeconds = 180;
    public int witherAscendanceDurationSeconds = 20;
    public int witherSkullCooldownTicks = 14;
    public double witherSkullDamage = 9.0;

    // Poseidon — Ocean Sink
    public int poseidonSinkCooldownSeconds = 240;
    public int poseidonSinkRadius = 64;
    public int poseidonSinkDepth = 8;

    // GOAT — High-Speed Ram
    public int goatRamCooldownSeconds = 150;
    public int goatRamDurationSeconds = 10;
    public double goatRamDamage = 8.5;
    public int goatYummyKebabWindowSeconds = 30;
    public int goatYummyKebabGoal = 10;

    // Teleport Gambit — Structure Teleport
    public int gambitStructureCooldownSeconds = 240;
    public int gambitStructureSearchCooldownTicks = 40;
    public int gambitStructureSearchChunks = 100;

    // Time Warper — Time Domain & Portable Chunks
    public int timeDomainCooldownSeconds = 60;
    public int portableChunkCooldownSeconds = 30;
    public int portableChunkMaxWidth = 14;
    public int portableChunkMaxHeight = 20;

    // Shadow Archer — Shadow Barrage
    public int shadowArcherCooldownSeconds = 150;
    public int shadowArcherVolleyCount = 9;

    // Fallout Warrior — Nuclear Legion
    public int falloutCooldownSeconds = 160;
    public int falloutLegionBonusCount = 3;

    // Fallout Warrior — Toxic Bomb
    public double falloutToxicBombDamage = 12.0;
    public int falloutToxicBombRadius = 12;
    public int falloutToxicBombPoisonTicks = 200;
    public int falloutToxicBombPoisonAmplifier = 1;
    public int falloutToxicBombCooldownSeconds = 90;
    public double falloutToxicBombEnergyCost = 50.0;

    // Fallout Warrior — empowered minions
    public double falloutMinionHealthMultiplier = 2.0;
    public double falloutMinionDamageMultiplier = 1.5;

    // Spidey — Web Storm
    public int spideyCooldownSeconds = 150;
    public int spideyStormRadius = 12;

    // Thor — Stormbreaker Call
    public int thorCooldownSeconds = 150;
    public int thorStormStrikes = 6;
    public double thorStormDamage = 9.0;

    public void validate() {
        confirmationTimeoutSeconds = ConfigMath.clamp(confirmationTimeoutSeconds, 3, 60, 12);
        omniPunchCooldownSeconds = ConfigMath.clamp(omniPunchCooldownSeconds, 10, 3600, 180);
        omniPunchLength = ConfigMath.clamp(omniPunchLength, 6, 64, 32);
        omniPunchRadius = ConfigMath.clamp(omniPunchRadius, 1, 8, 3);
        omniPunchDamage = ConfigMath.clamp(omniPunchDamage, 1.0, 200.0, 18.0);
        witherAscendanceCooldownSeconds = ConfigMath.clamp(witherAscendanceCooldownSeconds, 10, 3600, 180);
        witherAscendanceDurationSeconds = ConfigMath.clamp(witherAscendanceDurationSeconds, 5, 180, 20);
        witherSkullCooldownTicks = ConfigMath.clamp(witherSkullCooldownTicks, 2, 100, 14);
        witherSkullDamage = ConfigMath.clamp(witherSkullDamage, 1.0, 100.0, 9.0);
        poseidonSinkCooldownSeconds = ConfigMath.clamp(poseidonSinkCooldownSeconds, 10, 3600, 240);
        poseidonSinkRadius = ConfigMath.clamp(poseidonSinkRadius, 8, 128, 64);
        poseidonSinkDepth = ConfigMath.clamp(poseidonSinkDepth, 3, 24, 8);
        goatRamCooldownSeconds = ConfigMath.clamp(goatRamCooldownSeconds, 10, 3600, 150);
        goatRamDurationSeconds = ConfigMath.clamp(goatRamDurationSeconds, 3, 60, 10);
        goatRamDamage = ConfigMath.clamp(goatRamDamage, 1.0, 100.0, 8.5);
        goatYummyKebabWindowSeconds = ConfigMath.clamp(goatYummyKebabWindowSeconds, 5, 120, 30);
        goatYummyKebabGoal = ConfigMath.clamp(goatYummyKebabGoal, 1, 50, 10);
        gambitStructureCooldownSeconds = ConfigMath.clamp(gambitStructureCooldownSeconds, 10, 86400, 240);
        gambitStructureSearchCooldownTicks = ConfigMath.clamp(gambitStructureSearchCooldownTicks, 10, 200, 40);
        gambitStructureSearchChunks = ConfigMath.clamp(gambitStructureSearchChunks, 16, 200, 100);
        timeDomainCooldownSeconds = ConfigMath.clamp(timeDomainCooldownSeconds, 5, 1200, 60);
        portableChunkCooldownSeconds = ConfigMath.clamp(portableChunkCooldownSeconds, 5, 1200, 30);
        portableChunkMaxWidth = ConfigMath.clamp(portableChunkMaxWidth, 4, 16, 14);
        portableChunkMaxHeight = ConfigMath.clamp(portableChunkMaxHeight, 4, 32, 20);
        shadowArcherCooldownSeconds = ConfigMath.clamp(shadowArcherCooldownSeconds, 10, 3600, 150);
        shadowArcherVolleyCount = ConfigMath.clamp(shadowArcherVolleyCount, 3, 30, 9);
        falloutCooldownSeconds = ConfigMath.clamp(falloutCooldownSeconds, 10, 3600, 160);
        falloutLegionBonusCount = ConfigMath.clamp(falloutLegionBonusCount, 1, 10, 3);
        falloutToxicBombDamage = ConfigMath.clamp(falloutToxicBombDamage, 1.0, 100.0, 12.0);
        falloutToxicBombRadius = ConfigMath.clamp(falloutToxicBombRadius, 1, 64, 12);
        falloutToxicBombPoisonTicks = ConfigMath.clamp(falloutToxicBombPoisonTicks, 0, 600, 200);
        falloutToxicBombPoisonAmplifier = ConfigMath.clamp(falloutToxicBombPoisonAmplifier, 0, 5, 1);
        falloutToxicBombCooldownSeconds = ConfigMath.clamp(falloutToxicBombCooldownSeconds, 10, 3600, 90);
        falloutToxicBombEnergyCost = ConfigMath.clamp(falloutToxicBombEnergyCost, 0.0, 500.0, 50.0);
        falloutMinionHealthMultiplier = ConfigMath.clamp(falloutMinionHealthMultiplier, 0.5, 10.0, 2.0);
        falloutMinionDamageMultiplier = ConfigMath.clamp(falloutMinionDamageMultiplier, 0.5, 10.0, 1.5);
        spideyCooldownSeconds = ConfigMath.clamp(spideyCooldownSeconds, 10, 3600, 150);
        spideyStormRadius = ConfigMath.clamp(spideyStormRadius, 4, 24, 12);
        thorCooldownSeconds = ConfigMath.clamp(thorCooldownSeconds, 10, 3600, 150);
        thorStormStrikes = ConfigMath.clamp(thorStormStrikes, 2, 20, 6);
        thorStormDamage = ConfigMath.clamp(thorStormDamage, 1.0, 100.0, 9.0);
    }
}

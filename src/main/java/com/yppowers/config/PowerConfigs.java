package com.yppowers.config;

import java.util.Locale;
import java.util.Set;

/** Clean, strongly-typed nested configuration blocks for all 17 powers (rebalanced v3.0 SMP defaults). */
public final class PowerConfigs {
    public Divinity divinity = new Divinity();
    public Goat goat = new Goat();
    public TimeWarper timeWarper = new TimeWarper();
    public TeleportGambit teleportGambit = new TeleportGambit();
    public SeriousPunch seriousPunch = new SeriousPunch();
    public Poseidon poseidon = new Poseidon();
    public ShadowArcher shadowArcher = new ShadowArcher();
    public BootsOfTheSky bootsOfTheSky = new BootsOfTheSky();
    public StickOfDeletion stickOfDeletion = new StickOfDeletion();
    public FireGod fireGod = new FireGod();
    public IceEmperor iceEmperor = new IceEmperor();
    public Thor thor = new Thor();
    public FalloutWarrior falloutWarrior = new FalloutWarrior();
    public Spidey spidey = new Spidey();
    public SpiritChanneler spiritChanneler = new SpiritChanneler();
    public Illusionist illusionist = new Illusionist();
    public Kitsune kitsune = new Kitsune();

    public void validate() {
        if (divinity == null) divinity = new Divinity();
        if (goat == null) goat = new Goat();
        if (timeWarper == null) timeWarper = new TimeWarper();
        if (teleportGambit == null) teleportGambit = new TeleportGambit();
        if (seriousPunch == null) seriousPunch = new SeriousPunch();
        if (poseidon == null) poseidon = new Poseidon();
        if (shadowArcher == null) shadowArcher = new ShadowArcher();
        if (bootsOfTheSky == null) bootsOfTheSky = new BootsOfTheSky();
        if (stickOfDeletion == null) stickOfDeletion = new StickOfDeletion();
        if (fireGod == null) fireGod = new FireGod();
        if (iceEmperor == null) iceEmperor = new IceEmperor();
        if (thor == null) thor = new Thor();
        if (falloutWarrior == null) falloutWarrior = new FalloutWarrior();
        if (spidey == null) spidey = new Spidey();
        if (spiritChanneler == null) spiritChanneler = new SpiritChanneler();
        if (illusionist == null) illusionist = new Illusionist();
        if (kitsune == null) kitsune = new Kitsune();

        divinity.validate();
        goat.validate();
        timeWarper.validate();
        teleportGambit.validate();
        seriousPunch.validate();
        poseidon.validate();
        shadowArcher.validate();
        bootsOfTheSky.validate();
        stickOfDeletion.validate();
        fireGod.validate();
        iceEmperor.validate();
        thor.validate();
        falloutWarrior.validate();
        spidey.validate();
        spiritChanneler.validate();
        illusionist.validate();
        kitsune.validate();
    }

    public static final class Divinity {
        public int healRadius = 10;
        public double healAmount = 0.6;
        public int forcefieldDurationTicks = 240;
        public int forcefieldCooldownTicks = 500;
        public double damageReflectRatio = 0.25;

        void validate() {
            healRadius = ConfigMath.clamp(healRadius, 2, 64, 10);
            healAmount = ConfigMath.clamp(healAmount, 0.0, 20.0, 0.6);
            forcefieldDurationTicks = ConfigMath.clamp(forcefieldDurationTicks, 20, 6000, 240);
            forcefieldCooldownTicks = ConfigMath.clamp(forcefieldCooldownTicks, 0, 120000, 500);
            damageReflectRatio = ConfigMath.clamp(damageReflectRatio, 0.0, 1.0, 0.25);
        }
    }

    public static final class Goat {
        public double jumpMultiplier = 1.25;
        public int jumpBoostAmplifier = 0;
        public double sprintStartMultiplier = 1.4;
        public double maxSpeed = 2.6;
        public int sprintAccelerationTicks = 80;
        public int sprintResetDelayTicks = 10;
        public boolean preserveSprintWhileJumping = true;
        public boolean sprintEnabled = true;
        public boolean sprintParticlesEnabled = false;
        public boolean sprintSoundsEnabled = false;
        public boolean jumpFallProtectionEnabled = true;
        public double jumpFallDamageMultiplier = 0.0;
        public boolean passiveFallProtectionEnabled = true;
        public double passiveFallDamageMultiplier = 0.4;
        public int overdriveDurationTicks = 240;
        public int overdriveCooldownTicks = 1200;
        public double overdriveEnergyCost = 45.0;
        public double overdriveMovementMultiplier = 2.0;
        public double overdriveJumpMultiplier = 2.2;
        public double overdriveKnockbackResistanceBonus = 0.5;
        public double overdriveMaxDamageDebt = 40.0;
        public int overdriveDebtReleaseIntervalTicks = 10;
        public double overdriveDebtReleasePerHit = 1.0;

        void validate() {
            jumpMultiplier = ConfigMath.clamp(jumpMultiplier, 1.0, 2.5, 1.25);
            jumpBoostAmplifier = ConfigMath.clamp(jumpBoostAmplifier, 0, 2, 0);
            maxSpeed = ConfigMath.clamp(maxSpeed, 1.0, 10.0, 2.6);
            sprintStartMultiplier = ConfigMath.clamp(sprintStartMultiplier, 1.0, maxSpeed, 1.4);
            sprintAccelerationTicks = ConfigMath.clamp(sprintAccelerationTicks, 1, 2400, 80);
            sprintResetDelayTicks = ConfigMath.clamp(sprintResetDelayTicks, 0, 1200, 10);
            jumpFallDamageMultiplier = ConfigMath.clamp(jumpFallDamageMultiplier, 0.0, 1.0, 0.0);
            passiveFallDamageMultiplier = ConfigMath.clamp(passiveFallDamageMultiplier, 0.0, 1.0, 0.4);
            overdriveDurationTicks = ConfigMath.clamp(overdriveDurationTicks, 1, 12000, 240);
            overdriveCooldownTicks = ConfigMath.clamp(overdriveCooldownTicks, 0, 120000, 1200);
            overdriveEnergyCost = ConfigMath.clamp(overdriveEnergyCost, 0.0, 100000.0, 45.0);
            overdriveMovementMultiplier = ConfigMath.clamp(overdriveMovementMultiplier, 1.0, 10.0, 2.0);
            overdriveJumpMultiplier = ConfigMath.clamp(overdriveJumpMultiplier, 1.0, 10.0, 2.2);
            overdriveKnockbackResistanceBonus = ConfigMath.clamp(overdriveKnockbackResistanceBonus, 0.0, 1.0, 0.5);
            overdriveMaxDamageDebt = ConfigMath.clamp(overdriveMaxDamageDebt, 1.0, 10000.0, 40.0);
            overdriveDebtReleaseIntervalTicks = ConfigMath.clamp(overdriveDebtReleaseIntervalTicks, 1, 1200, 10);
            overdriveDebtReleasePerHit = ConfigMath.clamp(overdriveDebtReleasePerHit, 0.1, 100.0, 1.0);
        }
    }

    public static final class TimeWarper {
        public int timeStopDurationTicks = 90;
        public int timeStopCooldownTicks = 500;
        public int rewindCooldownTicks = 400;
        public int formSwitchCooldownTicks = 200;
        public int blackHoleChargeTicks = 40;
        public int blackHolePullTicks = 80;
        public double blackHoleEntityRadius = 16.0;
        public double blackHoleTerrainRadius = 8.0;
        public double blackHoleImplosionRadius = 10.0;
        public double blackHoleMaxDamage = 8.0;
        public int blackHoleCooldownTicks = 2400;
        public double blackHoleHealthSacrificePercent = 0.30;
        public double blackHoleEnergyCost = 60.0;
        public boolean blackHoleTerrainDamage = true;
        public boolean blackHoleAffectPlayers = true;
        public boolean blackHoleAffectMobs = true;
        public boolean blackHoleAffectItems = true;
        public double blackHoleItemsForMaxPower = 256.0;
        public double blackHoleMaxPowerMultiplier = 2.0;
        public double blackHoleBlockItemValue = 0.02;
        public double blackHoleMaxBlastDamage = 14.0;
        public int blackHoleMaxBlocksPerTick = 48;
        public double cloneEnergyCost = 15.0;
        public int cloneShardsCost = 3;
        public double eliteCloneEnergyCost = 30.0;
        public int eliteCloneGoldenShardsCost = 1;
        public int cloneMaxActive = 8;
        public int cloneLifespanTicks = 2400;
        public int timeShardLifetimeTicks = 80;
        public double timeShardDropChance = 0.18;
        public double goldenShardDropChance = 0.30;

        void validate() {
            timeStopDurationTicks = ConfigMath.clamp(timeStopDurationTicks, 20, 1200, 90);
            timeStopCooldownTicks = ConfigMath.clamp(timeStopCooldownTicks, 0, 120000, 500);
            rewindCooldownTicks = ConfigMath.clamp(rewindCooldownTicks, 0, 120000, 400);
            formSwitchCooldownTicks = ConfigMath.clamp(formSwitchCooldownTicks, 0, 1200000, 200);
            blackHoleChargeTicks = ConfigMath.clamp(blackHoleChargeTicks, 1, 1200, 40);
            blackHolePullTicks = ConfigMath.clamp(blackHolePullTicks, 1, 1200, 80);
            blackHoleEntityRadius = ConfigMath.clamp(blackHoleEntityRadius, 1.0, 128.0, 16.0);
            blackHoleTerrainRadius = ConfigMath.clamp(blackHoleTerrainRadius, 0.0, 32.0, 8.0);
            blackHoleImplosionRadius = ConfigMath.clamp(blackHoleImplosionRadius, 1.0, 64.0, 10.0);
            blackHoleMaxDamage = ConfigMath.clamp(blackHoleMaxDamage, 0.0, 100.0, 8.0);
            blackHoleCooldownTicks = ConfigMath.clamp(blackHoleCooldownTicks, 0, 1200000, 2400);
            blackHoleHealthSacrificePercent = ConfigMath.clamp(blackHoleHealthSacrificePercent, 0.0, 0.95, 0.30);
            blackHoleEnergyCost = ConfigMath.clamp(blackHoleEnergyCost, 0.0, 100000.0, 60.0);
            blackHoleItemsForMaxPower = ConfigMath.clamp(blackHoleItemsForMaxPower, 1.0, 100000.0, 256.0);
            blackHoleMaxPowerMultiplier = ConfigMath.clamp(blackHoleMaxPowerMultiplier, 1.0, 6.0, 2.0);
            blackHoleBlockItemValue = ConfigMath.clamp(blackHoleBlockItemValue, 0.0, 10.0, 0.02);
            blackHoleMaxBlastDamage = ConfigMath.clamp(blackHoleMaxBlastDamage, 0.0, 200.0, 14.0);
            blackHoleMaxBlocksPerTick = ConfigMath.clamp(blackHoleMaxBlocksPerTick, 0, 512, 48);
            cloneEnergyCost = ConfigMath.clamp(cloneEnergyCost, 0.0, 100000.0, 15.0);
            cloneShardsCost = ConfigMath.clamp(cloneShardsCost, 0, 1000, 3);
            eliteCloneEnergyCost = ConfigMath.clamp(eliteCloneEnergyCost, 0.0, 100000.0, 30.0);
            eliteCloneGoldenShardsCost = ConfigMath.clamp(eliteCloneGoldenShardsCost, 0, 64, 1);
            cloneMaxActive = ConfigMath.clamp(cloneMaxActive, 1, 100, 8);
            cloneLifespanTicks = ConfigMath.clamp(cloneLifespanTicks, 100, 72000, 2400);
            timeShardLifetimeTicks = ConfigMath.clamp(timeShardLifetimeTicks, 20, 1200, 80);
            timeShardDropChance = ConfigMath.clamp(timeShardDropChance, 0.0, 1.0, 0.18);
            goldenShardDropChance = ConfigMath.clamp(goldenShardDropChance, 0.0, 1.0, 0.30);
        }
    }

    public static final class TeleportGambit {
        public int gatewayCooldownTicks = 240;
        public int gatewayDurationTicks = 120;
        public int domainChargeTicks = 60;
        public double domainPullRadius = 16.0;
        public int domainCooldownTicks = 2400;

        void validate() {
            gatewayCooldownTicks = ConfigMath.clamp(gatewayCooldownTicks, 0, 120000, 240);
            gatewayDurationTicks = ConfigMath.clamp(gatewayDurationTicks, 20, 1200, 120);
            domainChargeTicks = ConfigMath.clamp(domainChargeTicks, 20, 1200, 60);
            domainPullRadius = ConfigMath.clamp(domainPullRadius, 4.0, 128.0, 16.0);
            domainCooldownTicks = ConfigMath.clamp(domainCooldownTicks, 0, 1200000, 2400);
        }
    }

    public static final class SeriousPunch {
        public int cooldownTicks = 180;
        public double raycastRange = 36.0;
        public int momentumMax = 6;
        public int momentumGainPerHit = 1;
        public int momentumDecayTicks = 80;
        public double momentumDamagePerStack = 0.08;
        public double helldiveEnergyCost = 25.0;
        public double helldiveDamage = 9.5;
        public double helldiveRadius = 6.0;
        public int helldiveCraterRadius = 3;
        public int helldiveCraterDepth = 2;
        public double helldiveLaunchVelocity = 1.2;
        public int helldiveCooldownTicks = 240;

        void validate() {
            cooldownTicks = ConfigMath.clamp(cooldownTicks, 0, 120000, 180);
            raycastRange = ConfigMath.clamp(raycastRange, 8.0, 128.0, 36.0);
            momentumMax = ConfigMath.clamp(momentumMax, 1, 50, 6);
            momentumGainPerHit = ConfigMath.clamp(momentumGainPerHit, 1, 10, 1);
            momentumDecayTicks = ConfigMath.clamp(momentumDecayTicks, 10, 1200, 80);
            momentumDamagePerStack = ConfigMath.clamp(momentumDamagePerStack, 0.0, 2.0, 0.08);
            helldiveEnergyCost = ConfigMath.clamp(helldiveEnergyCost, 0.0, 100000.0, 25.0);
            helldiveDamage = ConfigMath.clamp(helldiveDamage, 0.0, 200.0, 9.5);
            helldiveRadius = ConfigMath.clamp(helldiveRadius, 2.0, 32.0, 6.0);
            helldiveCraterRadius = ConfigMath.clamp(helldiveCraterRadius, 1, 12, 3);
            helldiveCraterDepth = ConfigMath.clamp(helldiveCraterDepth, 1, 8, 2);
            helldiveLaunchVelocity = ConfigMath.clamp(helldiveLaunchVelocity, 0.3, 4.0, 1.2);
            helldiveCooldownTicks = ConfigMath.clamp(helldiveCooldownTicks, 0, 120000, 240);
        }
    }

    public static final class Poseidon {
        public int tridentSwapCooldownTicks = 40;
        public int waterRegenerationAmplifier = 2;
        public boolean waterBuffsEnabled = true;
        public int waterHasteAmplifier = 0;
        public int waterResistanceAmplifier = 0;
        public int waterStrengthAmplifier = 0;
        public boolean waterHungerProtectionEnabled = true;
        public String waterCondition = "TOUCHING";
        public int tsunamiCooldownTicks = 1200;
        public double tsunamiSearchRadius = 64.0;
        public double tsunamiWaveRadius = 14.0;
        public int tsunamiWaveDurationTicks = 36;
        public double tsunamiDamage = 9.0;
        public int tsunamiStunTicks = 40;
        public int tsunamiBuffTicks = 300;
        public int tsunamiBuffRegenerationAmplifier = 1;

        void validate() {
            tridentSwapCooldownTicks = ConfigMath.clamp(tridentSwapCooldownTicks, 0, 12000, 40);
            waterRegenerationAmplifier = ConfigMath.clamp(waterRegenerationAmplifier, 0, 9, 2);
            waterHasteAmplifier = ConfigMath.clamp(waterHasteAmplifier, 0, 3, 0);
            waterResistanceAmplifier = ConfigMath.clamp(waterResistanceAmplifier, 0, 2, 0);
            waterStrengthAmplifier = ConfigMath.clamp(waterStrengthAmplifier, 0, 2, 0);
            waterCondition = waterCondition == null ? "TOUCHING" : waterCondition.trim().toUpperCase(Locale.ROOT);
            if (!Set.of("TOUCHING", "SUBMERGED", "SWIMMING_OR_SUBMERGED").contains(waterCondition)) {
                waterCondition = "TOUCHING";
            }
            tsunamiCooldownTicks = ConfigMath.clamp(tsunamiCooldownTicks, 0, 1200000, 1200);
            tsunamiSearchRadius = ConfigMath.clamp(tsunamiSearchRadius, 1.0, 100.0, 64.0);
            tsunamiWaveRadius = ConfigMath.clamp(tsunamiWaveRadius, 1.0, 64.0, 14.0);
            tsunamiWaveDurationTicks = ConfigMath.clamp(tsunamiWaveDurationTicks, 10, 100, 36);
            tsunamiDamage = ConfigMath.clamp(tsunamiDamage, 0.0, 100.0, 9.0);
            tsunamiStunTicks = ConfigMath.clamp(tsunamiStunTicks, 0, 1200, 40);
            tsunamiBuffTicks = ConfigMath.clamp(tsunamiBuffTicks, 1, 12000, 300);
            tsunamiBuffRegenerationAmplifier = ConfigMath.clamp(tsunamiBuffRegenerationAmplifier, 0, 9, 1);
        }
    }

    public static final class ShadowArcher {
        public int morphCooldownTicks = 120;
        public double specialArrowEnergyCost = 8.0;
        public int railshotBaseDrawTicks = 4;
        public int railshotMaxDrawTicks = 20;
        public int railshotDrawGainTicks = 2;
        public int railshotChargeDecayTicks = 100;
        public double railshotSpeedMultiplierPerCharge = 0.08;
        public double railshotDamageMultiplierPerCharge = 0.10;
        public double railshotInaccuracyMultiplierPerCharge = 0.08;

        void validate() {
            morphCooldownTicks = ConfigMath.clamp(morphCooldownTicks, 0, 12000, 120);
            specialArrowEnergyCost = ConfigMath.clamp(specialArrowEnergyCost, 0.0, 100000.0, 8.0);
            railshotBaseDrawTicks = ConfigMath.clamp(railshotBaseDrawTicks, 1, 40, 4);
            railshotMaxDrawTicks = ConfigMath.clamp(railshotMaxDrawTicks, railshotBaseDrawTicks, 80, 20);
            railshotDrawGainTicks = ConfigMath.clamp(railshotDrawGainTicks, 1, 20, 2);
            railshotChargeDecayTicks = ConfigMath.clamp(railshotChargeDecayTicks, 10, 1200, 100);
            railshotSpeedMultiplierPerCharge = ConfigMath.clamp(railshotSpeedMultiplierPerCharge, 0.0, 1.0, 0.08);
            railshotDamageMultiplierPerCharge = ConfigMath.clamp(railshotDamageMultiplierPerCharge, 0.0, 1.0, 0.10);
            railshotInaccuracyMultiplierPerCharge = ConfigMath.clamp(railshotInaccuracyMultiplierPerCharge, 0.0, 1.0, 0.08);
        }
    }

    public static final class BootsOfTheSky {
        public int flightDurationTicks = 4800;
        public int rechargeDurationTicks = 1800;
        public double flightEnergyDrainPerSecond = 0.25;
        public int raigoChargeTicks = 40;
        public double raigoRange = 64.0;
        public double raigoRadius = 14.0;
        public double raigoMaxDamage = 12.0;
        public int raigoCooldownTicks = 1800;
        public double raigoEnergyCost = 55.0;
        public boolean raigoTerrainDamage = false;
        public int raigoMaxBlocksPerTick = 64;

        void validate() {
            flightDurationTicks = ConfigMath.clamp(flightDurationTicks, 20, 72000, 4800);
            rechargeDurationTicks = ConfigMath.clamp(rechargeDurationTicks, 20, 72000, 1800);
            flightEnergyDrainPerSecond = ConfigMath.clamp(flightEnergyDrainPerSecond, 0.0, 100.0, 0.25);
            raigoChargeTicks = ConfigMath.clamp(raigoChargeTicks, 1, 1200, 40);
            raigoRange = ConfigMath.clamp(raigoRange, 1.0, 256.0, 64.0);
            raigoRadius = ConfigMath.clamp(raigoRadius, 1.0, 128.0, 14.0);
            raigoMaxDamage = ConfigMath.clamp(raigoMaxDamage, 0.0, 100.0, 12.0);
            raigoCooldownTicks = ConfigMath.clamp(raigoCooldownTicks, 0, 1200000, 1800);
            raigoEnergyCost = ConfigMath.clamp(raigoEnergyCost, 0.0, 100000.0, 55.0);
            raigoMaxBlocksPerTick = ConfigMath.clamp(raigoMaxBlocksPerTick, 0, 512, 64);
        }
    }

    public static final class StickOfDeletion {
        public int cooldownTicks = 80;
        public double launchVelocity = 2.8;
        public double wallImpactDamage = 7.0;

        void validate() {
            cooldownTicks = ConfigMath.clamp(cooldownTicks, 0, 12000, 80);
            launchVelocity = ConfigMath.clamp(launchVelocity, 0.5, 10.0, 2.8);
            wallImpactDamage = ConfigMath.clamp(wallImpactDamage, 0.0, 100.0, 7.0);
        }
    }

    public static final class FireGod {
        public int cannonCooldownTicks = 140;
        public double blazeEnergyCost = 20.0;
        public int blazeMaxActive = 2;
        public int blazeCooldownTicks = 240;
        public int blazeLifespanTicks = 1200;
        public double blazeMaxHealth = 20.0;
        public double blazeAttackDamage = 5.5;
        public double witherSkeletonEnergyCost = 25.0;
        public int witherSkeletonMaxActive = 2;
        public int witherSkeletonCooldownTicks = 280;
        public int witherSkeletonLifespanTicks = 1200;
        public double witherSkeletonMaxHealth = 26.0;
        public double witherSkeletonAttackDamage = 6.5;

        void validate() {
            cannonCooldownTicks = ConfigMath.clamp(cannonCooldownTicks, 0, 12000, 140);
            blazeEnergyCost = ConfigMath.clamp(blazeEnergyCost, 0.0, 100000.0, 20.0);
            blazeMaxActive = ConfigMath.clamp(blazeMaxActive, 1, 16, 2);
            blazeCooldownTicks = ConfigMath.clamp(blazeCooldownTicks, 0, 12000, 240);
            blazeLifespanTicks = ConfigMath.clamp(blazeLifespanTicks, 100, 72000, 1200);
            blazeMaxHealth = ConfigMath.clamp(blazeMaxHealth, 1.0, 500.0, 20.0);
            blazeAttackDamage = ConfigMath.clamp(blazeAttackDamage, 0.0, 100.0, 5.5);
            witherSkeletonEnergyCost = ConfigMath.clamp(witherSkeletonEnergyCost, 0.0, 100000.0, 25.0);
            witherSkeletonMaxActive = ConfigMath.clamp(witherSkeletonMaxActive, 1, 16, 2);
            witherSkeletonCooldownTicks = ConfigMath.clamp(witherSkeletonCooldownTicks, 0, 12000, 280);
            witherSkeletonLifespanTicks = ConfigMath.clamp(witherSkeletonLifespanTicks, 100, 72000, 1200);
            witherSkeletonMaxHealth = ConfigMath.clamp(witherSkeletonMaxHealth, 1.0, 500.0, 26.0);
            witherSkeletonAttackDamage = ConfigMath.clamp(witherSkeletonAttackDamage, 0.0, 100.0, 6.5);
        }
    }

    public static final class IceEmperor {
        public double auraRadius = 4.0;
        public double auraFreezeDamage = 1.0;
        public int auraFreezeDamageIntervalTicks = 40;
        public int freezeDurationTicks = 45;
        public int absoluteZeroCooldownTicks = 360;
        public int meteorCooldownTicks = 900;
        public double meteorRadius = 24.0;
        public double meteorDamage = 10.5;
        public int meteorEffectDurationTicks = 120;
        public int meteorIceDurationTicks = 600;
        public int guardCount = 2;
        public int guardCooldownTicks = 700;
        public double guardDeathDamage = 3.5;
        public double guardLowEnergySpeedMultiplier = 0.65;
        public double guardLowEnergyDamageMultiplier = 0.55;
        public double guardHostileChancePercent = 10.0;
        public double heatBlastMinEnergy = 10.0;
        public double heatBlastRadius = 10.0;
        public int heatBlastFireSeconds = 5;
        public int heatBlastSlownessTicks = 100;
        public int heatBlastSlownessAmplifier = 2;
        public int heatBlastLockoutTicks = 600;
        public boolean formsEnabled = true;
        public boolean armouredFormEnabled = true;
        public boolean stealthFormEnabled = true;
        public boolean assassinFormEnabled = true;
        public String defaultForm = "ARMOURED";
        public int armouredResistanceAmplifier = 1;
        public double armouredMovementMultiplier = 0.92;
        public double armouredOutgoingDamageMultiplier = 0.90;
        public double stealthDetectionRadius = 10.0;
        public int stealthUpdateIntervalTicks = 5;
        public boolean stealthAlliesCount = true;
        public double assassinMovementMultiplier = 1.22;
        public double assassinMeleeDamageMultiplier = 1.22;
        public double assassinMaxHealthMultiplier = 0.85;
        public boolean assassinIceTrailEnabled = true;

        void validate() {
            auraRadius = ConfigMath.clamp(auraRadius, 1.0, 16.0, 4.0);
            auraFreezeDamage = ConfigMath.clamp(auraFreezeDamage, 0.0, 20.0, 1.0);
            auraFreezeDamageIntervalTicks = ConfigMath.clamp(auraFreezeDamageIntervalTicks, 5, 200, 40);
            freezeDurationTicks = ConfigMath.clamp(freezeDurationTicks, 10, 600, 45);
            absoluteZeroCooldownTicks = ConfigMath.clamp(absoluteZeroCooldownTicks, 0, 120000, 360);
            meteorCooldownTicks = ConfigMath.clamp(meteorCooldownTicks, 0, 120000, 900);
            meteorRadius = ConfigMath.clamp(meteorRadius, 4.0, 80.0, 24.0);
            meteorDamage = ConfigMath.clamp(meteorDamage, 0.0, 100.0, 10.5);
            meteorEffectDurationTicks = ConfigMath.clamp(meteorEffectDurationTicks, 20, 1200, 120);
            meteorIceDurationTicks = ConfigMath.clamp(meteorIceDurationTicks, 40, 12000, 600);
            guardCount = ConfigMath.clamp(guardCount, 1, 6, 2);
            guardCooldownTicks = ConfigMath.clamp(guardCooldownTicks, 0, 120000, 700);
            guardDeathDamage = ConfigMath.clamp(guardDeathDamage, 0.0, 100.0, 3.5);
            guardLowEnergySpeedMultiplier = ConfigMath.clamp(guardLowEnergySpeedMultiplier, 0.1, 1.0, 0.65);
            guardLowEnergyDamageMultiplier = ConfigMath.clamp(guardLowEnergyDamageMultiplier, 0.1, 1.0, 0.55);
            guardHostileChancePercent = ConfigMath.clamp(guardHostileChancePercent, 0.0, 100.0, 10.0);
            heatBlastMinEnergy = ConfigMath.clamp(heatBlastMinEnergy, 1.0, 100000.0, 10.0);
            heatBlastRadius = ConfigMath.clamp(heatBlastRadius, 1.0, 64.0, 10.0);
            heatBlastFireSeconds = ConfigMath.clamp(heatBlastFireSeconds, 1, 30, 5);
            heatBlastSlownessTicks = ConfigMath.clamp(heatBlastSlownessTicks, 1, 1200, 100);
            heatBlastSlownessAmplifier = ConfigMath.clamp(heatBlastSlownessAmplifier, 0, 4, 2);
            heatBlastLockoutTicks = ConfigMath.clamp(heatBlastLockoutTicks, 0, 12000, 600);
            armouredResistanceAmplifier = ConfigMath.clamp(armouredResistanceAmplifier, 0, 4, 1);
            armouredMovementMultiplier = ConfigMath.clamp(armouredMovementMultiplier, 0.10, 1.0, 0.92);
            armouredOutgoingDamageMultiplier = ConfigMath.clamp(armouredOutgoingDamageMultiplier, 0.10, 1.0, 0.90);
            stealthDetectionRadius = ConfigMath.clamp(stealthDetectionRadius, 1.0, 128.0, 10.0);
            stealthUpdateIntervalTicks = ConfigMath.clamp(stealthUpdateIntervalTicks, 1, 200, 5);
            assassinMovementMultiplier = ConfigMath.clamp(assassinMovementMultiplier, 1.0, 3.0, 1.22);
            assassinMeleeDamageMultiplier = ConfigMath.clamp(assassinMeleeDamageMultiplier, 1.0, 3.0, 1.22);
            assassinMaxHealthMultiplier = ConfigMath.clamp(assassinMaxHealthMultiplier, 0.10, 1.0, 0.85);
            defaultForm = defaultForm == null ? "ARMOURED" : defaultForm.trim().toUpperCase(Locale.ROOT);
            if (!Set.of("ARMOURED", "STEALTH", "ASSASSIN").contains(defaultForm)) defaultForm = "ARMOURED";
            if (!armouredFormEnabled && !stealthFormEnabled && !assassinFormEnabled) {
                formsEnabled = false;
            } else if (("ARMOURED".equals(defaultForm) && !armouredFormEnabled)
                    || ("STEALTH".equals(defaultForm) && !stealthFormEnabled)
                    || ("ASSASSIN".equals(defaultForm) && !assassinFormEnabled)) {
                defaultForm = armouredFormEnabled ? "ARMOURED" : (stealthFormEnabled ? "STEALTH" : "ASSASSIN");
            }
        }
    }

    public static final class Thor {
        public int riptideMinChargeTicks = 8;
        public double riptideStrength = 2.4;
        public boolean lightningOnHit = true;
        public int maceDensityLevel = 5;
        public int maceWindBurstLevel = 1;
        public int maceFireAspectLevel = 2;
        public int maceUnbreakingLevel = 3;

        void validate() {
            riptideMinChargeTicks = ConfigMath.clamp(riptideMinChargeTicks, 0, 1200, 8);
            riptideStrength = ConfigMath.clamp(riptideStrength, 0.1, 10.0, 2.4);
            maceDensityLevel = ConfigMath.clamp(maceDensityLevel, 0, 10, 5);
            maceWindBurstLevel = ConfigMath.clamp(maceWindBurstLevel, 0, 5, 1);
            maceFireAspectLevel = ConfigMath.clamp(maceFireAspectLevel, 0, 5, 2);
            maceUnbreakingLevel = ConfigMath.clamp(maceUnbreakingLevel, 0, 10, 3);
        }
    }

    public static final class FalloutWarrior {
        public boolean auraEnabledByDefault = true;
        public double auraRadius = 7.0;
        public double auraHealAmount = 0.75;
        public double auraDamageAmount = 0.5;
        public int auraIntervalTicks = 40;
        public int poolRadius = 8;
        public int poolDurationTicks = 240;
        public double poolDamage = 1.2;
        public double poolEnergyCost = 20.0;
        public int poolCooldownTicks = 600;
        public int minionsPerCast = 3;
        public int activeMinionCap = 5;
        public double healerHealth = 18.0;
        public double defenderHealth = 36.0;
        public double assassinHealth = 22.0;
        public double assassinSpeedMultiplier = 1.4;
        public int minionLifespanTicks = 1800;
        public int minionSummonCooldownTicks = 900;
        public double minionEnergyCost = 35.0;

        void validate() {
            auraRadius = ConfigMath.clamp(auraRadius, 1.0, 32.0, 7.0);
            auraHealAmount = ConfigMath.clamp(auraHealAmount, 0.0, 20.0, 0.75);
            auraDamageAmount = ConfigMath.clamp(auraDamageAmount, 0.0, 20.0, 0.5);
            auraIntervalTicks = ConfigMath.clamp(auraIntervalTicks, 5, 200, 40);
            poolRadius = ConfigMath.clamp(poolRadius, 2, 32, 8);
            poolDurationTicks = ConfigMath.clamp(poolDurationTicks, 20, 6000, 240);
            poolDamage = ConfigMath.clamp(poolDamage, 0.0, 20.0, 1.2);
            poolEnergyCost = ConfigMath.clamp(poolEnergyCost, 0.0, 100000.0, 20.0);
            poolCooldownTicks = ConfigMath.clamp(poolCooldownTicks, 0, 120000, 600);
            minionsPerCast = ConfigMath.clamp(minionsPerCast, 1, 9, 3);
            activeMinionCap = ConfigMath.clamp(activeMinionCap, 1, 24, 5);
            healerHealth = ConfigMath.clamp(healerHealth, 2.0, 200.0, 18.0);
            defenderHealth = ConfigMath.clamp(defenderHealth, 2.0, 200.0, 36.0);
            assassinHealth = ConfigMath.clamp(assassinHealth, 2.0, 200.0, 22.0);
            assassinSpeedMultiplier = ConfigMath.clamp(assassinSpeedMultiplier, 0.5, 4.0, 1.4);
            minionLifespanTicks = ConfigMath.clamp(minionLifespanTicks, 100, 72000, 1800);
            minionSummonCooldownTicks = ConfigMath.clamp(minionSummonCooldownTicks, 0, 120000, 900);
            minionEnergyCost = ConfigMath.clamp(minionEnergyCost, 0.0, 100000.0, 35.0);
        }
    }

    public static final class Spidey {
        public double webSlingRange = 30.0;
        public double webSlingVelocity = 1.45;
        public int mlgFallThreshold = 8;
        public int mlgSearchRadius = 3;
        public int mlgCooldownTicks = 40;
        public double webGrenadeRadius = 5.0;
        public int webGrenadeDurationTicks = 80;
        public double webGrenadeDamage = 1.0;
        public int webGrenadeCooldownTicks = 200;
        public double webGrenadeEnergyCost = 20.0;
        public int rageDurationTicks = 240;
        public int rageCooldownTicks = 1200;
        public int rageDebuffTicks = 100;
        public double rageEnergyCost = 20.0;
        public double rageSpeedMultiplier = 1.35;
        public double rageWebVelocityMultiplier = 1.35;
        public int diveMaxChain = 3;
        public int diveChainWindowTicks = 24;
        public double diveHitDamage = 5.5;
        public double diveFinisherDamage = 7.5;
        public int diveCooldownTicks = 200;
        public double diveEnergyCost = 18.0;

        void validate() {
            webSlingRange = ConfigMath.clamp(webSlingRange, 4.0, 96.0, 30.0);
            webSlingVelocity = ConfigMath.clamp(webSlingVelocity, 0.3, 5.0, 1.45);
            mlgFallThreshold = ConfigMath.clamp(mlgFallThreshold, 3, 64, 8);
            mlgSearchRadius = ConfigMath.clamp(mlgSearchRadius, 1, 8, 3);
            mlgCooldownTicks = ConfigMath.clamp(mlgCooldownTicks, 0, 1200, 40);
            webGrenadeRadius = ConfigMath.clamp(webGrenadeRadius, 2.0, 24.0, 5.0);
            webGrenadeDurationTicks = ConfigMath.clamp(webGrenadeDurationTicks, 20, 1200, 80);
            webGrenadeDamage = ConfigMath.clamp(webGrenadeDamage, 0.0, 20.0, 1.0);
            webGrenadeCooldownTicks = ConfigMath.clamp(webGrenadeCooldownTicks, 0, 12000, 200);
            webGrenadeEnergyCost = ConfigMath.clamp(webGrenadeEnergyCost, 0.0, 100000.0, 20.0);
            rageDurationTicks = ConfigMath.clamp(rageDurationTicks, 20, 6000, 240);
            rageCooldownTicks = ConfigMath.clamp(rageCooldownTicks, 0, 120000, 1200);
            rageDebuffTicks = ConfigMath.clamp(rageDebuffTicks, 0, 2400, 100);
            rageEnergyCost = ConfigMath.clamp(rageEnergyCost, 0.0, 100000.0, 20.0);
            rageSpeedMultiplier = ConfigMath.clamp(rageSpeedMultiplier, 1.0, 4.0, 1.35);
            rageWebVelocityMultiplier = ConfigMath.clamp(rageWebVelocityMultiplier, 1.0, 4.0, 1.35);
            diveMaxChain = ConfigMath.clamp(diveMaxChain, 1, 10, 3);
            diveChainWindowTicks = ConfigMath.clamp(diveChainWindowTicks, 5, 100, 24);
            diveHitDamage = ConfigMath.clamp(diveHitDamage, 0.0, 50.0, 5.5);
            diveFinisherDamage = ConfigMath.clamp(diveFinisherDamage, 0.0, 100.0, 7.5);
            diveCooldownTicks = ConfigMath.clamp(diveCooldownTicks, 0, 12000, 200);
            diveEnergyCost = ConfigMath.clamp(diveEnergyCost, 0.0, 100000.0, 18.0);
        }
    }

    public static final class SpiritChanneler {
        public double summonEnergyCost = 20.0;
        public int summonCooldownTicks = 180;
        public int spiritLifespanTicks = 1200;
        public double shadowStepRange = 16.0;
        public int shadowStepCooldownTicks = 160;
        public double shadowStepEnergyCost = 10.0;
        public int restlessShadowsDurationTicks = 400;
        public int restlessShadowsCooldownTicks = 1800;
        public double restlessShadowsEnergyCost = 60.0;
        public double restlessShadowsRadius = 10.0;
        public double restlessShadowsDamage = 5.5;
        public double restlessShadowsHealth = 36.0;
        public double restlessShadowsDarknessRadius = 14.0;
        public int restlessShadowsDarknessTicks = 80;

        void validate() {
            summonEnergyCost = ConfigMath.clamp(summonEnergyCost, 0.0, 100000.0, 20.0);
            summonCooldownTicks = ConfigMath.clamp(summonCooldownTicks, 0, 12000, 180);
            spiritLifespanTicks = ConfigMath.clamp(spiritLifespanTicks, 100, 72000, 1200);
            shadowStepRange = ConfigMath.clamp(shadowStepRange, 2.0, 64.0, 16.0);
            shadowStepCooldownTicks = ConfigMath.clamp(shadowStepCooldownTicks, 0, 12000, 160);
            shadowStepEnergyCost = ConfigMath.clamp(shadowStepEnergyCost, 0.0, 100000.0, 10.0);
            restlessShadowsDurationTicks = ConfigMath.clamp(restlessShadowsDurationTicks, 40, 6000, 400);
            restlessShadowsCooldownTicks = ConfigMath.clamp(restlessShadowsCooldownTicks, 0, 120000, 1800);
            restlessShadowsEnergyCost = ConfigMath.clamp(restlessShadowsEnergyCost, 0.0, 100000.0, 60.0);
            restlessShadowsRadius = ConfigMath.clamp(restlessShadowsRadius, 2.0, 48.0, 10.0);
            restlessShadowsDamage = ConfigMath.clamp(restlessShadowsDamage, 0.0, 50.0, 5.5);
            restlessShadowsHealth = ConfigMath.clamp(restlessShadowsHealth, 1.0, 1024.0, 36.0);
            restlessShadowsDarknessRadius = ConfigMath.clamp(restlessShadowsDarknessRadius, 0.0, 48.0, 14.0);
            restlessShadowsDarknessTicks = ConfigMath.clamp(restlessShadowsDarknessTicks, 20, 600, 80);
        }
    }

    public static final class Illusionist {
        public int spatialErasureCooldownTicks = 240;
        public int spatialErasureDurationTicks = 140;
        public double spatialErasureDamage = 8.0;
        public int spatialErasureSlownessTicks = 80;
        public double gripRange = 14.0;
        public double gripDefaultDistance = 5.0;
        public double gripThrowMultiplier = 2.2;
        public int gripReleaseCooldownTicks = 100;
        public int gripPassiveRadius = 10;
        public int celestialPullCooldownTicks = 1800;
        public double celestialPullRadius = 12.0;
        public int celestialPullDurationTicks = 60;
        public double celestialPullDamage = 11.0;
        public double celestialPullEnergyCost = 55.0;
        public double celestialMoonRadius = 5.0;
        public double celestialMoonHeight = 20.0;
        public double celestialMoonScale = 1.5;
        public int celestialMoonMaxBlocks = 360;
        public double celestialWeightlessRadius = 32.0;
        public double celestialCraterRadius = 12.0;
        public double celestialCraterDamage = 14.0;

        void validate() {
            spatialErasureCooldownTicks = ConfigMath.clamp(spatialErasureCooldownTicks, 0, 12000, 240);
            spatialErasureDurationTicks = ConfigMath.clamp(spatialErasureDurationTicks, 20, 2400, 140);
            spatialErasureDamage = ConfigMath.clamp(spatialErasureDamage, 0.0, 100.0, 8.0);
            spatialErasureSlownessTicks = ConfigMath.clamp(spatialErasureSlownessTicks, 0, 1200, 80);
            gripRange = ConfigMath.clamp(gripRange, 2.0, 48.0, 14.0);
            gripDefaultDistance = ConfigMath.clamp(gripDefaultDistance, 2.0, 10.0, 5.0);
            gripThrowMultiplier = ConfigMath.clamp(gripThrowMultiplier, 0.5, 10.0, 2.2);
            gripReleaseCooldownTicks = ConfigMath.clamp(gripReleaseCooldownTicks, 0, 12000, 100);
            gripPassiveRadius = ConfigMath.clamp(gripPassiveRadius, 0, 32, 10);
            celestialPullCooldownTicks = ConfigMath.clamp(celestialPullCooldownTicks, 0, 1200000, 1800);
            celestialPullRadius = ConfigMath.clamp(celestialPullRadius, 2.0, 48.0, 12.0);
            celestialPullDurationTicks = ConfigMath.clamp(celestialPullDurationTicks, 20, 600, 60);
            celestialPullDamage = ConfigMath.clamp(celestialPullDamage, 0.0, 200.0, 11.0);
            celestialPullEnergyCost = ConfigMath.clamp(celestialPullEnergyCost, 0.0, 100000.0, 55.0);
            celestialMoonRadius = ConfigMath.clamp(celestialMoonRadius, 2.0, 10.0, 5.0);
            celestialMoonHeight = ConfigMath.clamp(celestialMoonHeight, 10.0, 60.0, 20.0);
            celestialMoonScale = ConfigMath.clamp(celestialMoonScale, 0.5, 3.0, 1.5);
            celestialMoonMaxBlocks = ConfigMath.clamp(celestialMoonMaxBlocks, 100, 1500, 360);
            celestialWeightlessRadius = ConfigMath.clamp(celestialWeightlessRadius, 8.0, 128.0, 32.0);
            celestialCraterRadius = ConfigMath.clamp(celestialCraterRadius, 4.0, 40.0, 12.0);
            celestialCraterDamage = ConfigMath.clamp(celestialCraterDamage, 0.0, 500.0, 14.0);
        }
    }

    public static final class Kitsune {
        public int foxfireDurationTicks = 80;
        public double foxfireDamagePerSecond = 1.0;
        public int transformationDurationTicks = 400;
        public int transformationCooldownTicks = 1200;
        public double transformationSpeedMultiplier = 2.0;
        public double foxPlaceRange = 16.0;
        public double clawEnergyCost = 10.0;
        public double clawDamage = 7.0;
        public double clawRange = 4.0;
        public int clawCooldownTicks = 40;
        public double burstDamage = 6.0;
        public double burstSpeed = 1.4;
        public double burstEnergyCost = 15.0;
        public int burstCooldownTicks = 100;
        public double pounceEnergyCost = 15.0;
        public double pounceRange = 16.0;
        public double pounceDamage = 7.5;
        public double pounceKnockback = 1.2;
        public int pounceCooldownTicks = 120;
        public double detonationDamage = 9.0;
        public double detonationRadius = 6.0;
        public double detonationEnergyCost = 22.0;
        public int detonationCooldownTicks = 220;

        void validate() {
            foxfireDurationTicks = ConfigMath.clamp(foxfireDurationTicks, 20, 1200, 80);
            foxfireDamagePerSecond = ConfigMath.clamp(foxfireDamagePerSecond, 0.0, 20.0, 1.0);
            transformationDurationTicks = ConfigMath.clamp(transformationDurationTicks, 40, 6000, 400);
            transformationCooldownTicks = ConfigMath.clamp(transformationCooldownTicks, 0, 120000, 1200);
            transformationSpeedMultiplier = ConfigMath.clamp(transformationSpeedMultiplier, 1.0, 6.0, 2.0);
            foxPlaceRange = ConfigMath.clamp(foxPlaceRange, 4.0, 32.0, 16.0);
            clawEnergyCost = ConfigMath.clamp(clawEnergyCost, 0.0, 100000.0, 10.0);
            clawDamage = ConfigMath.clamp(clawDamage, 0.0, 50.0, 7.0);
            clawRange = ConfigMath.clamp(clawRange, 1.5, 12.0, 4.0);
            clawCooldownTicks = ConfigMath.clamp(clawCooldownTicks, 0, 1200, 40);
            burstDamage = ConfigMath.clamp(burstDamage, 0.0, 50.0, 6.0);
            burstSpeed = ConfigMath.clamp(burstSpeed, 0.3, 4.0, 1.4);
            burstEnergyCost = ConfigMath.clamp(burstEnergyCost, 0.0, 100000.0, 15.0);
            burstCooldownTicks = ConfigMath.clamp(burstCooldownTicks, 0, 1200, 100);
            pounceEnergyCost = ConfigMath.clamp(pounceEnergyCost, 0.0, 100000.0, 15.0);
            pounceRange = ConfigMath.clamp(pounceRange, 4.0, 48.0, 16.0);
            pounceDamage = ConfigMath.clamp(pounceDamage, 0.0, 50.0, 7.5);
            pounceKnockback = ConfigMath.clamp(pounceKnockback, 0.0, 6.0, 1.2);
            pounceCooldownTicks = ConfigMath.clamp(pounceCooldownTicks, 0, 1200, 120);
            detonationDamage = ConfigMath.clamp(detonationDamage, 0.0, 100.0, 9.0);
            detonationRadius = ConfigMath.clamp(detonationRadius, 1.0, 24.0, 6.0);
            detonationEnergyCost = ConfigMath.clamp(detonationEnergyCost, 0.0, 100000.0, 22.0);
            detonationCooldownTicks = ConfigMath.clamp(detonationCooldownTicks, 0, 12000, 220);
        }
    }
}

package com.yppowers.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.yppowers.YPPowersMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Clean structured JSON configuration saved at {@code config/yppowers.json}.
 * Supports hot-reloading at runtime via {@code /yp config reload}.
 */
public final class YPConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile YPConfig instance = new YPConfig();

    public int schemaVersion = 6;
    public GeneralConfig general = new GeneralConfig();
    public EnergyConfig energy = new EnergyConfig();
    public CombatConfig combat = new CombatConfig();
    public HudConfig hud = new HudConfig();
    public RitualConfig rituals = new RitualConfig();
    public AwakeningConfig awakenings = new AwakeningConfig();
    public ArtifactConfig artifacts = new ArtifactConfig();
    public PowerConfigs powers = new PowerConfigs();

    public static YPConfig get() {
        return instance;
    }

    public static Path defaultPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("yppowers.json");
    }

    public static synchronized YPConfig load() {
        loadChecked(defaultPath());
        return instance;
    }

    /** Hot-reload entry point returning false when the JSON could not be parsed (previous config is kept). */
    public static synchronized boolean reload() {
        return loadChecked(defaultPath());
    }

    public static synchronized boolean loadChecked(Path path) {
        if (Files.isRegularFile(path)) {
            YPConfig parsed;
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                parsed = GSON.fromJson(json, YPConfig.class);
            } catch (IOException | RuntimeException ex) {
                YPPowersMod.LOGGER.warn("Could not read config at {}, keeping previous in-memory config without overwriting file: {}", path, ex.getMessage());
                return false;
            }
            if (parsed == null) {
                YPPowersMod.LOGGER.warn("Config at {} was empty/null JSON, keeping previous in-memory config without overwriting file.", path);
                return false;
            }
            migrateSchema(parsed);
            parsed.schemaVersion = 6;
            parsed.validate();
            instance = parsed;
            saveTo(parsed, path);
            return true;
        }
        YPConfig loaded = new YPConfig();
        migrateSchema(loaded);
        loaded.schemaVersion = 6;
        loaded.validate();
        instance = loaded;
        saveTo(loaded, path);
        return true;
    }

    public static synchronized YPConfig loadFrom(Path path) {
        loadChecked(path);
        return instance;
    }

    private static int mig(int cur, int oldDef, int newDef) {
        return cur == oldDef ? newDef : cur;
    }

    private static double mig(double cur, double oldDef, double newDef) {
        return Math.abs(cur - oldDef) < 1.0e-6 ? newDef : cur;
    }

    private static void migrateSchema(YPConfig config) {
        if (config.schemaVersion != 4 && config.schemaVersion != 5) return;
        if (config.energy != null) {
            EnergyConfig e = config.energy;
            e.regenPerSecond = mig(e.regenPerSecond, 6.0, 5.0);
            e.defaultPrimaryCost = mig(e.defaultPrimaryCost, 15.0, 10.0);
            e.defaultSecondaryCost = mig(e.defaultSecondaryCost, 20.0, 15.0);
            e.defaultTertiaryCost = mig(e.defaultTertiaryCost, 35.0, 20.0);
            e.defaultAlternateCost = mig(e.defaultAlternateCost, 10.0, 5.0);
        }
        if (config.powers == null) return;
        PowerConfigs p = config.powers;
        if (p.divinity != null) {
            p.divinity.healRadius = mig(p.divinity.healRadius, 10, 12);
            p.divinity.healAmount = mig(p.divinity.healAmount, 0.6, 0.5);
            p.divinity.forcefieldDurationTicks = mig(p.divinity.forcefieldDurationTicks, 240, 300);
            p.divinity.forcefieldCooldownTicks = mig(p.divinity.forcefieldCooldownTicks, 500, 600);
            p.divinity.damageReflectRatio = mig(p.divinity.damageReflectRatio, 0.25, 0.30);
        }
        if (p.goat != null) {
            p.goat.sprintStartMultiplier = mig(p.goat.sprintStartMultiplier, 1.4, 2.0);
            p.goat.maxSpeed = mig(p.goat.maxSpeed, 2.6, 5.0);
            p.goat.sprintAccelerationTicks = mig(p.goat.sprintAccelerationTicks, 80, 100);
            p.goat.overdriveDurationTicks = mig(p.goat.overdriveDurationTicks, 240, 300);
            p.goat.overdriveCooldownTicks = mig(p.goat.overdriveCooldownTicks, 1200, 1800);
            p.goat.overdriveEnergyCost = mig(p.goat.overdriveEnergyCost, 45.0, 60.0);
            p.goat.overdriveMovementMultiplier = mig(p.goat.overdriveMovementMultiplier, 2.0, 3.0);
            p.goat.overdriveJumpMultiplier = mig(p.goat.overdriveJumpMultiplier, 2.2, 4.0);
            p.goat.overdriveKnockbackResistanceBonus = mig(p.goat.overdriveKnockbackResistanceBonus, 0.5, 0.6);
            p.goat.overdriveMaxDamageDebt = mig(p.goat.overdriveMaxDamageDebt, 40.0, 200.0);
        }
        if (p.timeWarper != null) {
            p.timeWarper.timeStopDurationTicks = mig(p.timeWarper.timeStopDurationTicks, 90, 120);
            p.timeWarper.timeStopCooldownTicks = mig(p.timeWarper.timeStopCooldownTicks, 500, 600);
            p.timeWarper.rewindCooldownTicks = mig(p.timeWarper.rewindCooldownTicks, 400, 600);
            p.timeWarper.formSwitchCooldownTicks = mig(p.timeWarper.formSwitchCooldownTicks, 200, 12000);
            p.timeWarper.blackHoleEntityRadius = mig(p.timeWarper.blackHoleEntityRadius, 16.0, 20.0);
            p.timeWarper.blackHoleTerrainRadius = mig(p.timeWarper.blackHoleTerrainRadius, 8.0, 12.0);
            p.timeWarper.blackHoleImplosionRadius = mig(p.timeWarper.blackHoleImplosionRadius, 10.0, 12.0);
            p.timeWarper.blackHoleMaxDamage = mig(p.timeWarper.blackHoleMaxDamage, 8.0, 10.0);
            p.timeWarper.blackHoleCooldownTicks = mig(p.timeWarper.blackHoleCooldownTicks, 2400, 6000);
            p.timeWarper.blackHoleHealthSacrificePercent = mig(p.timeWarper.blackHoleHealthSacrificePercent, 0.30, 0.5);
            p.timeWarper.blackHoleEnergyCost = mig(p.timeWarper.blackHoleEnergyCost, 60.0, 80.0);
            p.timeWarper.blackHoleMaxPowerMultiplier = mig(p.timeWarper.blackHoleMaxPowerMultiplier, 2.0, 3.0);
            p.timeWarper.blackHoleMaxBlastDamage = mig(p.timeWarper.blackHoleMaxBlastDamage, 14.0, 24.0);
            p.timeWarper.blackHoleMaxBlocksPerTick = mig(p.timeWarper.blackHoleMaxBlocksPerTick, 48, 64);
            p.timeWarper.cloneEnergyCost = mig(p.timeWarper.cloneEnergyCost, 15.0, 20.0);
            p.timeWarper.eliteCloneEnergyCost = mig(p.timeWarper.eliteCloneEnergyCost, 30.0, 40.0);
            p.timeWarper.cloneMaxActive = mig(p.timeWarper.cloneMaxActive, 8, 25);
            p.timeWarper.timeShardDropChance = mig(p.timeWarper.timeShardDropChance, 0.18, 0.15);
            p.timeWarper.goldenShardDropChance = mig(p.timeWarper.goldenShardDropChance, 0.30, 0.25);
        }
        if (p.teleportGambit != null) {
            p.teleportGambit.gatewayCooldownTicks = mig(p.teleportGambit.gatewayCooldownTicks, 240, 300);
            p.teleportGambit.gatewayDurationTicks = mig(p.teleportGambit.gatewayDurationTicks, 120, 100);
            p.teleportGambit.domainChargeTicks = mig(p.teleportGambit.domainChargeTicks, 60, 160);
            p.teleportGambit.domainPullRadius = mig(p.teleportGambit.domainPullRadius, 16.0, 25.0);
            p.teleportGambit.domainCooldownTicks = mig(p.teleportGambit.domainCooldownTicks, 2400, 18000);
        }
        if (p.seriousPunch != null) {
            p.seriousPunch.cooldownTicks = mig(p.seriousPunch.cooldownTicks, 180, 200);
            p.seriousPunch.raycastRange = mig(p.seriousPunch.raycastRange, 36.0, 60.0);
            p.seriousPunch.momentumMax = mig(p.seriousPunch.momentumMax, 6, 8);
            p.seriousPunch.helldiveEnergyCost = mig(p.seriousPunch.helldiveEnergyCost, 25.0, 30.0);
            p.seriousPunch.helldiveDamage = mig(p.seriousPunch.helldiveDamage, 9.5, 10.0);
            p.seriousPunch.helldiveRadius = mig(p.seriousPunch.helldiveRadius, 6.0, 7.0);
            p.seriousPunch.helldiveCraterRadius = mig(p.seriousPunch.helldiveCraterRadius, 3, 4);
            p.seriousPunch.helldiveCooldownTicks = mig(p.seriousPunch.helldiveCooldownTicks, 240, 300);
        }
        if (p.poseidon != null) {
            p.poseidon.tridentSwapCooldownTicks = mig(p.poseidon.tridentSwapCooldownTicks, 40, 60);
            p.poseidon.waterRegenerationAmplifier = mig(p.poseidon.waterRegenerationAmplifier, 2, 4);
            p.poseidon.tsunamiCooldownTicks = mig(p.poseidon.tsunamiCooldownTicks, 1200, 2400);
            p.poseidon.tsunamiSearchRadius = mig(p.poseidon.tsunamiSearchRadius, 64.0, 100.0);
            p.poseidon.tsunamiWaveRadius = mig(p.poseidon.tsunamiWaveRadius, 14.0, 18.0);
            p.poseidon.tsunamiDamage = mig(p.poseidon.tsunamiDamage, 9.0, 8.0);
            p.poseidon.tsunamiStunTicks = mig(p.poseidon.tsunamiStunTicks, 40, 50);
            p.poseidon.tsunamiBuffTicks = mig(p.poseidon.tsunamiBuffTicks, 300, 600);
            p.poseidon.tsunamiBuffRegenerationAmplifier = mig(p.poseidon.tsunamiBuffRegenerationAmplifier, 1, 2);
        }
        if (p.shadowArcher != null) {
            p.shadowArcher.morphCooldownTicks = mig(p.shadowArcher.morphCooldownTicks, 120, 200);
            p.shadowArcher.specialArrowEnergyCost = mig(p.shadowArcher.specialArrowEnergyCost, 8.0, 5.0);
            p.shadowArcher.railshotDamageMultiplierPerCharge = mig(p.shadowArcher.railshotDamageMultiplierPerCharge, 0.10, 0.12);
        }
        if (p.bootsOfTheSky != null) {
            p.bootsOfTheSky.flightDurationTicks = mig(p.bootsOfTheSky.flightDurationTicks, 4800, 6000);
            p.bootsOfTheSky.rechargeDurationTicks = mig(p.bootsOfTheSky.rechargeDurationTicks, 1800, 3600);
            p.bootsOfTheSky.flightEnergyDrainPerSecond = mig(p.bootsOfTheSky.flightEnergyDrainPerSecond, 0.25, 0.10);
            p.bootsOfTheSky.raigoChargeTicks = mig(p.bootsOfTheSky.raigoChargeTicks, 40, 60);
            p.bootsOfTheSky.raigoRange = mig(p.bootsOfTheSky.raigoRange, 64.0, 80.0);
            p.bootsOfTheSky.raigoRadius = mig(p.bootsOfTheSky.raigoRadius, 14.0, 20.0);
            p.bootsOfTheSky.raigoMaxDamage = mig(p.bootsOfTheSky.raigoMaxDamage, 12.0, 16.0);
            p.bootsOfTheSky.raigoCooldownTicks = mig(p.bootsOfTheSky.raigoCooldownTicks, 1800, 3600);
            p.bootsOfTheSky.raigoEnergyCost = mig(p.bootsOfTheSky.raigoEnergyCost, 55.0, 75.0);
        }
        if (p.stickOfDeletion != null) {
            p.stickOfDeletion.launchVelocity = mig(p.stickOfDeletion.launchVelocity, 2.8, 4.2);
            p.stickOfDeletion.wallImpactDamage = mig(p.stickOfDeletion.wallImpactDamage, 7.0, 8.0);
        }
        if (p.fireGod != null) {
            p.fireGod.cannonCooldownTicks = mig(p.fireGod.cannonCooldownTicks, 140, 240);
            p.fireGod.blazeMaxActive = mig(p.fireGod.blazeMaxActive, 2, 3);
            p.fireGod.blazeCooldownTicks = mig(p.fireGod.blazeCooldownTicks, 240, 200);
            p.fireGod.blazeAttackDamage = mig(p.fireGod.blazeAttackDamage, 5.5, 6.0);
            p.fireGod.witherSkeletonMaxActive = mig(p.fireGod.witherSkeletonMaxActive, 2, 3);
            p.fireGod.witherSkeletonCooldownTicks = mig(p.fireGod.witherSkeletonCooldownTicks, 280, 200);
            p.fireGod.witherSkeletonMaxHealth = mig(p.fireGod.witherSkeletonMaxHealth, 26.0, 28.0);
            p.fireGod.witherSkeletonAttackDamage = mig(p.fireGod.witherSkeletonAttackDamage, 6.5, 8.0);
        }
        if (p.iceEmperor != null) {
            p.iceEmperor.freezeDurationTicks = mig(p.iceEmperor.freezeDurationTicks, 45, 50);
            p.iceEmperor.absoluteZeroCooldownTicks = mig(p.iceEmperor.absoluteZeroCooldownTicks, 360, 600);
            p.iceEmperor.meteorCooldownTicks = mig(p.iceEmperor.meteorCooldownTicks, 900, 1200);
            p.iceEmperor.meteorRadius = mig(p.iceEmperor.meteorRadius, 24.0, 50.0);
            p.iceEmperor.meteorDamage = mig(p.iceEmperor.meteorDamage, 10.5, 12.0);
            p.iceEmperor.meteorEffectDurationTicks = mig(p.iceEmperor.meteorEffectDurationTicks, 120, 160);
            p.iceEmperor.meteorIceDurationTicks = mig(p.iceEmperor.meteorIceDurationTicks, 600, 1200);
            p.iceEmperor.guardCooldownTicks = mig(p.iceEmperor.guardCooldownTicks, 700, 1200);
            p.iceEmperor.guardDeathDamage = mig(p.iceEmperor.guardDeathDamage, 3.5, 4.0);
            p.iceEmperor.guardLowEnergySpeedMultiplier = mig(p.iceEmperor.guardLowEnergySpeedMultiplier, 0.65, 0.60);
            p.iceEmperor.guardLowEnergyDamageMultiplier = mig(p.iceEmperor.guardLowEnergyDamageMultiplier, 0.55, 0.50);
            p.iceEmperor.heatBlastRadius = mig(p.iceEmperor.heatBlastRadius, 10.0, 12.0);
            p.iceEmperor.heatBlastSlownessTicks = mig(p.iceEmperor.heatBlastSlownessTicks, 100, 120);
            p.iceEmperor.heatBlastLockoutTicks = mig(p.iceEmperor.heatBlastLockoutTicks, 600, 1200);
            p.iceEmperor.armouredResistanceAmplifier = mig(p.iceEmperor.armouredResistanceAmplifier, 1, 2);
            p.iceEmperor.armouredMovementMultiplier = mig(p.iceEmperor.armouredMovementMultiplier, 0.92, 0.90);
            p.iceEmperor.assassinMovementMultiplier = mig(p.iceEmperor.assassinMovementMultiplier, 1.22, 1.25);
            p.iceEmperor.assassinMeleeDamageMultiplier = mig(p.iceEmperor.assassinMeleeDamageMultiplier, 1.22, 1.30);
            p.iceEmperor.assassinMaxHealthMultiplier = mig(p.iceEmperor.assassinMaxHealthMultiplier, 0.85, 0.80);
        }
        if (p.thor != null) {
            p.thor.riptideMinChargeTicks = mig(p.thor.riptideMinChargeTicks, 8, 10);
            p.thor.riptideStrength = mig(p.thor.riptideStrength, 2.4, 3.0);
            if (config.schemaVersion == 4) {
                p.thor.maceDensityLevel = mig(p.thor.maceDensityLevel, 3, 5);
                p.thor.maceFireAspectLevel = mig(p.thor.maceFireAspectLevel, 1, 2);
            }
        }
        if (p.falloutWarrior != null) {
            p.falloutWarrior.auraRadius = mig(p.falloutWarrior.auraRadius, 7.0, 8.0);
            p.falloutWarrior.auraHealAmount = mig(p.falloutWarrior.auraHealAmount, 0.75, 1.0);
            p.falloutWarrior.poolRadius = mig(p.falloutWarrior.poolRadius, 8, 10);
            p.falloutWarrior.poolDurationTicks = mig(p.falloutWarrior.poolDurationTicks, 240, 300);
            p.falloutWarrior.poolDamage = mig(p.falloutWarrior.poolDamage, 1.2, 1.0);
            p.falloutWarrior.poolCooldownTicks = mig(p.falloutWarrior.poolCooldownTicks, 600, 1200);
            p.falloutWarrior.activeMinionCap = mig(p.falloutWarrior.activeMinionCap, 5, 6);
            p.falloutWarrior.healerHealth = mig(p.falloutWarrior.healerHealth, 18.0, 16.0);
            p.falloutWarrior.defenderHealth = mig(p.falloutWarrior.defenderHealth, 36.0, 40.0);
            p.falloutWarrior.assassinHealth = mig(p.falloutWarrior.assassinHealth, 22.0, 24.0);
            p.falloutWarrior.assassinSpeedMultiplier = mig(p.falloutWarrior.assassinSpeedMultiplier, 1.4, 1.5);
            p.falloutWarrior.minionLifespanTicks = mig(p.falloutWarrior.minionLifespanTicks, 1800, 2400);
            p.falloutWarrior.minionSummonCooldownTicks = mig(p.falloutWarrior.minionSummonCooldownTicks, 900, 2400);
            p.falloutWarrior.minionEnergyCost = mig(p.falloutWarrior.minionEnergyCost, 35.0, 40.0);
        }
        if (p.spidey != null) {
            p.spidey.webSlingRange = mig(p.spidey.webSlingRange, 30.0, 32.0);
            p.spidey.webSlingVelocity = mig(p.spidey.webSlingVelocity, 1.45, 1.5);
            p.spidey.webGrenadeRadius = mig(p.spidey.webGrenadeRadius, 5.0, 6.0);
            p.spidey.webGrenadeDurationTicks = mig(p.spidey.webGrenadeDurationTicks, 80, 100);
            p.spidey.webGrenadeCooldownTicks = mig(p.spidey.webGrenadeCooldownTicks, 200, 240);
            p.spidey.rageDurationTicks = mig(p.spidey.rageDurationTicks, 240, 300);
            p.spidey.rageCooldownTicks = mig(p.spidey.rageCooldownTicks, 1200, 1800);
            p.spidey.rageDebuffTicks = mig(p.spidey.rageDebuffTicks, 100, 200);
            p.spidey.rageEnergyCost = mig(p.spidey.rageEnergyCost, 20.0, 15.0);
            p.spidey.rageSpeedMultiplier = mig(p.spidey.rageSpeedMultiplier, 1.35, 1.5);
            p.spidey.rageWebVelocityMultiplier = mig(p.spidey.rageWebVelocityMultiplier, 1.35, 1.5);
            p.spidey.diveMaxChain = mig(p.spidey.diveMaxChain, 3, 4);
            p.spidey.diveHitDamage = mig(p.spidey.diveHitDamage, 5.5, 6.0);
            p.spidey.diveFinisherDamage = mig(p.spidey.diveFinisherDamage, 7.5, 8.0);
            p.spidey.diveCooldownTicks = mig(p.spidey.diveCooldownTicks, 200, 240);
            p.spidey.diveEnergyCost = mig(p.spidey.diveEnergyCost, 18.0, 20.0);
        }
        if (p.spiritChanneler != null) {
            p.spiritChanneler.summonCooldownTicks = mig(p.spiritChanneler.summonCooldownTicks, 180, 200);
            p.spiritChanneler.shadowStepCooldownTicks = mig(p.spiritChanneler.shadowStepCooldownTicks, 160, 200);
            p.spiritChanneler.restlessShadowsDurationTicks = mig(p.spiritChanneler.restlessShadowsDurationTicks, 400, 600);
            p.spiritChanneler.restlessShadowsCooldownTicks = mig(p.spiritChanneler.restlessShadowsCooldownTicks, 1800, 3600);
            p.spiritChanneler.restlessShadowsEnergyCost = mig(p.spiritChanneler.restlessShadowsEnergyCost, 60.0, 75.0);
            p.spiritChanneler.restlessShadowsRadius = mig(p.spiritChanneler.restlessShadowsRadius, 10.0, 12.0);
            p.spiritChanneler.restlessShadowsDamage = mig(p.spiritChanneler.restlessShadowsDamage, 5.5, 6.0);
            p.spiritChanneler.restlessShadowsHealth = mig(p.spiritChanneler.restlessShadowsHealth, 36.0, 40.0);
            p.spiritChanneler.restlessShadowsDarknessRadius = mig(p.spiritChanneler.restlessShadowsDarknessRadius, 14.0, 16.0);
            p.spiritChanneler.restlessShadowsDarknessTicks = mig(p.spiritChanneler.restlessShadowsDarknessTicks, 80, 100);
        }
        if (p.illusionist != null) {
            p.illusionist.spatialErasureCooldownTicks = mig(p.illusionist.spatialErasureCooldownTicks, 240, 300);
            p.illusionist.spatialErasureDurationTicks = mig(p.illusionist.spatialErasureDurationTicks, 140, 160);
            p.illusionist.spatialErasureDamage = mig(p.illusionist.spatialErasureDamage, 8.0, 10.0);
            p.illusionist.gripRange = mig(p.illusionist.gripRange, 14.0, 15.0);
            p.illusionist.gripThrowMultiplier = mig(p.illusionist.gripThrowMultiplier, 2.2, 3.0);
            p.illusionist.celestialPullCooldownTicks = mig(p.illusionist.celestialPullCooldownTicks, 1800, 3600);
            p.illusionist.celestialPullDurationTicks = mig(p.illusionist.celestialPullDurationTicks, 60, 80);
            p.illusionist.celestialPullDamage = mig(p.illusionist.celestialPullDamage, 11.0, 20.0);
            p.illusionist.celestialPullEnergyCost = mig(p.illusionist.celestialPullEnergyCost, 55.0, 60.0);
            p.illusionist.celestialMoonHeight = mig(p.illusionist.celestialMoonHeight, 20.0, 22.0);
            p.illusionist.celestialMoonScale = mig(p.illusionist.celestialMoonScale, 1.5, 1.6);
            p.illusionist.celestialMoonMaxBlocks = mig(p.illusionist.celestialMoonMaxBlocks, 360, 480);
            p.illusionist.celestialWeightlessRadius = mig(p.illusionist.celestialWeightlessRadius, 32.0, 48.0);
            p.illusionist.celestialCraterRadius = mig(p.illusionist.celestialCraterRadius, 12.0, 16.0);
            p.illusionist.celestialCraterDamage = mig(p.illusionist.celestialCraterDamage, 14.0, 45.0);
            p.illusionist.cloudFlightEnergyCost = mig(p.illusionist.cloudFlightEnergyCost, 0.0, 40.0);
            p.illusionist.cloudFlightUpkeepPerSecond = mig(p.illusionist.cloudFlightUpkeepPerSecond, 0.0, 2.0);
            p.illusionist.cloudFlightCooldownTicks = mig(p.illusionist.cloudFlightCooldownTicks, 0, 100);
        }
        if (p.kitsune != null) {
            p.kitsune.transformationDurationTicks = mig(p.kitsune.transformationDurationTicks, 400, 600);
            p.kitsune.transformationCooldownTicks = mig(p.kitsune.transformationCooldownTicks, 1200, 2400);
            p.kitsune.transformationSpeedMultiplier = mig(p.kitsune.transformationSpeedMultiplier, 2.0, 3.0);
            p.kitsune.clawDamage = mig(p.kitsune.clawDamage, 7.0, 8.0);
            p.kitsune.pounceRange = mig(p.kitsune.pounceRange, 16.0, 18.0);
            p.kitsune.pounceDamage = mig(p.kitsune.pounceDamage, 7.5, 8.0);
            p.kitsune.pounceKnockback = mig(p.kitsune.pounceKnockback, 1.2, 1.4);
            p.kitsune.detonationDamage = mig(p.kitsune.detonationDamage, 9.0, 10.0);
            p.kitsune.detonationEnergyCost = mig(p.kitsune.detonationEnergyCost, 22.0, 25.0);
            p.kitsune.detonationCooldownTicks = mig(p.kitsune.detonationCooldownTicks, 220, 300);
        }
    }

    public static synchronized void save() {
        saveTo(instance, defaultPath());
    }

    public static synchronized void saveTo(YPConfig config, Path path) {
        try {
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            YPPowersMod.LOGGER.warn("Could not write config at {}: {}", path, ex.getMessage());
        }
    }

    public static synchronized void setForTests(YPConfig config) {
        config.validate();
        instance = config;
    }

    public void validate() {
        if (general == null) general = new GeneralConfig();
        if (energy == null) energy = new EnergyConfig();
        if (combat == null) combat = new CombatConfig();
        if (hud == null) hud = new HudConfig();
        if (rituals == null) rituals = new RitualConfig();
        if (awakenings == null) awakenings = new AwakeningConfig();
        if (artifacts == null) artifacts = new ArtifactConfig();
        if (powers == null) powers = new PowerConfigs();
        general.validate();
        energy.validate();
        combat.validate();
        hud.validate();
        rituals.validate();
        awakenings.validate();
        artifacts.validate();
        powers.validate();
    }
}

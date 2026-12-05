package com.yppowers;

import com.yppowers.config.YPConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test
    void validatesAndClampsInvalidValues() {
        YPConfig cfg = new YPConfig();
        cfg.energy.maxEnergy = -50.0;
        cfg.energy.regenPerSecond = Double.NaN;
        cfg.powers.goat.sprintStartMultiplier = 99.0;
        cfg.powers.goat.maxSpeed = 5.0;
        cfg.powers.poseidon.waterCondition = "invalid_mode";
        cfg.powers.iceEmperor.defaultForm = "unknown";

        cfg.validate();

        assertEquals(1.0, cfg.energy.maxEnergy);
        assertEquals(5.0, cfg.energy.regenPerSecond);
        assertEquals(5.0, cfg.powers.goat.sprintStartMultiplier);
        assertEquals("TOUCHING", cfg.powers.poseidon.waterCondition);
        assertEquals("ARMOURED", cfg.powers.iceEmperor.defaultForm);
    }

    @Test
    void jsonRoundTripPreservesCustomValues(@TempDir Path tempDir) {
        Path file = tempDir.resolve("yppowers.json");
        YPConfig original = new YPConfig();
        original.general.globalPlayerHealth = 60.0;
        original.energy.maxEnergy = 150.0;
        original.powers.thor.riptideStrength = 4.5;
        original.powers.timeWarper.cloneShardsCost = 7;

        YPConfig.saveTo(original, file);
        YPConfig reloaded = YPConfig.loadFrom(file);

        assertEquals(60.0, reloaded.general.globalPlayerHealth);
        assertEquals(150.0, reloaded.energy.maxEnergy);
        assertEquals(4.5, reloaded.powers.thor.riptideStrength);
        assertEquals(7, reloaded.powers.timeWarper.cloneShardsCost);
    }

    @Test
    void preRebalanceDefaultsAndSchemaV4V5MigrationPreserveCustomOverrides(@TempDir Path tempDir) {
        YPConfig defaults = new YPConfig();
        assertEquals(6, defaults.schemaVersion);
        assertEquals(5.0, defaults.energy.regenPerSecond);
        assertEquals(10.0, defaults.energy.defaultPrimaryCost);
        assertEquals(5, defaults.powers.thor.maceDensityLevel);
        assertEquals(2, defaults.powers.thor.maceFireAspectLevel);
        assertEquals(5.0, defaults.powers.goat.maxSpeed);
        assertEquals(60.0, defaults.powers.seriousPunch.raycastRange);

        // Migrate v4 default values back to pre-rebalance v2.1.1 defaults
        Path v4DefaultFile = tempDir.resolve("v4_default.json");
        YPConfig v4 = new YPConfig();
        v4.schemaVersion = 4;
        v4.energy.regenPerSecond = 6.0;
        v4.powers.thor.maceDensityLevel = 3;
        v4.powers.thor.maceFireAspectLevel = 1;
        v4.powers.goat.maxSpeed = 2.6;
        v4.powers.seriousPunch.raycastRange = 36.0;
        YPConfig.saveTo(v4, v4DefaultFile);
        YPConfig migratedV4 = YPConfig.loadFrom(v4DefaultFile);
        assertEquals(6, migratedV4.schemaVersion);
        assertEquals(5.0, migratedV4.energy.regenPerSecond);
        assertEquals(5, migratedV4.powers.thor.maceDensityLevel);
        assertEquals(2, migratedV4.powers.thor.maceFireAspectLevel);
        assertEquals(5.0, migratedV4.powers.goat.maxSpeed);
        assertEquals(60.0, migratedV4.powers.seriousPunch.raycastRange);

        // Migrate v5 default values while preserving custom server overrides (including intentional v5 Thor nerfs)
        Path v5CustomFile = tempDir.resolve("v5_custom.json");
        YPConfig v5Custom = new YPConfig();
        v5Custom.schemaVersion = 5;
        v5Custom.energy.regenPerSecond = 8.5; // custom override -> preserved
        v5Custom.powers.thor.maceDensityLevel = 3; // intentional v5 override (v5 default was already 5) -> preserved
        v5Custom.powers.thor.maceFireAspectLevel = 1; // intentional v5 override (v5 default was already 2) -> preserved
        v5Custom.powers.goat.maxSpeed = 2.6; // untouched v5 default -> migrated to 5.0
        YPConfig.saveTo(v5Custom, v5CustomFile);
        YPConfig migratedV5 = YPConfig.loadFrom(v5CustomFile);
        assertEquals(6, migratedV5.schemaVersion);
        assertEquals(8.5, migratedV5.energy.regenPerSecond);
        assertEquals(3, migratedV5.powers.thor.maceDensityLevel);
        assertEquals(1, migratedV5.powers.thor.maceFireAspectLevel);
        assertEquals(5.0, migratedV5.powers.goat.maxSpeed);
    }
}

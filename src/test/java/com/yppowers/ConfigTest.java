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
        assertEquals(6.0, cfg.energy.regenPerSecond);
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
    void thorDefaultsAndSchemaV4MigrationPreserveCustomOverrides(@TempDir Path tempDir) {
        YPConfig defaults = new YPConfig();
        assertEquals(5, defaults.schemaVersion);
        assertEquals(5, defaults.powers.thor.maceDensityLevel);
        assertEquals(2, defaults.powers.thor.maceFireAspectLevel);

        // Migrate v4 default Thor values (3, 1) -> (5, 2)
        Path v4DefaultFile = tempDir.resolve("v4_default.json");
        YPConfig v4 = new YPConfig();
        v4.schemaVersion = 4;
        v4.powers.thor.maceDensityLevel = 3;
        v4.powers.thor.maceFireAspectLevel = 1;
        YPConfig.saveTo(v4, v4DefaultFile);
        // Simulate raw v4 file without migration
        YPConfig migrated = YPConfig.loadFrom(v4DefaultFile);
        assertEquals(5, migrated.schemaVersion);
        assertEquals(5, migrated.powers.thor.maceDensityLevel);
        assertEquals(2, migrated.powers.thor.maceFireAspectLevel);

        // Preserve non-default custom Thor values on migration
        Path v4CustomFile = tempDir.resolve("v4_custom.json");
        YPConfig v4Custom = new YPConfig();
        v4Custom.schemaVersion = 4;
        v4Custom.powers.thor.maceDensityLevel = 7;
        v4Custom.powers.thor.maceFireAspectLevel = 3;
        YPConfig.saveTo(v4Custom, v4CustomFile);
        YPConfig migratedCustom = YPConfig.loadFrom(v4CustomFile);
        assertEquals(5, migratedCustom.schemaVersion);
        assertEquals(7, migratedCustom.powers.thor.maceDensityLevel);
        assertEquals(3, migratedCustom.powers.thor.maceFireAspectLevel);
    }
}

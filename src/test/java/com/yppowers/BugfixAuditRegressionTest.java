package com.yppowers;

import com.yppowers.client.screen.PowerGuideData;
import com.yppowers.config.PowerConfigs;
import com.yppowers.config.RitualConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PowerId;
import com.yppowers.mixin.client.FrozenPlayerFeatureTintMixin;
import com.yppowers.power.timewarper.PortableChunkSystem;
import com.yppowers.system.CombatTagSystem;
import com.yppowers.system.CooldownSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BugfixAuditRegressionTest {

    @Test
    void combatTagSystemServerStoppingFlagSuppressesPunishment() {
        UUID id = UUID.randomUUID();
        CombatTagSystem.markServerStarted();
        assertFalse(CombatTagSystem.isServerStopping());
        assertTrue(CombatTagSystem.tagPure(id, 100));
        assertTrue(CombatTagSystem.shouldPunishCombatLog(false, true, true, true, false, true, false, false));

        CombatTagSystem.markServerStopping();
        assertTrue(CombatTagSystem.isServerStopping());
        assertFalse(CombatTagSystem.shouldPunishCombatLog(true, true, true, true, false, true, false, false));
        assertFalse(CombatTagSystem.shouldPunishCombatLog(false, false, true, true, false, true, false, false));
        assertFalse(CombatTagSystem.shouldPunishCombatLog(false, true, true, true, true, true, false, false));

        CombatTagSystem.clearAll();
        CombatTagSystem.markServerStarted();
        assertFalse(CombatTagSystem.isTagged(id));
    }

    @Test
    void cooldownCrossTierOverwriteClearsOppositeMap() {
        CooldownSystem cds = new CooldownSystem();
        UUID player = UUID.randomUUID();

        cds.set(player, "shared", 500);
        assertEquals(500, cds.getRemaining(player, "shared"));
        assertEquals(500, cds.getMaxDuration(player, "shared"));

        cds.setPersistent(player, "shared", 100);
        assertEquals(100, cds.getRemaining(player, "shared"));
        assertEquals(100, cds.getMaxDuration(player, "shared"));

        cds.set(player, "shared", 40);
        assertEquals(40, cds.getRemaining(player, "shared"));
        assertEquals(40, cds.getMaxDuration(player, "shared"));
    }

    @Test
    void ritualConfigClampsLavaTrialToPotionTrial() {
        RitualConfig cfg = new RitualConfig();
        cfg.fireGodPotionTrialSeconds = 30;
        cfg.fireGodLavaTrialSeconds = 180;
        cfg.validate();
        assertEquals(30, cfg.fireGodPotionTrialSeconds);
        assertEquals(30, cfg.fireGodLavaTrialSeconds);
    }

    @Test
    void configReloadParseFailurePreservesExistingInstance(@TempDir Path tempDir) throws Exception {
        YPConfig custom = new YPConfig();
        custom.energy.maxEnergy = 177.0;
        YPConfig.setForTests(custom);
        try {
            Path broken = tempDir.resolve("broken.json");
            Files.writeString(broken, "{ \"schemaVersion\": 6, BAD", StandardCharsets.UTF_8);
            assertFalse(YPConfig.loadChecked(broken));
            assertSame(custom, YPConfig.get());
            assertEquals(177.0, YPConfig.get().energy.maxEnergy);
        } finally {
            YPConfig.setForTests(new YPConfig());
        }
    }

    @Test
    void frozenFeatureTintMathHandlesZeroTransparentAndOpaqueColors() {
        assertEquals(0xFFB3B3B3, FrozenPlayerFeatureTintMixin.tintFrozen(0));
        assertEquals(0x00FFFFFF, FrozenPlayerFeatureTintMixin.tintFrozen(0x00FFFFFF));
        assertEquals(0x00123456, FrozenPlayerFeatureTintMixin.tintFrozen(0x00123456));
        int tinted = FrozenPlayerFeatureTintMixin.tintFrozen(0xFFFFFFFF);
        assertEquals(0xFFB3B3B3, tinted);
        int half = FrozenPlayerFeatureTintMixin.tintFrozen(0x80FFFFFF);
        assertEquals(0x80B3B3B3, half);
        assertEquals(0x80000000, FrozenPlayerFeatureTintMixin.tintFrozen(0x80000000));
    }

    @Test
    void powerGuideTextMatchesPowerConfigDefaults() {
        PowerConfigs defaults = new PowerConfigs();
        PowerGuideData.PowerEntry divinity = PowerGuideData.get(PowerId.DIVINITY);
        assertNotNull(divinity);
        int reflectPct = (int) Math.round(defaults.divinity.damageReflectRatio * 100.0);
        assertTrue(divinity.passives().getFirst().contains(reflectPct + "%"),
                "Divinity guide reflect ratio should match default " + reflectPct + "%");

        PowerGuideData.PowerEntry punch = PowerGuideData.get(PowerId.PUNCH);
        assertNotNull(punch);
        String punchPassive = punch.passives().getFirst();
        assertTrue(punchPassive.contains(defaults.seriousPunch.momentumMax + " stacks"),
                "Serious Punch guide momentum max should match default " + defaults.seriousPunch.momentumMax);
        int perStack = (int) Math.round(defaults.seriousPunch.momentumDamagePerStack * 100.0);
        int maxBonus = perStack * defaults.seriousPunch.momentumMax;
        assertTrue(punchPassive.contains("+" + maxBonus + "%"),
                "Serious Punch guide max bonus should match config defaults +" + maxBonus + "%");

        PowerGuideData.PowerEntry ice = PowerGuideData.get(PowerId.ICE_EMPEROR);
        assertNotNull(ice);
        int lockoutSec = defaults.iceEmperor.heatBlastLockoutTicks / 20;
        boolean foundLockout = ice.abilities().stream().anyMatch(a -> a.description().contains(lockoutSec + "s"));
        assertTrue(foundLockout, "Ice Emperor guide Heat Blast lockout should match default " + lockoutSec + "s");

        PowerGuideData.PowerEntry spidey = PowerGuideData.get(PowerId.SPIDEY);
        assertNotNull(spidey);
        boolean foundDive = spidey.abilities().stream().anyMatch(a -> a.description().contains(defaults.spidey.diveMaxChain + "-hit"));
        assertTrue(foundDive, "Spidey guide dive chain should match default " + defaults.spidey.diveMaxChain);
    }

    @Test
    void portableChunkFiltersStatefulAndForbiddenBlocks() {
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:stone_slab"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:candle"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:red_candle_cake"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:cake"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:sea_pickle"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:turtle_egg"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:snow"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:white_candle"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:magenta_candle_cake"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:oak_slab"));
        assertFalse(PortableChunkSystem.isForbiddenBlockId("minecraft:stone"));
        assertFalse(PortableChunkSystem.isForbiddenBlockId("minecraft:oak_planks"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId(""));
        assertTrue(PortableChunkSystem.isForbiddenBlockId(null));
    }
}

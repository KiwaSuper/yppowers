package com.yppowers;

import com.yppowers.artifact.ArtifactStore;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.PowerId;
import com.yppowers.power.timewarper.PortableChunkSystem;
import com.yppowers.progression.RitualStore;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class V24RebuildAndAuditTest {

    @AfterEach
    void cleanupRuntime() {
        TestModeSystem.clearRuntimeState();
        FlightSystem.clearRuntimeState();
    }

    @Test
    void ritualStoreNbtRoundTripAndReset() {
        RitualStore store = new RitualStore();
        UUID player = UUID.randomUUID();

        assertFalse(store.isRitualComplete(player, PowerId.FIRE_GOD));
        assertFalse(store.isAwakeningUnlocked(player, PowerId.FIRE_GOD));

        assertTrue(store.markRitualComplete(player, PowerId.FIRE_GOD));
        assertFalse(store.markRitualComplete(player, PowerId.FIRE_GOD));
        assertTrue(store.unlockAwakening(player, PowerId.GOAT));
        assertEquals(5, store.addCounter(player, "fire_god_trials", 5));
        store.setCounter(player, "clamped_negative", -10);
        assertEquals(0, store.getCounter(player, "clamped_negative"));

        NbtCompound nbt = store.toNbt();
        RitualStore restored = RitualStore.fromNbt(nbt);

        assertTrue(restored.isRitualComplete(player, PowerId.FIRE_GOD));
        assertTrue(restored.isAwakeningUnlocked(player, PowerId.FIRE_GOD));
        assertFalse(restored.isRitualComplete(player, PowerId.GOAT));
        assertTrue(restored.isAwakeningUnlocked(player, PowerId.GOAT));
        assertEquals(5, restored.getCounter(player, "fire_god_trials"));

        restored.resetPlayer(player);
        assertFalse(restored.isRitualComplete(player, PowerId.FIRE_GOD));
        assertFalse(restored.isAwakeningUnlocked(player, PowerId.GOAT));
        assertEquals(0, restored.getCounter(player, "fire_god_trials"));
    }

    @Test
    void artifactStoreNbtRoundTrip() {
        ArtifactStore store = new ArtifactStore();
        UUID player = UUID.randomUUID();
        store.grimoireGeneration = 3;
        store.grimoireActive = true;
        store.grimoireNextSpawnTick = 12345L;
        store.grimoireLastPos = new BlockPos(120, 72, -45);

        store.gauntletGeneration = 2;
        store.gauntletActive = false;
        store.gauntletNextSpawnTick = 54321L;
        store.gauntletLastPos = new BlockPos(-300, 38, 600);

        assertTrue(store.setGrimoireSkillsetEnabled(player, true));
        assertTrue(store.isGrimoireSkillsetEnabled(player));

        ArtifactStore restored = ArtifactStore.fromNbt(store.toNbt());
        assertEquals(3, restored.grimoireGeneration);
        assertTrue(restored.grimoireActive);
        assertEquals(12345L, restored.grimoireNextSpawnTick);
        assertEquals(new BlockPos(120, 72, -45), restored.grimoireLastPos);

        assertEquals(2, restored.gauntletGeneration);
        assertFalse(restored.gauntletActive);
        assertEquals(54321L, restored.gauntletNextSpawnTick);
        assertEquals(new BlockPos(-300, 38, 600), restored.gauntletLastPos);
        assertTrue(restored.isGrimoireSkillsetEnabled(player));
    }

    @Test
    void portableChunkNbtRoundTripAndForbiddenBlockIds() {
        PortableChunkSystem store = new PortableChunkSystem();
        UUID player = UUID.randomUUID();

        var blocks = List.of(
                new PortableChunkSystem.StoredBlock(0, 0, 0, "minecraft:stone"),
                new PortableChunkSystem.StoredBlock(1, 2, -1, "minecraft:oak_planks")
        );
        store.setReplicaForTests(player, new PortableChunkSystem.Replica(8, 12, blocks));
        assertTrue(store.hasReplica(player));

        PortableChunkSystem restored = PortableChunkSystem.fromNbt(store.toNbt());
        assertTrue(restored.hasReplica(player));
        PortableChunkSystem.Replica r = restored.getReplica(player);
        assertNotNull(r);
        assertEquals(8, r.width());
        assertEquals(12, r.height());
        assertEquals(2, r.blocks().size());
        assertEquals("minecraft:oak_planks", r.blocks().get(1).blockId());

        // Forbidden blocks must all be rejected
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:bedrock"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:end_portal"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:spawner"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:trial_spawner"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:vault"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:heavy_core"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:beacon"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:respawn_anchor"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:budding_amethyst"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:water"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId("minecraft:lava"));
        assertTrue(PortableChunkSystem.isForbiddenBlockId(""));
        assertTrue(PortableChunkSystem.isForbiddenBlockId(null));

        // Normal building blocks are allowed
        assertFalse(PortableChunkSystem.isForbiddenBlockId("minecraft:stone"));
        assertFalse(PortableChunkSystem.isForbiddenBlockId("minecraft:oak_planks"));
        assertFalse(PortableChunkSystem.isForbiddenBlockId("minecraft:deepslate_bricks"));
    }

    @Test
    void testModeSystemLifecycle() {
        UUID p = UUID.randomUUID();
        assertFalse(TestModeSystem.isEnabled(p));
        TestModeSystem.setEnabled(p, true);
        assertTrue(TestModeSystem.isEnabled(p));
        TestModeSystem.onDisconnect(p);
        assertFalse(TestModeSystem.isEnabled(p));
        TestModeSystem.setEnabled(p, true);
        TestModeSystem.clearRuntimeState();
        assertFalse(TestModeSystem.isEnabled(p));
    }

    @Test
    void configSchemaV6ValidationAndNonDestructiveMalformedLoad(@TempDir Path tempDir) throws Exception {
        YPConfig cfg = new YPConfig();
        assertEquals(6, cfg.schemaVersion);
        assertEquals("BOTTOM_RIGHT", cfg.hud.anchor);

        // Widened Awakening & Artifact clamps allow high server-configured ceilings
        cfg.awakenings.gambitStructureCooldownSeconds = 86400;
        cfg.artifacts.gauntletInfluenceRadius = 128.0;
        cfg.validate();
        assertEquals(86400, cfg.awakenings.gambitStructureCooldownSeconds);
        assertEquals(128.0, cfg.artifacts.gauntletInfluenceRadius);

        // Ice Emperor disabled defaultForm fallback
        cfg.powers.iceEmperor.defaultForm = "ARMOURED";
        cfg.powers.iceEmperor.armouredFormEnabled = false;
        cfg.powers.iceEmperor.stealthFormEnabled = true;
        cfg.validate();
        assertEquals("STEALTH", cfg.powers.iceEmperor.defaultForm);
        assertTrue(cfg.powers.iceEmperor.formsEnabled);

        cfg.powers.iceEmperor.stealthFormEnabled = false;
        cfg.powers.iceEmperor.assassinFormEnabled = false;
        cfg.validate();
        assertFalse(cfg.powers.iceEmperor.formsEnabled);

        // Malformed JSON must not overwrite the user's file on disk
        Path broken = tempDir.resolve("broken_yppowers.json");
        String malformed = "{ \"schemaVersion\": 6, \"energy\": { BAD_JSON ";
        Files.writeString(broken, malformed, StandardCharsets.UTF_8);

        YPConfig fallback = YPConfig.loadFrom(broken);
        assertNotNull(fallback);
        assertEquals(6, fallback.schemaVersion);
        assertEquals(malformed, Files.readString(broken, StandardCharsets.UTF_8));
    }

    @Test
    void ritualsDisabledBypassAndToxicDustVfxMapping() {
        YPConfig cfg = new YPConfig();
        cfg.rituals.enabled = false;
        YPConfig.setForTests(cfg);
        try {
            RitualStore store = new RitualStore();
            assertTrue(RitualSystem.isAwakeningUnlocked(store, UUID.randomUUID(), PowerId.THOR));
        } finally {
            YPConfig.setForTests(new YPConfig());
        }
        assertEquals("toxic", VfxSystem.inferEffectId(new DustParticleEffect(0x55FF33, 1.4f)));
    }

    @Test
    void abilitySlotsHaveEightUniqueCompactWireIds() {
        AbilitySlot[] slots = AbilitySlot.values();
        assertEquals(8, slots.length);
        Set<Integer> seen = new HashSet<>();
        for (AbilitySlot slot : slots) {
            assertTrue(seen.add(slot.wireId()), "Duplicate wireId: " + slot.wireId());
            assertEquals(slot, AbilitySlot.fromWireId(slot.wireId()));
        }
        assertNull(AbilitySlot.fromWireId(-1));
        assertNull(AbilitySlot.fromWireId(99));
    }
}

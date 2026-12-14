package com.yppowers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yppowers.config.AwakeningConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.power.bootssky.BootsOfTheSkyPower;
import com.yppowers.power.fallout.FalloutWarriorPower;
import com.yppowers.power.goat.GoatPower;
import com.yppowers.power.poseidon.PoseidonPower;
import com.yppowers.power.shadowarcher.ShadowArcherPower;
import com.yppowers.power.spidey.SpideyPower;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class V305RemakeTest {

    @Test
    void playerDataStoreSelfHelpStateAndNbtRoundTrip() {
        PlayerDataStore store = new PlayerDataStore();
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        assertFalse(store.isSelfHelpEnabled());
        assertFalse(store.hasUsedSelfHelp(playerA));

        store.setSelfHelpEnabled(true);
        assertTrue(store.isSelfHelpEnabled());

        store.markSelfHelpUsed(playerA);
        store.markSelfHelpUsed(playerB);
        assertTrue(store.hasUsedSelfHelp(playerA));
        assertTrue(store.hasUsedSelfHelp(playerB));

        NbtCompound nbt = store.toNbt();
        PlayerDataStore restored = PlayerDataStore.fromNbt(nbt);
        assertTrue(restored.isSelfHelpEnabled());
        assertTrue(restored.hasUsedSelfHelp(playerA));
        assertTrue(restored.hasUsedSelfHelp(playerB));

        assertTrue(restored.resetSelfHelpUsed(playerA));
        assertFalse(restored.hasUsedSelfHelp(playerA));
        assertTrue(restored.hasUsedSelfHelp(playerB));
        assertFalse(restored.resetSelfHelpUsed(playerA));

        restored.setSelfHelpEnabled(false);
        PlayerDataStore restoredDisabled = PlayerDataStore.fromNbt(restored.toNbt());
        assertFalse(restoredDisabled.isSelfHelpEnabled());
        assertFalse(restoredDisabled.hasUsedSelfHelp(playerA));
        assertTrue(restoredDisabled.hasUsedSelfHelp(playerB));
    }

    @Test
    void awakeningConfigDefaultsAndValidationForV305() {
        YPConfig cfg = new YPConfig();
        AwakeningConfig awake = cfg.awakenings;

        assertEquals(64, awake.poseidonSinkRadius);
        assertEquals(12.0, awake.falloutToxicBombDamage);
        assertEquals(12, awake.falloutToxicBombRadius);
        assertEquals(200, awake.falloutToxicBombPoisonTicks);
        assertEquals(1, awake.falloutToxicBombPoisonAmplifier);
        assertEquals(90, awake.falloutToxicBombCooldownSeconds);
        assertEquals(50.0, awake.falloutToxicBombEnergyCost);
        assertEquals(2.0, awake.falloutMinionHealthMultiplier);
        assertEquals(1.5, awake.falloutMinionDamageMultiplier);

        awake.poseidonSinkRadius = 2;
        awake.falloutToxicBombDamage = -5.0;
        awake.falloutToxicBombRadius = 999;
        awake.falloutMinionHealthMultiplier = 50.0;
        awake.falloutMinionDamageMultiplier = 0.1;
        awake.validate();

        assertEquals(8, awake.poseidonSinkRadius);
        assertEquals(1.0, awake.falloutToxicBombDamage);
        assertEquals(64, awake.falloutToxicBombRadius);
        assertEquals(10.0, awake.falloutMinionHealthMultiplier);
        assertEquals(0.5, awake.falloutMinionDamageMultiplier);

        awake.poseidonSinkRadius = 256;
        awake.validate();
        assertEquals(128, awake.poseidonSinkRadius);

        awake.poseidonSinkRadius = 32;
        awake.validate();
        assertEquals(32, awake.poseidonSinkRadius);
    }

    @Test
    void poseidonChunkBoundsCoverAllFourQuadrants() {
        PoseidonPower.ChunkBounds posBounds = PoseidonPower.computeChunkBounds(20, 20, 32);
        assertEquals((-12) >> 4, posBounds.minChunkX());
        assertEquals(52 >> 4, posBounds.maxChunkX());
        assertEquals((-12) >> 4, posBounds.minChunkZ());
        assertEquals(52 >> 4, posBounds.maxChunkZ());
        assertTrue(posBounds.minChunkX() < 0 && posBounds.maxChunkX() > 0);
        assertTrue(posBounds.minChunkZ() < 0 && posBounds.maxChunkZ() > 0);

        PoseidonPower.ChunkBounds negBounds = PoseidonPower.computeChunkBounds(-100, -200, 64);
        assertEquals((-164) >> 4, negBounds.minChunkX());
        assertEquals((-36) >> 4, negBounds.maxChunkX());
        assertEquals((-264) >> 4, negBounds.minChunkZ());
        assertEquals((-136) >> 4, negBounds.maxChunkZ());
        assertTrue(negBounds.minChunkX() < -100 >> 4);
        assertTrue(negBounds.maxChunkX() > -100 >> 4);
    }

    @Test
    void powerAwakeningFlagsMatchRemadeCapabilities() {
        GoatPower goat = new GoatPower();
        assertEquals(PowerId.GOAT, goat.id());
        assertFalse(goat.hasActiveAwakening());
        assertTrue(goat.hasPassiveAwakening());

        PoseidonPower poseidon = new PoseidonPower();
        assertEquals(PowerId.POSEIDON, poseidon.id());
        assertTrue(poseidon.hasActiveAwakening());
        assertFalse(poseidon.hasPassiveAwakening());

        ShadowArcherPower archer = new ShadowArcherPower();
        assertEquals(PowerId.SHADOW_ARCHER, archer.id());
        assertTrue(archer.hasActiveAwakening());
        assertTrue(archer.hasPassiveAwakening());

        FalloutWarriorPower fallout = new FalloutWarriorPower();
        assertEquals(PowerId.FALLOUT_WARRIOR, fallout.id());
        assertTrue(fallout.hasActiveAwakening());
        assertTrue(fallout.hasPassiveAwakening());
        assertEquals(YPConfig.get().awakenings.falloutToxicBombEnergyCost, fallout.awakeningEnergyCost(null));

        SpideyPower spidey = new SpideyPower();
        assertEquals(PowerId.SPIDEY, spidey.id());
        assertFalse(spidey.hasActiveAwakening());
        assertTrue(spidey.hasPassiveAwakening());

        BootsOfTheSkyPower boots = new BootsOfTheSkyPower();
        assertEquals(PowerId.BOOTS_SKY, boots.id());
        assertFalse(boots.hasActiveAwakening());
        assertTrue(boots.hasPassiveAwakening());
    }

    @Test
    void duskfallBowAssetsAndLangExist() throws IOException {
        Path assetsRoot = Path.of("src", "main", "resources", "assets", "yppowers");

        Path itemDef = assetsRoot.resolve(Path.of("items", "duskfall_bow.json"));
        assertTrue(Files.isRegularFile(itemDef), "Missing items/duskfall_bow.json");
        JsonObject itemJson = JsonParser.parseString(Files.readString(itemDef, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("minecraft:condition", itemJson.getAsJsonObject("model").get("type").getAsString());

        String[] modelNames = {
                "duskfall_bow",
                "duskfall_bow_pulling_0",
                "duskfall_bow_pulling_1",
                "duskfall_bow_pulling_2"
        };
        for (String name : modelNames) {
            Path modelPath = assetsRoot.resolve(Path.of("models", "item", name + ".json"));
            assertTrue(Files.isRegularFile(modelPath), "Missing model JSON: " + modelPath);
            JsonObject modelJson = JsonParser.parseString(Files.readString(modelPath, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("minecraft:item/bow", modelJson.get("parent").getAsString());

            Path texPath = assetsRoot.resolve(Path.of("textures", "item", name + ".png"));
            assertTrue(Files.isRegularFile(texPath), "Missing PNG texture: " + texPath);
            assertTrue(Files.size(texPath) > 0, "Empty PNG texture: " + texPath);
        }

        Path langPath = assetsRoot.resolve(Path.of("lang", "en_us.json"));
        JsonObject langJson = JsonParser.parseString(Files.readString(langPath, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("Duskfall", langJson.get("item.yppowers.duskfall_bow").getAsString());
    }
}

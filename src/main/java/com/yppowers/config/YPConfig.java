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

    public int schemaVersion = 5;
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
        return loadFrom(defaultPath());
    }

    public static synchronized YPConfig loadFrom(Path path) {
        YPConfig loaded = new YPConfig();
        boolean parseFailed = false;
        if (Files.isRegularFile(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                YPConfig parsed = GSON.fromJson(json, YPConfig.class);
                if (parsed != null) {
                    loaded = parsed;
                } else {
                    parseFailed = true;
                    YPPowersMod.LOGGER.warn("Config at {} was empty/null JSON, using defaults without overwriting file.", path);
                }
            } catch (IOException | RuntimeException ex) {
                parseFailed = true;
                YPPowersMod.LOGGER.warn("Could not read config at {}, falling back to defaults without overwriting file: {}", path, ex.getMessage());
            }
        }
        migrateSchema(loaded);
        loaded.schemaVersion = 5;
        loaded.validate();
        instance = loaded;
        if (!parseFailed) {
            saveTo(loaded, path);
        }
        return loaded;
    }

    private static void migrateSchema(YPConfig config) {
        if (config.schemaVersion == 4 && config.powers != null && config.powers.thor != null) {
            if (config.powers.thor.maceDensityLevel == 3) {
                config.powers.thor.maceDensityLevel = 5;
            }
            if (config.powers.thor.maceFireAspectLevel == 1) {
                config.powers.thor.maceFireAspectLevel = 2;
            }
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

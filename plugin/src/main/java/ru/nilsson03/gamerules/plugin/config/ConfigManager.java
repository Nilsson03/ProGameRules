package ru.nilsson03.gamerules.plugin.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import ru.nilsson03.gamerules.plugin.config.InventoryLayout.Type;

public final class ConfigManager {
    private final JavaPlugin plugin;
    private YamlConfiguration config;
    private YamlConfiguration messages;
    private InventoryLayout worldsMenu;
    private InventoryLayout rulesMenu;
    private InventoryLayout applyAllConfirmationMenu;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        YamlConfiguration newConfig = loadFile("config.yml");
        newConfig.setDefaults(loadBundled("config.yml"));

        String configuredLocale = newConfig.getString("locale", "ru");
        String locale = configuredLocale.trim().toLowerCase(Locale.ROOT);
        if ("es".equals(locale)) {
            locale = "en";
        }
        if (!"ru".equals(locale) && !"en".equals(locale)) {
            plugin.getLogger().warning("Unsupported locale '" + configuredLocale + "', using ru");
            locale = "ru";
        }

        YamlConfiguration russian = loadLanguage("lang-Ru.yml", true);
        YamlConfiguration english = loadLanguage("lang-En.yml", false);
        YamlConfiguration newMessages = "en".equals(locale) ? english : russian;

        InventoryLayout newWorldsMenu = loadInventory(Type.WORLDS, newMessages);
        InventoryLayout newRulesMenu = loadInventory(Type.RULES, newMessages);
        InventoryLayout newApplyAllConfirmationMenu = loadInventory(Type.APPLY_ALL_CONFIRMATION, newMessages);
        config = newConfig;
        messages = newMessages;
        worldsMenu = newWorldsMenu;
        rulesMenu = newRulesMenu;
        applyAllConfirmationMenu = newApplyAllConfirmationMenu;
    }

    public InventoryLayout getWorldsMenu() {
        return worldsMenu;
    }

    public InventoryLayout getRulesMenu() {
        return rulesMenu;
    }

    public InventoryLayout getApplyAllConfirmationMenu() {
        return applyAllConfirmationMenu;
    }

    private InventoryLayout loadInventory(Type type, YamlConfiguration language) {
        String resource = type.layoutFile();
        YamlConfiguration yaml = loadFile(resource);
        yaml.setDefaults(loadBundled(resource));
        return new InventoryLayout(yaml, type, language);
    }

    public YamlConfiguration getConfig() {
        if (config == null) {
            reload();
        }
        return config;
    }

    public YamlConfiguration getMessages() {
        if (messages == null) {
            reload();
        }
        return messages;
    }

    public String getMessage(String key) {
        String message = getMessages().getString(key);
        return message == null ? key : message;
    }

    private YamlConfiguration loadLanguage(String fileName, boolean migrateRussian) {
        String resource = "locale/" + fileName;
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve(resource);
        Path previousFile = dataFolder.resolve(fileName);
        YamlConfiguration bundled = loadBundled(resource);
        if (Files.notExists(file)) {
            if (Files.isRegularFile(previousFile)) {
                try {
                    Files.createDirectories(file.getParent());
                    Files.copy(previousFile, file);
                } catch (IOException exception) {
                    throw new IllegalStateException("Could not copy " + previousFile + " to " + file, exception);
                }
            } else if (importLegacyLanguage(bundled, migrateRussian)) {
                try {
                    bundled.save(file.toFile());
                } catch (IOException exception) {
                    throw new IllegalStateException("Could not save " + file, exception);
                }
            }
        }
        YamlConfiguration language = loadFile(resource);
        language.setDefaults(bundled);
        return language;
    }

    private boolean importLegacyLanguage(YamlConfiguration language, boolean russian) {
        String oldFile = russian ? "messages-Ru.yml" : "messages-En.yml";
        boolean changed = importLegacyText(language, oldFile, "");
        changed |= importLegacyText(language, "messages/" + oldFile, "");
        if (russian) {
            changed |= importLegacyText(language, "messages.yml", "");
            for (Type type : Type.values()) {
                changed |= importLegacyText(language, type.layoutFile(), type.translationPath());
            }
        }
        return changed;
    }

    private boolean importLegacyText(YamlConfiguration language, String resource, String prefix) {
        if (!Files.isRegularFile(plugin.getDataFolder().toPath().resolve(resource))) {
            return false;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : loadFile(resource).getValues(true).entrySet()) {
            String key = prefix + entry.getKey();
            Object value = entry.getValue();
            Object previous = language.get(key);
            boolean customDescription = key.startsWith(Type.RULES.translationPath() + "descriptions.");
            boolean text = value instanceof String && (previous instanceof String || customDescription);
            boolean lines = value instanceof List && previous instanceof List;
            if ((text || lines) && !value.equals(previous)) {
                language.set(key, value);
                changed = true;
            }
        }
        return changed;
    }

    private YamlConfiguration loadBundled(String resource) {
        InputStream input = plugin.getResource(resource);
        if (input == null) {
            throw new IllegalStateException("Missing bundled configuration " + resource);
        }
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return readYaml(reader);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException("Could not load bundled configuration " + resource, exception);
        }
    }

    private YamlConfiguration loadFile(String resource) {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve(resource);
        try {
            if (Files.notExists(file)) {
                plugin.saveResource(resource, false);
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                return readYaml(reader);
            }
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException("Could not load " + file, exception);
        }
    }

    private static YamlConfiguration readYaml(Reader reader) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(reader);
        return yaml;
    }
}

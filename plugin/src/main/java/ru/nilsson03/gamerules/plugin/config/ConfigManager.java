package ru.nilsson03.gamerules.plugin.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigManager {
    private final JavaPlugin plugin;
    private YamlConfiguration config;
    private YamlConfiguration messages;
    private InventoryLayout worldsMenu;
    private InventoryLayout rulesMenu;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        YamlConfiguration newConfig = loadFile("config.yml", null);
        newConfig.setDefaults(loadBundled("config.yml"));

        String configuredLocale = newConfig.getString("locale", "ru");
        String locale = configuredLocale.trim().toLowerCase(Locale.ROOT);
        if (!"ru".equals(locale) && !"en".equals(locale)) {
            plugin.getLogger().warning("Unsupported locale '" + configuredLocale + "', using ru");
            locale = "ru";
        }

        YamlConfiguration english = loadTranslation("messages-En.yml", null);
        YamlConfiguration russian = loadTranslation("messages-Ru.yml", english);
        YamlConfiguration newMessages = loadFile("messages.yml", null);
        newMessages.setDefaults("en".equals(locale) ? english : russian);

        InventoryLayout newWorldsMenu = loadInventory("inventories/worlds.yml", "apply-all");
        InventoryLayout newRulesMenu = loadInventory("inventories/rules.yml", "copy");
        config = newConfig;
        messages = newMessages;
        worldsMenu = newWorldsMenu;
        rulesMenu = newRulesMenu;
    }

    public InventoryLayout getWorldsMenu() {
        return worldsMenu;
    }

    public InventoryLayout getRulesMenu() {
        return rulesMenu;
    }

    private InventoryLayout loadInventory(String resource, String extraButton) {
        YamlConfiguration yaml = loadFile(resource, null);
        yaml.setDefaults(loadBundled(resource));
        return new InventoryLayout(resource, yaml, extraButton);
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

    private YamlConfiguration loadTranslation(String fileName, YamlConfiguration fallback) {
        String resource = "messages/" + fileName;
        YamlConfiguration bundled = loadBundled(resource);
        if (fallback != null) {
            bundled.setDefaults(fallback);
        }
        YamlConfiguration translation = loadFile(resource, fileName);
        translation.setDefaults(bundled);
        return translation;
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

    private YamlConfiguration loadFile(String resource, String legacyName) {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve(resource);
        try {
            if (Files.notExists(file)) {
                if (legacyName != null && Files.isRegularFile(dataFolder.resolve(legacyName))) {
                    Files.createDirectories(file.getParent());
                    Files.copy(dataFolder.resolve(legacyName), file);
                } else {
                    plugin.saveResource(resource, false);
                }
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

package ru.nilsson03.gamerules.plugin.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.bukkit.ChatColor;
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
    private InventoryLayout copyConfirmationMenu;
    private InventoryLayout applyAllConfirmationMenu;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        YamlConfiguration newConfig = loadFile("config.yml");
        newConfig.setDefaults(loadBundled("config.yml"));

        YamlConfiguration newMessages = loadLanguage(newConfig.getString("locale", "ru").trim());

        InventoryLayout newWorldsMenu = loadInventory(Type.WORLDS, newMessages);
        InventoryLayout newRulesMenu = loadInventory(Type.RULES, newMessages);
        InventoryLayout newCopyConfirmationMenu = loadInventory(Type.COPY_CONFIRMATION, newMessages);
        InventoryLayout newApplyAllConfirmationMenu = loadInventory(Type.APPLY_ALL_CONFIRMATION, newMessages);
        config = newConfig;
        messages = newMessages;
        worldsMenu = newWorldsMenu;
        rulesMenu = newRulesMenu;
        copyConfirmationMenu = newCopyConfirmationMenu;
        applyAllConfirmationMenu = newApplyAllConfirmationMenu;
    }

    public InventoryLayout getWorldsMenu() {
        return worldsMenu;
    }

    public InventoryLayout getRulesMenu() {
        return rulesMenu;
    }

    public InventoryLayout getCopyConfirmationMenu() {
        return copyConfirmationMenu;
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
        return getMessage(key, new Object[0]);
    }

    public String getMessage(String key, Object... arguments) {
        String message = getMessages().getString(key);
        if (message == null) {
            return key;
        }
        for (int index = 0; index < arguments.length; index++) {
            message = message.replace("{" + index + "}", String.valueOf(arguments[index]));
        }
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    private YamlConfiguration loadLanguage(String locale) {
        YamlConfiguration englishDefaults = loadBundled("locale/locale-En.yml");
        YamlConfiguration russianDefaults = loadBundled("locale/locale-Ru.yml");
        Path englishFile = installBundledLanguage("En", englishDefaults);
        Path russianFile = installBundledLanguage("Ru", russianDefaults);
        YamlConfiguration english = readFile(englishFile);
        english.setDefaults(englishDefaults);
        if ("en".equalsIgnoreCase(locale)) {
            return english;
        }

        boolean russian = "ru".equalsIgnoreCase(locale);
        Path file = russian ? russianFile : findLanguage(locale);
        if (file == null) {
            plugin.getLogger().warning("Translation for locale '" + locale + "' was not found, using English");
            return english;
        }

        YamlConfiguration language = readFile(file);
        russianDefaults.setDefaults(english);
        language.setDefaults(russian ? russianDefaults : english);
        return language;
    }

    private Path findLanguage(String locale) {
        Path directory = plugin.getDataFolder().toPath().resolve("locale");
        if (Files.notExists(directory)) {
            return null;
        }
        String fileName = "locale-" + locale + ".yml";
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(file -> file.getFileName().toString().equalsIgnoreCase(fileName))
                    .filter(Files::isRegularFile)
                    .sorted()
                    .findFirst()
                    .orElse(null);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not list translations in " + directory, exception);
        }
    }

    private Path installBundledLanguage(String code, YamlConfiguration bundled) {
        Path existing = findLanguage(code);
        if (existing != null) {
            return existing;
        }

        String resource = "locale/locale-" + code + ".yml";
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve(resource);
        plugin.saveResource(resource, false);
        return file;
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
        if (Files.notExists(file)) {
            plugin.saveResource(resource, false);
        }
        return readFile(file);
    }

    private static YamlConfiguration readFile(Path file) {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return readYaml(reader);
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

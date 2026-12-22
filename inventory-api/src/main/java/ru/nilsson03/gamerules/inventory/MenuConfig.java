package ru.nilsson03.gamerules.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

final class MenuConfig {
    private final String title;
    private final int rows;

    MenuConfig(ConfigurationSection config) {
        rows = integer(config, "rows", 1);
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("Menu must have 1 to 6 rows");
        }
        String configuredTitle = config.getString("title");
        title = configuredTitle == null ? "" : color(configuredTitle);
    }

    int size() {
        return rows * 9;
    }

    InventoryMenuBuilder builder(InventoryMenus menus) {
        return menus.builder().rows(rows).title(title);
    }

    InventoryMenuBuilder builder(InventoryMenus menus, MenuPage<?> page) {
        return menus.builder().rows(rows).title(Placeholders.replace(title,
                Placeholders.of("page", page.getIndex() + 1, "pages", page.getTotal())));
    }

    static List<ConfigurationSection> items(ConfigurationSection config) {
        ConfigurationSection items = section(config, "items");
        if (items == null) {
            return Collections.emptyList();
        }
        List<ConfigurationSection> entries = new ArrayList<>();
        for (String id : items.getKeys(false)) {
            entries.add(section(items, id));
        }
        return entries;
    }

    static InventoryButton button(ConfigurationSection item, Consumer<Player> action) {
        String materialName = item.getString("material");
        Material material = materialName == null ? null : Material.matchMaterial(materialName);
        if (material == null || !material.isItem() || material.isAir()) {
            throw invalid(item, "material", "must be a valid item material");
        }
        int amount = integer(item, "amount", 1);
        if (amount < 1) {
            throw invalid(item, "amount", "must be positive");
        }
        String name = item.getString("name");
        InventoryButton.InventoryButtonBuilder button = InventoryButton.builder().material(material).amount(amount)
                .displayName(name == null ? null : color(name))
                .lore(item.getStringList("lore").stream().map(MenuConfig::color).collect(Collectors.toList()))
                .action(action);
        if (item.contains("custom-model-data")) {
            button.customModelData(integer(item, "custom-model-data", 0));
        }
        return button.build();
    }

    static int slot(ConfigurationSection config, String key, int fallback, int size) {
        int slot = integer(config, key, fallback);
        if (slot < 0 || slot >= size) {
            throw invalid(config, key, "must be a slot between 0 and " + (size - 1));
        }
        return slot;
    }

    static int integer(ConfigurationSection config, String key, int fallback) {
        if (!config.contains(key)) {
            return fallback;
        }
        if (!config.isInt(key)) {
            throw invalid(config, key, "must be an integer");
        }
        return config.getInt(key);
    }

    static ConfigurationSection section(ConfigurationSection config, String key) {
        ConfigurationSection section = config.getConfigurationSection(key);
        if (section == null && config.contains(key)) {
            throw invalid(config, key, "must be a section");
        }
        return section;
    }

    static IllegalArgumentException invalid(ConfigurationSection config, String key, String message) {
        String parent = config.getCurrentPath();
        String path = parent == null || parent.isEmpty() ? key : parent + "." + key;
        return new IllegalArgumentException(path + " " + message);
    }

    private static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}

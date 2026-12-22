package ru.nilsson03.gamerules.plugin.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.MenuPage;
import ru.nilsson03.gamerules.inventory.Placeholders;

public final class InventoryLayout {

    enum Type {
        WORLDS("worlds", "previous", "next", "close", "apply-all"),
        RULES("rules", "previous", "next", "close", "copy"),
        COPY_CONFIRMATION("copy-confirmation", "confirm", "cancel"),
        APPLY_ALL_CONFIRMATION("apply-all-confirmation", "confirm", "cancel");

        private final String name;
        private final String[] buttons;

        Type(String name, String... buttons) {
            this.name = name;
            this.buttons = buttons;
        }

        String layoutFile() {
            return "inventories/" + name + ".yml";
        }

        String translationPath() {
            return "menus." + name + ".";
        }
    }

    private final String file;
    private final YamlConfiguration config;
    private final YamlConfiguration language;
    private final String translationPath;
    private final int size;
    private final List<Integer> contentSlots;

    InventoryLayout(YamlConfiguration config, Type type, YamlConfiguration language) {
        this.file = type.layoutFile();
        this.config = config;
        this.language = language;
        this.translationPath = type.translationPath();
        size = config.getInt("size");
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw invalid("size must be a multiple of 9 between 9 and 54");
        }
        boolean paginated = type == Type.WORLDS || type == Type.RULES;
        contentSlots = paginated ? Collections.unmodifiableList(new ArrayList<>(config.getIntegerList("content-slots")))
                : Collections.emptyList();
        if (paginated && contentSlots.isEmpty()) {
            throw invalid("content-slots must contain at least one slot");
        }
        Set<Integer> occupied = new HashSet<>();
        for (int slot : contentSlots) {
            validateSlot(occupied, slot);
        }
        for (String button : type.buttons) {
            validateSlot(occupied, buttonSlot(button));
            material("buttons." + button + ".material");
        }
        if (type == Type.RULES) {
            for (String appearance : new String[]{"enabled", "disabled", "integer", "unknown"}) {
                material("items.rule.materials." + appearance);
            }
            String cancelWord = text("input.cancel-word");
            if (cancelWord == null || cancelWord.trim().isEmpty()) {
                throw invalid("input.cancel-word must not be empty");
            }
        } else if (type == Type.WORLDS) {
            material("items.world.material");
        }
    }

    public int getSize() {
        return size;
    }

    public List<Integer> getContentSlots() {
        return contentSlots;
    }

    public int buttonSlot(String button) {
        String path = "buttons." + button + ".slot";
        return config.isInt(path) ? config.getInt(path) : -1;
    }

    public void addButton(InventoryMenuBuilder menu, String name, Map<String, String> placeholders,
                          Consumer<Player> action) {
        menu.button(buttonSlot(name), buttonItem(name, placeholders), action);
    }

    public void addNavigation(InventoryMenuBuilder menu, MenuPage<?> page, Map<String, String> placeholders,
                              BiConsumer<Player, Integer> openPage) {
        menu.navigation(page, buttonSlot("previous"), () -> buttonItem("previous", placeholders),
                buttonSlot("next"), () -> buttonItem("next", placeholders), openPage);
    }

    private ItemStack buttonItem(String name, Map<String, String> placeholders) {
        String path = "buttons." + name;
        return item(path, path + ".material", placeholders);
    }

    public String text(String path) {
        return language.getString(translationPath + path);
    }

    public String text(String path, Map<String, String> placeholders) {
        return render(text(path), placeholders);
    }

    public ItemStack item(String path, String materialPath, Map<String, String> placeholders) {
        ItemStack item = new ItemStack(material(materialPath));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(text(path + ".name", placeholders));
        List<String> lore = new ArrayList<>();
        for (String line : language.getStringList(translationPath + path + ".lore")) {
            lore.add(render(line, placeholders));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static String render(String text, Map<String, String> placeholders) {
        if (text == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', Placeholders.replace(text, placeholders));
    }

    private void validateSlot(Set<Integer> occupied, int slot) {
        if (slot < 0 || slot >= size || !occupied.add(slot)) {
            throw invalid("slot " + slot + " is repeated or outside the inventory");
        }
    }

    private Material material(String path) {
        String name = config.getString(path);
        Material material = name == null ? null : Material.matchMaterial(name);
        if (material == null || !material.isItem() || material.isAir()) {
            throw invalid("invalid item material at " + path);
        }
        return material;
    }

    private IllegalStateException invalid(String message) {
        return new IllegalStateException(file + ": " + message);
    }
}

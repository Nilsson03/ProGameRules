package ru.nilsson03.gamerules.plugin.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class InventoryLayout {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z-]+)}");

    private final String file;
    private final YamlConfiguration config;
    private final int size;
    private final List<Integer> contentSlots;

    InventoryLayout(String file, YamlConfiguration config, String extraButton) {
        this.file = file;
        this.config = config;
        size = config.getInt("size");
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw invalid("size must be a multiple of 9 between 9 and 54");
        }
        contentSlots = Collections.unmodifiableList(new ArrayList<>(config.getIntegerList("content-slots")));
        if (contentSlots.isEmpty()) {
            throw invalid("content-slots must contain at least one slot");
        }
        Set<Integer> occupied = new HashSet<>();
        for (int slot : contentSlots) {
            validateSlot(occupied, slot);
        }
        for (String button : new String[]{"previous", "next", "close", extraButton}) {
            validateSlot(occupied, buttonSlot(button));
            material("buttons." + button + ".material");
        }
        if ("copy".equals(extraButton)) {
            for (String type : new String[]{"enabled", "disabled", "integer", "unknown"}) {
                material("items.rule.materials." + type);
            }
            String cancelWord = config.getString("input.cancel-word");
            if (cancelWord == null || cancelWord.trim().isEmpty()) {
                throw invalid("input.cancel-word must not be empty");
            }
        } else {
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

    public String text(String path) {
        return config.getString(path);
    }

    public String text(String path, Map<String, String> placeholders) {
        return render(config.getString(path), placeholders);
    }

    public ItemStack item(String path, String materialPath, Map<String, String> placeholders) {
        ItemStack item = new ItemStack(material(materialPath));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(text(path + ".name", placeholders));
        List<String> lore = new ArrayList<>();
        for (String line : config.getStringList(path + ".lore")) {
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
        Matcher matcher = PLACEHOLDER.matcher(ChatColor.translateAlternateColorCodes('&', text));
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement(
                    placeholders.getOrDefault(matcher.group(1), matcher.group())));
        }
        return matcher.appendTail(result).toString();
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

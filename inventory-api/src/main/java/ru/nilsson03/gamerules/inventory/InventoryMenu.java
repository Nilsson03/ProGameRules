package ru.nilsson03.gamerules.inventory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public final class InventoryMenu {
    private final MenuConfig layout;
    private final Map<Integer, InventoryButton> buttons;

    private InventoryMenu(MenuConfig layout, Map<Integer, InventoryButton> buttons) {
        this.layout = layout;
        this.buttons = buttons;
    }

    public static InventoryMenu fromConfig(YamlConfiguration config) {
        return fromConfig(config, Collections.emptyMap());
    }

    public static InventoryMenu fromConfig(YamlConfiguration config, Map<String, Consumer<Player>> actions) {
        MenuConfig layout = new MenuConfig(config);
        Map<Integer, InventoryButton> buttons = new LinkedHashMap<>();
        for (ConfigurationSection item : MenuConfig.items(config)) {
            int slot = MenuConfig.slot(item, "slot", -1, layout.size());
            if (buttons.containsKey(slot)) {
                throw MenuConfig.invalid(item, "slot", "duplicates another item slot");
            }
            buttons.put(slot, MenuConfig.button(item, actions.get(item.getName())));
        }
        return new InventoryMenu(layout, buttons);
    }

    public MenuView build(InventoryMenus menus) {
        InventoryMenuBuilder builder = layout.builder(menus);
        buttons.forEach(builder::button);
        return builder.build();
    }

    public void open(InventoryMenus menus, Player player) {
        menus.open(player, build(menus));
    }
}

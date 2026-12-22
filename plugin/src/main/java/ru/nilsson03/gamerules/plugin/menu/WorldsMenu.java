package ru.nilsson03.gamerules.plugin.menu;

import java.util.Map;

import org.bukkit.World;
import org.bukkit.entity.Player;

import lombok.RequiredArgsConstructor;

import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.MenuPage;
import ru.nilsson03.gamerules.inventory.Placeholders;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;

@RequiredArgsConstructor
final class WorldsMenu {
    private final RuleMenus menus;
    private final ConfigManager config;

    void open(Player player, int requestedPage) {
        InventoryLayout layout = config.getWorldsMenu();
        MenuPage<World> page = menus.worldPage(layout, requestedPage, null);
        Map<String, String> fields = Placeholders.of("page", page.getIndex() + 1, "pages", page.getTotal(), "source", "");
        InventoryMenuBuilder menu = menus.menu(layout, "title", fields);

        menus.addWorldButtons(menu, layout, page, fields, menus::openRules);
        layout.addNavigation(menu, page, fields, this::open);
        layout.addButton(menu, "close", fields, Player::closeInventory);
        menu.open(player);
    }
}

package ru.nilsson03.gamerules.plugin.menu;

import java.util.Map;
import java.util.UUID;

import org.bukkit.World;
import org.bukkit.entity.Player;

import lombok.RequiredArgsConstructor;

import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.MenuPage;
import ru.nilsson03.gamerules.inventory.Placeholders;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;

@RequiredArgsConstructor
final class CopyTargetsMenu {
    private final RuleMenus menus;
    private final ConfigManager config;
    private final WorldRulesManager manager;

    void open(Player player, UUID sourceId, int page) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            menus.missingWorld(player);
            return;
        }
        open(player, source, page);
    }

    private void open(Player player, World source, int requestedPage) {
        InventoryLayout layout = config.getWorldsMenu();
        UUID sourceId = source.getUID();
        MenuPage<World> page = menus.worldPage(layout, requestedPage, sourceId);
        Map<String, String> fields = Placeholders.of("page", page.getIndex() + 1, "pages", page.getTotal(),
                "source", source.getName());
        InventoryMenuBuilder menu = menus.menu(layout, "copy-title", fields);

        menus.addWorldButtons(menu, layout, page, fields,
                (viewer, targetId) -> menus.openCopyConfirmation(viewer, sourceId, targetId, page.getIndex()));
        layout.addNavigation(menu, page, fields, (viewer, targetPage) -> open(viewer, source, targetPage));
        layout.addButton(menu, "close", fields, menus::openWorlds);
        layout.addButton(menu, "apply-all", fields,
                viewer -> menus.openApplyAllConfirmation(viewer, sourceId, page.getIndex()));
        menu.open(player);
    }
}

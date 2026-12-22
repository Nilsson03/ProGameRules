package ru.nilsson03.gamerules.plugin.menu;

import java.util.Map;
import java.util.UUID;

import org.bukkit.World;
import org.bukkit.entity.Player;

import lombok.RequiredArgsConstructor;

import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.Placeholders;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;

@RequiredArgsConstructor
final class CopyConfirmationMenu {
    private final RuleMenus menus;
    private final ConfigManager config;
    private final WorldRulesManager manager;

    void open(Player player, UUID sourceId, UUID targetId, int page) {
        World source = manager.getLoadedWorld(sourceId);
        World target = manager.getLoadedWorld(targetId);
        if (source == null || target == null) {
            menus.missingWorld(player);
            return;
        }
        InventoryLayout layout = config.getCopyConfirmationMenu();
        Map<String, String> fields = Placeholders.of("source", source.getName(), "target", target.getName());
        InventoryMenuBuilder menu = menus.menu(layout, "title", fields);
        layout.addButton(menu, "confirm", fields, viewer -> copy(viewer, sourceId, targetId));
        layout.addButton(menu, "cancel", fields, viewer -> menus.openCopyTargets(viewer, sourceId, page));
        menu.open(player);
    }

    private void copy(Player player, UUID sourceId, UUID targetId) {
        World source = manager.getLoadedWorld(sourceId);
        World target = manager.getLoadedWorld(targetId);
        if (source == null || target == null) {
            menus.missingWorld(player);
            return;
        }
        Map<String, String> fields = RuleMenus.copyResultFields(manager.copyRules(source, target).values());
        fields.put("source", source.getName());
        fields.put("target", target.getName());
        player.sendMessage(config.getWorldsMenu().text("messages.copied", fields));
        menus.openWorlds(player);
    }
}

package ru.nilsson03.gamerules.plugin.menu;

import java.util.ArrayList;
import java.util.List;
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
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager.Result;

@RequiredArgsConstructor
final class ApplyAllConfirmationMenu {
    private final RuleMenus menus;
    private final ConfigManager config;
    private final WorldRulesManager manager;

    void open(Player player, UUID sourceId, int page) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            menus.missingWorld(player);
            return;
        }
        InventoryLayout layout = config.getApplyAllConfirmationMenu();
        Map<String, String> fields = Placeholders.of("source", source.getName());
        InventoryMenuBuilder menu = menus.menu(layout, "title", fields);
        layout.addButton(menu, "confirm", fields, viewer -> copy(viewer, sourceId));
        layout.addButton(menu, "cancel", fields, viewer -> menus.openCopyTargets(viewer, sourceId, page));
        menu.open(player);
    }

    private void copy(Player player, UUID sourceId) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            menus.missingWorld(player);
            return;
        }
        Map<String, Map<String, Result>> results = manager.copyRulesToAllWorlds(source);
        List<Result> combined = new ArrayList<>();
        results.values().forEach(world -> combined.addAll(world.values()));
        Map<String, String> fields = RuleMenus.copyResultFields(combined);
        fields.put("source", source.getName());
        fields.put("targets", Integer.toString(results.size()));
        player.sendMessage(config.getWorldsMenu().text("messages.copied-all", fields));
        menus.openWorlds(player);
    }
}

package ru.nilsson03.gamerules.plugin.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import lombok.RequiredArgsConstructor;

import ru.nilsson03.gamerules.api.rule.RuleKeys;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;
import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.MenuPage;
import ru.nilsson03.gamerules.inventory.Placeholders;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager.Result;

@RequiredArgsConstructor
final class WorldRulesMenu {
    private final RuleMenus menus;
    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final WorldRulesManager manager;
    private final ConcurrentMap<UUID, PendingEdit> pendingEdits = new ConcurrentHashMap<>();

    void open(Player player, UUID worldId, int requestedPage) {
        World world = manager.getLoadedWorld(worldId);
        if (world == null) {
            menus.missingWorld(player);
            return;
        }
        InventoryLayout layout = config.getRulesMenu();
        List<Map.Entry<String, RuleValue<?>>> rules = new ArrayList<>(manager.getRules(world).entrySet());
        MenuPage<Map.Entry<String, RuleValue<?>>> page = new MenuPage<>(rules, layout.getContentSlots().size(),
                requestedPage);
        Map<String, String> fields = Placeholders.of("world", world.getName(), "page", page.getIndex() + 1,
                "pages", page.getTotal());
        InventoryMenuBuilder menu = menus.menu(layout, "title", fields);

        for (int index = 0; index < page.getItems().size(); index++) {
            Map.Entry<String, RuleValue<?>> entry = page.getItems().get(index);
            String key = entry.getKey();
            RuleValue<?> value = entry.getValue();
            String type = value.getType().name().toLowerCase(Locale.ROOT);
            String appearance = value.isBoolean() ? (value.asBoolean() ? "enabled" : "disabled") : type;
            String descriptionKey = RuleKeys.toModern(key);
            String description = layout.text("descriptions." + (descriptionKey == null ? key : descriptionKey));
            Map<String, String> itemFields = new HashMap<>(fields);
            itemFields.putAll(Placeholders.of("rule", key, "type", type,
                    "value", value.isBoolean() ? layout.text("values." + appearance) : value.getValue(),
                    "description", description == null ? layout.text("description-fallback") : description,
                    "accepted", layout.text("accepted." + type),
                    "action", layout.text(value.isBoolean() ? "actions.boolean" : "actions.input")));
            menu.button(layout.getContentSlots().get(index),
                    layout.item("items.rule", "items.rule.materials." + appearance, itemFields),
                    viewer -> editRule(viewer, worldId, key, page.getIndex()));
        }

        layout.addNavigation(menu, page, fields, (viewer, target) -> open(viewer, worldId, target));
        layout.addButton(menu, "close", fields, menus::openWorlds);
        layout.addButton(menu, "copy", fields, viewer -> menus.openCopyTargets(viewer, worldId, 0));
        menu.open(player);
    }

    private void editRule(Player player, UUID worldId, String key, int page) {
        World world = manager.getLoadedWorld(worldId);
        if (world == null) {
            menus.missingWorld(player);
            return;
        }
        RuleValue<?> value = manager.getRule(world, key);
        if (value == null || value.isBoolean()) {
            Result result = value == null ? Result.UNAVAILABLE : manager.setRuleFromMenu(world, key, RuleType.BOOLEAN,
                    Boolean.toString(!value.asBoolean()));
            sendResult(player, key, result);
            open(player, worldId, page);
            return;
        }

        InventoryLayout layout = config.getRulesMenu();
        String cancelWord = layout.text("input.cancel-word").trim();
        Map<String, String> fields = Placeholders.of("rule", key, "world", world.getName(), "cancel", cancelWord);
        player.closeInventory();
        pendingEdits.put(player.getUniqueId(), new PendingEdit(worldId, key, value.getType(), page, cancelWord));
        player.sendMessage(layout.text("input.prompt", fields));
        if (value.getType() == RuleType.UNKNOWN) {
            player.sendMessage(layout.text("input.unknown-warning", fields));
        }
        player.sendTitle(layout.text("input.title", fields), layout.text("input.subtitle", fields), 5, 65, 10);
    }

    boolean acceptChat(Player player, String message) {
        UUID playerId = player.getUniqueId();
        PendingEdit edit = pendingEdits.get(playerId);
        if (edit == null) {
            return false;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (pendingEdits.remove(playerId, edit) && player.isOnline()) {
                finishEdit(player, edit, message);
            }
        });
        return true;
    }

    private void finishEdit(Player player, PendingEdit edit, String message) {
        if (!menus.canManage(player)) {
            return;
        }
        World world = manager.getLoadedWorld(edit.worldId);
        if (world == null) {
            menus.missingWorld(player);
            return;
        }
        String trimmed = message.trim();
        if (edit.cancelWord.equalsIgnoreCase(trimmed)) {
            player.sendMessage(config.getRulesMenu().text("input.cancelled", Placeholders.of("rule", edit.key)));
        } else {
            String input = edit.type == RuleType.UNKNOWN ? message : trimmed;
            sendResult(player, edit.key, manager.setRuleFromMenu(world, edit.key, edit.type, input));
        }
        open(player, edit.worldId, edit.page);
    }

    void clearPendingEdit(UUID playerId) {
        pendingEdits.remove(playerId);
    }

    void clearPendingEdits() {
        pendingEdits.clear();
    }

    private void sendResult(Player player, String key, Result result) {
        String path = "messages." + result.name().toLowerCase(Locale.ROOT).replace('_', '-');
        player.sendMessage(config.getRulesMenu().text(path, Placeholders.of("rule", key)));
    }

    private static final class PendingEdit {
        private final UUID worldId;
        private final String key;
        private final RuleType type;
        private final int page;
        private final String cancelWord;

        private PendingEdit(UUID worldId, String key, RuleType type, int page, String cancelWord) {
            this.worldId = worldId;
            this.key = key;
            this.type = type;
            this.page = page;
            this.cancelWord = cancelWord;
        }
    }
}

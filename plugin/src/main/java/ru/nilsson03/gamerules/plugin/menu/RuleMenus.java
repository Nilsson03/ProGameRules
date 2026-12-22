package ru.nilsson03.gamerules.plugin.menu;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import ru.nilsson03.gamerules.api.rule.RuleValue;
import ru.nilsson03.gamerules.inventory.InventoryMenuBuilder;
import ru.nilsson03.gamerules.inventory.InventoryMenus;
import ru.nilsson03.gamerules.inventory.MenuPage;
import ru.nilsson03.gamerules.inventory.Placeholders;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager.Result;

public final class RuleMenus {
    private final ConfigManager config;
    private final InventoryMenus inventories;
    private final WorldRulesManager manager;
    private final WorldsMenu worlds;
    private final WorldRulesMenu rules;
    private final CopyTargetsMenu copyTargets;
    private final CopyConfirmationMenu copyConfirmation;
    private final ApplyAllConfirmationMenu applyAllConfirmation;

    public RuleMenus(JavaPlugin plugin, ConfigManager config, WorldRulesManager manager, InventoryMenus inventories) {
        this.config = config;
        this.inventories = inventories;
        this.manager = manager;

        worlds = new WorldsMenu(this, config);
        rules = new WorldRulesMenu(this, plugin, config, manager);
        copyTargets = new CopyTargetsMenu(this, config, manager);
        copyConfirmation = new CopyConfirmationMenu(this, config, manager);
        applyAllConfirmation = new ApplyAllConfirmationMenu(this, config, manager);
    }

    public void openWorlds(Player player) {
        if (canManage(player)) {
            clearPendingEdit(player.getUniqueId());
            worlds.open(player, 0);
        }
    }

    void openRules(Player player, UUID worldId) {
        rules.open(player, worldId, 0);
    }

    void openCopyTargets(Player player, UUID sourceId, int page) {
        copyTargets.open(player, sourceId, page);
    }

    void openCopyConfirmation(Player player, UUID sourceId, UUID targetId, int page) {
        copyConfirmation.open(player, sourceId, targetId, page);
    }

    void openApplyAllConfirmation(Player player, UUID sourceId, int page) {
        applyAllConfirmation.open(player, sourceId, page);
    }

    boolean acceptChat(Player player, String message) {
        return rules.acceptChat(player, message);
    }

    public void clearPendingEdit(UUID playerId) {
        rules.clearPendingEdit(playerId);
    }

    public void closeAll() {
        rules.clearPendingEdits();
        inventories.closeAll();
    }

    boolean canManage(Player player) {
        if (player.hasPermission("progamerules.manage")) {
            return true;
        }
        player.sendMessage(config.getWorldsMenu().text("messages.no-permission", Collections.emptyMap()));
        return false;
    }

    void missingWorld(Player player) {
        player.sendMessage(config.getWorldsMenu().text("messages.unloaded", Collections.emptyMap()));
        openWorlds(player);
    }

    InventoryMenuBuilder menu(InventoryLayout layout, String title, Map<String, String> fields) {
        return inventories.builder().rows(layout.getSize() / 9).title(layout.text(title, fields))
                .canInteract(this::canManage);
    }

    MenuPage<World> worldPage(InventoryLayout layout, int requestedPage, UUID excludedWorld) {
        List<World> loadedWorlds = new ArrayList<>(manager.getLoadedWorlds());
        if (excludedWorld != null) {
            loadedWorlds.removeIf(world -> world.getUID().equals(excludedWorld));
        }
        loadedWorlds.sort(Comparator.comparing(World::getName, String.CASE_INSENSITIVE_ORDER));
        return new MenuPage<>(loadedWorlds, layout.getContentSlots().size(), requestedPage);
    }

    void addWorldButtons(InventoryMenuBuilder menu, InventoryLayout layout, MenuPage<World> page,
                         Map<String, String> fields, BiConsumer<Player, UUID> selectWorld) {
        for (int index = 0; index < page.getItems().size(); index++) {
            World world = page.getItems().get(index);
            Map<String, String> itemFields = new HashMap<>(fields);
            itemFields.putAll(worldFields(world));
            menu.button(layout.getContentSlots().get(index),
                    layout.item("items.world", "items.world.material", itemFields),
                    viewer -> selectWorld.accept(viewer, world.getUID()));
        }
    }

    private Map<String, String> worldFields(World world) {
        Collection<RuleValue<?>> rules = manager.getRules(world).values();
        int enabled = 0;
        int disabled = 0;
        int integers = 0;
        for (RuleValue<?> rule : rules) {
            if (rule.isBoolean()) {
                if (rule.asBoolean()) {
                    enabled++;
                } else {
                    disabled++;
                }
            } else if (rule.isInteger()) {
                integers++;
            }
        }
        return Placeholders.of("world", world.getName(), "total", rules.size(), "enabled", enabled, "disabled", disabled,
                "integer", integers, "unknown", rules.size() - enabled - disabled - integers);
    }

    static Map<String, String> copyResultFields(Collection<Result> results) {
        return Placeholders.of("updated", Collections.frequency(results, Result.UPDATED),
                "skipped", Collections.frequency(results, Result.UNAVAILABLE),
                "rejected", Collections.frequency(results, Result.REJECTED));
    }
}

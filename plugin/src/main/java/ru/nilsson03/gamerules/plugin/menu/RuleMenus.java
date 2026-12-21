package ru.nilsson03.gamerules.plugin.menu;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import ru.nilsson03.gamerules.api.rule.RuleKeys;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.config.InventoryLayout;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager.Result;

public final class RuleMenus {
    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final WorldRulesManager manager;
    private final Map<UUID, MenuView> openMenus = new HashMap<>();
    private final ConcurrentMap<UUID, PendingEdit> pendingEdits = new ConcurrentHashMap<>();

    public RuleMenus(JavaPlugin plugin, ConfigManager config, WorldRulesManager manager) {
        this.plugin = plugin;
        this.config = config;
        this.manager = manager;
    }

    public void openWorlds(Player player) {
        if (canManage(player)) {
            pendingEdits.remove(player.getUniqueId());
            openWorlds(player, null, 0);
        }
    }

    private void openWorlds(Player player, World source, int requestedPage) {
        InventoryLayout layout = config.getWorldsMenu();
        List<World> worlds = new ArrayList<>(manager.getLoadedWorlds());
        if (source != null) {
            worlds.removeIf(world -> world.getUID().equals(source.getUID()));
        }
        worlds.sort(Comparator.comparing(World::getName, String.CASE_INSENSITIVE_ORDER));
        Page<World> page = new Page<>(worlds, layout.getContentSlots().size(), requestedPage);
        Map<String, String> fields = fields("page", page.index + 1, "pages", page.total,
                "source", source == null ? "" : source.getName());
        MenuView menu = view(layout, source == null ? "title" : "copy-title", fields);

        for (int index = 0; index < page.items.size(); index++) {
            World world = page.items.get(index);
            Map<String, String> itemFields = new HashMap<>(fields);
            itemFields.putAll(worldFields(world));
            menu.put(layout.getContentSlots().get(index), layout.item("items.world", "items.world.material", itemFields),
                    source == null ? viewer -> openRules(viewer, world.getUID(), 0)
                            : viewer -> copyToWorld(viewer, source.getUID(), world.getUID()));
        }

        addNavigation(menu, layout, page, fields, target -> openWorlds(player, source, target));
        button(menu, layout, "close", fields, source == null ? Player::closeInventory : this::openWorlds);
        if (source != null) {
            button(menu, layout, "apply-all", fields, viewer -> openApplyAllConfirmation(viewer, source.getUID(),
                    page.index));
        }
        show(player, menu);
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
        return fields("world", world.getName(), "total", rules.size(), "enabled", enabled, "disabled", disabled,
                "integer", integers, "unknown", rules.size() - enabled - disabled - integers);
    }

    private void openRules(Player player, UUID worldId, int requestedPage) {
        World world = manager.getLoadedWorld(worldId);
        if (world == null) {
            missingWorld(player);
            return;
        }
        InventoryLayout layout = config.getRulesMenu();
        List<Map.Entry<String, RuleValue<?>>> rules = new ArrayList<>(manager.getRules(world).entrySet());
        Page<Map.Entry<String, RuleValue<?>>> page = new Page<>(rules, layout.getContentSlots().size(), requestedPage);
        Map<String, String> fields = fields("world", world.getName(), "page", page.index + 1, "pages", page.total);
        MenuView menu = view(layout, "title", fields);

        for (int index = 0; index < page.items.size(); index++) {
            Map.Entry<String, RuleValue<?>> entry = page.items.get(index);
            String key = entry.getKey();
            RuleValue<?> value = entry.getValue();
            String type = value.getType().name().toLowerCase(Locale.ROOT);
            String appearance = value.isBoolean() ? (value.asBoolean() ? "enabled" : "disabled") : type;
            String descriptionKey = RuleKeys.toModern(key);
            String description = layout.text("descriptions." + (descriptionKey == null ? key : descriptionKey));
            Map<String, String> itemFields = new HashMap<>(fields);
            itemFields.putAll(fields("rule", key, "type", type,
                    "value", value.isBoolean() ? layout.text("values." + appearance) : value.getValue(),
                    "description", description == null ? layout.text("description-fallback") : description,
                    "accepted", layout.text("accepted." + type),
                    "action", layout.text(value.isBoolean() ? "actions.boolean" : "actions.input")));
            menu.put(layout.getContentSlots().get(index),
                    layout.item("items.rule", "items.rule.materials." + appearance, itemFields),
                    viewer -> editRule(viewer, worldId, key, page.index));
        }

        addNavigation(menu, layout, page, fields, target -> openRules(player, worldId, target));
        button(menu, layout, "close", fields, this::openWorlds);
        button(menu, layout, "copy", fields, viewer -> openCopyTargets(viewer, worldId, 0));
        show(player, menu);
    }

    private void openCopyTargets(Player player, UUID sourceId, int page) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            missingWorld(player);
            return;
        }
        openWorlds(player, source, page);
    }

    private void openApplyAllConfirmation(Player player, UUID sourceId, int page) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            missingWorld(player);
            return;
        }
        InventoryLayout layout = config.getApplyAllConfirmationMenu();
        Map<String, String> fields = fields("source", source.getName());
        MenuView menu = view(layout, "title", fields);
        button(menu, layout, "confirm", fields, viewer -> copyToAll(viewer, sourceId));
        button(menu, layout, "cancel", fields, viewer -> openCopyTargets(viewer, sourceId, page));
        show(player, menu);
    }

    private void editRule(Player player, UUID worldId, String key, int page) {
        World world = manager.getLoadedWorld(worldId);
        if (world == null) {
            missingWorld(player);
            return;
        }
        RuleValue<?> value = manager.getRule(world, key);
        if (value == null || value.isBoolean()) {
            Result result = value == null ? Result.UNAVAILABLE : manager.setRuleFromMenu(world, key, RuleType.BOOLEAN,
                    Boolean.toString(!value.asBoolean()));
            sendResult(player, key, result);
            openRules(player, worldId, page);
            return;
        }

        InventoryLayout layout = config.getRulesMenu();
        String cancelWord = layout.text("input.cancel-word").trim();
        Map<String, String> fields = fields("rule", key, "world", world.getName(), "cancel", cancelWord);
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
        if (!canManage(player)) {
            return;
        }
        World world = manager.getLoadedWorld(edit.worldId);
        if (world == null) {
            missingWorld(player);
            return;
        }
        String trimmed = message.trim();
        if (edit.cancelWord.equalsIgnoreCase(trimmed)) {
            player.sendMessage(config.getRulesMenu().text("input.cancelled", fields("rule", edit.key)));
        } else {
            String input = edit.type == RuleType.UNKNOWN ? message : trimmed;
            sendResult(player, edit.key, manager.setRuleFromMenu(world, edit.key, edit.type, input));
        }
        openRules(player, edit.worldId, edit.page);
    }

    private void copyToWorld(Player player, UUID sourceId, UUID targetId) {
        World source = manager.getLoadedWorld(sourceId);
        World target = manager.getLoadedWorld(targetId);
        if (source == null || target == null) {
            missingWorld(player);
            return;
        }
        Map<String, String> fields = copyResults(manager.copyRules(source, target).values());
        fields.put("source", source.getName());
        fields.put("target", target.getName());
        player.sendMessage(config.getWorldsMenu().text("messages.copied", fields));
        openWorlds(player);
    }

    private void copyToAll(Player player, UUID sourceId) {
        World source = manager.getLoadedWorld(sourceId);
        if (source == null) {
            missingWorld(player);
            return;
        }
        Map<String, Map<String, Result>> results = manager.copyRulesToAllWorlds(source);
        List<Result> combined = new ArrayList<>();
        results.values().forEach(world -> combined.addAll(world.values()));
        Map<String, String> fields = copyResults(combined);
        fields.put("source", source.getName());
        fields.put("targets", Integer.toString(results.size()));
        player.sendMessage(config.getWorldsMenu().text("messages.copied-all", fields));
        openWorlds(player);
    }

    private static Map<String, String> copyResults(Collection<Result> results) {
        return fields("updated", Collections.frequency(results, Result.UPDATED),
                "skipped", Collections.frequency(results, Result.UNAVAILABLE),
                "rejected", Collections.frequency(results, Result.REJECTED));
    }

    void click(Player player, MenuView menu, int slot) {
        Consumer<Player> action = menu.getAction(slot);
        if (action != null) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (openMenus.get(player.getUniqueId()) == menu && player.isOnline() && canManage(player)) {
                    action.accept(player);
                }
            });
        }
    }

    void close(Player player, MenuView menu) {
        openMenus.remove(player.getUniqueId(), menu);
    }

    void quit(Player player) {
        openMenus.remove(player.getUniqueId());
        pendingEdits.remove(player.getUniqueId());
    }

    public void closeAll() {
        pendingEdits.clear();
        for (UUID playerId : new ArrayList<>(openMenus.keySet())) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                player.closeInventory();
            }
        }
        openMenus.clear();
    }

    private boolean canManage(Player player) {
        if (player.hasPermission("progamerules.manage")) {
            return true;
        }
        player.sendMessage(config.getWorldsMenu().text("messages.no-permission", Collections.emptyMap()));
        return false;
    }

    private void missingWorld(Player player) {
        player.sendMessage(config.getWorldsMenu().text("messages.unloaded", Collections.emptyMap()));
        openWorlds(player);
    }

    private void sendResult(Player player, String key, Result result) {
        String path = "messages." + result.name().toLowerCase(Locale.ROOT).replace('_', '-');
        player.sendMessage(config.getRulesMenu().text(path, fields("rule", key)));
    }

    private MenuView view(InventoryLayout layout, String title, Map<String, String> fields) {
        return new MenuView(plugin.getServer(), layout.getSize(), layout.text(title, fields));
    }

    private void show(Player player, MenuView menu) {
        if (player.openInventory(menu.getInventory()) != null) {
            openMenus.put(player.getUniqueId(), menu);
        }
    }

    private static void button(MenuView menu, InventoryLayout layout, String name, Map<String, String> fields,
                               Consumer<Player> action) {
        String path = "buttons." + name;
        menu.put(layout.buttonSlot(name), layout.item(path, path + ".material", fields), action);
    }

    private static void addNavigation(MenuView menu, InventoryLayout layout, Page<?> page, Map<String, String> fields,
                                      IntConsumer openPage) {
        if (page.index > 0) {
            button(menu, layout, "previous", fields, player -> openPage.accept(page.index - 1));
        }
        if (page.index + 1 < page.total) {
            button(menu, layout, "next", fields, player -> openPage.accept(page.index + 1));
        }
    }

    private static Map<String, String> fields(Object... pairs) {
        Map<String, String> fields = new HashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            fields.put((String) pairs[index], String.valueOf(pairs[index + 1]));
        }
        return fields;
    }

    private static final class Page<T> {
        private final int index;
        private final int total;
        private final List<T> items;

        private Page(List<T> entries, int capacity, int requestedPage) {
            total = Math.max(1, (entries.size() + capacity - 1) / capacity);
            index = Math.max(0, Math.min(requestedPage, total - 1));
            int start = index * capacity;
            items = entries.subList(start, Math.min(start + capacity, entries.size()));
        }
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

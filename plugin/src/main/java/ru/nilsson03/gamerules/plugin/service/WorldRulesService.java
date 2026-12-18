package ru.nilsson03.gamerules.plugin.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import ru.nilsson03.gamerules.api.rule.RuleValue;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager.Result;

public final class WorldRulesService {
    private final WorldRulesManager manager;
    private final ConfigManager config;
    private final Map<UUID, UUID> selectedWorlds = new HashMap<>();

    public WorldRulesService(WorldRulesManager manager, ConfigManager config) {
        this.manager = manager;
        this.config = config;
    }

    public void listWorlds(CommandSender sender) {
        String worlds = manager.getLoadedWorlds().stream().map(World::getName)
                .sorted().collect(Collectors.joining(", "));
        send(sender, worlds.isEmpty() ? "world.none" : "world.list", worlds);
    }

    public void setRuleInAllWorlds(CommandSender sender, String key, String value) {
        sendBatch(sender, "rule.set-all", manager.setRuleInAllWorlds(key, value), key);
    }

    public void selectWorld(Player player, String name) {
        World world = findWorld(player, name);
        if (world != null) {
            selectedWorlds.put(player.getUniqueId(), world.getUID());
            send(player, "world.selected", world.getName());
        }
    }

    public World getSelectedWorld(Player player) {
        World world = findSelectedWorld(player);
        if (world == null) {
            send(player, "world.unloaded");
        }
        return world;
    }

    public World findSelectedWorld(Player player) {
        UUID worldId = selectedWorlds.get(player.getUniqueId());
        return worldId == null ? player.getWorld() : manager.getLoadedWorld(worldId);
    }

    public void listRules(CommandSender sender, World world) {
        send(sender, "rule.list", world.getName());
        manager.getRules(world).forEach((key, value) -> send(sender, "rule.entry", key, value.getValue()));
    }

    public void showRule(CommandSender sender, World world, String key) {
        RuleValue<?> value = manager.getRule(world, key);
        if (value == null) {
            sendResult(sender, world, key, Result.UNAVAILABLE);
        } else {
            send(sender, "rule.value", key, world.getName(), value.getValue());
        }
    }

    public void setRule(CommandSender sender, World world, String key, String value) {
        sendResult(sender, world, key, manager.setRule(world, key, value));
    }

    public void resetRule(CommandSender sender, World world, String key) {
        sendResult(sender, world, key, manager.resetRule(world, key));
    }

    public void copyRules(CommandSender sender, World source, String targetName) {
        World target = findWorld(sender, targetName);
        if (target == null) {
            return;
        }
        if (source.getUID().equals(target.getUID())) {
            send(sender, "world.same");
            return;
        }
        sendBatch(sender, "rule.copy", manager.copyRules(source, target), source.getName(), target.getName());
    }

    public void clearSelection(UUID playerId) {
        selectedWorlds.remove(playerId);
    }

    public World findWorld(CommandSender sender, String name) {
        World world = manager.getLoadedWorld(name);
        if (world == null) {
            send(sender, "world.not-found", name);
        }
        return world;
    }

    private void sendResult(CommandSender sender, World world, String key, Result result) {
        switch (result) {
            case UPDATED:
                send(sender, "rule.changed", key, world.getName());
                break;
            case UNAVAILABLE:
                send(sender, "rule.unavailable", key, world.getName());
                break;
            case INVALID_VALUE:
                send(sender, "rule.invalid-value", key);
                break;
            case REJECTED:
                send(sender, "rule.rejected", key, world.getName());
                break;
        }
    }

    private void sendBatch(CommandSender sender, String key, Map<String, Result> results, Object... context) {
        send(sender, key, context);
        send(sender, "rule.batch-result", Collections.frequency(results.values(), Result.UPDATED),
                Collections.frequency(results.values(), Result.UNAVAILABLE),
                Collections.frequency(results.values(), Result.INVALID_VALUE),
                Collections.frequency(results.values(), Result.REJECTED));
    }

    private void send(CommandSender sender, String key, Object... arguments) {
        String message = config.getMessage(key);
        for (int index = 0; index < arguments.length; index++) {
            message = message.replace("{" + index + "}", String.valueOf(arguments[index]));
        }
        sender.sendMessage(message);
    }
}

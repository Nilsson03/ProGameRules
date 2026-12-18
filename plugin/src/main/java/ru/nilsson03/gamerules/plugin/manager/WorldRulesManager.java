package ru.nilsson03.gamerules.plugin.manager;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.World;

import ru.nilsson03.gamerules.api.GameRulesAdapter;
import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;

public final class WorldRulesManager {
    public enum Result {
        UPDATED, UNAVAILABLE, INVALID_VALUE, REJECTED
    }

    private final Server server;
    private final GameRulesAdapter adapter;

    public WorldRulesManager(Server server, GameRulesAdapter adapter) {
        this.server = server;
        this.adapter = adapter;
    }

    public List<World> getLoadedWorlds() {
        return server.getWorlds();
    }

    public World getLoadedWorld(String name) {
        return server.getWorld(name);
    }

    public World getLoadedWorld(UUID id) {
        return server.getWorld(id);
    }

    public Map<String, RuleValue<?>> getRules(World world) {
        Map<String, RuleValue<?>> rules = new TreeMap<>();
        for (String key : getRuleKeys(world)) {
            RuleValue<?> value = getRule(world, key);
            if (value != null) {
                rules.put(key, value);
            }
        }
        return rules;
    }

    public Set<String> getRuleKeys(World world) {
        return adapter.getRuleKeys(world.getUID());
    }

    public RuleValue<?> getRule(World world, String key) {
        return adapter.getValueByKey(world.getUID(), key);
    }

    public Result setRule(World world, String key, String input) {
        RuleValue<?> current = getRule(world, key);
        if (current == null) {
            return Result.UNAVAILABLE;
        }
        RuleValue<?> value = parseValue(current, input);
        return value == null ? Result.INVALID_VALUE : write(world, key, value);
    }

    public Result setRuleFromMenu(World world, String key, RuleType expectedType, String input) {
        RuleValue<?> current = getRule(world, key);
        if (current == null || current.getType() != expectedType) {
            return Result.UNAVAILABLE;
        }
        RuleValue<?> value = expectedType == RuleType.UNKNOWN
                ? RuleValue.of(RuleType.UNKNOWN, input) : parseValue(current, input);
        return value == null ? Result.INVALID_VALUE : write(world, key, value);
    }

    public Map<String, Result> setRuleInAllWorlds(String key, String input) {
        Map<String, Result> results = new LinkedHashMap<>();
        for (World world : getLoadedWorlds()) {
            results.put(world.getName(), setRule(world, key, input));
        }
        return results;
    }

    public Result resetRule(World world, String key) {
        RuleValue<?> current = getRule(world, key);
        if (current == null) {
            return Result.UNAVAILABLE;
        }
        RuleValue<?> defaultValue = adapter.getDefaultValue(world.getUID(), definition(key, current));
        return defaultValue == null ? Result.UNAVAILABLE : write(world, key, defaultValue);
    }

    public Map<String, Result> copyRules(World source, World target) {
        if (source.getUID().equals(target.getUID())) {
            return Collections.emptyMap();
        }
        return copyRules(getRules(source), target);
    }

    public Map<String, Map<String, Result>> copyRulesToAllWorlds(World source) {
        Map<String, RuleValue<?>> snapshot = getRules(source);
        Map<String, Map<String, Result>> results = new LinkedHashMap<>();
        for (World target : getLoadedWorlds()) {
            if (!source.getUID().equals(target.getUID())) {
                results.put(target.getName(), copyRules(snapshot, target));
            }
        }
        return results;
    }

    private Map<String, Result> copyRules(Map<String, RuleValue<?>> snapshot, World target) {
        Map<String, Result> results = new LinkedHashMap<>();
        snapshot.forEach((key, value) -> {
            RuleValue<?> current = getRule(target, key);
            Result result = current != null && current.getType() == value.getType()
                    ? write(target, key, value)
                    : Result.UNAVAILABLE;
            results.put(key, result);
        });
        return results;
    }

    private <T> Result write(World world, String key, RuleValue<T> value) {
        try {
            return adapter.setValue(world.getUID(), definition(key, value), value)
                    ? Result.UPDATED : Result.REJECTED;
        } catch (IllegalArgumentException exception) {
            return Result.REJECTED;
        }
    }

    private RuleValue<?> parseValue(RuleValue<?> current, String input) {
        if (current.isBoolean()) {
            if ("true".equalsIgnoreCase(input) || "false".equalsIgnoreCase(input)) {
                return RuleValue.ofBoolean(Boolean.parseBoolean(input));
            }
            return null;
        }
        if (!current.isInteger()) {
            return null;
        }
        try {
            return RuleValue.ofInteger(Integer.parseInt(input));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private <T> RuleDefinition<T> definition(String key, RuleValue<T> value) {
        return new RuleDefinition<>(key, value.getType(), null, Collections.emptyList(), null, null, null);
    }
}

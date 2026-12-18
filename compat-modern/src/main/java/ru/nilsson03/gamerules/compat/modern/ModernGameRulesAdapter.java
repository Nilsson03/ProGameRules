package ru.nilsson03.gamerules.compat.modern;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;

import ru.nilsson03.gamerules.api.GameRulesAdapter;
import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;

public final class ModernGameRulesAdapter implements GameRulesAdapter {
    @Override
    public Set<String> getRuleKeys(UUID worldId) {
        World world = getWorld(worldId);
        Set<String> keys = new LinkedHashSet<>();
        for (GameRule<?> rule : Registry.GAME_RULE) {
            if (world.getGameRuleValue(rule) != null) {
                keys.add(rule.getKeyOrThrow().toString());
            }
        }
        return keys;
    }

    @Override
    public RuleValue<?> getValueByKey(UUID worldId, String key) {
        World world = getWorld(worldId);
        GameRule<?> gameRule = findRule(key);
        return gameRule == null ? null : wrap(getRuleType(gameRule), world.getGameRuleValue(gameRule));
    }

    @Override
    public <T> RuleValue<T> getValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null ? null : wrap(rule.getValueType(), world.getGameRuleValue(gameRule));
    }

    @Override
    public <T> RuleValue<T> getDefaultValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null ? null : wrap(rule.getValueType(), world.getGameRuleDefault(gameRule));
    }

    @Override
    public <T> boolean setValue(UUID worldId, RuleDefinition<T> rule, RuleValue<T> value) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        if (gameRule == null) {
            return false;
        }
        if (rule.getValueType() != value.getType() || !gameRule.getType().isInstance(value.getValue())) {
            throw new IllegalArgumentException("Invalid value type for game rule " + rule.getUniqueKey());
        }
        return world.setGameRule(gameRule, value.getValue());
    }

    private static World getWorld(UUID worldId) {
        World world = Bukkit.getWorld(worldId);
        if (world == null) {
            throw new IllegalArgumentException("World is not loaded: " + worldId);
        }
        return world;
    }

    @SuppressWarnings("unchecked")
    private static <T> GameRule<T> findRule(RuleDefinition<T> rule) {
        GameRule<?> gameRule = findRule(rule.getUniqueKey());
        if (gameRule == null) {
            return null;
        }
        if (getRuleType(gameRule) != rule.getValueType()) {
            throw new IllegalArgumentException("Invalid definition type for game rule " + rule.getUniqueKey());
        }
        return (GameRule<T>) gameRule;
    }

    private static GameRule<?> findRule(String name) {
        NamespacedKey key = NamespacedKey.fromString(name);
        if (key == null && name.matches("[a-z][a-zA-Z0-9]*")) {
            String snakeCase = name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
            key = NamespacedKey.minecraft(snakeCase);
        }
        return key == null ? null : Registry.GAME_RULE.get(key);
    }

    private static RuleType getRuleType(GameRule<?> rule) {
        return rule.getType() == Boolean.class ? RuleType.BOOLEAN : RuleType.INTEGER;
    }

    private static <T> RuleValue<T> wrap(RuleType type, T value) {
        return value == null ? null : new RuleValue<>(type, value);
    }
}

package ru.nilsson03.gamerules.compat.modern;

import java.util.LinkedHashSet;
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
    public <T> RuleValue<T> getValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null ? null : wrap(rule, world.getGameRuleValue(gameRule));
    }

    @Override
    public <T> RuleValue<T> getDefaultValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null ? null : wrap(rule, world.getGameRuleDefault(gameRule));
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
        NamespacedKey key = NamespacedKey.fromString(rule.getUniqueKey());
        GameRule<?> gameRule = key == null ? null : Registry.GAME_RULE.get(key);
        if (gameRule == null) {
            return null;
        }
        RuleType actualType = gameRule.getType() == Boolean.class ? RuleType.BOOLEAN : RuleType.INTEGER;
        if (actualType != rule.getValueType()) {
            throw new IllegalArgumentException("Invalid definition type for game rule " + rule.getUniqueKey());
        }
        return (GameRule<T>) gameRule;
    }

    private static <T> RuleValue<T> wrap(RuleDefinition<T> rule, T value) {
        return value == null ? null : new RuleValue<>(rule.getValueType(), value);
    }
}

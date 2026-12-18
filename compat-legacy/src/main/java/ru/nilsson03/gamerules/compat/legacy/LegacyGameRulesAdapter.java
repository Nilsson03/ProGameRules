package ru.nilsson03.gamerules.compat.legacy;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;

import ru.nilsson03.gamerules.api.GameRulesAdapter;
import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleKeys;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;

public final class LegacyGameRulesAdapter implements GameRulesAdapter {
    @Override
    public Set<String> getRuleKeys(UUID worldId) {
        return new LinkedHashSet<>(Arrays.asList(getWorld(worldId).getGameRules()));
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

    private static GameRule<?> findRule(String key) {
        GameRule<?> rule = GameRule.getByName(key);
        if (rule != null) {
            return rule;
        }
        String legacy = RuleKeys.toLegacy(key);
        return legacy == null ? null : GameRule.getByName(legacy);
    }

    private static RuleType getRuleType(GameRule<?> rule) {
        return RuleType.fromClass(rule.getType());
    }

    private static <T> RuleValue<T> wrap(RuleType type, T value) {
        return value == null ? null : RuleValue.of(type, value);
    }
}

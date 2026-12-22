package ru.nilsson03.gamerules.compat.modern;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;

import ru.nilsson03.gamerules.api.GameRulesAdapter;
import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleKeys;
import ru.nilsson03.gamerules.api.rule.RuleType;
import ru.nilsson03.gamerules.api.rule.RuleValue;

public final class ModernGameRulesAdapter implements GameRulesAdapter {

    private static final Method GET_RULE_TYPE = resolveRuleTypeMethod();

    @Override
    public Set<String> getRuleKeys(UUID worldId) {
        World world = getWorld(worldId);
        Set<String> keys = new LinkedHashSet<>();
        for (GameRule<?> rule : Registry.GAME_RULE) {
            if (readWorldValue(world, rule) != null) {
                keys.add(((Keyed) rule).getKey().toString());
            }
        }
        return keys;
    }

    @Override
    public RuleValue<?> getValueByKey(UUID worldId, String key) {
        World world = getWorld(worldId);
        GameRule<?> gameRule = findRule(key);
        if (gameRule == null) {
            return null;
        }
        Object value = readWorldValue(world, gameRule);
        return value == null ? null : RuleValue.of(getRuleType(gameRule), value);
    }

    @Override
    public <T> RuleValue<T> getValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null ? null : wrap(rule.getValueType(), readWorldValue(world, gameRule));
    }

    @Override
    public <T> RuleValue<T> getDefaultValue(UUID worldId, RuleDefinition<T> rule) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        return gameRule == null || readWorldValue(world, gameRule) == null
                ? null
                : wrap(rule.getValueType(), world.getGameRuleDefault(gameRule));
    }

    @Override
    public <T> boolean setValue(UUID worldId, RuleDefinition<T> rule, RuleValue<T> value) {
        World world = getWorld(worldId);
        GameRule<T> gameRule = findRule(rule);
        if (gameRule == null || readWorldValue(world, gameRule) == null) {
            return false;
        }
        if (rule.getValueType() != value.getType() || !getValueClass(gameRule).isInstance(value.getValue())) {
            throw new IllegalArgumentException("Invalid value type for game rule " + rule.getUniqueKey());
        }
        return world.setGameRule(gameRule, value.getValue());
    }

    private static <T> T readWorldValue(World world, GameRule<T> rule) {
        try {
            return world.getGameRuleValue(rule);
        } catch (IllegalArgumentException exception) {
            return null;
        }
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
        GameRule<?> rule = key == null ? null : Registry.GAME_RULE.get(key);
        if (rule != null) {
            return rule;
        }
        String modern = RuleKeys.toModern(name);
        return modern == null ? null : Registry.GAME_RULE.get(NamespacedKey.minecraft(modern));
    }

    private static RuleType getRuleType(GameRule<?> rule) {
        return RuleType.fromClass(getValueClass(rule));
    }

    private static Method resolveRuleTypeMethod() {
        try {
            return GameRule.class.getMethod("getType");
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException("The server API does not expose GameRule.getType()", exception);
        }
    }

    private static Class<?> getValueClass(GameRule<?> rule) {
        try {
            return (Class<?>) GET_RULE_TYPE.invoke(rule);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not read the game rule value type", exception);
        }
    }

    private static <T> RuleValue<T> wrap(RuleType type, T value) {
        return value == null ? null : RuleValue.of(type, value);
    }
}

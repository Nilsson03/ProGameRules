package ru.nilsson03.gamerules.api;

import java.util.Set;
import java.util.UUID;

import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleValue;


public interface GameRulesAdapter {
    /** Возвращает ключи правил, доступных в указанном мире. */
    Set<String> getRuleKeys(UUID worldId);

    /** Возвращает текущее значение или null, если правило недоступно. */
    <T> RuleValue<T> getValue(UUID worldId, RuleDefinition<T> rule);

    /** Возвращает значение по умолчанию или null, если правило недоступно. */
    <T> RuleValue<T> getDefaultValue(UUID worldId, RuleDefinition<T> rule);

    /** Возвращает true, если сервер принял новое значение правила. */
    <T> boolean setValue(UUID worldId, RuleDefinition<T> rule, RuleValue<T> value);
}

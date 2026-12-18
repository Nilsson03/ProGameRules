package ru.nilsson03.gamerules.api.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import ru.nilsson03.gamerules.api.rule.RuleDefinition;
import ru.nilsson03.gamerules.api.rule.RuleValue;

/**
 * Хранит значения правил в памяти по их уникальным ключам.
 * Предназначено для использования из одного потока.
 * Значения в мире Minecraft обновляет вызывающий код.
 */
public final class RuleStorage {
    private final Map<RuleDefinition<?>, RuleValue<?>> rules = new HashMap<>();

    /**
     * Ищет значение по уникальному ключу правила.
     *
     * @param <T> тип значения правила в Java
     * @param rule определение правила с ключом и ожидаемым типом значения
     * @return сохранённое значение или {@code null}, если значение для ключа отсутствует
     * @throws NullPointerException если правило или его ключ равны {@code null}
     * @throws IllegalArgumentException если тип сохранённого значения отличается от типа правила
     */
    @SuppressWarnings("unchecked")
    public <T> RuleValue<T> get(RuleDefinition<T> rule) {
        Objects.requireNonNull(rule.getUniqueKey(), "Rule key can't be null");
        RuleValue<?> value = rules.get(rule);
        if (value != null) {
            checkType(rule, value);
        }
        return (RuleValue<T>) value;
    }

    /**
     * Сохраняет значение или заменяет предыдущее значение по тому же ключу.
     * Тип нового значения и тип предыдущего, если оно есть, должны совпадать с типом правила.
     *
     * @param <T> тип значения правила в Java
     * @param rule определение правила с ключом и ожидаемым типом значения
     * @param value значение для сохранения
     * @throws NullPointerException если правило, его ключ или значение равны {@code null}
     * @throws IllegalArgumentException если тип нового или предыдущего значения отличается от типа правила
     */
    public <T> void set(RuleDefinition<T> rule, RuleValue<T> value) {
        Objects.requireNonNull(rule.getUniqueKey(), "Rule key can't be null");
        Objects.requireNonNull(value, "Rule value can't be null");
        checkType(rule, value);
        rules.compute(rule, (key, previousValue) -> {
            if (previousValue != null) {
                checkType(rule, previousValue);
            }
            return value;
        });
    }

    /**
     * Проверяет, совпадает ли тип значения с типом правила.
     *
     * @throws IllegalArgumentException если типы различаются
     */
    private void checkType(RuleDefinition<?> rule, RuleValue<?> value) {
        if (rule.getValueType() != value.getType()) {
            throw new IllegalArgumentException("Rule " + rule.getUniqueKey() + " expects "
                    + rule.getValueType() + ", got " + value.getType());
        }
    }
}

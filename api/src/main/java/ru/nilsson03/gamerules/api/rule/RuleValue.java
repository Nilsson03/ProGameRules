package ru.nilsson03.gamerules.api.rule;

import java.util.Objects;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class RuleValue<T> {
    private final RuleType type;
    private final T value;

    public static RuleValue<Boolean> ofBoolean(boolean value) {
        return new RuleValue<>(RuleType.BOOLEAN, value);
    }

    public static RuleValue<Integer> ofInteger(int value) {
        return new RuleValue<>(RuleType.INTEGER, value);
    }

    public static <T> RuleValue<T> of(RuleType type, T value) {
        Objects.requireNonNull(type, "Rule type can't be null");
        Objects.requireNonNull(value, "Rule value can't be null");
        if (type != RuleType.UNKNOWN && type != RuleType.fromClass(value.getClass())) {
            throw new IllegalArgumentException("Invalid value for rule type " + type);
        }
        return new RuleValue<>(type, value);
    }
    
    public int asInteger() {
        if (!isInteger()) {
            throw new IllegalStateException("Expected INTEGER, got " + type);
        }
        return (Integer) value;
    }

    public boolean asBoolean() {
        if (!isBoolean()) {
            throw new IllegalStateException("Expected BOOLEAN, got " + type);
        }
        return (Boolean) value;
    }

    public boolean isBoolean() {
        return type == RuleType.BOOLEAN;
    }

    public boolean isInteger() {
        return type == RuleType.INTEGER;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RuleValue<?>)) {
            return false;
        }
        RuleValue<?> that = (RuleValue<?>) other;
        return type == that.type && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return 31 * type.hashCode() + value.hashCode();
    }

    @Override
    public String toString() {
        return "RuleValue{type=" +  type.name() + " , value=" + value + "}";
    }
}

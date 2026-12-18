package ru.nilsson03.gamerules.api.rule;

public enum RuleType {
    INTEGER,
    BOOLEAN,
    UNKNOWN;

    public static RuleType fromClass(Class<?> valueClass) {
        if (valueClass == Boolean.class) {
            return BOOLEAN;
        }
        if (valueClass == Integer.class) {
            return INTEGER;
        }
        return UNKNOWN;
    }
}

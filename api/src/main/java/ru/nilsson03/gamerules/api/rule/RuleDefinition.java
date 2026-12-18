package ru.nilsson03.gamerules.api.rule;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@AllArgsConstructor
@Getter
@EqualsAndHashCode(of = "uniqueKey", doNotUseGetters = true)
public class RuleDefinition<T> {
    
    private final String uniqueKey;
    private final RuleType valueType;
    private final T defaultValue;
    private final List<String> description;
    private final T minValue;
    private final T maxValue;
    private final String category;
}

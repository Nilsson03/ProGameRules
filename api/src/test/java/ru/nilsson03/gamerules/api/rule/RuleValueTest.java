package ru.nilsson03.gamerules.api.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class RuleValueTest {

    @Test
    void shouldCreateBooleanValue() {
        RuleValue<Boolean> boolValue = RuleValue.ofBoolean(true);
        RuleValue<Boolean> boolValue2 = RuleValue.ofBoolean(false);
        assertEquals(RuleType.BOOLEAN, boolValue.getType());
        assertTrue(boolValue.asBoolean());
        assertEquals(false, boolValue2.asBoolean());
    }

    @Test
    void shouldCreateIntegerValue() {
        RuleValue<Integer> intValue = RuleValue.ofInteger(2);
        RuleValue<Integer> intValue2 = RuleValue.ofInteger(-1);

        assertEquals(RuleType.INTEGER, intValue.getType());
        assertEquals(2, intValue.asInteger());
        assertEquals(-1, intValue2.asInteger());
    }

    @Test
    void shouldRejectReadingIntegerAsBoolean() {
        RuleValue<Integer> intValue = RuleValue.ofInteger(2);

        assertThrows(IllegalStateException.class, intValue::asBoolean);
    }

    @Test
    void shouldRejectReadingBooleanAsInteger() {
        RuleValue<Boolean> boolValue = RuleValue.ofBoolean(true);

        assertThrows(IllegalStateException.class, boolValue::asInteger);
    }

    @Test
    void shouldCompareEqualValues() {
        assertEquals(RuleValue.ofInteger(2), RuleValue.ofInteger(2));
        assertEquals(RuleValue.ofBoolean(true), RuleValue.ofBoolean(true));
    }

    @Test
    void shouldDistinguishDifferentValues() {
        assertNotEquals(RuleValue.ofInteger(2), RuleValue.ofInteger(10));
        assertNotEquals(RuleValue.ofBoolean(true), RuleValue.ofBoolean(false));
    }

    @Test
    void shouldHaveEqualHashCodesForEqualValues() {
        assertEquals(RuleValue.ofInteger(2).hashCode(), RuleValue.ofInteger(2).hashCode());
        assertEquals(RuleValue.ofBoolean(true).hashCode(), RuleValue.ofBoolean(true).hashCode());
    }
}

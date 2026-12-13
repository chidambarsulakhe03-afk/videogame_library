package com.videogamelibrary.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationTest {
    @Test
    void acceptsRatingBoundsAndRejectsOutOfRangeValues() {
        assertEquals(new BigDecimal("1"), Validation.rating(new BigDecimal("1")));
        assertEquals(new BigDecimal("10"), Validation.rating(new BigDecimal("10")));
        assertThrows(IllegalArgumentException.class, () -> Validation.rating(new BigDecimal("0")));
        assertThrows(IllegalArgumentException.class, () -> Validation.rating(new BigDecimal("10.1")));
    }
}

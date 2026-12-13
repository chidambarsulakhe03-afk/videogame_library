package com.videogamelibrary.model;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlaySessionTest {
    @Test
    void calculatesDurationAcrossMidnight() {
        assertEquals(45, PlaySession.calculateDurationMinutes(
                LocalTime.of(23, 30), LocalTime.of(0, 15)));
    }

    @Test
    void calculatesDurationWithinSameDay() {
        assertEquals(90, PlaySession.calculateDurationMinutes(
                LocalTime.of(18, 0), LocalTime.of(19, 30)));
    }
}

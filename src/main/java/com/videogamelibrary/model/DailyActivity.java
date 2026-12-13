package com.videogamelibrary.model;

import java.time.LocalDate;

public record DailyActivity(LocalDate date, long minutesPlayed, long sessionCount) {
}

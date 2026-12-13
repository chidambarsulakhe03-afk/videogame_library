package com.videogamelibrary.model;

import java.time.LocalDate;

public record Player(int id, String name, String email, LocalDate registrationDate) {
}

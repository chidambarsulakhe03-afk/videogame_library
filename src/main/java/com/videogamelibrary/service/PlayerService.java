package com.videogamelibrary.service;

import com.videogamelibrary.dao.PlayerDAO;
import com.videogamelibrary.model.Player;
import com.videogamelibrary.model.Validation;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class PlayerService {
    private final PlayerDAO players;

    public PlayerService(PlayerDAO players) {
        this.players = players;
    }

    public List<Player> list(String query) throws SQLException {
        return query == null || query.isBlank()
                ? players.findAll()
                : players.search(Validation.required(query, "Search", 120));
    }

    public Optional<Player> find(int id) throws SQLException {
        GameService.requirePositive(id, "Player ID");
        return players.findById(id);
    }

    public int create(String name, String email) throws SQLException {
        return players.create(Validation.required(name, "Player name", 120), Validation.email(email));
    }

    public boolean update(int id, String name, String email) throws SQLException {
        GameService.requirePositive(id, "Player ID");
        return players.update(id, Validation.required(name, "Player name", 120), Validation.email(email));
    }

    public boolean delete(int id) throws SQLException {
        GameService.requirePositive(id, "Player ID");
        return players.delete(id);
    }
}

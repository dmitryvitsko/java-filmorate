package ru.yandex.practicum.filmorate.storage.genre;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.mapper.GenreRowMapper;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;
import java.util.Optional;

@Repository("genreDbStorage")
public class GenreDbStorage implements GenreStorage {
    private static final String SELECT_ALL = "SELECT id, name FROM genres ORDER BY id ASC";
    private static final String SELECT_BY_ID = "SELECT id, name FROM genres WHERE id = ?";

    private final JdbcTemplate jdbcTemplate;
    private final GenreRowMapper genreRowMapper;

    public GenreDbStorage(JdbcTemplate jdbcTemplate, GenreRowMapper genreRowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.genreRowMapper = genreRowMapper;
    }

    @Override
    public List<Genre> findAll() {
        return jdbcTemplate.query(SELECT_ALL, genreRowMapper);
    }

    @Override
    public Optional<Genre> findById(int id) {
        return jdbcTemplate.query(SELECT_BY_ID, genreRowMapper, id)
                .stream()
                .findFirst();
    }
}

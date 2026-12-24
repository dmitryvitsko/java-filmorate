package ru.yandex.practicum.filmorate.storage.mpa;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.mapper.MpaRowMapper;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;
import java.util.Optional;

@Repository("mpaDbStorage")
public class MpaDbStorage implements MpaStorage {
    private static final String SELECT_ALL = "SELECT id, name FROM mpa_ratings ORDER BY id ASC";
    private static final String SELECT_BY_ID = "SELECT id, name FROM mpa_ratings WHERE id = ?";

    private final JdbcTemplate jdbcTemplate;
    private final MpaRowMapper mpaRowMapper;

    public MpaDbStorage(JdbcTemplate jdbcTemplate, MpaRowMapper mpaRowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.mpaRowMapper = mpaRowMapper;
    }

    @Override
    public List<Mpa> findAll() {
        return jdbcTemplate.query(SELECT_ALL, mpaRowMapper);
    }

    @Override
    public Optional<Mpa> findById(int id) {
        return jdbcTemplate.query(SELECT_BY_ID, mpaRowMapper, id)
                .stream()
                .findFirst();
    }
}

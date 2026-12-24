package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.FilmRowMapper;
import ru.yandex.practicum.filmorate.mapper.GenreRowMapper;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;

import java.sql.Types;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Repository("filmDbStorage")
public class FilmDbStorage implements FilmStorage {
    private static final String FILM_COLUMNS =
            "f.id, f.name, f.description, f.release_date, f.duration, f.mpa_id, m.name AS mpa_name";
    private static final String SELECT_ALL = "SELECT " + FILM_COLUMNS + " FROM films AS f "
            + "LEFT JOIN mpa_ratings AS m ON m.id = f.mpa_id ORDER BY f.id";
    private static final String SELECT_BY_ID = "SELECT " + FILM_COLUMNS + " FROM films AS f "
            + "LEFT JOIN mpa_ratings AS m ON m.id = f.mpa_id WHERE f.id = ?";
    private static final String SELECT_POPULAR = "SELECT " + FILM_COLUMNS + " FROM films AS f "
            + "LEFT JOIN mpa_ratings AS m ON m.id = f.mpa_id "
            + "LEFT JOIN likes AS l ON l.film_id = f.id "
            + "GROUP BY f.id, f.name, f.description, f.release_date, f.duration, f.mpa_id, m.name "
            + "ORDER BY COUNT(l.user_id) DESC, f.id ASC LIMIT ?";
    private static final String UPDATE_FILM = "UPDATE films SET name = ?, description = ?, release_date = ?, "
            + "duration = ?, mpa_id = ? WHERE id = ?";
    private static final String DELETE_FILM = "DELETE FROM films WHERE id = ?";
    private static final String INSERT_FILM_GENRE = "INSERT INTO film_genres (film_id, genre_id) VALUES (?, ?)";
    private static final String DELETE_FILM_GENRES = "DELETE FROM film_genres WHERE film_id = ?";
    private static final String SELECT_FILM_GENRES = "SELECT g.id, g.name FROM film_genres AS fg "
            + "JOIN genres AS g ON g.id = fg.genre_id WHERE fg.film_id = ? ORDER BY g.id ASC";
    private static final String MERGE_LIKE = "MERGE INTO likes (film_id, user_id) "
            + "KEY(film_id, user_id) VALUES (?, ?)";
    private static final String DELETE_LIKE = "DELETE FROM likes WHERE film_id = ? AND user_id = ?";

    private final JdbcTemplate jdbcTemplate;
    private final FilmRowMapper filmRowMapper;
    private final GenreRowMapper genreRowMapper;
    private final SimpleJdbcInsert filmInsert;

    public FilmDbStorage(JdbcTemplate jdbcTemplate, FilmRowMapper filmRowMapper, GenreRowMapper genreRowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.filmRowMapper = filmRowMapper;
        this.genreRowMapper = genreRowMapper;
        this.filmInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("films")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    public Collection<Film> findAll() {
        List<Film> films = jdbcTemplate.query(SELECT_ALL, filmRowMapper);
        films.forEach(film -> film.setGenres(loadGenres(film.getId())));
        return films;
    }

    @Override
    public Optional<Film> findById(long id) {
        Optional<Film> found = jdbcTemplate.query(SELECT_BY_ID, filmRowMapper, id)
                .stream()
                .findFirst();
        found.ifPresent(film -> film.setGenres(loadGenres(film.getId())));
        return found;
    }

    @Override
    public Film create(Film film) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", film.getName())
                .addValue("description", film.getDescription())
                .addValue("release_date", film.getReleaseDate())
                .addValue("duration", film.getDuration())
                .addValue("mpa_id", extractMpaId(film), Types.INTEGER);
        Number id = filmInsert.executeAndReturnKey(params);
        film.setId(id.longValue());
        saveGenres(film.getId(), film.getGenres());
        log.debug("Сохранен фильм в базе данных: id={}, name={}", film.getId(), film.getName());
        return findById(film.getId())
                .orElseThrow(() -> new NotFoundException("Фильм с id = " + film.getId() + " не найден"));
    }

    @Override
    public Film update(Film film) {
        Integer mpaId = extractMpaId(film);
        int updated = jdbcTemplate.update(UPDATE_FILM, ps -> {
            ps.setString(1, film.getName());
            ps.setString(2, film.getDescription());
            ps.setObject(3, film.getReleaseDate());
            ps.setInt(4, film.getDuration());
            if (mpaId == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, mpaId);
            }
            ps.setLong(6, film.getId());
        });
        if (updated == 0) {
            log.warn("Фильм с id = {} не найден для обновления", film.getId());
            throw new NotFoundException("Фильм с id = " + film.getId() + " не найден");
        }
        jdbcTemplate.update(DELETE_FILM_GENRES, film.getId());
        saveGenres(film.getId(), film.getGenres());
        log.debug("Обновлен фильм в базе данных: id={}", film.getId());
        return findById(film.getId())
                .orElseThrow(() -> new NotFoundException("Фильм с id = " + film.getId() + " не найден"));
    }

    @Override
    public void delete(long id) {
        if (jdbcTemplate.update(DELETE_FILM, id) == 0) {
            log.warn("Фильм с id = {} не найден для удаления", id);
            throw new NotFoundException("Фильм с id = " + id + " не найден");
        }
        log.debug("Удален фильм из базы данных: id={}", id);
    }

    @Override
    public void addLike(long filmId, long userId) {
        jdbcTemplate.update(MERGE_LIKE, filmId, userId);
        log.debug("В базе данных добавлен лайк: film_id={}, user_id={}", filmId, userId);
    }

    @Override
    public void removeLike(long filmId, long userId) {
        jdbcTemplate.update(DELETE_LIKE, filmId, userId);
        log.debug("В базе данных удален лайк: film_id={}, user_id={}", filmId, userId);
    }

    @Override
    public List<Film> findPopular(int count) {
        List<Film> films = jdbcTemplate.query(SELECT_POPULAR, filmRowMapper, count);
        films.forEach(film -> film.setGenres(loadGenres(film.getId())));
        return films;
    }

    private Integer extractMpaId(Film film) {
        return film.getMpa() != null ? film.getMpa().getId() : null;
    }

    private void saveGenres(long filmId, Collection<Genre> genres) {
        if (genres == null || genres.isEmpty()) {
            return;
        }
        Set<Integer> uniqueGenreIds = new LinkedHashSet<>();
        for (Genre genre : genres) {
            uniqueGenreIds.add(genre.getId());
        }
        List<Object[]> batchArgs = uniqueGenreIds.stream()
                .map(genreId -> new Object[]{filmId, genreId})
                .toList();
        jdbcTemplate.batchUpdate(INSERT_FILM_GENRE, batchArgs);
    }

    private LinkedHashSet<Genre> loadGenres(long filmId) {
        List<Genre> genres = jdbcTemplate.query(SELECT_FILM_GENRES, genreRowMapper, filmId);
        return new LinkedHashSet<>(genres);
    }
}


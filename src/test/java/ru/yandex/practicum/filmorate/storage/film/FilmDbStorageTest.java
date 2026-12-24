package ru.yandex.practicum.filmorate.storage.film;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.FilmRowMapper;
import ru.yandex.practicum.filmorate.mapper.GenreRowMapper;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import({FilmDbStorage.class, FilmRowMapper.class, GenreRowMapper.class})
class FilmDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM film_genres");
        jdbcTemplate.update("DELETE FROM likes");
        jdbcTemplate.update("DELETE FROM friendships");
        jdbcTemplate.update("DELETE FROM films");
        jdbcTemplate.update("DELETE FROM users");
    }

    @Test
    void shouldCreateFilmWithMpaAndSortedGenres() {
        Film created = filmStorage.create(newFilm("Интерстеллар", 3, 3, 1));

        assertTrue(created.getId() > 0);
        assertEquals("Интерстеллар", created.getName());
        assertNotNull(created.getMpa());
        assertEquals(3, created.getMpa().getId());
        assertEquals("PG-13", created.getMpa().getName());
        assertEquals(List.of(1, 3), genreIds(created));
        assertEquals("Комедия", created.getGenres().iterator().next().getName());
    }

    @Test
    void shouldCreateFilmWithoutMpaAndGenres() {
        Film created = filmStorage.create(newFilm("Без рейтинга", null));

        assertNull(created.getMpa());
        assertTrue(created.getGenres().isEmpty());
    }

    @Test
    void shouldFindFilmById() {
        Film created = filmStorage.create(newFilm("Начало", 4, 2));

        Optional<Film> found = filmStorage.findById(created.getId());

        assertTrue(found.isPresent());
        assertEquals("Начало", found.get().getName());
        assertEquals("R", found.get().getMpa().getName());
        assertEquals(List.of(2), genreIds(found.get()));
    }

    @Test
    void shouldReturnEmptyWhenFilmNotFound() {
        assertTrue(filmStorage.findById(999_999L).isEmpty());
    }

    @Test
    void shouldFindAllFilms() {
        filmStorage.create(newFilm("Первый", 1, 1));
        filmStorage.create(newFilm("Второй", 2, 4, 5));

        List<Film> films = List.copyOf(filmStorage.findAll());

        assertEquals(2, films.size());
        assertEquals(List.of(4, 5), genreIds(films.get(1)));
    }

    @Test
    void shouldUpdateFilmAndReplaceGenres() {
        Film created = filmStorage.create(newFilm("Старое название", 1, 1, 2));
        created.setName("Новое название");
        created.setDescription("Новое описание");
        created.setReleaseDate(LocalDate.of(2010, 5, 5));
        created.setDuration(90);
        created.setMpa(mpa(4));
        created.setGenres(genres(6, 4));

        Film updated = filmStorage.update(created);

        assertEquals("Новое название", updated.getName());
        assertEquals("Новое описание", updated.getDescription());
        assertEquals(4, updated.getMpa().getId());
        assertEquals("R", updated.getMpa().getName());
        assertEquals(List.of(4, 6), genreIds(updated));
        Integer genreRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM film_genres WHERE film_id = ?", Integer.class, created.getId());
        assertEquals(2, genreRows);
    }

    @Test
    void shouldThrowWhenUpdatingUnknownFilm() {
        Film unknown = newFilm("Неизвестный", 1);
        unknown.setId(999_999L);

        assertThrows(NotFoundException.class, () -> filmStorage.update(unknown));
    }

    @Test
    void shouldAddLikeIdempotently() {
        insertUser(1001L, "u1001");
        Film film = filmStorage.create(newFilm("Фильм", 1));

        filmStorage.addLike(film.getId(), 1001L);
        filmStorage.addLike(film.getId(), 1001L);

        Integer likes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ?", Integer.class, film.getId());
        assertEquals(1, likes);
    }

    @Test
    void shouldRemoveLike() {
        insertUser(1001L, "u1001");
        Film film = filmStorage.create(newFilm("Фильм", 1));
        filmStorage.addLike(film.getId(), 1001L);

        filmStorage.removeLike(film.getId(), 1001L);

        Integer likes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ?", Integer.class, film.getId());
        assertEquals(0, likes);
    }

    @Test
    void shouldReturnPopularFilmsOrderedByLikes() {
        insertUser(1001L, "u1001");
        insertUser(1002L, "u1002");
        Film withOneLike = filmStorage.create(newFilm("Один лайк", 1));
        Film withTwoLikes = filmStorage.create(newFilm("Два лайка", 2));
        Film withoutLikes = filmStorage.create(newFilm("Без лайков", 3));
        filmStorage.addLike(withOneLike.getId(), 1001L);
        filmStorage.addLike(withTwoLikes.getId(), 1001L);
        filmStorage.addLike(withTwoLikes.getId(), 1002L);

        List<Film> popular = filmStorage.findPopular(10);

        assertEquals(List.of(withTwoLikes.getId(), withOneLike.getId(), withoutLikes.getId()),
                popular.stream().map(Film::getId).toList());
        assertEquals("PG", popular.get(0).getMpa().getName());

        List<Film> limited = filmStorage.findPopular(2);
        assertEquals(2, limited.size());
        assertEquals(withTwoLikes.getId(), limited.get(0).getId());
    }

    @Test
    void shouldDeleteFilmWithRelatedRows() {
        insertUser(1001L, "u1001");
        Film film = filmStorage.create(newFilm("Удаляемый", 1, 1, 2));
        filmStorage.addLike(film.getId(), 1001L);

        filmStorage.delete(film.getId());

        assertTrue(filmStorage.findById(film.getId()).isEmpty());
        Integer genreRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM film_genres WHERE film_id = ?", Integer.class, film.getId());
        Integer likeRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ?", Integer.class, film.getId());
        assertEquals(0, genreRows);
        assertEquals(0, likeRows);
    }

    @Test
    void shouldThrowWhenDeletingUnknownFilm() {
        assertThrows(NotFoundException.class, () -> filmStorage.delete(999_999L));
    }

    private void insertUser(long id, String login) {
        jdbcTemplate.update("INSERT INTO users (id, email, login, name, birthday) VALUES (?, ?, ?, ?, ?)",
                id, login + "@mail.ru", login, "Имя " + login, LocalDate.of(1990, 1, 1));
    }

    private Film newFilm(String name, Integer mpaId, int... genreIds) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Описание фильма " + name);
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120);
        if (mpaId != null) {
            film.setMpa(mpa(mpaId));
        }
        film.setGenres(genres(genreIds));
        return film;
    }

    private Mpa mpa(int id) {
        Mpa mpa = new Mpa();
        mpa.setId(id);
        return mpa;
    }

    private LinkedHashSet<Genre> genres(int... ids) {
        LinkedHashSet<Genre> genres = new LinkedHashSet<>();
        for (int id : ids) {
            Genre genre = new Genre();
            genre.setId(id);
            genres.add(genre);
        }
        return genres;
    }

    private List<Integer> genreIds(Film film) {
        return film.getGenres().stream()
                .map(Genre::getId)
                .toList();
    }
}


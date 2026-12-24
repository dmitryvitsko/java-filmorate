package ru.yandex.practicum.filmorate.storage.genre;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.mapper.GenreRowMapper;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import({GenreDbStorage.class, GenreRowMapper.class})
class GenreDbStorageTest {
    private final GenreDbStorage genreStorage;

    @Test
    void shouldFindAllGenresSortedById() {
        List<Genre> genres = genreStorage.findAll();

        assertEquals(6, genres.size());
        assertEquals(List.of(1, 2, 3, 4, 5, 6), genres.stream().map(Genre::getId).toList());
        assertEquals(List.of("Комедия", "Драма", "Мультфильм", "Триллер", "Документальный", "Боевик"),
                genres.stream().map(Genre::getName).toList());
    }

    @Test
    void shouldFindGenreById() {
        Genre genre = genreStorage.findById(1).orElseThrow();

        assertEquals(1, genre.getId());
        assertEquals("Комедия", genre.getName());
    }

    @Test
    void shouldReturnEmptyWhenGenreNotFound() {
        assertTrue(genreStorage.findById(999).isEmpty());
    }
}

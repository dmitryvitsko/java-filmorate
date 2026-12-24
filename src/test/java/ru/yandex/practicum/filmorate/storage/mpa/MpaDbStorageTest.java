package ru.yandex.practicum.filmorate.storage.mpa;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.mapper.MpaRowMapper;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import({MpaDbStorage.class, MpaRowMapper.class})
class MpaDbStorageTest {
    private final MpaDbStorage mpaStorage;

    @Test
    void shouldFindAllMpaRatingsSortedById() {
        List<Mpa> ratings = mpaStorage.findAll();

        assertEquals(5, ratings.size());
        assertEquals(List.of(1, 2, 3, 4, 5), ratings.stream().map(Mpa::getId).toList());
        assertEquals(List.of("G", "PG", "PG-13", "R", "NC-17"),
                ratings.stream().map(Mpa::getName).toList());
    }

    @Test
    void shouldFindMpaRatingById() {
        Mpa mpa = mpaStorage.findById(3).orElseThrow();

        assertEquals(3, mpa.getId());
        assertEquals("PG-13", mpa.getName());
    }

    @Test
    void shouldReturnEmptyWhenMpaRatingNotFound() {
        assertTrue(mpaStorage.findById(999).isEmpty());
    }
}

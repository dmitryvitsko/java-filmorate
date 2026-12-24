package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {
    private final Map<Long, Film> films = new HashMap<>();

    @Override
    public Collection<Film> findAll() {
        return films.values();
    }

    @Override
    public Optional<Film> findById(long id) {
        return Optional.ofNullable(films.get(id));
    }

    @Override
    public Film create(Film film) {
        film.setId(getNextId());
        films.put(film.getId(), film);
        log.debug("Сохранен фильм в памяти: id={}, name={}", film.getId(), film.getName());
        return film;
    }

    @Override
    public Film update(Film film) {
        Film existingFilm = films.get(film.getId());
        if (existingFilm == null) {
            log.warn("Фильм с id = {} не найден для обновления", film.getId());
            throw new NotFoundException("Фильм с id = " + film.getId() + " не найден");
        }
        film.getLikes().addAll(existingFilm.getLikes());
        films.put(film.getId(), film);
        log.debug("Обновлен фильм в памяти: id={}", film.getId());
        return film;
    }

    @Override
    public void delete(long id) {
        if (films.remove(id) == null) {
            throw new NotFoundException("Фильм с id = " + id + " не найден");
        }
        log.debug("Удален фильм из памяти: id={}", id);
    }

    @Override
    public void addLike(long filmId, long userId) {
        films.get(filmId).getLikes().add(userId);
        log.debug("В памяти добавлен лайк: film_id={}, user_id={}", filmId, userId);
    }

    @Override
    public void removeLike(long filmId, long userId) {
        films.get(filmId).getLikes().remove(userId);
        log.debug("В памяти удален лайк: film_id={}, user_id={}", filmId, userId);
    }

    @Override
    public List<Film> findPopular(int count) {
        return films.values().stream()
                .sorted(Comparator.comparingInt((Film film) -> film.getLikes().size()).reversed())
                .limit(count)
                .toList();
    }

    private long getNextId() {
        long currentMaxId = films.keySet()
                .stream()
                .mapToLong(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }
}
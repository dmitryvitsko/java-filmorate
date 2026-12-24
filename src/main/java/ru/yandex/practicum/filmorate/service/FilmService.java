package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class FilmService {
    private static final LocalDate CINEMA_BIRTHDAY = LocalDate.of(1895, 12, 28);

    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final GenreService genreService;
    private final MpaService mpaService;

    @Autowired
    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       @Qualifier("userDbStorage") UserStorage userStorage,
                       GenreService genreService,
                       MpaService mpaService) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.genreService = genreService;
        this.mpaService = mpaService;
    }

    public Collection<Film> findAll() {
        return filmStorage.findAll();
    }

    public Film findById(long id) {
        return filmStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Фильм с id = " + id + " не найден"));
    }

    public Film create(Film film) {
        validate(film);
        prepareFilm(film);
        Film created = filmStorage.create(film);
        log.info("Добавлен новый фильм: id={}, name={}", created.getId(), created.getName());
        return created;
    }

    public Film update(Film film) {
        if (film.getId() == 0) {
            log.warn("Ошибка обновления: Id не указан");
            throw new ValidationException("Id должен быть указан");
        }
        validate(film);
        prepareFilm(film);
        Film updated = filmStorage.update(film);
        log.info("Фильм с id = {} успешно обновлен", updated.getId());
        return updated;
    }

    public void addLike(long filmId, long userId) {
        findById(filmId);
        checkUserExists(userId);
        filmStorage.addLike(filmId, userId);
        log.info("Пользователь id={} поставил лайк фильму id={}", userId, filmId);
    }

    public void removeLike(long filmId, long userId) {
        findById(filmId);
        checkUserExists(userId);
        filmStorage.removeLike(filmId, userId);
        log.info("Пользователь id={} удалил лайк у фильма id={}", userId, filmId);
    }

    public List<Film> getPopular(int count) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть больше нуля");
        }
        return filmStorage.findPopular(count);
    }

    private void prepareFilm(Film film) {
        if (film.getMpa() != null) {
            Mpa mpa = mpaService.findById(film.getMpa().getId());
            film.getMpa().setName(mpa.getName());
        }
        LinkedHashSet<Genre> normalizedGenres = new LinkedHashSet<>();
        if (film.getGenres() != null) {
            Set<Integer> checkedIds = new LinkedHashSet<>();
            for (Genre genre : film.getGenres()) {
                if (genre == null || !checkedIds.add(genre.getId())) {
                    continue;
                }
                normalizedGenres.add(genreService.findById(genre.getId()));
            }
        }
        List<Genre> sortedGenres = normalizedGenres.stream()
                .sorted(Comparator.comparingInt(Genre::getId))
                .toList();
        film.setGenres(new LinkedHashSet<>(sortedGenres));
    }

    private void checkUserExists(long userId) {
        if (userStorage.findById(userId).isEmpty()) {
            throw new NotFoundException("Пользователь с id = " + userId + " не найден");
        }
    }

    private void validate(Film film) {
        if (film.getName() == null || film.getName().isBlank()) {
            log.warn("Ошибка валидации: название пустое");
            throw new ValidationException("Название фильма не может быть пустым");
        }
        if (film.getDescription() != null && film.getDescription().length() > 200) {
            log.warn("Ошибка валидации: слишком длинное описание фильма");
            throw new ValidationException("Описание фильма не должно превышать 200 символов");
        }
        if (film.getReleaseDate() == null || film.getReleaseDate().isBefore(CINEMA_BIRTHDAY)) {
            log.warn("Ошибка валидации: некорректная дата релиза");
            throw new ValidationException("Фильм должен быть выпущен не раньше 28 декабря 1895 года");
        }
        if (film.getDuration() <= 0) {
            log.warn("Ошибка валидации: некорректная продолжительность фильма");
            throw new ValidationException("Продолжительность фильма должна быть положительным числом");
        }
    }
}
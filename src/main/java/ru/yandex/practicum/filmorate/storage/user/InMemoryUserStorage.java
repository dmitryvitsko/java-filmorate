package ru.yandex.practicum.filmorate.storage.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class InMemoryUserStorage implements UserStorage {
    private final Map<Long, User> users = new HashMap<>();

    @Override
    public Collection<User> findAll() {
        return users.values();
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public User create(User user) {
        user.setId(getNextId());
        users.put(user.getId(), user);
        log.debug("Сохранен пользователь в памяти: id={}, login={}", user.getId(), user.getLogin());
        return user;
    }

    @Override
    public User update(User user) {
        User existingUser = users.get(user.getId());
        if (existingUser == null) {
            log.warn("Пользователь с id = {} не найден для обновления", user.getId());
            throw new NotFoundException("Пользователь с id = " + user.getId() + " не найден");
        }
        user.getFriends().addAll(existingUser.getFriends());
        users.put(user.getId(), user);
        log.debug("Обновлен пользователь в памяти: id={}", user.getId());
        return user;
    }

    @Override
    public void delete(long id) {
        if (users.remove(id) == null) {
            throw new NotFoundException("Пользователь с id = " + id + " не найден");
        }
        log.debug("Удален пользователь из памяти: id={}", id);
    }

    private long getNextId() {
        long currentMaxId = users.keySet()
                .stream()
                .mapToLong(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }
}
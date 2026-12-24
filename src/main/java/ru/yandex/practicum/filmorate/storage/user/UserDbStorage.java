package ru.yandex.practicum.filmorate.storage.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Slf4j
@Repository("userDbStorage")
public class UserDbStorage implements UserStorage {
    private static final String SELECT_ALL = "SELECT id, email, login, name, birthday FROM users ORDER BY id";
    private static final String SELECT_BY_ID = "SELECT id, email, login, name, birthday FROM users WHERE id = ?";
    private static final String UPDATE_USER = "UPDATE users SET email = ?, login = ?, name = ?, birthday = ? WHERE id = ?";
    private static final String DELETE_USER = "DELETE FROM users WHERE id = ?";
    private static final String MERGE_FRIENDSHIP = "MERGE INTO friendships (user_id, friend_id, status) "
            + "KEY(user_id, friend_id) VALUES (?, ?, FALSE)";
    private static final String DELETE_FRIENDSHIP = "DELETE FROM friendships WHERE user_id = ? AND friend_id = ?";
    private static final String SELECT_FRIENDS = "SELECT u.id, u.email, u.login, u.name, u.birthday "
            + "FROM users AS u JOIN friendships AS f ON f.friend_id = u.id "
            + "WHERE f.user_id = ? ORDER BY u.id";
    private static final String SELECT_COMMON_FRIENDS = "SELECT u.id, u.email, u.login, u.name, u.birthday "
            + "FROM users AS u "
            + "JOIN friendships AS f1 ON f1.friend_id = u.id "
            + "JOIN friendships AS f2 ON f2.friend_id = u.id "
            + "WHERE f1.user_id = ? AND f2.user_id = ? ORDER BY u.id";

    private final JdbcTemplate jdbcTemplate;
    private final UserRowMapper userRowMapper;
    private final SimpleJdbcInsert userInsert;

    public UserDbStorage(JdbcTemplate jdbcTemplate, UserRowMapper userRowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.userRowMapper = userRowMapper;
        this.userInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("users")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    public Collection<User> findAll() {
        return jdbcTemplate.query(SELECT_ALL, userRowMapper);
    }

    @Override
    public Optional<User> findById(long id) {
        return jdbcTemplate.query(SELECT_BY_ID, userRowMapper, id)
                .stream()
                .findFirst();
    }

    @Override
    public User create(User user) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("email", user.getEmail())
                .addValue("login", user.getLogin())
                .addValue("name", user.getName())
                .addValue("birthday", user.getBirthday());
        Number id = userInsert.executeAndReturnKey(params);
        user.setId(id.longValue());
        log.debug("Сохранен пользователь в базе данных: id={}, login={}", user.getId(), user.getLogin());
        return user;
    }

    @Override
    public User update(User user) {
        int updated = jdbcTemplate.update(UPDATE_USER,
                user.getEmail(), user.getLogin(), user.getName(), user.getBirthday(), user.getId());
        if (updated == 0) {
            log.warn("Пользователь с id = {} не найден для обновления", user.getId());
            throw new NotFoundException("Пользователь с id = " + user.getId() + " не найден");
        }
        log.debug("Обновлен пользователь в базе данных: id={}", user.getId());
        return user;
    }

    @Override
    public void delete(long id) {
        if (jdbcTemplate.update(DELETE_USER, id) == 0) {
            log.warn("Пользователь с id = {} не найден для удаления", id);
            throw new NotFoundException("Пользователь с id = " + id + " не найден");
        }
        log.debug("Удален пользователь из базы данных: id={}", id);
    }

    @Override
    public void addFriend(long userId, long friendId) {
        jdbcTemplate.update(MERGE_FRIENDSHIP, userId, friendId);
        log.debug("В базе данных добавлена дружба: user_id={}, friend_id={}", userId, friendId);
    }

    @Override
    public void removeFriend(long userId, long friendId) {
        jdbcTemplate.update(DELETE_FRIENDSHIP, userId, friendId);
        log.debug("В базе данных удалена дружба: user_id={}, friend_id={}", userId, friendId);
    }

    @Override
    public List<User> findFriends(long userId) {
        return jdbcTemplate.query(SELECT_FRIENDS, userRowMapper, userId);
    }

    @Override
    public List<User> findCommonFriends(long userId, long otherId) {
        return jdbcTemplate.query(SELECT_COMMON_FRIENDS, userRowMapper, userId, otherId);
    }
}

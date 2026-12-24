package ru.yandex.practicum.filmorate.storage.user;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import({UserDbStorage.class, UserRowMapper.class})
class UserDbStorageTest {
    private final UserDbStorage userStorage;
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
    void shouldCreateAndFindUserById() {
        User created = userStorage.create(newUser("login1"));
        assertTrue(created.getId() > 0);

        User found = userStorage.findById(created.getId()).orElseThrow();
        assertEquals("login1", found.getLogin());
        assertEquals("login1@mail.ru", found.getEmail());
        assertEquals("Имя login1", found.getName());
        assertEquals(LocalDate.of(1990, 1, 1), found.getBirthday());
    }

    @Test
    void shouldFindAllUsers() {
        userStorage.create(newUser("login1"));
        userStorage.create(newUser("login2"));

        List<User> users = List.copyOf(userStorage.findAll());
        assertEquals(2, users.size());
        assertTrue(users.get(0).getId() < users.get(1).getId());
    }

    @Test
    void shouldUpdateUser() {
        User created = userStorage.create(newUser("login1"));
        created.setEmail("updated@mail.ru");
        created.setLogin("updatedLogin");
        created.setName("Новое имя");
        created.setBirthday(LocalDate.of(1985, 5, 20));

        userStorage.update(created);

        User found = userStorage.findById(created.getId()).orElseThrow();
        assertEquals("updated@mail.ru", found.getEmail());
        assertEquals("updatedLogin", found.getLogin());
        assertEquals("Новое имя", found.getName());
        assertEquals(LocalDate.of(1985, 5, 20), found.getBirthday());
    }

    @Test
    void shouldThrowWhenUpdatingUnknownUser() {
        User unknown = newUser("unknown");
        unknown.setId(999_999L);

        assertThrows(NotFoundException.class, () -> userStorage.update(unknown));
    }

    @Test
    void shouldDeleteUser() {
        User created = userStorage.create(newUser("login1"));

        userStorage.delete(created.getId());

        assertTrue(userStorage.findById(created.getId()).isEmpty());
    }

    @Test
    void shouldThrowWhenDeletingUnknownUser() {
        assertThrows(NotFoundException.class, () -> userStorage.delete(999_999L));
    }

    @Test
    void shouldAddFriendOneDirectionally() {
        User first = userStorage.create(newUser("first"));
        User second = userStorage.create(newUser("second"));

        userStorage.addFriend(first.getId(), second.getId());

        List<User> firstFriends = userStorage.findFriends(first.getId());
        assertEquals(1, firstFriends.size());
        assertEquals(second.getId(), firstFriends.get(0).getId());
        assertTrue(userStorage.findFriends(second.getId()).isEmpty());
    }

    @Test
    void shouldAddFriendIdempotently() {
        User first = userStorage.create(newUser("first"));
        User second = userStorage.create(newUser("second"));

        userStorage.addFriend(first.getId(), second.getId());
        userStorage.addFriend(first.getId(), second.getId());

        assertEquals(1, userStorage.findFriends(first.getId()).size());
    }

    @Test
    void shouldRemoveFriend() {
        User first = userStorage.create(newUser("first"));
        User second = userStorage.create(newUser("second"));
        userStorage.addFriend(first.getId(), second.getId());

        userStorage.removeFriend(first.getId(), second.getId());

        assertTrue(userStorage.findFriends(first.getId()).isEmpty());
    }

    @Test
    void shouldNotFailWhenRemovingMissingFriendship() {
        User first = userStorage.create(newUser("first"));
        User second = userStorage.create(newUser("second"));

        userStorage.removeFriend(first.getId(), second.getId());

        assertTrue(userStorage.findFriends(first.getId()).isEmpty());
    }

    @Test
    void shouldFindCommonFriends() {
        User first = userStorage.create(newUser("first"));
        User second = userStorage.create(newUser("second"));
        User common = userStorage.create(newUser("common"));
        User onlyFirst = userStorage.create(newUser("onlyFirst"));

        userStorage.addFriend(first.getId(), common.getId());
        userStorage.addFriend(second.getId(), common.getId());
        userStorage.addFriend(first.getId(), onlyFirst.getId());
        userStorage.addFriend(first.getId(), second.getId());

        List<User> commonFriends = userStorage.findCommonFriends(first.getId(), second.getId());
        assertEquals(1, commonFriends.size());
        assertEquals(common.getId(), commonFriends.get(0).getId());
    }

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName("Имя " + login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return user;
    }
}


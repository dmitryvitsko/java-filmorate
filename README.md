# Filmorate

Бэкенд-сервис для поиска и оценки фильмов, а также взаимодействия пользователей (лайки, друзья, общие друзья, топ популярных фильмов).

## Схема базы данных

![ER-диаграмма базы данных Filmorate](docs/er-diagram.png)

### Описание таблиц

Схема спроектирована в соответствии с третьей нормальной формой (3НФ): все списки значений и связи «многие-ко-многим» вынесены в отдельные таблицы, а повторяющиеся справочные значения (жанры и рейтинги MPA) — в таблицы-справочники.

* **`users`** — данные пользователей (`user_id`, `email`, `login`, `name`, `birthday`).
* **`films`** — данные о фильмах (`film_id`, `name`, `description`, `release_date`, `duration`, `mpa_id`).
* **`mpa_ratings`** — справочник возрастных рейтингов Ассоциации кинокомпаний (`G`, `PG`, `PG-13`, `R`, `NC-17`).
* **`genres`** — справочник жанров фильмов (`Комедия`, `Драма`, `Мультфильм`, `Триллер`, `Документальный`, `Боевик`).
* **`film_genres`** — связующая таблица для отношения «многие-ко-многим» между фильмами и жанрами. Составной первичный ключ `(film_id, genre_id)` исключает дублирование одного жанра у фильма.
* **`likes`** — лайки пользователей к фильмам. Составной первичный ключ `(film_id, user_id)` гарантирует, что один пользователь может поставить фильму только один лайк.
* **`friendships`** — связи дружбы между пользователями (`user_id`, `friend_id`). Поле `is_confirmed` хранит статус дружбы (`false` — неподтверждённая заявка, `true` — подтверждённая дружба).

---

### Примеры SQL-запросов для основных операций

**1. Получение всех пользователей:**
```sql
SELECT user_id,
       email,
       login,
       name,
       birthday
FROM users;
```

**2. Получение всех фильмов с названием рейтинга MPA:**
```sql
SELECT f.film_id,
       f.name,
       f.description,
       f.release_date,
       f.duration,
       m.name AS mpa_rating
FROM films AS f
LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.mpa_id;
```

**3. Получение жанров конкретного фильма (например, с `film_id = 1`):**
```sql
SELECT g.genre_id,
       g.name
FROM film_genres AS fg
JOIN genres AS g ON fg.genre_id = g.genre_id
WHERE fg.film_id = 1;
```

**4. Получение топ-10 наиболее популярных фильмов (по количеству лайков):**
```sql
SELECT f.film_id,
       f.name,
       COUNT(l.user_id) AS likes_count
FROM films AS f
LEFT JOIN likes AS l ON f.film_id = l.film_id
GROUP BY f.film_id, f.name
ORDER BY likes_count DESC
LIMIT 10;
```

**5. Получение списка общих друзей пользователей с ID `1` и `2`:**
```sql
SELECT u.user_id,
       u.login,
       u.name
FROM friendships AS f1
JOIN friendships AS f2 ON f1.friend_id = f2.friend_id
JOIN users AS u ON u.user_id = f1.friend_id
WHERE f1.user_id = 1
  AND f2.user_id = 2;
```
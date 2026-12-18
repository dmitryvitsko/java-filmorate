\# Filmorate



Бэкенд-сервис для поиска и оценки фильмов, а также взаимодействия пользователей (лайки, друзья, общие друзья, топ популярных фильмов).



\## Схема базы данных



!\[ER-диаграмма базы данных Filmorate](docs/er-diagram.png)



\### Описание таблиц



Схема спроектирована в соответствии с третьей нормальной формой (3НФ): все списки значений и связи «многие-ко-многим» вынесены в отдельные таблицы, а повторяющиеся справочные значения (жанры и рейтинги MPA) — в таблицы-справочники.



\* \*\*`users`\*\* — данные пользователей (`user\_id`, `email`, `login`, `name`, `birthday`).

\* \*\*`films`\*\* — данные о фильмах (`film\_id`, `name`, `description`, `release\_date`, `duration`, `mpa\_id`).

\* \*\*`mpa\_ratings`\*\* — справочник возрастных рейтингов Ассоциации кинокомпаний (`G`, `PG`, `PG-13`, `R`, `NC-17`).

\* \*\*`genres`\*\* — справочник жанров фильмов (`Комедия`, `Драма`, `Мультфильм`, `Триллер`, `Документальный`, `Боевик`).

\* \*\*`film\_genres`\*\* — связующая таблица для отношения «многие-ко-многим» между фильмами и жанрами. Составной первичный ключ `(film\_id, genre\_id)` исключает дублирование одного жанра у фильма.

\* \*\*`likes`\*\* — лайки пользователей к фильмам. Составной первичный ключ `(film\_id, user\_id)` гарантирует, что один пользователь может поставить фильму только один лайк.

\* \*\*`friendships`\*\* — связи дружбы между пользователями (`user\_id`, `friend\_id`). Поле `is\_confirmed` хранит статус дружбы (`false` — неподтверждённая заявка, `true` — подтверждённая дружба).



\---



\### Примеры SQL-запросов для основных операций



\*\*1. Получение всех пользователей:\*\*

```sql

SELECT user\_id,

&#x20;      email,

&#x20;      login,

&#x20;      name,

&#x20;      birthday

FROM users;

```



\*\*2. Получение всех фильмов с названием рейтинга MPA:\*\*

```sql

SELECT f.film\_id,

&#x20;      f.name,

&#x20;      f.description,

&#x20;      f.release\_date,

&#x20;      f.duration,

&#x20;      m.name AS mpa\_rating

FROM films AS f

LEFT JOIN mpa\_ratings AS m ON f.mpa\_id = m.mpa\_id;

```



\*\*3. Получение жанров конкретного фильма (например, с `film\_id = 1`):\*\*

```sql

SELECT g.genre\_id,

&#x20;      g.name

FROM film\_genres AS fg

JOIN genres AS g ON fg.genre\_id = g.genre\_id

WHERE fg.film\_id = 1;

```



\*\*4. Получение топ-10 наиболее популярных фильмов (по количеству лайков):\*\*

```sql

SELECT f.film\_id,

&#x20;      f.name,

&#x20;      COUNT(l.user\_id) AS likes\_count

FROM films AS f

LEFT JOIN likes AS l ON f.film\_id = l.film\_id

GROUP BY f.film\_id, f.name

ORDER BY likes\_count DESC

LIMIT 10;

```



\*\*5. Получение списка общих друзей пользователей с ID `1` и `2`:\*\*

```sql

SELECT u.user\_id,

&#x20;      u.login,

&#x20;      u.name

FROM friendships AS f1

JOIN friendships AS f2 ON f1.friend\_id = f2.friend\_id

JOIN users AS u ON u.user\_id = f1.friend\_id

WHERE f1.user\_id = 1

&#x20; AND f2.user\_id = 2;

```


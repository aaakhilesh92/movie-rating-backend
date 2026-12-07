# Movie Rating Backend

Spring Boot REST API for managing movies. The application uses PostgreSQL by default; configure `DB_URL`, `DB_USERNAME`,
and `DB_PASSWORD` to connect to your database. The default database URL is
`jdbc:postgresql://localhost:5432/movie_rating`.

## Movie endpoints

| Method   | Path               | Description                  |
|----------|--------------------|------------------------------|
| `GET`    | `/api/movies`      | List movies, sorted by title |
| `GET`    | `/api/movies/{id}` | Get a movie                  |
| `POST`   | `/api/movies`      | Create a movie               |
| `PUT`    | `/api/movies/{id}` | Update a movie               |
| `DELETE` | `/api/movies/{id}` | Delete a movie               |

Create and update requests require a title, release year (1888 or later), and genre. Description is optional.

```json
{
  "title": "Example Movie",
  "description": "A short synopsis",
  "releaseYear": 2024,
  "genre": "Drama"
}
```

Run tests with `mvn test`. Tests use an in-memory H2 database.

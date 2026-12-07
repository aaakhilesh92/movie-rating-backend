# Movie Rating Backend

Spring Boot REST API for managing movies and authenticated user ratings. PostgreSQL is the recommended database and is
already used by the application; its relational constraints enforce one rating per user per movie. Configure
`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to connect to your database. The default database URL is
`jdbc:postgresql://localhost:5432/movie_rating`.

Set `JWT_SECRET` to a private random value of at least 32 bytes before starting the application. Tokens expire after
one hour.

## Run with Docker

Install Docker with Docker Compose, copy `.env.local.example` to `.env.local`, then copy `.env.local` to `.env`.
Replace `JWT_SECRET` with a private random value of at least 32 bytes. The sample database password is for local
development only.

```powershell
Copy-Item .env.local.example .env.local
Copy-Item .env.local .env
docker compose up --build
```

The API is available at `http://localhost:8080` (or the `APP_PORT` configured in `.env`). Compose waits for PostgreSQL
to become healthy before starting the API, and stores database data in the persistent `postgres_data` volume.
Stop the containers with `docker compose down`; to also erase the database volume, run `docker compose down -v`.

## Movie endpoints

| Method   | Path               | Description                  | Authentication |
|----------|--------------------|------------------------------|----------------|
| `GET`    | `/api/movies`      | List movies, sorted by title | No             |
| `GET`    | `/api/movies/{id}` | Get a movie                  | No             |
| `POST`   | `/api/movies`      | Create a movie               | No             |
| `PUT`    | `/api/movies/{id}` | Update a movie               | No             |
| `DELETE` | `/api/movies/{id}` | Delete a movie               | No             |

Create and update requests require a title, release year (1888 or later), and genre. Description is optional.

```json
{
  "title": "Example Movie",
  "description": "A short synopsis",
  "releaseYear": 2024,
  "genre": "Drama"
}
```

## Authentication

| Method | Path                 | Description                    |
|--------|----------------------|--------------------------------|
| `POST` | `/api/auth/register` | Register and receive a JWT     |
| `POST` | `/api/auth/login`    | Sign in and receive a JWT      |

Both requests accept `{"email":"viewer@example.com","password":"password123"}`. Passwords must be at least eight
characters. Send the returned token on protected rating requests using
`Authorization: Bearer <accessToken>`.

## Rating endpoints

Ratings require authentication. A rating belongs to the signed-in user; clients do not submit a user ID. Each user may
rate a movie once. Stars are integers from 1 to 5.

| Method   | Path                         | Description                                      |
|----------|------------------------------|--------------------------------------------------|
| `GET`    | `/api/movies/{movieId}/ratings` | Get ratings, average, count, and your rating      |
| `POST`   | `/api/movies/{movieId}/ratings` | Rate a movie                                     |
| `GET`    | `/api/ratings/{id}`            | Get a rating                                     |
| `PUT`    | `/api/ratings/{id}`            | Update your own rating                           |
| `DELETE` | `/api/ratings/{id}`            | Delete your own rating                           |

Create and update requests use `{"stars":5}`. Creating an existing user's second rating returns `409 Conflict`; use
`PUT` to change it. The movie rating summary returns `averageRating`, `ratingCount`, `currentUserRating` (null if you
have not rated the movie), and a list of ratings. Deleting a movie also deletes its ratings.

Run tests with `mvn test`. Tests use an in-memory H2 database.

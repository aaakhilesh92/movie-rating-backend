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

The UI is available at `http://localhost:3000` (or the `FRONTEND_PORT` configured in `.env`) and the API at
`http://localhost:8080` (or `APP_PORT`). The UI supports account registration and sign-in, movie browsing and search,
1–5 star ratings, and admin movie management. Compose waits for PostgreSQL to become healthy before starting the API,
and stores database data in the persistent `postgres_data` volume.

SonarQube is available at `http://localhost:9000`; its data, extensions, and logs use persistent Docker volumes.
Stop the containers with `docker compose down`; to also erase the database and SonarQube data, run
`docker compose down -v`.

To start only SonarQube, run `docker compose up -d sonarqube`. If you already started it with
`docker run --name sonarqube -p 9000:9000 ...`, stop that container first with `docker stop sonarqube` so port 9000 is
available. Compose starts a new instance with its own persistent volumes; the old container's SonarQube data is not
automatically transferred.

For frontend development outside Docker, run `npm install` and `npm run dev` from `frontend/`. The Vite dev server is
available at `http://localhost:5173` and proxies `/api` requests to the backend at `http://localhost:8080`.

## Request logging

The API logs one line per `/api/**` request with method, path, status, and duration. Request bodies, query strings, and
authorization headers are not logged. Logs are written to the console and to the rolling `logs/movie-rating.log` file.
Each log line includes trace and span IDs for correlating logs from the same request. Docker Compose mounts `./logs`
so application log files remain available on the host. Traces are created locally and are not exported to a collector.

## Movie endpoints

| Method   | Path               | Description                  | Access                 |
|----------|--------------------|------------------------------|------------------------|
| `GET`    | `/api/movies`      | List movies, sorted by title | `USER` or `ADMIN`      |
| `GET`    | `/api/movies/{id}` | Get a movie                  | `USER` or `ADMIN`      |
| `POST`   | `/api/movies`      | Create a movie               | Admin only             |
| `PUT`    | `/api/movies/{id}` | Update a movie               | Admin only             |
| `DELETE` | `/api/movies/{id}` | Delete a movie               | Admin only             |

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

Registration accepts `{"username":"viewer1","firstName":"Alex","lastName":"Morgan","email":"viewer@example.com","password":"password123"}`.
Usernames must be 3–30 characters containing only letters, numbers, `.`, `_`, or `-`; they are stored lowercase and must be unique.
Login accepts `{"username":"viewer1","password":"password123"}`. Usernames are case-insensitive.
Passwords must be 8–32 characters.
Auth responses include username, first name, last name, email, and role (no user ID). Send the returned token on protected requests using
`Authorization: Bearer <accessToken>`. Both `USER` and `ADMIN` accounts can read movies; only `ADMIN` accounts can
create, update, or delete them.

For an existing database, add and backfill the new profile columns before starting the updated API:

```sql
ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(30);
UPDATE users SET username = 'user-' || id WHERE username IS NULL;
ALTER TABLE users ALTER COLUMN username SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_username ON users (username);
ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(100);
UPDATE users SET first_name = COALESCE(first_name, ''), last_name = COALESCE(last_name, '');
ALTER TABLE users ALTER COLUMN first_name SET NOT NULL;
ALTER TABLE users ALTER COLUMN last_name SET NOT NULL;
```

New registrations receive the `USER` role. To grant admin access, register the account first, then promote it directly
in PostgreSQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Log in again after promotion so the issued JWT contains the admin role. Send that token as a Bearer token to create,
update, or delete movies. Movie reads remain public.

## Rating endpoints

Rating endpoints require the `USER` role. Admin-only accounts cannot access ratings. A rating belongs to the
signed-in user; clients do not submit a user ID. Each user may rate a movie once. Stars are integers from 1 to 5.

| Method   | Path                         | Description                                      |
|----------|------------------------------|--------------------------------------------------|
| `GET`    | `/api/movies/{movieId}/ratings` | Get ratings, average, count, and your rating      |
| `POST`   | `/api/movies/{movieId}/ratings` | Rate a movie                                     |
| `GET`    | `/api/ratings/{id}`            | Get a rating                                     |
| `PUT`    | `/api/ratings/{id}`            | Update your own rating                           |
| `DELETE` | `/api/ratings/{id}`            | Delete your own rating                           |

Create and update requests use `{"stars":5}`. Creating an existing user's second rating returns `409 Conflict`; use
`PUT` to change it. The movie rating summary returns `averageRating`, `ratingCount`, `currentUserRating` and
`currentUserRatingId` (both null if you have not rated the movie), and a list of ratings. Deleting a movie also deletes
its ratings.

Run tests with `mvn test`. Tests use an in-memory H2 database. Run `mvn verify` to generate the JaCoCo report and
enforce the 80% minimum line-coverage requirement; open `target/site/jacoco/index.html` to view coverage details.

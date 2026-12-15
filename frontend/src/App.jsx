import { useCallback, useEffect, useMemo, useState } from "react";

const TOKEN_KEY = "reelgood_access_token";

function getErrorMessage(error) {
  return error instanceof Error ? error.message : "Something went wrong. Please try again.";
}

async function request(path, { token, ...options } = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (!response.ok) {
    const body = await response.json().catch(() => null);
    throw new Error(body?.message || body?.detail || `Request failed (${response.status})`);
  }
  if (response.status === 204) return null;
  return response.json();
}

function Stars({ value = 0, onSelect, disabled = false, size = "normal" }) {
  return (
    <div className={`stars stars-${size}`} role={onSelect ? "group" : "img"} aria-label={`${value} out of 5 stars`}>
      {[1, 2, 3, 4, 5].map((star) => (
        <button
          aria-label={`${star} star${star === 1 ? "" : "s"}`}
          className={star <= value ? "star active" : "star"}
          disabled={!onSelect || disabled}
          key={star}
          onClick={() => onSelect?.(star)}
          type="button"
        >
          ★
        </button>
      ))}
    </div>
  );
}

function AuthScreen({ onAuthenticated }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({
    username: "",
    firstName: "",
    lastName: "",
    email: "",
    password: "",
  });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  function update(event) {
    setForm({ ...form, [event.target.name]: event.target.value });
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const body = mode === "login"
        ? { username: form.username, password: form.password }
        : form;
      const result = await request(`/api/auth/${mode === "login" ? "login" : "register"}`, {
        method: "POST",
        body: JSON.stringify(body),
      });
      onAuthenticated(result);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-art">
        <div className="brand"><span className="brand-mark">R</span> reelgood</div>
        <div className="art-copy">
          <span className="eyebrow">YOUR NEXT FAVORITE FILM</span>
          <h1>Good movies.<br />Better company.</h1>
          <p>Find your next watch and see what movie lovers are saying.</p>
        </div>
        <div className="art-caption"><span>NOW SHOWING</span><strong>Stories worth sharing.</strong></div>
      </section>
      <section className="auth-panel">
        <div className="auth-box">
          <span className="eyebrow">{mode === "login" ? "WELCOME BACK" : "JOIN THE COMMUNITY"}</span>
          <h2>{mode === "login" ? "Sign in to ReelGood" : "Create your account"}</h2>
          <p className="muted">{mode === "login" ? "Your watchlist is waiting." : "A world of great films awaits."}</p>
          <form onSubmit={submit}>
            {mode === "register" && (
              <>
                <div className="form-row">
                  <label>First name<input name="firstName" required value={form.firstName} onChange={update} /></label>
                  <label>Last name<input name="lastName" required value={form.lastName} onChange={update} /></label>
                </div>
                <label>Email<input autoComplete="email" name="email" required type="email" value={form.email} onChange={update} /></label>
              </>
            )}
            <label>Username<input autoComplete="username" name="username" required value={form.username} onChange={update} /></label>
            <label>Password<input autoComplete={mode === "login" ? "current-password" : "new-password"} minLength={8} name="password" required type="password" value={form.password} onChange={update} /></label>
            {error && <div className="error-message">{error}</div>}
            <button className="button button-primary button-wide" disabled={busy} type="submit">
              {busy ? "Please wait..." : mode === "login" ? "Sign in" : "Create account"}
            </button>
          </form>
          <p className="auth-toggle">
            {mode === "login" ? "New here?" : "Already have an account?"}{" "}
            <button onClick={() => { setError(""); setMode(mode === "login" ? "register" : "login"); }} type="button">
              {mode === "login" ? "Create an account" : "Sign in"}
            </button>
          </p>
        </div>
        <span className="auth-footer">A little more magic in every movie night.</span>
      </section>
    </main>
  );
}

function MovieEditor({ movie, onClose, onSave }) {
  const [form, setForm] = useState({
    title: movie?.title || "",
    description: movie?.description || "",
    releaseYear: movie?.releaseYear || new Date().getFullYear(),
    genre: movie?.genre || "",
  });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await onSave({ ...form, releaseYear: Number(form.releaseYear) });
      onClose();
    } catch (saveError) {
      setError(getErrorMessage(saveError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section aria-labelledby="editor-title" aria-modal="true" className="modal" role="dialog">
        <button aria-label="Close dialog" className="modal-close" onClick={onClose} type="button">×</button>
        <span className="eyebrow">MOVIE LIBRARY</span>
        <h2 id="editor-title">{movie ? "Edit movie" : "Add a movie"}</h2>
        <form className="editor-form" onSubmit={submit}>
          <label>Title<input maxLength={200} required value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} /></label>
          <div className="form-row">
            <label>Release year<input max="9999" min="1888" required type="number" value={form.releaseYear} onChange={(event) => setForm({ ...form, releaseYear: event.target.value })} /></label>
            <label>Genre<input maxLength={100} required value={form.genre} onChange={(event) => setForm({ ...form, genre: event.target.value })} /></label>
          </div>
          <label>Description<textarea maxLength={2000} rows="4" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} /></label>
          {error && <div className="error-message">{error}</div>}
          <button className="button button-primary button-wide" disabled={busy} type="submit">{busy ? "Saving..." : "Save movie"}</button>
        </form>
      </section>
    </div>
  );
}

function MovieCard({ movie, summary, onRate, onRemoveRating, onEdit, onDelete, isAdmin, busy }) {
  const [showRatings, setShowRatings] = useState(false);
  const rating = summary?.currentUserRating || 0;
  return (
    <article className="movie-card">
      <div className={`movie-poster poster-${movie.id % 6}`}>
        <span className="poster-orbit orbit-one" /><span className="poster-orbit orbit-two" />
        <span className="poster-year">{movie.releaseYear}</span>
        <span className="poster-initial">{movie.title.slice(0, 1).toUpperCase()}</span>
        <span className="poster-genre">{movie.genre}</span>
      </div>
      <div className="movie-content">
        <div className="movie-heading">
          <div><span className="eyebrow movie-genre">{movie.genre} · {movie.releaseYear}</span><h3>{movie.title}</h3></div>
          <span className="rating-badge">★ {summary?.averageRating ? summary.averageRating.toFixed(1) : "—"}</span>
        </div>
        <p className="movie-description">{movie.description || "A story waiting to be discovered."}</p>
        {!isAdmin && <>
          <div className="rating-summary"><Stars value={Math.round(summary?.averageRating || 0)} size="small" /><span>{summary?.ratingCount || 0} ratings</span></div>
          <div className="your-rating">
            <span>{rating ? "YOUR RATING" : "RATE THIS MOVIE"}</span>
            <Stars disabled={busy} onSelect={(stars) => onRate(movie, summary, stars)} value={rating} />
          </div>
          {rating > 0 && <button className="remove-rating" disabled={busy} onClick={() => onRemoveRating(movie, summary)} type="button">Remove my rating</button>}
          <button className="ratings-link" onClick={() => setShowRatings(!showRatings)} type="button">
            {showRatings ? "Hide community ratings" : "See community ratings"} <span>{showRatings ? "−" : "+"}</span>
          </button>
          {showRatings && (
            <div className="community-ratings">
              {summary?.ratings?.length ? summary.ratings.slice(0, 4).map((item) => (
                <div className="community-rating" key={item.id}>
                  <span>Movie fan</span><Stars size="small" value={item.stars} /><time>{new Date(item.createdAt).toLocaleDateString()}</time>
                </div>
              )) : <p className="muted">Be the first to rate this movie.</p>}
            </div>
          )}
        </>}
        {isAdmin && (
          <div className="admin-actions">
            <button className="text-button" onClick={() => onEdit(movie)} type="button">Edit</button>
            <button className="text-button danger-text" onClick={() => onDelete(movie)} type="button">Delete</button>
          </div>
        )}
      </div>
    </article>
  );
}

function Dashboard({ token, user, onSignOut }) {
  const [movies, setMovies] = useState([]);
  const [summaries, setSummaries] = useState({});
  const [query, setQuery] = useState("");
  const [genre, setGenre] = useState("All genres");
  const [editorMovie, setEditorMovie] = useState(undefined);
  const [busyMovie, setBusyMovie] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const isAdmin = user.role === "ADMIN";

  const loadMovies = useCallback(async () => {
    setError("");
    setLoading(true);
    try {
      const movieList = await request("/api/movies", { token });
      const entries = await Promise.all(movieList.map(async (movie) => {
        try {
          return [movie.id, await request(`/api/movies/${movie.id}/ratings`, { token })];
        } catch {
          return [movie.id, null];
        }
      }));
      setMovies(movieList);
      setSummaries(Object.fromEntries(entries));
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => { loadMovies(); }, [loadMovies]);

  const genres = useMemo(() => ["All genres", ...new Set(movies.map((movie) => movie.genre).filter(Boolean))], [movies]);
  const visibleMovies = useMemo(() => movies.filter((movie) => (
    (genre === "All genres" || movie.genre === genre)
    && movie.title.toLowerCase().includes(query.toLowerCase())
  )), [genre, movies, query]);

  async function saveMovie(payload, movie = null) {
    const path = movie ? `/api/movies/${movie.id}` : "/api/movies";
    await request(path, { token, method: movie ? "PUT" : "POST", body: JSON.stringify(payload) });
    await loadMovies();
  }

  async function deleteMovie(movie) {
    if (!window.confirm(`Delete "${movie.title}" and its ratings?`)) return;
    setError("");
    try {
      await request(`/api/movies/${movie.id}`, { token, method: "DELETE" });
      await loadMovies();
    } catch (deleteError) {
      setError(getErrorMessage(deleteError));
    }
  }

  async function rateMovie(movie, summary, stars) {
    setBusyMovie(movie.id);
    setError("");
    try {
      const existingId = summary?.currentUserRatingId;
      await request(existingId ? `/api/ratings/${existingId}` : `/api/movies/${movie.id}/ratings`, {
        token,
        method: existingId ? "PUT" : "POST",
        body: JSON.stringify({ stars }),
      });
      const updatedSummary = await request(`/api/movies/${movie.id}/ratings`, { token });
      setSummaries((current) => ({ ...current, [movie.id]: updatedSummary }));
    } catch (rateError) {
      setError(getErrorMessage(rateError));
    } finally {
      setBusyMovie(null);
    }
  }

  async function removeRating(movie, summary) {
    if (!summary?.currentUserRatingId) return;
    setBusyMovie(movie.id);
    setError("");
    try {
      await request(`/api/ratings/${summary.currentUserRatingId}`, { token, method: "DELETE" });
      const updatedSummary = await request(`/api/movies/${movie.id}/ratings`, { token });
      setSummaries((current) => ({ ...current, [movie.id]: updatedSummary }));
    } catch (removeError) {
      setError(getErrorMessage(removeError));
    } finally {
      setBusyMovie(null);
    }
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#top"><span className="brand-mark">R</span> reelgood</a>
        <nav className="top-nav"><a className="active" href="#library">Discover</a><a href="#library">My ratings</a></nav>
        <div className="profile-menu"><span className="avatar">{user.firstName?.slice(0, 1) || user.username.slice(0, 1)}</span><span className="profile-name">{user.firstName || user.username}</span><button className="signout-button" onClick={onSignOut} type="button">Sign out</button></div>
      </header>
      <main id="top">
        <section className="hero">
          <div className="hero-content">
            <span className="eyebrow hero-eyebrow">THE MOVIE CLUB</span>
            <h1>Find a film<br />that <em>feels like you.</em></h1>
            <p>Browse the collection, share your rating, and find your next favorite story.</p>
            <a className="button button-light" href="#library">Explore movies <span>↓</span></a>
          </div>
          <div aria-hidden="true" className="hero-art"><div className="hero-disc"><span>RG</span></div><div className="hero-film film-one" /><div className="hero-film film-two" /><span className="hero-spark spark-one">✦</span><span className="hero-spark spark-two">✦</span><span className="hero-art-label">A WORLD OF STORIES</span></div>
          <div className="hero-bottom"><span>CURATED FOR YOUR NEXT MOVIE NIGHT</span><span>SCROLL TO DISCOVER ↓</span></div>
        </section>
        <section className="library-section" id="library">
          <div className="section-heading">
            <div><span className="eyebrow">PICK YOUR NEXT WATCH</span><h2>Explore the collection<span className="accent-dot">.</span></h2></div>
            <div className="library-tools">
              <label className="search-box"><span>⌕</span><input aria-label="Search movies" onChange={(event) => setQuery(event.target.value)} placeholder="Search movies..." value={query} /></label>
              <select aria-label="Filter by genre" onChange={(event) => setGenre(event.target.value)} value={genre}>{genres.map((item) => <option key={item}>{item}</option>)}</select>
              {isAdmin && <button className="button button-primary add-button" onClick={() => setEditorMovie(null)} type="button"><span>＋</span> Add movie</button>}
            </div>
          </div>
          {error && <div className="error-banner"><span>{error}</span><button onClick={() => setError("")} type="button">Dismiss</button></div>}
          {loading ? <div className="loading-state"><span className="loader" /> Loading your movie collection...</div>
            : visibleMovies.length ? <div className="movie-grid">
              {visibleMovies.map((movie) => <MovieCard
                busy={busyMovie === movie.id}
                isAdmin={isAdmin}
                key={movie.id}
                movie={movie}
                onDelete={deleteMovie}
                onEdit={(selectedMovie) => setEditorMovie(selectedMovie)}
                onRate={rateMovie}
                onRemoveRating={removeRating}
                summary={summaries[movie.id]}
              />)}
            </div> : <div className="empty-state"><span>◌</span><h3>No movies found</h3><p>Try a different title or genre.</p></div>}
          {isAdmin && <p className="admin-note">ADMIN MODE <span>·</span> You can manage the movie collection</p>}
        </section>
        <footer className="footer"><a className="brand" href="#top"><span className="brand-mark">R</span> reelgood</a><span>Made for people who love a good story.</span><span>© 2026 REELGOOD</span></footer>
      </main>
      {editorMovie !== undefined && <MovieEditor
        movie={editorMovie}
        onClose={() => setEditorMovie(undefined)}
        onSave={(payload) => saveMovie(payload, editorMovie)}
      />}
    </div>
  );
}

export default function App() {
  const [session, setSession] = useState(() => {
    const token = localStorage.getItem(TOKEN_KEY);
    const savedUser = localStorage.getItem("reelgood_user");
    if (!token || !savedUser) return null;
    try { return { token, user: JSON.parse(savedUser) }; } catch { return null; }
  });

  function authenticate(result) {
    localStorage.setItem(TOKEN_KEY, result.accessToken);
    localStorage.setItem("reelgood_user", JSON.stringify(result.user));
    setSession({ token: result.accessToken, user: result.user });
  }

  function signOut() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem("reelgood_user");
    setSession(null);
  }

  return session
    ? <Dashboard key={session.user.username} token={session.token} user={session.user} onSignOut={signOut} />
    : <AuthScreen onAuthenticated={authenticate} />;
}

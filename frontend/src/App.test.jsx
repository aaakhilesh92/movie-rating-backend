import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import App from "./App.jsx";

function jsonResponse(body, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body,
  };
}

function mockFetch(routes) {
  const fetchMock = vi.fn(async (path, options = {}) => {
    const method = options.method || "GET";
    const route = routes[`${method} ${path}`];
    if (!route) throw new Error(`Unexpected request: ${method} ${path}`);
    return typeof route === "function" ? route(options) : route;
  });
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

const movies = [
  { id: 1, title: "The Matrix", description: "A sci-fi story", releaseYear: 1999, genre: "Sci-Fi" },
  { id: 2, title: "Amelie", description: "", releaseYear: 2001, genre: "Drama" },
];

const user = {
  username: "viewer",
  firstName: "Alex",
  lastName: "Morgan",
  role: "USER",
};

function movieSummary(overrides = {}) {
  return {
    averageRating: 4.5,
    ratingCount: 2,
    currentUserRating: null,
    currentUserRatingId: null,
    ratings: [],
    ...overrides,
  };
}

describe("ReelGood app", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it("registers, filters movies, shows community ratings, and creates and removes a rating", async () => {
    let matrixSummary = movieSummary({
      ratings: [{ id: 10, stars: 5, createdAt: "2026-01-02T00:00:00Z" }],
    });
    const fetchMock = mockFetch({
      "POST /api/auth/register": jsonResponse({
        accessToken: "user-token",
        user,
      }),
      "GET /api/movies": jsonResponse(movies),
      "GET /api/movies/1/ratings": () => jsonResponse(matrixSummary),
      "GET /api/movies/2/ratings": jsonResponse(movieSummary({ averageRating: 0, ratingCount: 0 })),
      "POST /api/movies/1/ratings": (options) => {
        const { stars } = JSON.parse(options.body);
        matrixSummary = movieSummary({
          averageRating: 5,
          ratingCount: 3,
          currentUserRating: stars,
          currentUserRatingId: 41,
        });
        return jsonResponse({ id: 41, stars });
      },
      "DELETE /api/ratings/41": () => {
        matrixSummary = movieSummary({ averageRating: 4.5, ratingCount: 2 });
        return jsonResponse(null, 204);
      },
    });

    render(<App />);
    fireEvent.click(screen.getByRole("button", { name: "Create an account" }));
    fireEvent.change(screen.getByLabelText("First name"), { target: { value: "Alex" } });
    fireEvent.change(screen.getByLabelText("Last name"), { target: { value: "Morgan" } });
    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "alex@example.com" } });
    fireEvent.change(screen.getByLabelText("Username"), { target: { value: "viewer" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "password123" } });
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));

    expect(await screen.findByText("The Matrix")).toBeTruthy();
    expect(localStorage.getItem("reelgood_access_token")).toBe("user-token");

    const amelieCard = screen.getAllByRole("article").find((card) => card.textContent.includes("Amelie"));
    fireEvent.click(within(amelieCard).getByRole("button", { name: /See community ratings/ }));
    expect(screen.getByText("Be the first to rate this movie.")).toBeTruthy();

    fireEvent.change(screen.getByLabelText("Search movies"), { target: { value: "matrix" } });
    expect(screen.getByText("The Matrix")).toBeTruthy();
    expect(screen.queryByText("Amelie")).toBeNull();
    fireEvent.change(screen.getByLabelText("Search movies"), { target: { value: "" } });
    fireEvent.change(screen.getByLabelText("Filter by genre"), { target: { value: "Sci-Fi" } });

    const matrixCard = screen.getByRole("article");
    fireEvent.click(within(matrixCard).getByRole("button", { name: /See community ratings/ }));
    expect(screen.getByText("Movie fan")).toBeTruthy();
    fireEvent.click(within(matrixCard).getByRole("button", { name: /Hide community ratings/ }));

    const fiveStarButtons = within(matrixCard).getAllByRole("button", { name: "5 stars" });
    fireEvent.click(fiveStarButtons.find((button) => !button.disabled));
    expect(await screen.findByText("YOUR RATING")).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/movies/1/ratings",
      expect.objectContaining({ method: "POST", body: JSON.stringify({ stars: 5 }) }),
    );

    fireEvent.click(screen.getByRole("button", { name: "Remove my rating" }));
    expect(await screen.findByText("RATE THIS MOVIE")).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/ratings/41",
      expect.objectContaining({ method: "DELETE" }),
    );
  });

  it("displays the authentication error when login fails", async () => {
    mockFetch({
      "POST /api/auth/login": jsonResponse({ message: "Invalid username or password" }, 401),
    });

    render(<App />);
    fireEvent.change(screen.getByLabelText("Username"), { target: { value: "viewer" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "wrongpass" } });
    fireEvent.click(screen.getByRole("button", { name: "Sign in" }));

    expect(await screen.findByText("Invalid username or password")).toBeTruthy();
  });

  it("lets admins add, edit, delete movies, and sign out", async () => {
    localStorage.setItem("reelgood_access_token", "admin-token");
    localStorage.setItem("reelgood_user", JSON.stringify({ ...user, role: "ADMIN" }));
    let currentMovies = [{ ...movies[0], title: "Old title" }];

    const fetchMock = mockFetch({
      "GET /api/movies": () => jsonResponse(currentMovies),
      "GET /api/movies/1/ratings": jsonResponse({ message: "Forbidden" }, 403),
      "GET /api/movies/2/ratings": jsonResponse({ message: "Forbidden" }, 403),
      "POST /api/movies": (options) => {
        const created = { id: 2, ...JSON.parse(options.body) };
        currentMovies = [...currentMovies, created];
        return jsonResponse(created);
      },
      "PUT /api/movies/1": (options) => {
        const updated = { id: 1, ...JSON.parse(options.body) };
        currentMovies = currentMovies.map((movie) => movie.id === 1 ? updated : movie);
        return jsonResponse(updated);
      },
      "DELETE /api/movies/1": () => {
        currentMovies = currentMovies.filter((movie) => movie.id !== 1);
        return jsonResponse(null, 204);
      },
      "DELETE /api/movies/2": () => {
        currentMovies = currentMovies.filter((movie) => movie.id !== 2);
        return jsonResponse(null, 204);
      },
    });
    vi.spyOn(window, "confirm").mockReturnValue(true);

    render(<App />);
    fireEvent.click(await screen.findByRole("button", { name: /Add movie/ }));
    fireEvent.click(screen.getByRole("button", { name: "Close dialog" }));

    fireEvent.click(screen.getByRole("button", { name: /Add movie/ }));
    fireEvent.change(screen.getByLabelText("Title"), { target: { value: "New film" } });
    fireEvent.change(screen.getByLabelText("Release year"), { target: { value: "2024" } });
    fireEvent.change(screen.getByLabelText("Genre"), { target: { value: "Drama" } });
    fireEvent.change(screen.getByLabelText("Description"), { target: { value: "A new story" } });
    fireEvent.click(screen.getByRole("button", { name: "Save movie" }));
    expect(await screen.findByText("New film")).toBeTruthy();

    const oldMovieCard = screen.getAllByRole("article").find((card) => card.textContent.includes("Old title"));
    fireEvent.click(within(oldMovieCard).getByRole("button", { name: "Edit" }));
    fireEvent.change(screen.getByLabelText("Title"), { target: { value: "Updated film" } });
    fireEvent.click(screen.getByRole("button", { name: "Save movie" }));
    expect(await screen.findByText("Updated film")).toBeTruthy();

    const updatedMovieCard = screen.getAllByRole("article").find((card) => card.textContent.includes("Updated film"));
    fireEvent.click(within(updatedMovieCard).getByRole("button", { name: "Delete" }));
    expect(await screen.findByText("New film")).toBeTruthy();

    const newMovieCard = screen.getAllByRole("article").find((card) => card.textContent.includes("New film"));
    fireEvent.click(within(newMovieCard).getByRole("button", { name: "Delete" }));
    expect(await screen.findByText("No movies found")).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/movies/1",
      expect.objectContaining({ method: "DELETE" }),
    );

    fireEvent.click(screen.getByRole("button", { name: "Sign out" }));
    expect(screen.getByRole("heading", { name: "Sign in to ReelGood" })).toBeTruthy();
    expect(localStorage.getItem("reelgood_access_token")).toBeNull();
    expect(localStorage.getItem("reelgood_user")).toBeNull();
  });
});

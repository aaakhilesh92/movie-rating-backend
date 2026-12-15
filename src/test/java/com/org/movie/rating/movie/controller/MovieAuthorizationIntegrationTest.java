package com.org.movie.rating.movie.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MovieAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void onlyAdminsCanCreateUpdateAndDeleteMovies() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        String registerBody = """
                {"username":"%s","firstName":"Test","lastName":"User","email":"%s","password":"password123"}
                """.formatted(username, email);
        JsonNode registration = responseJson(mockMvc.perform(post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content(registerBody))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(registration.path("user").path("username").asText()).isEqualTo(username);
        assertThat(registration.path("user").path("firstName").asText()).isEqualTo("Test");
        assertThat(registration.path("user").path("lastName").asText()).isEqualTo("User");
        assertThat(registration.path("user").has("id")).isFalse();
        String userToken = registration.get("accessToken").asText();

        mockMvc.perform(get("/api/movies")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/movies").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/movies")
                .contentType(APPLICATION_JSON)
                .content(movieBody()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/movies")
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content(movieBody()))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/movies/1")
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content(movieBody()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/movies/1")
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());

        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE email = ?", email);
        String loginBody = """
                {"username":"%s","password":"password123"}
                """.formatted(username.toUpperCase());
        JsonNode login = responseJson(mockMvc.perform(post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content(loginBody))
                .andExpect(status().isOk())
                .andReturn());
        String adminToken = login.get("accessToken").asText();

        mockMvc.perform(get("/api/movies").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        MvcResult createdResult = mockMvc.perform(post("/api/movies")
                .header("Authorization", bearer(adminToken))
                .contentType(APPLICATION_JSON)
                .content(movieBody()))
                .andExpect(status().isCreated())
                .andReturn();
        long movieId = responseJson(createdResult).get("id").asLong();

        MvcResult ratingResult = mockMvc.perform(post("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":5}
                        """))
                .andExpect(status().isCreated())
                .andReturn();
        long ratingId = responseJson(ratingResult).get("id").asLong();

        mockMvc.perform(get("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/ratings/{id}", ratingId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":4}
                        """))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":6}
                        """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/ratings/{id}", ratingId)
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":3}
                        """))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/ratings/{id}", ratingId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/ratings/{id}", ratingId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/movies/{movieId}/ratings", 99999L)
                .header("Authorization", bearer(userToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":3}
                        """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(adminToken))
                .contentType(APPLICATION_JSON)
                .content("""
                        {"stars":4}
                        """))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ratings/{id}", ratingId)
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/movies/{movieId}/ratings", movieId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/movies/{id}", movieId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/movies/{id}", movieId)
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/movies/{id}", movieId)
                .header("Authorization", bearer(adminToken))
                .contentType(APPLICATION_JSON)
                .content(movieBody()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/movies/{id}", movieId)
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/movies/{id}", movieId)
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void authenticationAndValidationErrorsHaveExpectedStatuses() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String username = "auth-" + UUID.randomUUID().toString().substring(0, 8);
        String registerBody = """
                {"username":"%s","firstName":"Test","lastName":"User","email":"%s","password":"password123"}
                """.formatted(username, email);

        mockMvc.perform(post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"username":"x","firstName":"","lastName":"User","email":"bad-email","password":"short"}
                        """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"username":"missing-user","password":"password123"}
                        """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content(registerBody))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content(registerBody))
                .andExpect(status().isConflict());

        String duplicateUsernameBody = """
                {"username":"%s","firstName":"Test","lastName":"User","email":"%s","password":"password123"}
                """.formatted(username.toUpperCase(), UUID.randomUUID() + "@example.com");
        mockMvc.perform(post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content(duplicateUsernameBody))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"username":"%s","password":"wrong-password"}
                        """.formatted(username)))
                .andExpect(status().isUnauthorized());

        JsonNode login = responseJson(mockMvc.perform(post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"username":"%s","password":"password123"}
                        """.formatted(username)))
                .andExpect(status().isOk())
                .andReturn());
        String userToken = login.get("accessToken").asText();

        mockMvc.perform(get("/api/movies/99999")
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/ratings/99999")
                .header("Authorization", bearer(userToken)))
                .andExpect(status().isNotFound());
    }

    private JsonNode responseJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String movieBody() {
        return """
                {
                  "title": "Authorization Test",
                  "description": "Movie CRUD authorization test",
                  "releaseYear": 2024,
                  "genre": "Drama"
                }
                """;
    }
}

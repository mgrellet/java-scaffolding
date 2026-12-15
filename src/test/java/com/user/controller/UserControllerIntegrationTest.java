package com.user.controller;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.user.repository.UserRepository;
import com.user.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class UserControllerIntegrationTest extends IntegrationTestBase {

    @Autowired private UserRepository userRepository;

    @Autowired private PasswordEncoder passwordEncoder;

    private String storedPassword(long id) {
        return jdbc.queryForObject("SELECT password FROM users WHERE id = ?", String.class, id);
    }

    // Pokemon has no repository, so its rows are checked with plain SQL.
    @Autowired private JdbcTemplate jdbc;

    // ---- helpers (test data lives here, not in the base class) ----

    private void stubPokemon(int id, String name) {
        POKEAPI.stubFor(
                get(urlPathEqualTo("/api/v2/pokemon/" + id))
                        .willReturn(
                                aResponse()
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"id\":"
                                                        + id
                                                        + ",\"name\":\""
                                                        + name
                                                        + "\",\"weight\":69}")));
    }

    private static String userJson(String email, String pokemonIds) {
        return """
        {"firstName":"John","lastName":"Doe","email":"%s","password":"123456"%s}
        """
                .formatted(email, pokemonIds == null ? "" : ",\"pokemonIds\":" + pokemonIds);
    }

    private long createUser(String email, String pokemonIds) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/users")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(userJson(email, pokemonIds)))
                        .andExpect(status().isCreated())
                        .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    // ---- GET /api/v1/users ----

    @Test
    void listReturnsFirstPageWithDefaults() throws Exception {
        createUser("a@example.com", null);
        createUser("b@example.com", null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].email").value("a@example.com"))
                .andExpect(jsonPath("$.content[1].email").value("b@example.com"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPaginatesAndReturnsPokemonsOfEachUser() throws Exception {
        stubPokemon(1, "bulbasaur");
        stubPokemon(4, "charmander");
        createUser("a@example.com", "[1]");
        createUser("b@example.com", "[4]");
        createUser("c@example.com", null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].pokemons[0].name").value("bulbasaur"))
                .andExpect(jsonPath("$.content[1].pokemons[0].name").value("charmander"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?page=1&size=2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].email").value("c@example.com"))
                .andExpect(jsonPath("$.content[0].pokemons.length()").value(0));
    }

    @Test
    void listCanBeSorted() throws Exception {
        createUser("a@example.com", null);
        createUser("b@example.com", null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?sort=email,desc"))
                .andExpect(jsonPath("$.content[0].email").value("b@example.com"))
                .andExpect(jsonPath("$.content[1].email").value("a@example.com"));
    }

    @Test
    void listCapsThePageSize() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?size=1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void listRejectsSortingByNonWhitelistedField() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?sort=password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT"));
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?sort=doesNotExist"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listBeyondLastPageReturnsEmptyContent() throws Exception {
        createUser("a@example.com", null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?page=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---- GET /api/v1/users/{id} ----

    @Test
    void getByIdReturnsUserWithPokemonNamesFromMock() throws Exception {
        stubPokemon(1, "bulbasaur");
        stubPokemon(4, "charmander");
        long id = createUser("a@example.com", "[1,4]");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@example.com"))
                .andExpect(jsonPath("$.pokemons.length()").value(2))
                .andExpect(jsonPath("$.pokemons[?(@.id==1)].name").value("bulbasaur"))
                .andExpect(jsonPath("$.pokemons[?(@.id==4)].name").value("charmander"));
    }

    @Test
    void getByIdReturns404AndDoesNotCallPokeApi() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

        POKEAPI.verify(0, getRequestedFor(urlPathEqualTo("/api/v2/pokemon/999")));
        assertThat(POKEAPI.getAllServeEvents()).isEmpty();
    }

    // ---- POST /api/v1/users ----

    @Test
    void createPersistsUserAndPokemons() throws Exception {
        stubPokemon(25, "pikachu");

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", "[25]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.pokemons[0].name").value("pikachu"))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(userRepository.existsByEmail("a@example.com")).isTrue();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT name FROM pokemons WHERE pokemon_id = 25", String.class))
                .isEqualTo("pikachu");
    }

    @Test
    void createWithoutPokemonIdsWorks() throws Exception {
        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pokemons.length()").value(0));
    }

    @Test
    void createWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"\",\"lastName\":\"Doe\",\"email\":\"nope\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void createWithDuplicateEmailReturns409() throws Exception {
        createUser("a@example.com", null);

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void createWithUnknownPokemonReturns400AndPersistsNothing() throws Exception {
        POKEAPI.stubFor(
                get(urlPathEqualTo("/api/v2/pokemon/9999"))
                        .willReturn(aResponse().withStatus(404)));

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", "[9999]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("POKEMON_NOT_FOUND"));

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void createReturns502WhenPokeApiFails() throws Exception {
        POKEAPI.stubFor(
                get(urlPathEqualTo("/api/v2/pokemon/1")).willReturn(aResponse().withStatus(500)));

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", "[1]")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("EXTERNAL_SERVICE_ERROR"));
    }

    @Test
    void createReturns502WhenPokeApiIsSlowerThanReadTimeout() throws Exception {
        // test profile sets spring.http.clients.read-timeout=500ms
        POKEAPI.stubFor(
                get(urlPathEqualTo("/api/v2/pokemon/1"))
                        .willReturn(
                                aResponse()
                                        .withFixedDelay(2000)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"id\":1,\"name\":\"bulbasaur\"}")));

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(userJson("a@example.com", "[1]")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("EXTERNAL_SERVICE_ERROR"));

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void unknownRouteReturns404NotServerError() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/nope"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(delete("/api/v1/users")).andExpect(status().isMethodNotAllowed());
    }

    // ---- PUT /api/v1/users/{id} ----

    @Test
    void updateReplacesFieldsAndPokemons() throws Exception {
        stubPokemon(1, "bulbasaur");
        stubPokemon(7, "squirtle");
        long id = createUser("a@example.com", "[1]");

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"Jane\",\"lastName\":\"Roe\",\"email\":\"jane@example.com\",\"pokemonIds\":[7]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.pokemons.length()").value(1))
                .andExpect(jsonPath("$.pokemons[0].name").value("squirtle"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM pokemons", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void updateKeepingOwnEmailIsAllowed() throws Exception {
        long id = createUser("a@example.com", null);

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"Jane\",\"lastName\":\"Roe\",\"email\":\"a@example.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateWithAnotherUsersEmailReturns409() throws Exception {
        createUser("a@example.com", null);
        long id = createUser("b@example.com", null);

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"Jane\",\"lastName\":\"Roe\",\"email\":\"a@example.com\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void updateUnknownUserReturns404() throws Exception {
        mockMvc.perform(
                        put("/api/v1/users/{id}", 999)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"Jane\",\"lastName\":\"Roe\",\"email\":\"jane@example.com\"}"))
                .andExpect(status().isNotFound());
    }

    // ---- actuator ----

    @Test
    void healthEndpointReportsUpWithDatabase() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/health/readiness"))
                .andExpect(status().isOk());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/env"))
                .andExpect(status().isNotFound());
        mockMvc.perform(MockMvcRequestBuilders.get("/actuator/beans"))
                .andExpect(status().isNotFound());
    }

    // ---- passwords ----

    @Test
    void createStoresPasswordHashedAndNeverReturnsIt() throws Exception {
        long id = createUser("a@example.com", null);

        String stored = storedPassword(id);
        assertThat(stored).isNotEqualTo("123456").startsWith("$2");
        assertThat(passwordEncoder.matches("123456", stored)).isTrue();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users"))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void updateWithPasswordReplacesTheHash() throws Exception {
        long id = createUser("a@example.com", null);
        String before = storedPassword(id);

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"John\",\"lastName\":\"Doe\",\"email\":\"a@example.com\",\"password\":\"654321\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());

        String after = storedPassword(id);
        assertThat(after).isNotEqualTo(before);
        assertThat(passwordEncoder.matches("654321", after)).isTrue();
        assertThat(passwordEncoder.matches("123456", after)).isFalse();
    }

    @Test
    void updateWithoutPasswordKeepsTheCurrentOne() throws Exception {
        long id = createUser("a@example.com", null);
        String before = storedPassword(id);

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"Jane\",\"lastName\":\"Doe\",\"email\":\"a@example.com\"}"))
                .andExpect(status().isOk());

        assertThat(storedPassword(id)).isEqualTo(before);
    }

    @Test
    void updateWithTooShortPasswordReturns400() throws Exception {
        long id = createUser("a@example.com", null);

        mockMvc.perform(
                        put("/api/v1/users/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"firstName\":\"John\",\"lastName\":\"Doe\",\"email\":\"a@example.com\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---- DELETE /api/v1/users/{id} ----

    @Test
    void deleteRemovesUserAndItsPokemons() throws Exception {
        stubPokemon(1, "bulbasaur");
        long id = createUser("a@example.com", "[1]");

        mockMvc.perform(delete("/api/v1/users/{id}", id)).andExpect(status().isNoContent());

        assertThat(userRepository.count()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pokemons", Integer.class)).isZero();
    }

    @Test
    void deleteUnknownUserReturns404() throws Exception {
        mockMvc.perform(delete("/api/v1/users/{id}", 999)).andExpect(status().isNotFound());
    }
}

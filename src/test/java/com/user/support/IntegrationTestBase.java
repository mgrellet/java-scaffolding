package com.user.support;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Boots the full app against a throwaway Postgres (Testcontainers) and a WireMock server standing
 * in for PokeAPI. Tables are truncated and WireMock is reset before every test. Stubs and test data
 * belong in the tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:15").withDatabaseName("user_test");

    protected static final WireMockServer POKEAPI =
            new WireMockServer(WireMockConfiguration.options().dynamicPort());

    static {
        POSTGRES.start();
        POKEAPI.start();
    }

    @DynamicPropertySource
    static void pokeApiProperties(DynamicPropertyRegistry registry) {
        registry.add("pokeapi.url", () -> POKEAPI.baseUrl() + "/api/v2/pokemon/");
    }

    @Autowired protected MockMvc mockMvc;

    @Autowired private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanState() {
        jdbcTemplate.execute("TRUNCATE TABLE pokemons, users RESTART IDENTITY CASCADE");
        POKEAPI.resetAll();
    }
}

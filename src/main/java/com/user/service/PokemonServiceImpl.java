package com.user.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.user.dto.PokemonDto;
import com.user.exceptions.ExternalServiceException;
import com.user.exceptions.PokemonNotFoundException;

@Service
public class PokemonServiceImpl implements PokemonClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final WebClient webClient;

    @Value("${pokeapi.url}")
    private String pokemonApiUrl;

    public PokemonServiceImpl(WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public PokemonDto getPokemonById(Integer id) {
        return getPokemonFromApi(id.toString());
    }

    @Override
    public PokemonDto getPokemonByName(String name) {
        return getPokemonFromApi(name);
    }

    private PokemonDto getPokemonFromApi(String param) {
        try {
            return webClient.get()
                    .uri(pokemonApiUrl + param)
                    .retrieve()
                    .bodyToMono(PokemonDto.class)
                    .block(TIMEOUT);
        } catch (WebClientResponseException.NotFound e) {
            throw new PokemonNotFoundException("Pokemon not found: " + param);
        } catch (RuntimeException e) {
            throw new ExternalServiceException("PokeAPI unavailable", e);
        }
    }
}

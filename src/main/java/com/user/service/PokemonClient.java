package com.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.user.dto.PokemonDto;
import com.user.exceptions.ExternalServiceException;
import com.user.exceptions.PokemonNotFoundException;

/** HTTP client for PokeAPI. */
@Component
public class PokemonClient {

    private final RestClient restClient;
    private final String pokemonApiUrl;

    public PokemonClient(RestClient restClient, @Value("${pokeapi.url}") String pokemonApiUrl) {
        this.restClient = restClient;
        this.pokemonApiUrl = pokemonApiUrl;
    }

    public PokemonDto getPokemonById(Integer id) {
        return getPokemonFromApi(id.toString());
    }

    public PokemonDto getPokemonByName(String name) {
        return getPokemonFromApi(name);
    }

    private PokemonDto getPokemonFromApi(String param) {
        try {
            return restClient.get()
                    .uri(pokemonApiUrl + param)
                    .retrieve()
                    .body(PokemonDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new PokemonNotFoundException("Pokemon not found: " + param);
        } catch (RestClientException e) {
            throw new ExternalServiceException("PokeAPI unavailable", e);
        }
    }
}

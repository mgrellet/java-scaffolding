package com.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import com.user.dto.PokemonDto;

@Service
public class PokemonServiceImpl implements PokemonClient {

    private final WebClient webClient;

    @Value("${pokeapi.url}")
    private String POKEMON_API_URL;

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
        return webClient.get()
                .uri(POKEMON_API_URL + param)
                .retrieve()
                .bodyToMono(PokemonDto.class)
                .block();
    }


}

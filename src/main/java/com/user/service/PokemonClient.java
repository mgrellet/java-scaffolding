package com.user.service;

import com.user.dto.PokemonDto;

public interface PokemonClient {

    PokemonDto getPokemonById(Integer id);

    PokemonDto getPokemonByName(String name);
}

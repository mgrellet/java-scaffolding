package com.user.mapper;

import com.user.dto.PokemonDto;
import com.user.entity.Pokemon;

public class PokemonMapper {
    public static Pokemon toEntity(PokemonDto pokemonDto) {
        return new Pokemon(pokemonDto.id(), pokemonDto.name());
    }

    public static PokemonDto toDto(Pokemon pokemon) {
        return new PokemonDto(pokemon.getPokemonId(), pokemon.getName());
    }
}

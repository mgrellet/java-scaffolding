package com.user.mapper;

import com.user.dto.CreateUserDto;
import com.user.dto.PokemonDto;
import com.user.dto.UserDto;
import com.user.entity.Pokemon;
import com.user.entity.User;
import java.util.List;

public class UserMapper {
    public static User toEntity(CreateUserDto createUserDto, List<PokemonDto> pokemonDtos) {
        User user =
                new User(
                        createUserDto.firstName(),
                        createUserDto.lastName(),
                        createUserDto.email(),
                        createUserDto.password());

        pokemonDtos.forEach(pokemonDto -> {
            Pokemon pokemon = PokemonMapper.toEntity(pokemonDto);
            user.addPokemon(pokemon);
        });

        return user;
    }

    public static UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPokemons() == null
                        ? List.of()
                        : user.getPokemons().stream().map(PokemonMapper::toDto).toList());
    }
}

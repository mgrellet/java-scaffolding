package com.user.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "User response")
public record UserDto(
        @Schema(description = "User ID", example = "1") Long id,
        @Schema(description = "First name", example = "John") String firstName,
        @Schema(description = "Last name", example = "Doe") String lastName,
        @Schema(description = "Email", example = "john.doe@example.com") String email,
        @Schema(description = "Pokemons", example = "[1, 2, 3]") List<PokemonDto> pokemons) {

}

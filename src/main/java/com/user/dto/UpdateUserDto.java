package com.user.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Update user request")
public record UpdateUserDto(
        @Schema(description = "First name", example = "John") @NotBlank String firstName,
        @Schema(description = "Last name", example = "Doe") @NotBlank String lastName,
        @Schema(description = "Email", example = "john.doe@example.com") @NotBlank @Email String email,
        @Schema(description = "Pokemons", example = "[1, 2, 3]") List<Integer> pokemonIds) {
}
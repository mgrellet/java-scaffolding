package com.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

@Schema(description = "Create user request")
public record CreateUserDto(
        @Schema(description = "First name", example = "John") @NotBlank String firstName,
        @Schema(description = "Last name", example = "Doe") @NotBlank String lastName,
        @Schema(description = "Email", example = "john.doe@example.com") @NotBlank @Email
                String email,
        @Schema(description = "Password", example = "123456") @NotBlank @Size(min = 6, max = 20)
                String password,
        @Schema(description = "Pokemons", example = "[1, 2, 3]") List<Integer> pokemonIds) {}

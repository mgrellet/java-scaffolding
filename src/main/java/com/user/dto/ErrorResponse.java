package com.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record ErrorResponse(
        @Schema(description = "Error message", example = "User not found") String message,
        @Schema(description = "Error code", example = "404") String code,
        @Schema(description = "Error timestamp", example = "2021-01-01T00:00:00Z")
                LocalDateTime timestamp) {}

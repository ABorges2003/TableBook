package com.aborges.tablebook.restaurant.dto;

import com.aborges.tablebook.common.validation.ValidTimeZone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateRestaurantRequest(
		@Schema(example = "Tasca do Bairro")
		@NotBlank @Size(max = 120) String name,

		@Schema(example = "Rua das Flores 12, Lisboa")
		@NotBlank @Size(max = 255) String address,

		@Schema(example = "Europe/Lisbon", description = "IANA time zone ID. Defaults to Europe/Lisbon.")
		@Size(max = 64) @ValidTimeZone String timezone,

		@Schema(example = "120", description = "Length of one reservation in minutes")
		@NotNull @Positive @Max(480) Integer mealDurationMinutes) {
}

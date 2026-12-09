package com.aborges.tablebook.restaurant.dto;

import com.aborges.tablebook.common.validation.ValidTimeZone;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateRestaurantRequest(
		@NotBlank @Size(max = 120) String name,
		@NotBlank @Size(max = 255) String address,
		@Size(max = 64) @ValidTimeZone String timezone,
		@NotNull @Positive Integer mealDurationMinutes) {
}

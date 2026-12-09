package com.aborges.tablebook.restaurant.dto;

public record CreateRestaurantRequest(
		String name,
		String address,
		String timezone,
		Integer mealDurationMinutes) {
}

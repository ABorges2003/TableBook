package com.aborges.tablebook.restaurant.dto;

public record UpdateRestaurantRequest(
		String name,
		String address,
		String timezone,
		Integer mealDurationMinutes) {
}

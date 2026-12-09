package com.aborges.tablebook.restaurant.dto;

import java.util.UUID;

import com.aborges.tablebook.restaurant.entity.Restaurant;

public record RestaurantResponse(
		UUID id,
		String name,
		String address,
		String timezone,
		int mealDurationMinutes) {

	public static RestaurantResponse from(Restaurant restaurant) {
		return new RestaurantResponse(
				restaurant.getId(),
				restaurant.getName(),
				restaurant.getAddress(),
				restaurant.getTimezone(),
				restaurant.getMealDurationMinutes());
	}

}

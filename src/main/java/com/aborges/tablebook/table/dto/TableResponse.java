package com.aborges.tablebook.table.dto;

import java.util.UUID;

import com.aborges.tablebook.table.entity.RestaurantTable;
import com.aborges.tablebook.table.entity.TableZone;

public record TableResponse(
		UUID id,
		UUID restaurantId,
		int number,
		int capacity,
		TableZone zone) {

	public static TableResponse from(RestaurantTable table) {
		return new TableResponse(
				table.getId(),
				table.getRestaurant().getId(),
				table.getNumber(),
				table.getCapacity(),
				table.getZone());
	}

}

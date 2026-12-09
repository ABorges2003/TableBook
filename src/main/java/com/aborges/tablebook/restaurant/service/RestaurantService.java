package com.aborges.tablebook.restaurant.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.restaurant.dto.CreateRestaurantRequest;
import com.aborges.tablebook.restaurant.dto.RestaurantResponse;
import com.aborges.tablebook.restaurant.dto.UpdateRestaurantRequest;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;

@Service
public class RestaurantService {

	static final String DEFAULT_TIMEZONE = "Europe/Lisbon";

	private final RestaurantRepository restaurantRepository;

	public RestaurantService(RestaurantRepository restaurantRepository) {
		this.restaurantRepository = restaurantRepository;
	}

	@Transactional
	public RestaurantResponse create(CreateRestaurantRequest request) {
		Restaurant restaurant = new Restaurant(
				request.name(),
				request.address(),
				timezoneOrDefault(request.timezone()),
				request.mealDurationMinutes());
		return RestaurantResponse.from(restaurantRepository.save(restaurant));
	}

	@Transactional(readOnly = true)
	public RestaurantResponse findById(UUID id) {
		return RestaurantResponse.from(getExisting(id));
	}

	@Transactional(readOnly = true)
	public Page<RestaurantResponse> findAll(Pageable pageable) {
		return restaurantRepository.findAll(pageable).map(RestaurantResponse::from);
	}

	@Transactional
	public RestaurantResponse update(UUID id, UpdateRestaurantRequest request) {
		Restaurant restaurant = getExisting(id);
		restaurant.updateDetails(
				request.name(),
				request.address(),
				timezoneOrDefault(request.timezone()),
				request.mealDurationMinutes());
		return RestaurantResponse.from(restaurant);
	}

	private Restaurant getExisting(UUID id) {
		return restaurantRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
	}

	private static String timezoneOrDefault(String timezone) {
		return timezone == null || timezone.isBlank() ? DEFAULT_TIMEZONE : timezone;
	}

}

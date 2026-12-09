package com.aborges.tablebook.restaurant.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.aborges.tablebook.restaurant.dto.CreateRestaurantRequest;
import com.aborges.tablebook.restaurant.dto.RestaurantResponse;
import com.aborges.tablebook.restaurant.dto.UpdateRestaurantRequest;
import com.aborges.tablebook.restaurant.service.RestaurantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/restaurants")
public class RestaurantController {

	private final RestaurantService restaurantService;

	public RestaurantController(RestaurantService restaurantService) {
		this.restaurantService = restaurantService;
	}

	@PostMapping
	public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody CreateRestaurantRequest request) {
		RestaurantResponse created = restaurantService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/{id}")
	public RestaurantResponse findById(@PathVariable UUID id) {
		return restaurantService.findById(id);
	}

	@GetMapping
	public PagedModel<RestaurantResponse> findAll(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
		return new PagedModel<>(restaurantService.findAll(pageable));
	}

	@PutMapping("/{id}")
	public RestaurantResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateRestaurantRequest request) {
		return restaurantService.update(id, request);
	}

}

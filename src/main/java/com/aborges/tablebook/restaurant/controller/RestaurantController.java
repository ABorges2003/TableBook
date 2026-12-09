package com.aborges.tablebook.restaurant.controller;

import java.net.URI;
import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/restaurants")
@Tag(name = "Restaurants", description = "Create, read and update restaurants")
public class RestaurantController {

	private static final String PROBLEM_JSON = "application/problem+json";

	private final RestaurantService restaurantService;

	public RestaurantController(RestaurantService restaurantService) {
		this.restaurantService = restaurantService;
	}

	@PostMapping
	@Operation(summary = "Create a restaurant",
			description = "Timezone is optional and defaults to Europe/Lisbon.")
	@ApiResponse(responseCode = "201", description = "Restaurant created",
			headers = @Header(name = "Location", description = "URL of the new restaurant"))
	@ApiResponse(responseCode = "400", description = "Invalid request body",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody CreateRestaurantRequest request) {
		RestaurantResponse created = restaurantService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a restaurant by id")
	@ApiResponse(responseCode = "200", description = "Restaurant found")
	@ApiResponse(responseCode = "400", description = "Id is not a valid UUID",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Restaurant not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public RestaurantResponse findById(@Parameter(description = "Restaurant id") @PathVariable UUID id) {
		return restaurantService.findById(id);
	}

	@GetMapping
	@Operation(summary = "List restaurants",
			description = "Paginated. Defaults to 20 per page sorted by name. Example: ?page=0&size=10&sort=name,desc")
	@ApiResponse(responseCode = "200", description = "Page of restaurants")
	public PagedModel<RestaurantResponse> findAll(
			@ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
		return new PagedModel<>(restaurantService.findAll(pageable));
	}

	@PutMapping("/{id}")
	@Operation(summary = "Update a restaurant",
			description = "Replaces all fields. Timezone is optional and defaults to Europe/Lisbon.")
	@ApiResponse(responseCode = "200", description = "Restaurant updated")
	@ApiResponse(responseCode = "400", description = "Invalid id or request body",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Restaurant not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public RestaurantResponse update(@Parameter(description = "Restaurant id") @PathVariable UUID id,
			@Valid @RequestBody UpdateRestaurantRequest request) {
		return restaurantService.update(id, request);
	}

}

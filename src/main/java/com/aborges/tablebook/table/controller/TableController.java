package com.aborges.tablebook.table.controller;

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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.aborges.tablebook.table.dto.CreateTableRequest;
import com.aborges.tablebook.table.dto.TableResponse;
import com.aborges.tablebook.table.dto.UpdateTableRequest;
import com.aborges.tablebook.table.service.TableService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Tables", description = "Create, read and update a restaurant's tables")
public class TableController {

	private static final String PROBLEM_JSON = "application/problem+json";

	private final TableService tableService;

	public TableController(TableService tableService) {
		this.tableService = tableService;
	}

	@PostMapping("/restaurants/{restaurantId}/tables")
	@Operation(summary = "Create a table in a restaurant",
			description = "Table numbers are unique within a restaurant.")
	@ApiResponse(responseCode = "201", description = "Table created",
			headers = @Header(name = "Location", description = "URL of the new table"))
	@ApiResponse(responseCode = "400", description = "Invalid id or request body",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Restaurant not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "Table number already exists in this restaurant",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public ResponseEntity<TableResponse> create(
			@Parameter(description = "Restaurant id") @PathVariable UUID restaurantId,
			@Valid @RequestBody CreateTableRequest request) {
		TableResponse created = tableService.create(restaurantId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/tables/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/tables/{id}")
	@Operation(summary = "Get a table by id")
	@ApiResponse(responseCode = "200", description = "Table found")
	@ApiResponse(responseCode = "400", description = "Id is not a valid UUID",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Table not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public TableResponse findById(@Parameter(description = "Table id") @PathVariable UUID id) {
		return tableService.findById(id);
	}

	@GetMapping("/restaurants/{restaurantId}/tables")
	@Operation(summary = "List a restaurant's tables",
			description = "Paginated. Defaults to 20 per page sorted by number. Example: ?page=0&size=10&sort=capacity,desc")
	@ApiResponse(responseCode = "200", description = "Page of tables")
	@ApiResponse(responseCode = "400", description = "Invalid id or sort property",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Restaurant not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public PagedModel<TableResponse> findByRestaurant(
			@Parameter(description = "Restaurant id") @PathVariable UUID restaurantId,
			@ParameterObject @PageableDefault(size = 20, sort = "number") Pageable pageable) {
		return new PagedModel<>(tableService.findByRestaurant(restaurantId, pageable));
	}

	@PutMapping("/tables/{id}")
	@Operation(summary = "Update a table", description = "Replaces all fields.")
	@ApiResponse(responseCode = "200", description = "Table updated")
	@ApiResponse(responseCode = "400", description = "Invalid id or request body",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Table not found",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "Table number already exists in this restaurant",
			content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
	public TableResponse update(@Parameter(description = "Table id") @PathVariable UUID id,
			@Valid @RequestBody UpdateTableRequest request) {
		return tableService.update(id, request);
	}

}

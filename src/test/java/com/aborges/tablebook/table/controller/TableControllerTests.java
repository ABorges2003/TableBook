package com.aborges.tablebook.table.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.table.dto.CreateTableRequest;
import com.aborges.tablebook.table.dto.TableResponse;
import com.aborges.tablebook.table.dto.UpdateTableRequest;
import com.aborges.tablebook.table.entity.TableZone;
import com.aborges.tablebook.table.service.DuplicateTableNumberException;
import com.aborges.tablebook.table.service.TableService;

@WebMvcTest(TableController.class)
class TableControllerTests {

	private static final String TABLE_JSON = """
			{
			  "number": 12,
			  "capacity": 4,
			  "zone": "INDOOR"
			}
			""";

	private final MockMvc mockMvc;

	@MockitoBean
	private TableService tableService;

	@Autowired
	TableControllerTests(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	@Test
	void createReturns201WithLocationAndBody() throws Exception {
		UUID restaurantId = UUID.randomUUID();
		UUID tableId = UUID.randomUUID();
		when(tableService.create(eq(restaurantId), any(CreateTableRequest.class)))
				.thenReturn(sampleResponse(tableId, restaurantId));

		mockMvc.perform(post("/restaurants/{restaurantId}/tables", restaurantId)
				.contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/tables/" + tableId))
				.andExpect(jsonPath("$.id").value(tableId.toString()))
				.andExpect(jsonPath("$.restaurantId").value(restaurantId.toString()))
				.andExpect(jsonPath("$.number").value(12))
				.andExpect(jsonPath("$.zone").value("INDOOR"));

		verify(tableService).create(restaurantId, new CreateTableRequest(12, 4, TableZone.INDOOR));
	}

	@Test
	void findByIdReturns200WithTable() throws Exception {
		UUID tableId = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		when(tableService.findById(tableId)).thenReturn(sampleResponse(tableId, restaurantId));

		mockMvc.perform(get("/tables/{id}", tableId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(tableId.toString()))
				.andExpect(jsonPath("$.capacity").value(4));
	}

	@Test
	void shouldReturn404ProblemDetailWhenTableIsNotFound() throws Exception {
		UUID tableId = UUID.randomUUID();
		when(tableService.findById(tableId)).thenThrow(new ResourceNotFoundException("Table", tableId));

		mockMvc.perform(get("/tables/{id}", tableId))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Table with id %s was not found".formatted(tableId)));
	}

	@Test
	void findByRestaurantUsesDefaultPageSizeAndSortByNumberAscending() throws Exception {
		UUID restaurantId = UUID.randomUUID();
		when(tableService.findByRestaurant(eq(restaurantId), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(sampleResponse(UUID.randomUUID(), restaurantId)),
						PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/restaurants/{restaurantId}/tables", restaurantId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.page.size").value(20));

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(tableService).findByRestaurant(eq(restaurantId), pageable.capture());
		assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
		assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "number"));
	}

	@Test
	void shouldReturn404ProblemDetailWhenRestaurantIsNotFoundOnList() throws Exception {
		UUID restaurantId = UUID.randomUUID();
		when(tableService.findByRestaurant(eq(restaurantId), any(Pageable.class)))
				.thenThrow(new ResourceNotFoundException("Restaurant", restaurantId));

		mockMvc.perform(get("/restaurants/{restaurantId}/tables", restaurantId))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Restaurant with id %s was not found".formatted(restaurantId)));
	}

	@Test
	void updateReturns200WithUpdatedTable() throws Exception {
		UUID tableId = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		when(tableService.update(eq(tableId), any(UpdateTableRequest.class)))
				.thenReturn(sampleResponse(tableId, restaurantId));

		mockMvc.perform(put("/tables/{id}", tableId).contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(tableId.toString()));

		verify(tableService).update(tableId, new UpdateTableRequest(12, 4, TableZone.INDOOR));
	}

	@ParameterizedTest
	@MethodSource("invalidTableBodies")
	void shouldRejectInvalidTableOnCreateWithoutCallingService(String body) throws Exception {
		mockMvc.perform(post("/restaurants/{restaurantId}/tables", UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(tableService);
	}

	@ParameterizedTest
	@MethodSource("invalidTableBodies")
	void shouldRejectInvalidTableOnUpdateWithoutCallingService(String body) throws Exception {
		mockMvc.perform(put("/tables/{id}", UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldListFieldViolationsWhenValidationFails() throws Exception {
		mockMvc.perform(post("/restaurants/{restaurantId}/tables", UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.content(body(number("0"), capacity("31"), zone("INDOOR"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request validation failed"))
				.andExpect(jsonPath("$.errors[?(@.field == 'number')]").exists())
				.andExpect(jsonPath("$.errors[?(@.field == 'capacity')]").exists());

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldReturn400WhenTableIdIsNotAValidUuid() throws Exception {
		mockMvc.perform(get("/tables/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Parameter 'id' has an invalid value"));

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldReturn400WhenRestaurantIdIsNotAValidUuidOnCreate() throws Exception {
		mockMvc.perform(post("/restaurants/abc/tables").contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Parameter 'restaurantId' has an invalid value"));

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldReturn400WhenRestaurantIdIsNotAValidUuidOnList() throws Exception {
		mockMvc.perform(get("/restaurants/abc/tables"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldReturn400WhenTableIdIsNotAValidUuidOnUpdate() throws Exception {
		mockMvc.perform(put("/tables/abc").contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(tableService);
	}

	@Test
	void shouldReturn409WithMessageWhenTableNumberIsDuplicatedOnCreate() throws Exception {
		UUID restaurantId = UUID.randomUUID();
		when(tableService.create(eq(restaurantId), any(CreateTableRequest.class)))
				.thenThrow(new DuplicateTableNumberException(12));

		mockMvc.perform(post("/restaurants/{restaurantId}/tables", restaurantId)
				.contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Table number 12 already exists in this restaurant"));
	}

	@Test
	void shouldReturn409WithMessageWhenTableNumberIsDuplicatedOnUpdate() throws Exception {
		UUID tableId = UUID.randomUUID();
		when(tableService.update(eq(tableId), any(UpdateTableRequest.class)))
				.thenThrow(new DuplicateTableNumberException(12));

		mockMvc.perform(put("/tables/{id}", tableId).contentType(MediaType.APPLICATION_JSON).content(TABLE_JSON))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Table number 12 already exists in this restaurant"));
	}

	static Stream<String> invalidTableBodies() {
		return Stream.of(
				body(capacity("4"), zone("INDOOR")),
				body(number("null"), capacity("4"), zone("INDOOR")),
				body(number("0"), capacity("4"), zone("INDOOR")),
				body(number("-1"), capacity("4"), zone("INDOOR")),
				body(number("1000"), capacity("4"), zone("INDOOR")),
				body(number("12"), zone("INDOOR")),
				body(number("12"), capacity("null"), zone("INDOOR")),
				body(number("12"), capacity("0"), zone("INDOOR")),
				body(number("12"), capacity("31"), zone("INDOOR")),
				body(number("12"), capacity("4")),
				body(number("12"), capacity("4"), "\"zone\":null"),
				body(number("12"), capacity("4"), zone("ROOFTOP")));
	}

	private static String body(String... fields) {
		return "{" + String.join(",", fields) + "}";
	}

	private static String number(String rawValue) {
		return "\"number\":" + rawValue;
	}

	private static String capacity(String rawValue) {
		return "\"capacity\":" + rawValue;
	}

	private static String zone(String value) {
		return "\"zone\":\"" + value + "\"";
	}

	private static TableResponse sampleResponse(UUID id, UUID restaurantId) {
		return new TableResponse(id, restaurantId, 12, 4, TableZone.INDOOR);
	}

}

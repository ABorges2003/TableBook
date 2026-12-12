package com.aborges.tablebook.restaurant.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.restaurant.dto.CreateRestaurantRequest;
import com.aborges.tablebook.restaurant.dto.RestaurantResponse;
import com.aborges.tablebook.restaurant.dto.UpdateRestaurantRequest;
import com.aborges.tablebook.restaurant.service.RestaurantService;

@WebMvcTest(RestaurantController.class)
class RestaurantControllerTests {

	private static final String RESTAURANT_JSON = """
			{
			  "name": "Casa do Teste",
			  "address": "Rua Fictícia 1",
			  "timezone": "Europe/Lisbon",
			  "mealDurationMinutes": 90
			}
			""";

	private final MockMvc mockMvc;

	@MockitoBean
	private RestaurantService restaurantService;

	@Autowired
	RestaurantControllerTests(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	@Test
	void createReturns201WithLocationAndBody() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.create(any(CreateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT_JSON))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/restaurants/" + id))
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.name").value("Casa do Teste"))
				.andExpect(jsonPath("$.mealDurationMinutes").value(90));

		verify(restaurantService).create(new CreateRestaurantRequest("Casa do Teste", "Rua Fictícia 1", "Europe/Lisbon", 90));
	}

	@Test
	void findByIdReturns200WithRestaurant() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.findById(id)).thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(get("/restaurants/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.timezone").value("Europe/Lisbon"));
	}

	@Test
	void findAllReturnsPageWithContentAndMetadata() throws Exception {
		Page<RestaurantResponse> page = new PageImpl<>(
				List.of(sampleResponse(UUID.randomUUID(), "Primeiro"), sampleResponse(UUID.randomUUID(), "Segundo")),
				PageRequest.of(0, 2), 5);
		when(restaurantService.findAll(any(Pageable.class))).thenReturn(page);

		mockMvc.perform(get("/restaurants").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].name").value("Primeiro"))
				.andExpect(jsonPath("$.page.size").value(2))
				.andExpect(jsonPath("$.page.number").value(0))
				.andExpect(jsonPath("$.page.totalElements").value(5))
				.andExpect(jsonPath("$.page.totalPages").value(3));
	}

	@Test
	void findAllPassesPagingAndSortingFromQueryString() throws Exception {
		when(restaurantService.findAll(any(Pageable.class))).thenReturn(Page.empty());

		mockMvc.perform(get("/restaurants").param("page", "1").param("size", "5").param("sort", "name,desc"))
				.andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(restaurantService).findAll(pageable.capture());
		assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
		assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
		assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "name"));
	}

	@Test
	void findAllUsesDefaultPageSizeAndSortByName() throws Exception {
		when(restaurantService.findAll(any(Pageable.class))).thenReturn(Page.empty());

		mockMvc.perform(get("/restaurants")).andExpect(status().isOk());

		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(restaurantService).findAll(pageable.capture());
		assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
		assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "name"));
	}

	@Test
	void updateReturns200WithUpdatedRestaurant() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.update(eq(id), any(UpdateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(put("/restaurants/{id}", id).contentType(MediaType.APPLICATION_JSON).content(RESTAURANT_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Casa do Teste"));

		verify(restaurantService).update(id, new UpdateRestaurantRequest("Casa do Teste", "Rua Fictícia 1", "Europe/Lisbon", 90));
	}

	@ParameterizedTest
	@MethodSource("invalidRestaurantBodies")
	void shouldRejectInvalidRestaurantOnCreateWithoutCallingService(String body) throws Exception {
		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(restaurantService);
	}

	@ParameterizedTest
	@MethodSource("invalidRestaurantBodies")
	void shouldRejectInvalidRestaurantOnUpdateWithoutCallingService(String body) throws Exception {
		mockMvc.perform(put("/restaurants/{id}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		verifyNoInteractions(restaurantService);
	}

	@Test
	void shouldReturn404ProblemDetailWhenRestaurantIsNotFound() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.findById(id)).thenThrow(new ResourceNotFoundException("Restaurant", id));

		mockMvc.perform(get("/restaurants/{id}", id))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Restaurant with id %s was not found".formatted(id)));
	}

	@Test
	void shouldReturn400WhenIdIsNotAValidUuid() throws Exception {
		mockMvc.perform(get("/restaurants/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Parameter 'id' has an invalid value"));

		verifyNoInteractions(restaurantService);
	}

	@Test
	void shouldReturn400WhenBodyIsMalformedJson() throws Exception {
		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));

		verifyNoInteractions(restaurantService);
	}

	@Test
	void shouldListFieldViolationsWhenValidationFails() throws Exception {
		String body = body(name(" "), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("0"));

		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Request validation failed"))
				.andExpect(jsonPath("$.errors[?(@.field == 'name' && @.message == 'must not be blank')]").exists())
				.andExpect(jsonPath("$.errors[?(@.field == 'mealDurationMinutes' && @.message == 'must be greater than 0')]").exists());

		verifyNoInteractions(restaurantService);
	}

	@Test
	void shouldReturn409WithoutLeakingDatabaseDetailsOnDataIntegrityViolation() throws Exception {
		when(restaurantService.create(any(CreateRestaurantRequest.class)))
				.thenThrow(new DataIntegrityViolationException("secret SQL chk_x",
						new SQLException("duplicate key uq_x", "23505")));

		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content(RESTAURANT_JSON))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value(not(containsString("SQL"))))
				.andExpect(jsonPath("$.detail").value(not(containsString("chk_x"))));
	}

	@ParameterizedTest
	@MethodSource("validTimezoneBodies")
	void shouldCreateRestaurantWhenTimezoneIsMissingOrValid(String body) throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.create(any(CreateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated());

		verify(restaurantService).create(any(CreateRestaurantRequest.class));
	}

	@ParameterizedTest
	@MethodSource("validTimezoneBodies")
	void shouldUpdateRestaurantWhenTimezoneIsMissingOrValid(String body) throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.update(eq(id), any(UpdateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(put("/restaurants/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());

		verify(restaurantService).update(eq(id), any(UpdateRestaurantRequest.class));
	}

	@Test
	void shouldReturn400ProblemDetailWhenSortPropertyIsUnknown() throws Exception {
		when(restaurantService.findAll(any(Pageable.class)))
				.thenThrow(new PropertyReferenceException("abc", TypeInformation.of(RestaurantResponse.class), List.of()));

		mockMvc.perform(get("/restaurants").param("sort", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Cannot sort by 'abc': unknown property"));
	}

	@Test
	void shouldReturn500WithoutLeakingInternalDetailsOnUnexpectedError() throws Exception {
		when(restaurantService.findAll(any(Pageable.class))).thenThrow(new RuntimeException("segredo interno"));

		mockMvc.perform(get("/restaurants"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
				.andExpect(content().string(not(containsString("segredo"))));
	}

	@Test
	void shouldAcceptMaximumMealDurationOnCreate() throws Exception {
		when(restaurantService.create(any(CreateRestaurantRequest.class)))
				.thenReturn(sampleResponse(UUID.randomUUID(), "Casa do Teste"));

		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON)
				.content(body(name("Casa do Teste"), address("Rua Fictícia 1"), duration("480"))))
				.andExpect(status().isCreated());
	}

	@Test
	void shouldAcceptMaximumMealDurationOnUpdate() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.update(eq(id), any(UpdateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(put("/restaurants/{id}", id).contentType(MediaType.APPLICATION_JSON)
				.content(body(name("Casa do Teste"), address("Rua Fictícia 1"), duration("480"))))
				.andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "481", "10000" })
	void shouldRejectMealDurationAboveMaximumOnCreate(String minutes) throws Exception {
		mockMvc.perform(post("/restaurants").contentType(MediaType.APPLICATION_JSON)
				.content(body(name("Casa do Teste"), address("Rua Fictícia 1"), duration(minutes))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[?(@.field == 'mealDurationMinutes')]").exists());

		verifyNoInteractions(restaurantService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "481", "10000" })
	void shouldRejectMealDurationAboveMaximumOnUpdate(String minutes) throws Exception {
		mockMvc.perform(put("/restaurants/{id}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(body(name("Casa do Teste"), address("Rua Fictícia 1"), duration(minutes))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[?(@.field == 'mealDurationMinutes')]").exists());

		verifyNoInteractions(restaurantService);
	}

	@Test
	void shouldPassNullTimezoneToServiceOnUpdateWhenTimezoneIsMissing() throws Exception {
		UUID id = UUID.randomUUID();
		when(restaurantService.update(eq(id), any(UpdateRestaurantRequest.class)))
				.thenReturn(sampleResponse(id, "Casa do Teste"));

		mockMvc.perform(put("/restaurants/{id}", id).contentType(MediaType.APPLICATION_JSON)
				.content(body(name("Casa do Teste"), address("Rua Fictícia 1"), duration("90"))))
				.andExpect(status().isOk());

		verify(restaurantService).update(id, new UpdateRestaurantRequest("Casa do Teste", "Rua Fictícia 1", null, 90));
	}

	static Stream<String> validTimezoneBodies() {
		return Stream.of(
				body(name("Casa do Teste"), address("Rua Fictícia 1"), duration("90")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("90")));
	}

	static Stream<String> invalidRestaurantBodies() {
		return Stream.of(
				body(address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("90")),
				body(name(""), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("90")),
				body(name("   "), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("90")),
				body(name("a".repeat(121)), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("90")),
				body(name("Casa do Teste"), timezone("Europe/Lisbon"), duration("90")),
				body(name("Casa do Teste"), address("a".repeat(256)), timezone("Europe/Lisbon"), duration("90")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("Europe/Lisbon")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("0")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("Europe/Lisbon"), duration("-30")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("Mars/Phobos"), duration("90")),
				body(name("Casa do Teste"), address("Rua Fictícia 1"), timezone("+01:00"), duration("90")));
	}

	private static String body(String... fields) {
		return "{" + String.join(",", fields) + "}";
	}

	private static String name(String value) {
		return "\"name\":\"" + value + "\"";
	}

	private static String address(String value) {
		return "\"address\":\"" + value + "\"";
	}

	private static String timezone(String value) {
		return "\"timezone\":\"" + value + "\"";
	}

	private static String duration(String rawValue) {
		return "\"mealDurationMinutes\":" + rawValue;
	}

	private static RestaurantResponse sampleResponse(UUID id, String name) {
		return new RestaurantResponse(id, name, "Rua Fictícia 1", "Europe/Lisbon", 90);
	}

}

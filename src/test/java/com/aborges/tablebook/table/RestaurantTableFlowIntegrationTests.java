package com.aborges.tablebook.table;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.aborges.tablebook.TestcontainersConfiguration;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestaurantTableFlowIntegrationTests {

	private static final String PROBLEM_JSON = "application/problem+json";

	private final MockMvc mockMvc;

	@Autowired
	RestaurantTableFlowIntegrationTests(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	@Test
	void shouldCompleteRestaurantAndTableFlowThroughHttp() throws Exception {
		String restaurantName = "Casa " + UUID.randomUUID();
		String restaurantJson = """
				{
				  "name": "%s",
				  "address": "Rua Fictícia 1, Lisboa",
				  "timezone": "Europe/Lisbon",
				  "mealDurationMinutes": 90
				}
				""".formatted(restaurantName);

		MvcResult restaurantCreated = mockMvc.perform(post("/restaurants")
				.contentType(MediaType.APPLICATION_JSON).content(restaurantJson))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andReturn();
		UUID restaurantId = lastPathSegmentAsUuid(restaurantCreated.getResponse().getHeader("Location"));

		MvcResult tableCreated = mockMvc.perform(post("/restaurants/{restaurantId}/tables", restaurantId)
				.contentType(MediaType.APPLICATION_JSON).content(tableJson(12, 4, "INDOOR")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.restaurantId").value(restaurantId.toString()))
				.andExpect(jsonPath("$.number").value(12))
				.andReturn();
		String tableLocation = tableCreated.getResponse().getHeader("Location");
		UUID tableId = lastPathSegmentAsUuid(tableLocation);
		assertThat(URI.create(tableLocation).getPath()).isEqualTo("/tables/" + tableId);

		mockMvc.perform(post("/restaurants/{restaurantId}/tables", restaurantId)
				.contentType(MediaType.APPLICATION_JSON).content(tableJson(12, 2, "TERRACE")))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Table number 12 already exists in this restaurant"));

		mockMvc.perform(get("/tables/{id}", tableId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(tableId.toString()))
				.andExpect(jsonPath("$.restaurantId").value(restaurantId.toString()))
				.andExpect(jsonPath("$.number").value(12))
				.andExpect(jsonPath("$.capacity").value(4))
				.andExpect(jsonPath("$.zone").value("INDOOR"));

		mockMvc.perform(get("/restaurants/{restaurantId}/tables", restaurantId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(tableId.toString()))
				.andExpect(jsonPath("$.content[0].number").value(12))
				.andExpect(jsonPath("$.page.totalElements").value(1));

		mockMvc.perform(put("/tables/{id}", tableId)
				.contentType(MediaType.APPLICATION_JSON).content(tableJson(15, 6, "TERRACE")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(tableId.toString()))
				.andExpect(jsonPath("$.restaurantId").value(restaurantId.toString()))
				.andExpect(jsonPath("$.number").value(15))
				.andExpect(jsonPath("$.capacity").value(6))
				.andExpect(jsonPath("$.zone").value("TERRACE"));
	}

	@Test
	void shouldReturn404ProblemJsonWhenCreatingTableInUnknownRestaurant() throws Exception {
		UUID unknownRestaurantId = UUID.randomUUID();

		mockMvc.perform(post("/restaurants/{restaurantId}/tables", unknownRestaurantId)
				.contentType(MediaType.APPLICATION_JSON).content(tableJson(1, 2, "INDOOR")))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void shouldReturn404ProblemJsonWhenListingTablesOfUnknownRestaurant() throws Exception {
		UUID unknownRestaurantId = UUID.randomUUID();

		mockMvc.perform(get("/restaurants/{restaurantId}/tables", unknownRestaurantId))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404));
	}

	private static String tableJson(int number, int capacity, String zone) {
		return """
				{
				  "number": %d,
				  "capacity": %d,
				  "zone": "%s"
				}
				""".formatted(number, capacity, zone);
	}

	private static UUID lastPathSegmentAsUuid(String location) {
		String path = URI.create(location).getPath();
		return UUID.fromString(path.substring(path.lastIndexOf('/') + 1));
	}

}

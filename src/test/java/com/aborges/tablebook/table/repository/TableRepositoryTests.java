package com.aborges.tablebook.table.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.aborges.tablebook.TestcontainersConfiguration;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;
import com.aborges.tablebook.table.dto.TableResponse;
import com.aborges.tablebook.table.entity.RestaurantTable;
import com.aborges.tablebook.table.entity.TableZone;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class TableRepositoryTests {

	private final TableRepository tableRepository;
	private final RestaurantRepository restaurantRepository;
	private final TestEntityManager testEntityManager;
	private final JdbcTemplate jdbcTemplate;

	@Autowired
	TableRepositoryTests(TableRepository tableRepository, RestaurantRepository restaurantRepository,
			TestEntityManager testEntityManager, JdbcTemplate jdbcTemplate) {
		this.tableRepository = tableRepository;
		this.restaurantRepository = restaurantRepository;
		this.testEntityManager = testEntityManager;
		this.jdbcTemplate = jdbcTemplate;
	}

	@Test
	void shouldReturnOnlyTablesOfRequestedRestaurantPagedAndSortedByNumber() {
		Restaurant restaurant = saveRestaurant("Casa A");
		Restaurant otherRestaurant = saveRestaurant("Casa B");
		tableRepository.save(new RestaurantTable(restaurant, 3, 4, TableZone.INDOOR));
		tableRepository.save(new RestaurantTable(restaurant, 1, 2, TableZone.INDOOR));
		tableRepository.save(new RestaurantTable(restaurant, 2, 6, TableZone.TERRACE));
		tableRepository.save(new RestaurantTable(otherRestaurant, 4, 2, TableZone.INDOOR));
		testEntityManager.flush();
		testEntityManager.clear();

		Page<RestaurantTable> firstPage = tableRepository.findByRestaurantId(restaurant.getId(),
				PageRequest.of(0, 2, Sort.by("number")));
		Page<RestaurantTable> secondPage = tableRepository.findByRestaurantId(restaurant.getId(),
				PageRequest.of(1, 2, Sort.by("number")));

		assertThat(firstPage.getContent()).extracting(RestaurantTable::getNumber).containsExactly(1, 2);
		assertThat(secondPage.getContent()).extracting(RestaurantTable::getNumber).containsExactly(3);
		assertThat(firstPage.getTotalElements()).isEqualTo(3);
		assertThat(firstPage.getTotalPages()).isEqualTo(2);
	}

	@Test
	void shouldRejectDuplicateNumberInSameRestaurant() {
		Restaurant restaurant = saveRestaurant("Casa A");
		tableRepository.saveAndFlush(new RestaurantTable(restaurant, 5, 4, TableZone.INDOOR));
		RestaurantTable duplicate = new RestaurantTable(restaurant, 5, 2, TableZone.TERRACE);

		assertThatThrownBy(() -> tableRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uq_restaurant_tables_restaurant_number");
	}

	@Test
	void shouldAcceptSameNumberInDifferentRestaurants() {
		Restaurant restaurant = saveRestaurant("Casa A");
		Restaurant otherRestaurant = saveRestaurant("Casa B");
		tableRepository.saveAndFlush(new RestaurantTable(restaurant, 5, 4, TableZone.INDOOR));

		assertThatCode(() -> tableRepository.saveAndFlush(new RestaurantTable(otherRestaurant, 5, 4, TableZone.INDOOR)))
				.doesNotThrowAnyException();
	}

	@Test
	void shouldPersistZoneAsText() {
		Restaurant restaurant = saveRestaurant("Casa A");
		RestaurantTable indoor = tableRepository.save(new RestaurantTable(restaurant, 1, 2, TableZone.INDOOR));
		RestaurantTable terrace = tableRepository.save(new RestaurantTable(restaurant, 2, 4, TableZone.TERRACE));
		testEntityManager.flush();

		String indoorZone = jdbcTemplate.queryForObject(
				"select zone from restaurant_tables where id = ?", String.class, indoor.getId());
		String terraceZone = jdbcTemplate.queryForObject(
				"select zone from restaurant_tables where id = ?", String.class, terrace.getId());

		assertThat(indoorZone).isEqualTo("INDOOR");
		assertThat(terraceZone).isEqualTo("TERRACE");
	}

	@Test
	void shouldListTablesWithSingleQueryAndNoRestaurantLoads() {
		Restaurant restaurant = saveRestaurant("Casa A");
		UUID restaurantId = restaurant.getId();
		tableRepository.save(new RestaurantTable(restaurant, 1, 2, TableZone.INDOOR));
		tableRepository.save(new RestaurantTable(restaurant, 2, 4, TableZone.INDOOR));
		tableRepository.save(new RestaurantTable(restaurant, 3, 6, TableZone.TERRACE));
		testEntityManager.flush();
		testEntityManager.clear();
		Statistics statistics = testEntityManager.getEntityManager()
				.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
		statistics.clear();

		Page<RestaurantTable> page = tableRepository.findByRestaurantId(restaurantId,
				PageRequest.of(0, 10, Sort.by("number")));
		List<TableResponse> responses = page.getContent().stream().map(TableResponse::from).toList();

		assertThat(responses).hasSize(3);
		assertThat(responses).extracting(TableResponse::restaurantId).containsOnly(restaurantId);
		assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
		assertThat(statistics.getEntityStatistics(RestaurantTable.class.getName()).getLoadCount()).isEqualTo(3);
		assertThat(statistics.getEntityStatistics(Restaurant.class.getName()).getLoadCount()).isZero();
		assertThat(statistics.getEntityStatistics(Restaurant.class.getName()).getFetchCount()).isZero();
	}

	private Restaurant saveRestaurant(String name) {
		return restaurantRepository.save(new Restaurant(name, "Rua Fictícia 1, Lisboa", "Europe/Lisbon", 90));
	}

}

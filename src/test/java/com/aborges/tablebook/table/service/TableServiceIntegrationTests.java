package com.aborges.tablebook.table.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import com.aborges.tablebook.TestcontainersConfiguration;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;
import com.aborges.tablebook.table.dto.CreateTableRequest;
import com.aborges.tablebook.table.entity.RestaurantTable;
import com.aborges.tablebook.table.entity.TableZone;
import com.aborges.tablebook.table.repository.TableRepository;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class TableServiceIntegrationTests {

	private static final int PARALLEL_REQUESTS = 8;

	private final TableService tableService;
	private final TableRepository tableRepository;
	private final RestaurantRepository restaurantRepository;

	@Autowired
	TableServiceIntegrationTests(TableService tableService, TableRepository tableRepository,
			RestaurantRepository restaurantRepository) {
		this.tableService = tableService;
		this.tableRepository = tableRepository;
		this.restaurantRepository = restaurantRepository;
	}

	@Test
	void shouldAllowOnlyOneCreationWhenSameTableNumberIsCreatedConcurrently() throws Exception {
		Restaurant restaurant = restaurantRepository.save(newRestaurant());
		UUID restaurantId = restaurant.getId();
		CreateTableRequest request = new CreateTableRequest(7, 4, TableZone.INDOOR);
		CountDownLatch ready = new CountDownLatch(PARALLEL_REQUESTS);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_REQUESTS);
		List<Future<Throwable>> outcomes = new ArrayList<>();
		List<Throwable> failures = new ArrayList<>();
		int successes = 0;

		try {
			for (int i = 0; i < PARALLEL_REQUESTS; i++) {
				outcomes.add(executor.submit(() -> {
					ready.countDown();
					start.await();
					try {
						tableService.create(restaurantId, request);
						return null;
					} catch (Throwable failure) {
						return failure;
					}
				}));
			}
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			for (Future<Throwable> outcome : outcomes) {
				Throwable failure = outcome.get(30, TimeUnit.SECONDS);
				if (failure == null) {
					successes++;
				} else {
					failures.add(failure);
				}
			}
		} finally {
			executor.shutdownNow();
		}

		assertThat(successes).isEqualTo(1);
		assertThat(failures).hasSize(PARALLEL_REQUESTS - 1);
		assertThat(failures).allSatisfy(failure -> assertThat(failure).isInstanceOf(DuplicateTableNumberException.class));
		assertThat(tableRepository.existsByRestaurantIdAndNumber(restaurantId, 7)).isTrue();
		assertThat(tableRepository.findByRestaurantId(restaurantId, Pageable.unpaged())
				.getTotalElements()).isEqualTo(1);
	}

	@Test
	void shouldRaiseUniqueViolationWithSqlState23505WhenDuplicateIsSavedBypassingServiceCheck() {
		Restaurant restaurant = restaurantRepository.save(newRestaurant());
		tableRepository.saveAndFlush(new RestaurantTable(restaurant, 3, 4, TableZone.INDOOR));
		RestaurantTable duplicate = new RestaurantTable(restaurant, 3, 2, TableZone.TERRACE);

		assertThatThrownBy(() -> tableRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class)
				.satisfies(failure -> assertThat(sqlStateOf(failure)).isEqualTo("23505"));
	}

	private static String sqlStateOf(Throwable failure) {
		for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
			if (cause instanceof SQLException sqlException) {
				return sqlException.getSQLState();
			}
		}
		return null;
	}

	private static Restaurant newRestaurant() {
		return new Restaurant("Casa " + UUID.randomUUID(), "Rua Fictícia 1, Lisboa", "Europe/Lisbon", 90);
	}

}

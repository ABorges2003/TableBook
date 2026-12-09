package com.aborges.tablebook.restaurant.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.aborges.tablebook.TestcontainersConfiguration;
import com.aborges.tablebook.restaurant.entity.Restaurant;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class RestaurantRepositoryTests {

	private final RestaurantRepository restaurantRepository;
	private final TestEntityManager testEntityManager;

	@Autowired
	RestaurantRepositoryTests(RestaurantRepository restaurantRepository, TestEntityManager testEntityManager) {
		this.restaurantRepository = restaurantRepository;
		this.testEntityManager = testEntityManager;
	}

	@Test
	void savesAndLoadsRestaurantFromDatabase() {
		Restaurant saved = restaurantRepository.save(
				new Restaurant("Casa do Teste", "Rua Fictícia 1, Lisboa", "Europe/Lisbon", 90));
		testEntityManager.flush();
		testEntityManager.clear();

		Restaurant loaded = restaurantRepository.findById(saved.getId()).orElseThrow();

		assertThat(loaded.getId()).isNotNull();
		assertThat(loaded.getName()).isEqualTo("Casa do Teste");
		assertThat(loaded.getAddress()).isEqualTo("Rua Fictícia 1, Lisboa");
		assertThat(loaded.getTimezone()).isEqualTo("Europe/Lisbon");
		assertThat(loaded.getMealDurationMinutes()).isEqualTo(90);
	}

	@Test
	void rejectsNonPositiveMealDuration() {
		Restaurant invalid = new Restaurant("Casa do Teste", "Rua Fictícia 1, Lisboa", "Europe/Lisbon", 0);

		assertThatThrownBy(() -> restaurantRepository.saveAndFlush(invalid))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("chk_restaurants_meal_duration_positive");
	}

}

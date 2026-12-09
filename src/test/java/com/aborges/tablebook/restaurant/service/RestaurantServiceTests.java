package com.aborges.tablebook.restaurant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.restaurant.dto.CreateRestaurantRequest;
import com.aborges.tablebook.restaurant.dto.RestaurantResponse;
import com.aborges.tablebook.restaurant.dto.UpdateRestaurantRequest;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTests {

	@Mock
	private RestaurantRepository restaurantRepository;

	private RestaurantService restaurantService;

	@BeforeEach
	void setUp() {
		restaurantService = new RestaurantService(restaurantRepository);
	}

	@Test
	void createSavesRestaurantWithRequestData() {
		when(restaurantRepository.save(any(Restaurant.class))).thenAnswer(invocation -> invocation.getArgument(0));
		CreateRestaurantRequest request = new CreateRestaurantRequest("Casa do Teste", "Rua Fictícia 1", "Europe/Madrid", 75);

		RestaurantResponse response = restaurantService.create(request);

		ArgumentCaptor<Restaurant> saved = ArgumentCaptor.forClass(Restaurant.class);
		verify(restaurantRepository).save(saved.capture());
		assertThat(saved.getValue().getName()).isEqualTo("Casa do Teste");
		assertThat(saved.getValue().getAddress()).isEqualTo("Rua Fictícia 1");
		assertThat(saved.getValue().getTimezone()).isEqualTo("Europe/Madrid");
		assertThat(saved.getValue().getMealDurationMinutes()).isEqualTo(75);
		assertThat(response.name()).isEqualTo("Casa do Teste");
	}

	@Test
	void createUsesDefaultTimezoneWhenMissing() {
		when(restaurantRepository.save(any(Restaurant.class))).thenAnswer(invocation -> invocation.getArgument(0));
		CreateRestaurantRequest request = new CreateRestaurantRequest("Casa do Teste", "Rua Fictícia 1", null, 90);

		RestaurantResponse response = restaurantService.create(request);

		assertThat(response.timezone()).isEqualTo(RestaurantService.DEFAULT_TIMEZONE);
	}

	@Test
	void findByIdThrowsWhenRestaurantDoesNotExist() {
		UUID missingId = UUID.randomUUID();
		when(restaurantRepository.findById(missingId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> restaurantService.findById(missingId))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining(missingId.toString());
	}

	@Test
	void findAllMapsEachRestaurantToResponse() {
		Pageable pageable = PageRequest.of(0, 2);
		Page<Restaurant> page = new PageImpl<>(List.of(
				new Restaurant("Primeiro", "Rua A", "Europe/Lisbon", 60),
				new Restaurant("Segundo", "Rua B", "Europe/Lisbon", 90)), pageable, 5);
		when(restaurantRepository.findAll(pageable)).thenReturn(page);

		Page<RestaurantResponse> result = restaurantService.findAll(pageable);

		assertThat(result.getContent()).extracting(RestaurantResponse::name).containsExactly("Primeiro", "Segundo");
		assertThat(result.getTotalElements()).isEqualTo(5);
	}

	@Test
	void updateChangesExistingRestaurantWithoutCallingSave() {
		UUID id = UUID.randomUUID();
		Restaurant existing = new Restaurant("Nome Antigo", "Rua Antiga", "Europe/Lisbon", 60);
		when(restaurantRepository.findById(id)).thenReturn(Optional.of(existing));
		UpdateRestaurantRequest request = new UpdateRestaurantRequest("Nome Novo", "Rua Nova", "Europe/Madrid", 120);

		RestaurantResponse response = restaurantService.update(id, request);

		assertThat(existing.getName()).isEqualTo("Nome Novo");
		assertThat(existing.getAddress()).isEqualTo("Rua Nova");
		assertThat(existing.getTimezone()).isEqualTo("Europe/Madrid");
		assertThat(existing.getMealDurationMinutes()).isEqualTo(120);
		assertThat(response.name()).isEqualTo("Nome Novo");
		verify(restaurantRepository, never()).save(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " ", "   " })
	void updateUsesDefaultTimezoneWhenMissingOrBlank(String timezone) {
		UUID id = UUID.randomUUID();
		Restaurant existing = new Restaurant("Nome Antigo", "Rua Antiga", "Europe/Madrid", 60);
		when(restaurantRepository.findById(id)).thenReturn(Optional.of(existing));
		UpdateRestaurantRequest request = new UpdateRestaurantRequest("Nome Novo", "Rua Nova", timezone, 120);

		RestaurantResponse response = restaurantService.update(id, request);

		assertThat(existing.getTimezone()).isEqualTo("Europe/Lisbon");
		assertThat(response.timezone()).isEqualTo("Europe/Lisbon");
	}

}

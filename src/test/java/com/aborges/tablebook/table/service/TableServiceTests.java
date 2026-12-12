package com.aborges.tablebook.table.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;
import com.aborges.tablebook.table.dto.CreateTableRequest;
import com.aborges.tablebook.table.dto.TableResponse;
import com.aborges.tablebook.table.dto.UpdateTableRequest;
import com.aborges.tablebook.table.entity.RestaurantTable;
import com.aborges.tablebook.table.entity.TableZone;
import com.aborges.tablebook.table.repository.TableRepository;

@ExtendWith(MockitoExtension.class)
class TableServiceTests {

	@Mock
	private TableRepository tableRepository;

	@Mock
	private RestaurantRepository restaurantRepository;

	private TableService tableService;

	@BeforeEach
	void setUp() {
		tableService = new TableService(tableRepository, restaurantRepository);
	}

	@Test
	void createSavesTableWithRequestDataAndRestaurant() {
		UUID restaurantId = UUID.randomUUID();
		Restaurant restaurant = restaurantWithId(restaurantId);
		when(restaurantRepository.findById(restaurantId)).thenReturn(Optional.of(restaurant));
		when(tableRepository.saveAndFlush(any(RestaurantTable.class))).thenAnswer(invocation -> invocation.getArgument(0));
		CreateTableRequest request = new CreateTableRequest(12, 4, TableZone.TERRACE);

		TableResponse response = tableService.create(restaurantId, request);

		ArgumentCaptor<RestaurantTable> saved = ArgumentCaptor.forClass(RestaurantTable.class);
		verify(tableRepository).saveAndFlush(saved.capture());
		assertThat(saved.getValue().getNumber()).isEqualTo(12);
		assertThat(saved.getValue().getCapacity()).isEqualTo(4);
		assertThat(saved.getValue().getZone()).isEqualTo(TableZone.TERRACE);
		assertThat(saved.getValue().getRestaurant()).isSameAs(restaurant);
		assertThat(response.restaurantId()).isEqualTo(restaurantId);
		assertThat(response.number()).isEqualTo(12);
	}

	@Test
	void createThrowsAndNeverSavesWhenRestaurantDoesNotExist() {
		UUID missingRestaurantId = UUID.randomUUID();
		when(restaurantRepository.findById(missingRestaurantId)).thenReturn(Optional.empty());
		CreateTableRequest request = new CreateTableRequest(1, 2, TableZone.INDOOR);

		assertThatThrownBy(() -> tableService.create(missingRestaurantId, request))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining(missingRestaurantId.toString());
		verify(tableRepository, never()).saveAndFlush(any());
	}

	@Test
	void findByIdThrowsWhenTableDoesNotExist() {
		UUID missingId = UUID.randomUUID();
		when(tableRepository.findById(missingId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> tableService.findById(missingId))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining(missingId.toString());
	}

	@Test
	void findByRestaurantThrowsAndDoesNotQueryTablesWhenRestaurantDoesNotExist() {
		UUID missingRestaurantId = UUID.randomUUID();
		when(restaurantRepository.existsById(missingRestaurantId)).thenReturn(false);

		assertThatThrownBy(() -> tableService.findByRestaurant(missingRestaurantId, PageRequest.of(0, 10)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining(missingRestaurantId.toString());
		verifyNoInteractions(tableRepository);
	}

	@Test
	void findByRestaurantMapsPageToResponsesWithRestaurantIdAndKeepsTotalElements() {
		UUID restaurantId = UUID.randomUUID();
		Restaurant restaurant = restaurantWithId(restaurantId);
		Pageable pageable = PageRequest.of(0, 2);
		Page<RestaurantTable> page = new PageImpl<>(List.of(
				new RestaurantTable(restaurant, 1, 2, TableZone.INDOOR),
				new RestaurantTable(restaurant, 2, 6, TableZone.TERRACE)), pageable, 7);
		when(restaurantRepository.existsById(restaurantId)).thenReturn(true);
		when(tableRepository.findByRestaurantId(restaurantId, pageable)).thenReturn(page);

		Page<TableResponse> result = tableService.findByRestaurant(restaurantId, pageable);

		assertThat(result.getContent()).extracting(TableResponse::number).containsExactly(1, 2);
		assertThat(result.getContent()).extracting(TableResponse::capacity).containsExactly(2, 6);
		assertThat(result.getContent()).extracting(TableResponse::zone)
				.containsExactly(TableZone.INDOOR, TableZone.TERRACE);
		assertThat(result.getContent()).extracting(TableResponse::restaurantId)
				.containsExactly(restaurantId, restaurantId);
		assertThat(result.getTotalElements()).isEqualTo(7);
	}

	@Test
	void updateChangesExistingTableWithoutCallingSave() {
		UUID id = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		RestaurantTable existing = new RestaurantTable(restaurantWithId(restaurantId), 1, 2, TableZone.INDOOR);
		when(tableRepository.findById(id)).thenReturn(Optional.of(existing));
		UpdateTableRequest request = new UpdateTableRequest(9, 8, TableZone.TERRACE);

		TableResponse response = tableService.update(id, request);

		assertThat(existing.getNumber()).isEqualTo(9);
		assertThat(existing.getCapacity()).isEqualTo(8);
		assertThat(existing.getZone()).isEqualTo(TableZone.TERRACE);
		assertThat(response.number()).isEqualTo(9);
		assertThat(response.restaurantId()).isEqualTo(restaurantId);
		verify(tableRepository, never()).save(any());
	}

	@Test
	void updateThrowsWhenTableDoesNotExist() {
		UUID missingId = UUID.randomUUID();
		when(tableRepository.findById(missingId)).thenReturn(Optional.empty());
		UpdateTableRequest request = new UpdateTableRequest(1, 2, TableZone.INDOOR);

		assertThatThrownBy(() -> tableService.update(missingId, request))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining(missingId.toString());
	}

	@Test
	void createThrowsDuplicateAndNeverSavesWhenNumberAlreadyExistsInRestaurant() {
		UUID restaurantId = UUID.randomUUID();
		when(restaurantRepository.findById(restaurantId)).thenReturn(Optional.of(restaurantWithId(restaurantId)));
		when(tableRepository.existsByRestaurantIdAndNumber(restaurantId, 5)).thenReturn(true);
		CreateTableRequest request = new CreateTableRequest(5, 4, TableZone.INDOOR);

		assertThatThrownBy(() -> tableService.create(restaurantId, request))
				.isInstanceOf(DuplicateTableNumberException.class)
				.hasMessageContaining("5");
		verify(tableRepository, never()).saveAndFlush(any());
	}

	@Test
	void updateDoesNotThrowWhenKeepingOwnNumber() {
		UUID id = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		RestaurantTable existing = new RestaurantTable(restaurantWithId(restaurantId), 5, 2, TableZone.INDOOR);
		when(tableRepository.findById(id)).thenReturn(Optional.of(existing));
		when(tableRepository.existsByRestaurantIdAndNumberAndIdNot(restaurantId, 5, id)).thenReturn(false);
		UpdateTableRequest request = new UpdateTableRequest(5, 6, TableZone.TERRACE);

		TableResponse response = tableService.update(id, request);

		assertThat(response.number()).isEqualTo(5);
		assertThat(existing.getCapacity()).isEqualTo(6);
		assertThat(existing.getZone()).isEqualTo(TableZone.TERRACE);
	}

	@Test
	void updateThrowsDuplicateAndLeavesEntityUnchangedWhenNumberBelongsToAnotherTable() {
		UUID id = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		RestaurantTable existing = new RestaurantTable(restaurantWithId(restaurantId), 1, 2, TableZone.INDOOR);
		when(tableRepository.findById(id)).thenReturn(Optional.of(existing));
		when(tableRepository.existsByRestaurantIdAndNumberAndIdNot(restaurantId, 7, id)).thenReturn(true);
		UpdateTableRequest request = new UpdateTableRequest(7, 8, TableZone.TERRACE);

		assertThatThrownBy(() -> tableService.update(id, request))
				.isInstanceOf(DuplicateTableNumberException.class);

		assertThat(existing.getNumber()).isEqualTo(1);
		assertThat(existing.getCapacity()).isEqualTo(2);
		assertThat(existing.getZone()).isEqualTo(TableZone.INDOOR);
		verify(tableRepository, never()).flush();
	}

	@Test
	void updateFlushesRepositoryAfterChangingTable() {
		UUID id = UUID.randomUUID();
		UUID restaurantId = UUID.randomUUID();
		RestaurantTable existing = new RestaurantTable(restaurantWithId(restaurantId), 1, 2, TableZone.INDOOR);
		when(tableRepository.findById(id)).thenReturn(Optional.of(existing));

		tableService.update(id, new UpdateTableRequest(3, 4, TableZone.TERRACE));

		verify(tableRepository).flush();
	}

	private Restaurant restaurantWithId(UUID id) {
		Restaurant restaurant = new Restaurant("Casa do Teste", "Rua Fictícia 1", "Europe/Lisbon", 90);
		ReflectionTestUtils.setField(restaurant, "id", id);
		return restaurant;
	}

}

package com.aborges.tablebook.table.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aborges.tablebook.common.error.ResourceNotFoundException;
import com.aborges.tablebook.restaurant.entity.Restaurant;
import com.aborges.tablebook.restaurant.repository.RestaurantRepository;
import com.aborges.tablebook.table.dto.CreateTableRequest;
import com.aborges.tablebook.table.dto.TableResponse;
import com.aborges.tablebook.table.dto.UpdateTableRequest;
import com.aborges.tablebook.table.entity.RestaurantTable;
import com.aborges.tablebook.table.repository.TableRepository;

@Service
public class TableService {

	private final TableRepository tableRepository;
	private final RestaurantRepository restaurantRepository;

	public TableService(TableRepository tableRepository, RestaurantRepository restaurantRepository) {
		this.tableRepository = tableRepository;
		this.restaurantRepository = restaurantRepository;
	}

	@Transactional
	public TableResponse create(UUID restaurantId, CreateTableRequest request) {
		Restaurant restaurant = restaurantRepository.findById(restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
		RestaurantTable table = new RestaurantTable(
				restaurant,
				request.number(),
				request.capacity(),
				request.zone());
		return TableResponse.from(tableRepository.save(table));
	}

	@Transactional(readOnly = true)
	public TableResponse findById(UUID id) {
		return TableResponse.from(getExisting(id));
	}

	@Transactional(readOnly = true)
	public Page<TableResponse> findByRestaurant(UUID restaurantId, Pageable pageable) {
		if (!restaurantRepository.existsById(restaurantId)) {
			throw new ResourceNotFoundException("Restaurant", restaurantId);
		}
		return tableRepository.findByRestaurantId(restaurantId, pageable).map(TableResponse::from);
	}

	@Transactional
	public TableResponse update(UUID id, UpdateTableRequest request) {
		RestaurantTable table = getExisting(id);
		table.updateDetails(request.number(), request.capacity(), request.zone());
		return TableResponse.from(table);
	}

	private RestaurantTable getExisting(UUID id) {
		return tableRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Table", id));
	}

}

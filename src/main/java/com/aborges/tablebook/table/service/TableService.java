package com.aborges.tablebook.table.service;

import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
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

	private static final String UNIQUE_NUMBER_CONSTRAINT = "uq_restaurant_tables_restaurant_number";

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
		if (tableRepository.existsByRestaurantIdAndNumber(restaurantId, request.number())) {
			throw new DuplicateTableNumberException(request.number());
		}
		RestaurantTable table = new RestaurantTable(
				restaurant,
				request.number(),
				request.capacity(),
				request.zone());
		try {
			return TableResponse.from(tableRepository.saveAndFlush(table));
		} catch (DataIntegrityViolationException ex) {
			throw translateDuplicateNumber(ex, request.number());
		}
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
		UUID restaurantId = table.getRestaurant().getId();
		if (tableRepository.existsByRestaurantIdAndNumberAndIdNot(restaurantId, request.number(), id)) {
			throw new DuplicateTableNumberException(request.number());
		}
		table.updateDetails(request.number(), request.capacity(), request.zone());
		try {
			tableRepository.flush();
		} catch (DataIntegrityViolationException ex) {
			throw translateDuplicateNumber(ex, request.number());
		}
		return TableResponse.from(table);
	}

	private static RuntimeException translateDuplicateNumber(DataIntegrityViolationException ex, int number) {
		for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
			if (cause instanceof ConstraintViolationException violation
					&& UNIQUE_NUMBER_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName())) {
				return new DuplicateTableNumberException(number);
			}
		}
		return ex;
	}

	private RestaurantTable getExisting(UUID id) {
		return tableRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Table", id));
	}

}

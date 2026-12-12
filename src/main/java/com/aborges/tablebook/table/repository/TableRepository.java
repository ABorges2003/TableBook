package com.aborges.tablebook.table.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aborges.tablebook.table.entity.RestaurantTable;

public interface TableRepository extends JpaRepository<RestaurantTable, UUID> {

	Page<RestaurantTable> findByRestaurantId(UUID restaurantId, Pageable pageable);

	boolean existsByRestaurantIdAndNumber(UUID restaurantId, int number);

	boolean existsByRestaurantIdAndNumberAndIdNot(UUID restaurantId, int number, UUID id);

}

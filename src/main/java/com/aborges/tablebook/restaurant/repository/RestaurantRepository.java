package com.aborges.tablebook.restaurant.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aborges.tablebook.restaurant.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, UUID> {
}

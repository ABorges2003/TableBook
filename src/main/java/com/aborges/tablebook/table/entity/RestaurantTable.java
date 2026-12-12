package com.aborges.tablebook.table.entity;

import java.util.UUID;

import com.aborges.tablebook.restaurant.entity.Restaurant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "restaurant_tables")
public class RestaurantTable {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "restaurant_id", nullable = false)
	private Restaurant restaurant;

	@Column(name = "number", nullable = false)
	private int number;

	@Column(name = "capacity", nullable = false)
	private int capacity;

	@Enumerated(EnumType.STRING)
	@Column(name = "zone", nullable = false, length = 20)
	private TableZone zone;

	protected RestaurantTable() {
	}

	public RestaurantTable(Restaurant restaurant, int number, int capacity, TableZone zone) {
		this.restaurant = restaurant;
		this.number = number;
		this.capacity = capacity;
		this.zone = zone;
	}

	public void updateDetails(int number, int capacity, TableZone zone) {
		this.number = number;
		this.capacity = capacity;
		this.zone = zone;
	}

	public UUID getId() {
		return id;
	}

	public Restaurant getRestaurant() {
		return restaurant;
	}

	public int getNumber() {
		return number;
	}

	public int getCapacity() {
		return capacity;
	}

	public TableZone getZone() {
		return zone;
	}

}

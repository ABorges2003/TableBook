package com.aborges.tablebook.restaurant.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "restaurants")
public class Restaurant {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "address", nullable = false, length = 255)
	private String address;

	@Column(name = "timezone", nullable = false, length = 64)
	private String timezone;

	@Column(name = "meal_duration_minutes", nullable = false)
	private int mealDurationMinutes;

	protected Restaurant() {
	}

	public Restaurant(String name, String address, String timezone, int mealDurationMinutes) {
		this.name = name;
		this.address = address;
		this.timezone = timezone;
		this.mealDurationMinutes = mealDurationMinutes;
	}

	public void updateDetails(String name, String address, String timezone, int mealDurationMinutes) {
		this.name = name;
		this.address = address;
		this.timezone = timezone;
		this.mealDurationMinutes = mealDurationMinutes;
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getAddress() {
		return address;
	}

	public String getTimezone() {
		return timezone;
	}

	public int getMealDurationMinutes() {
		return mealDurationMinutes;
	}

}

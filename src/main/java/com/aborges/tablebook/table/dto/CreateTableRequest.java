package com.aborges.tablebook.table.dto;

import com.aborges.tablebook.table.entity.TableZone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateTableRequest(
		@Schema(example = "12", description = "Table number, unique within the restaurant")
		@NotNull @Positive @Max(999) Integer number,

		@Schema(example = "4", description = "Maximum number of guests")
		@NotNull @Positive @Max(30) Integer capacity,

		@Schema(example = "INDOOR")
		@NotNull TableZone zone) {
}

package com.aborges.tablebook.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TimeZoneValidatorTests {

	private final TimeZoneValidator validator = new TimeZoneValidator();

	@Test
	void shouldAcceptNullTimezone() {
		assertThat(validator.isValid(null, null)).isTrue();
	}

	@Test
	void shouldAcceptEmptyTimezone() {
		assertThat(validator.isValid("", null)).isTrue();
	}

	@Test
	void shouldAcceptEuropeLisbonTimezone() {
		assertThat(validator.isValid("Europe/Lisbon", null)).isTrue();
	}

	@Test
	void shouldAcceptUtcTimezone() {
		assertThat(validator.isValid("UTC", null)).isTrue();
	}

	@Test
	void shouldRejectUnknownRegionTimezone() {
		assertThat(validator.isValid("Mars/Phobos", null)).isFalse();
	}

	@Test
	void shouldRejectOffsetTimezone() {
		assertThat(validator.isValid("+01:00", null)).isFalse();
	}

}

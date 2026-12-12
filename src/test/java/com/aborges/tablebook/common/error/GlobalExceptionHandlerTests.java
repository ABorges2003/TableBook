package com.aborges.tablebook.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class GlobalExceptionHandlerTests {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@ParameterizedTest
	@ValueSource(strings = { "23505", "23P01", "23503" })
	void shouldReturn409ForConflictingSqlStates(String sqlState) {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("secret SQL chk_x",
				new SQLException("duplicate key uq_x", sqlState));

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
		assertThat(problem.getDetail()).doesNotContain("SQL").doesNotContain("uq_x").doesNotContain("chk_x");
	}

	@ParameterizedTest
	@ValueSource(strings = { "23514", "23502" })
	void shouldReturn500WithGenericDetailForNonConflictSqlStates(String sqlState) {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("secret SQL chk_x",
				new SQLException("violates check chk_x", sqlState));

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
		assertThat(problem.getDetail()).isEqualTo("An unexpected error occurred");
	}

	@Test
	void shouldReturn500WithGenericDetailWhenThereIsNoSqlExceptionInCauseChain() {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("secret SQL chk_x");

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
		assertThat(problem.getDetail()).isEqualTo("An unexpected error occurred");
	}

	@Test
	void shouldFindSqlStateDeepInCauseChain() {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("wrapper",
				new RuntimeException("middle", new SQLException("duplicate key", "23505")));

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
	}

}

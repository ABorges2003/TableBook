package com.aborges.tablebook;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class DatabaseMigrationTests {

	private final JdbcTemplate jdbcTemplate;

	@Autowired
	DatabaseMigrationTests(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Test
	void appliesV1MigrationSuccessfully() {
		List<String> appliedVersions = jdbcTemplate.queryForList(
				"select version from flyway_schema_history where success = ? order by installed_rank",
				String.class, true);

		assertThat(appliedVersions).contains("1");
	}

	@Test
	void enablesBtreeGistExtension() {
		Integer installedCount = jdbcTemplate.queryForObject(
				"select count(*) from pg_extension where extname = ?",
				Integer.class, "btree_gist");

		assertThat(installedCount).isEqualTo(1);
	}

}

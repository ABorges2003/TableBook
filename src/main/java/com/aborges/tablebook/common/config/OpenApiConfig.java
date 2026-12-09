package com.aborges.tablebook.common.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "TableBook API",
		version = "v1",
		description = "REST API for restaurant reservations: restaurants, tables, availability and bookings.",
		license = @License(name = "MIT")))
public class OpenApiConfig {
}

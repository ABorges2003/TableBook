package com.aborges.tablebook;

import org.springframework.boot.SpringApplication;

public class TestTablebookApplication {

	public static void main(String[] args) {
		SpringApplication.from(TablebookApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

package com.chainfolio;

import org.springframework.boot.SpringApplication;

public class TestChainfolioApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(ChainfolioApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

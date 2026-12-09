package com.strainx.pr;

import org.springframework.boot.SpringApplication;

public class TestPurchaseRequestApplication {

	public static void main(String[] args) {
		SpringApplication.from(PurchaseRequestApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

package com.ecommerce.shopvibe;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ShopvibeApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShopvibeApplication.class, args);
	}

}

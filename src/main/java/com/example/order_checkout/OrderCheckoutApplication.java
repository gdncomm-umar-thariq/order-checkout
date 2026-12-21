package com.example.order_checkout;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // turns on @Scheduled jobs, like the outbox relay
public class OrderCheckoutApplication {

	public static void main(String[] args) {
		SpringApplication.run(OrderCheckoutApplication.class, args);
	}

}

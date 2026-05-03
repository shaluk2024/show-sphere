package com.showsphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync          // Enables @Async for multithreading
@EnableScheduling     // Enables @Scheduled tasks (e.g., expired booking cleanup)
public class ShowsphereApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShowsphereApplication.class, args);
	}

}

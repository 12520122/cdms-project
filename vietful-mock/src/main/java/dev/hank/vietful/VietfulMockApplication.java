package dev.hank.vietful;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class VietfulMockApplication {

	public static void main(String[] args) {
		SpringApplication.run(VietfulMockApplication.class, args);
	}

}

package com.wirebuyer.eveindy_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EveindyBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(EveindyBackendApplication.class, args);
	}

}

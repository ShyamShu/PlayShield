package com.payshield.investigation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@ConfigurationPropertiesScan
@EnableScheduling
@SpringBootApplication
public class InvestigationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(InvestigationServiceApplication.class, args);
	}

}

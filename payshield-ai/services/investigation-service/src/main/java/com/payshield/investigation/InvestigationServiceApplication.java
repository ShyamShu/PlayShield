package com.payshield.investigation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class InvestigationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(InvestigationServiceApplication.class, args);
	}

}

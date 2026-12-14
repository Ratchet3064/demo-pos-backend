package me.asell.demo_pos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DemoPosApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoPosApplication.class, args);
	}

}

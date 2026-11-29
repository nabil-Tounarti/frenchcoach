package com.frenchcoach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FrenchCoachApplication {

    public static void main(String[] args) {
        SpringApplication.run(FrenchCoachApplication.class, args);
    }
}

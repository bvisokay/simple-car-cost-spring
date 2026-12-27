package com.simplecarcost.cost;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CostServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CostServiceApplication.class, args);
    }
}

package com.shreya.hospital;

import com.shreya.hospital.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class ShreyaHospitalApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShreyaHospitalApplication.class, args);
    }
}

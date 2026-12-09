package com.strainx.pr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PurchaseRequestApplication {

    public static void main(String[] args) {
        SpringApplication.run(PurchaseRequestApplication.class, args);
    }
}

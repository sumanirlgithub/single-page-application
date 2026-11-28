package com.neo.bank.simulator.api;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BankSimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                BankSimulatorApplication.class, args
        );
    }
}
package com.skilledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SkillLedgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkillLedgerApplication.class, args);
    }
}

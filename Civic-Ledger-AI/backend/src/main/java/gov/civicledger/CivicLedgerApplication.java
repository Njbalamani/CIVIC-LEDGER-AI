package gov.civicledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CivicLedgerApplication {
    public static void main(String[] args) {
        SpringApplication.run(CivicLedgerApplication.class, args);
    }
}

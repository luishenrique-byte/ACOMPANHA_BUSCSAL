package dev.cap.buscal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class BuscalApplication {

    public static void main(String[] args) {
        SpringApplication.run(BuscalApplication.class, args);
    }

}

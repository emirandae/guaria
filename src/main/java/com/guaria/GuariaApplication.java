package com.guaria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/* EnableScheduling activa la tarea que cancela los pagos SINPE vencidos (HU-17) */
@SpringBootApplication
@EnableScheduling
public class GuariaApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuariaApplication.class, args);
    }

}

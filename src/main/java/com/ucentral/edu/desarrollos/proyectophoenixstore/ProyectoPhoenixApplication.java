package com.ucentral.edu.desarrollos.proyectophoenixstore;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class ProyectoPhoenixApplication {

    public static void main(String[] args) {
        log.info("Iniciando el programa...");
        SpringApplication.run(ProyectoPhoenixApplication.class, args);
        log.info("Programa ejecutado exitosamente.");
    }
}

package com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Rol;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.RolRepositorio;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataLoader implements CommandLineRunner {

    private final RolRepositorio rolRepository;

    public DataLoader(RolRepositorio rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Override
    public void run(String... args) {
        List<String> roles = List.of("ADMINISTRADOR", "CLIENTE", "LOGISTICA", "TRABAJADOR");

        for (String nombre : roles) {
            rolRepository.findByNombre(nombre)
                    .or(() -> {
                        Rol nuevo = new Rol();
                        nuevo.setNombre(nombre);
                        rolRepository.save(nuevo);
                        return java.util.Optional.of(nuevo);
                    });
        }
    }
}

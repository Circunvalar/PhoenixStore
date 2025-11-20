package com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RolRepositorio extends JpaRepository<Rol, Long> {
    Optional<Rol> findByNombre(String nombre);

}

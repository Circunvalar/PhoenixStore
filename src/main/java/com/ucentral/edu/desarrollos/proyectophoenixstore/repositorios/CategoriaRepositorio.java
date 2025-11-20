package com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoriaRepositorio extends JpaRepository<Categoria, Long> {
}

package com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Categoria;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Productos;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepositorio extends JpaRepository<Productos, Long> {

    List<Productos> findByNombreContainingIgnoreCase(String nombre);

    List<Productos> findByCategoria(Categoria categoria);

}

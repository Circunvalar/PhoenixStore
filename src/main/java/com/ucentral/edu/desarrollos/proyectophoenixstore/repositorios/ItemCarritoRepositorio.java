package com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ItemCarrito;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Productos;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Usuarios;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemCarritoRepositorio extends JpaRepository<ItemCarrito, Long> {
    List<ItemCarrito> findByUsuario(Usuarios usuario);

    Optional<ItemCarrito> findByUsuarioAndProducto(Usuarios usuario, Productos producto);


}

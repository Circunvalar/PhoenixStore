package com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Factura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FacturaRepositorio extends JpaRepository<Factura, Long> {
}

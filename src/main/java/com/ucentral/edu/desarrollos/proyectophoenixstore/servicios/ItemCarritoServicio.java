package com.ucentral.edu.desarrollos.proyectophoenixstore.servicios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ItemCarrito;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Productos;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Usuarios;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ItemCarritoRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ProductoRepositorio;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class ItemCarritoServicio {

    private final ItemCarritoRepositorio itemCarritoRepo;
    private final ProductoRepositorio productoRepo;

    @Autowired
    public ItemCarritoServicio(ItemCarritoRepositorio itemCarritoRepo, ProductoRepositorio productoRepo) {
        this.itemCarritoRepo = itemCarritoRepo;
        this.productoRepo = productoRepo;
    }

    // 🟢 Obtener carrito de un usuario
    public List<ItemCarrito> obtenerCarrito(Usuarios usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo o sin ID.");
        }
        return itemCarritoRepo.findByUsuario(usuario);
    }

    // 🟢 Agregar producto al carrito (incrementa si ya existe)
    public void agregarProducto(Usuarios usuario, Long productoId) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Usuario inválido para agregar producto al carrito.");
        }

        Productos producto = productoRepo.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + productoId));

        Optional<ItemCarrito> itemOpt = itemCarritoRepo.findByUsuarioAndProducto(usuario, producto);

        ItemCarrito item;
        if (itemOpt.isPresent()) {
            item = itemOpt.get();
            item.setCantidad(item.getCantidad() + 1);
            log.info("🔁 Incrementando cantidad de producto {} a {}", producto.getNombre(), item.getCantidad());
        } else {
            item = new ItemCarrito();
            item.setUsuario(usuario);
            item.setProducto(producto);
            item.setCantidad(1);
            log.info("🛒 Nuevo producto agregado al carrito: {}", producto.getNombre());
        }

        itemCarritoRepo.save(item);
    }

    // 🟠 Disminuir cantidad
    public void disminuirCantidad(Usuarios usuario, Long productoId) {
        Productos producto = productoRepo.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + productoId));

        ItemCarrito item = itemCarritoRepo.findByUsuarioAndProducto(usuario, producto)
                .orElseThrow(() -> new RuntimeException("Item no encontrado en carrito."));

        if (item.getCantidad() > 1) {
            item.setCantidad(item.getCantidad() - 1);
            itemCarritoRepo.save(item);
            log.info("➖ Disminuida cantidad del producto {} a {}", producto.getNombre(), item.getCantidad());
        } else {
            itemCarritoRepo.delete(item);
            log.info("🗑️ Producto eliminado del carrito: {}", producto.getNombre());
        }
    }

    // 🔴 Eliminar producto completamente
    public void eliminarProducto(Usuarios usuario, Long productoId) {
        Productos producto = productoRepo.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + productoId));

        itemCarritoRepo.findByUsuarioAndProducto(usuario, producto)
                .ifPresent(item -> {
                    itemCarritoRepo.delete(item);
                    log.info("🧹 Producto eliminado del carrito: {}", producto.getNombre());
                });
    }

    // 🧹 Vaciar carrito del usuario
    public void vaciarCarrito(Usuarios usuario) {
        List<ItemCarrito> items = itemCarritoRepo.findByUsuario(usuario);
        if (!items.isEmpty()) {
            itemCarritoRepo.deleteAll(items);
            log.info("🧾 Carrito vaciado para usuario: {}", usuario.getEmail());
        }
    }

    public double calcularTotalConIVA(Usuarios usuario) {
        // Ahora retorna el total SIN IVA porque el precio ya lo incluye
        return obtenerCarrito(usuario).stream()
                .mapToDouble(ItemCarrito::getSubtotal)
                .sum();
    }
}

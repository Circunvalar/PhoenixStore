package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion.LogAction;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ClienteDetalle;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ItemCarrito;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Usuarios;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ClienteDetalleRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.UsuarioRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.servicios.ItemCarritoServicio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.servicios.MercadoPagoServicio;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/cliente/carrito")
public class CarritoControlador {

    @Autowired
    private ItemCarritoServicio itemCarritoServicio;

    @Autowired
    private MercadoPagoServicio mercadoPagoServicio;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;
    @Autowired
    private ClienteDetalleRepositorio clienteDetalleRepositorio;

    // 🟢 Agregar producto al carrito
// 🟢 Agregar producto al carrito
    @LogAction("El usuario agrego un producto al carrito")
    @GetMapping("/agregar/{id}")
    public String agregarProducto(@PathVariable("id") Long id, HttpSession session, Model model) {
        try {
            Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
            if (usuarioSesion == null) {
                log.warn("⚠️ Intento de agregar al carrito sin usuario en sesión.");
                return "redirect:/login";
            }

            Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

            // 🔥 Nueva validación: máximo 30 items por carrito
            List<ItemCarrito> carrito = itemCarritoServicio.obtenerCarrito(usuario);

            int cantidadTotal = carrito.stream()
                    .mapToInt(ItemCarrito::getCantidad)
                    .sum();

            if (cantidadTotal >= 30) {
                log.warn("⚠️ El usuario {} intentó agregar más de 30 items.", usuario.getEmail());
                return "redirect:/cliente/carrito?error=MaximoItems";
            }

            itemCarritoServicio.agregarProducto(usuario, id);

            log.info("🛒 Producto (ID: {}) agregado al carrito de {}", id, usuario.getEmail());
            return "redirect:/cliente/carrito";

        } catch (Exception e) {
            log.error("❌ Error al agregar producto al carrito: {}", e.getMessage(), e);
            return "redirect:/cliente/store?error=ErrorAlAgregar";
        }
    }


    // 🧾 Mostrar carrito
    @LogAction("El usuario vio su carrito de compras")
    @GetMapping
    public String verCarrito(Model model, HttpSession session) {
        Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
        if (usuarioSesion == null) {
            return "redirect:/login";
        }

        Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        List<ItemCarrito> carrito = itemCarritoServicio.obtenerCarrito(usuario);
        double total = itemCarritoServicio.calcularTotalConIVA(usuario);

        model.addAttribute("carrito", carrito);
        model.addAttribute("total", total);

        return "pagos/carrito";
    }

    // ➕ Aumentar cantidad
    @LogAction("El usuario aumento la cantidad de un producto en el carrito")
    @GetMapping("/aumentar/{productoId}")
    public String aumentarCantidad(@PathVariable Long productoId, HttpSession session) {

        Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
        if (usuarioSesion == null) return "redirect:/login";

        Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // 🔥 Nueva validación — contar total de items en el carrito
        List<ItemCarrito> carrito = itemCarritoServicio.obtenerCarrito(usuario);

        int cantidadTotal = carrito.stream()
                .mapToInt(ItemCarrito::getCantidad)
                .sum();

        if (cantidadTotal >= 30) {
            return "redirect:/cliente/carrito?error=MaximoItems";
        }

        itemCarritoServicio.agregarProducto(usuario, productoId);

        return "redirect:/cliente/carrito";
    }


    // ➖ Disminuir cantidad
    @LogAction("El usuario disminuyo la cantidad de un producto en el carrito")
    @GetMapping("/disminuir/{productoId}")
    public String disminuirCantidad(@PathVariable Long productoId, HttpSession session) {
        Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
        if (usuarioSesion == null) return "redirect:/login";

        Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        itemCarritoServicio.disminuirCantidad(usuario, productoId);
        return "redirect:/cliente/carrito";
    }

    // ❌ Eliminar producto del carrito
    @LogAction("El usuario elimino un producto del carrito")
    @GetMapping("/eliminar/{productoId}")
    public String eliminarProducto(@PathVariable Long productoId, HttpSession session) {
        Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
        if (usuarioSesion == null) return "redirect:/login";

        Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        itemCarritoServicio.eliminarProducto(usuario, productoId);
        return "redirect:/cliente/carrito";
    }

    // 🧹 Vaciar carrito completo
    @LogAction("El usuario vacio el carrito")
    @GetMapping("/vaciar")
    public String vaciarCarrito(HttpSession session) {
        Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
        if (usuarioSesion == null) return "redirect:/login";

        Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        itemCarritoServicio.vaciarCarrito(usuario);
        log.info("🧹 Carrito vaciado para {}", usuario.getEmail());

        return "redirect:/cliente/carrito";
    }

    @LogAction("El usuario empezo el pago")
    @GetMapping("/checkout")
    public String procesarPago(HttpSession session, Model model) {
        try {
            // 🧩 Verificar sesión
            Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
            if (usuarioSesion == null) return "redirect:/login";

            // 🧩 Cargar usuario desde la BD
            Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
            ClienteDetalle clienteDetalle = clienteDetalleRepositorio.findById(usuarioSesion.getId())
                    .orElseThrow(() -> new RuntimeException("Detalle de cliente no encontrado"));

            // ✅ Verificar si el cliente tiene datos completos
            // Si tu relación es Usuario -> ClienteDetalle (1:1), busca el detalle
            var clienteDetalleOpt = clienteDetalleRepositorio.findById(usuario.getId()).orElse(null);
            if (clienteDetalleOpt == null ||
                    clienteDetalleOpt.getDireccion() == null ||
                    clienteDetalleOpt.getTelefono() == null ||
                    clienteDetalleOpt.getCiudad() == null) {

                log.info("⚠️ El cliente {} no tiene su información completa. Redirigiendo al formulario...", usuario.getEmail());
                // Guardamos usuario en sesión por si necesita volver
                session.setAttribute("usuarioPendiente", usuario);
                return "redirect:/cliente/completar-detalle";
            }

            // 🛒 Obtener carrito
            List<ItemCarrito> carrito = itemCarritoServicio.obtenerCarrito(usuario);
            if (carrito.isEmpty()) {
                model.addAttribute("error", "El carrito está vacío.");
                return "redirect:/cliente/carrito";
            }

            // 💰 Calcular total
            BigDecimal total = carrito.stream()
                    .map(item -> BigDecimal.valueOf((long) item.getProducto().getPrecio() * item.getCantidad()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 📦 Crear descripción para MercadoPago
            String descripcion = "Compra en Phoenix Store - " + carrito.size() + " productos";
            String initPoint = mercadoPagoServicio.crearPreferenciaSandbox(total, descripcion);

            if (initPoint == null) {
                model.addAttribute("error", "Error al generar el enlace de pago.");
                return "redirect:/cliente/carrito";
            }

            log.info("💰 Total de la compra para {}: {}", usuario.getEmail(), total);
            return "redirect:" + initPoint;

        } catch (Exception e) {
            log.error("❌ Error procesando el pago: {}", e.getMessage(), e);
            model.addAttribute("error", "Error al procesar el pago: " + e.getMessage());
            return "redirect:/cliente/carrito";
        }
    }

}

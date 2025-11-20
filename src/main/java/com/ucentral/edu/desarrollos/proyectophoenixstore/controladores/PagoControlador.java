package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion.LogAction;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.*;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ClienteDetalleRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ProductoRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.UsuarioRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.servicios.*;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/pago")
public class PagoControlador {

    private final MercadoPagoServicio mpServicio;
    private final FacturaServicio facturaServicio;
    private final ItemCarritoServicio itemCarritoServicio;
    private final ClienteDetalleRepositorio clienteDetalleRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final FacturaPdfServicio facturaPdfServicio;
    private final ProductoRepositorio productoRepositorio;

    public PagoControlador(MercadoPagoServicio mpServicio, FacturaServicio facturaServicio, ItemCarritoServicio itemCarritoServicio, ClienteDetalleRepositorio clienteDetalleRepositorio, UsuarioRepositorio usuarioRepositorio, FacturaPdfServicio facturaPdfServicio, ProductoServicio productoServicio, ProductoRepositorio productoRepositorio) {
        this.mpServicio = mpServicio;
        this.facturaServicio = facturaServicio;
        this.itemCarritoServicio = itemCarritoServicio;
        this.clienteDetalleRepositorio = clienteDetalleRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.facturaPdfServicio = facturaPdfServicio;
        this.productoRepositorio = productoRepositorio;
    }

    @LogAction("El usuario inició un pago")
    @GetMapping("/crear")
    public String crear(@RequestParam(required = false) BigDecimal monto,
                        @RequestParam(required = false) String descripcion,
                        Model model) {
        try {
            String url = mpServicio.crearPreferenciaSandbox(monto, descripcion);
            return "redirect:" + url;
        } catch (MPException | MPApiException e) {
            model.addAttribute("error", "No fue posible iniciar el pago: " + e.getMessage());
            return "cliente/pago";
        }
    }

    @GetMapping("/verificar-detalle")
    @LogAction("El usuario completo su informacion de cliente")
    public String verificarDetalleCliente(HttpSession session) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");

        if (usuarioId == null) {
            log.warn("⚠️ No hay usuario autenticado en sesión");
            return "redirect:/login";
        }

        ClienteDetalle cliente = clienteDetalleRepositorio.findById(usuarioId).orElse(null);
        if (cliente == null) {
            log.warn("⚠️ Cliente sin registro de detalle, creando nuevo...");
            return "redirect:/cliente/completar-detalle";
        }

        // Verificar campos obligatorios
        if (cliente.getDireccion() == null || cliente.getCiudad() == null || cliente.getTelefono() == null) {
            log.info("🟡 Cliente con información incompleta");
            return "redirect:/cliente/completar-detalle";
        }

        // Guardar en sesión para el proceso de pago
        session.setAttribute("cliente", cliente);

        log.info("🟢 Cliente verificado correctamente, redirigiendo al checkout");
        return "redirect:/pago/checkout";
    }


    // ========================
    // 🔁 CALLBACKS SANDBOX
    // ========================

    @GetMapping("/checkout/success")
    @LogAction("El usuario tiene un pago exitoso")
    public String confirmarPagoExitoso(
            @RequestParam(required = false) String payment_id,
            @RequestParam(required = false) String status,
            HttpSession session,
            Model model) {

        try {
            // 🧩 1. Validar sesión de usuario
            Usuarios usuarioSesion = (Usuarios) session.getAttribute("usuario");
            if (usuarioSesion == null) {
                return "redirect:/login";
            }

            // 🧩 2. Obtener usuario y cliente
            Usuarios usuario = usuarioRepositorio.findById(usuarioSesion.getId())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado en la base de datos"));

            ClienteDetalle cliente = clienteDetalleRepositorio.findById(usuario.getId())
                    .orElseThrow(() -> new RuntimeException("No se encontró el detalle del cliente asociado"));

            // 🧩 3. Cargar el carrito desde la BD
            List<ItemCarrito> carrito = itemCarritoServicio.obtenerCarrito(usuario);
            if (carrito.isEmpty()) {
                model.addAttribute("error", "Tu carrito está vacío. No se puede generar factura.");
                return "redirect:/cliente/store";
            }

            // 🧩 4. Calcular total
            double totalConIVA = carrito.stream()
                    .mapToDouble(ItemCarrito::getSubtotal)
                    .sum();

            // 🧩 5. Extraer los productos comprados
            List<Productos> productos = carrito.stream()
                    .map(ItemCarrito::getProducto)
                    .toList();

            // 🧩 6. Registrar la factura
            String estadoPago = (status != null) ? status.toUpperCase() : "APROBADO";
            Factura factura = facturaServicio.registrarFactura(
                    cliente,
                    carrito,
                    "MercadoPago",
                    (status != null) ? status.toUpperCase() : "APROBADO"
            );

            // 🧩 7. Generar el PDF de la factura
            facturaPdfServicio.generarFacturaPDF(factura);
            log.info("🧾 Factura generada exitosamente para el cliente {} - Estado: {}", cliente.getUsuarios().getNombres(), estadoPago);

            // 🧩 8. Actualizar stock de productos vendidos
            for (ItemCarrito item : carrito) {
                Productos producto = item.getProducto();
                int cantidadComprada = item.getCantidad();

                int stockActual = producto.getStock();
                int nuevoStock = Math.max(stockActual - cantidadComprada, 0);

                producto.setStock(nuevoStock);
                productoRepositorio.save(producto); // Guardamos cambio de stock individualmente

                log.info("📦 Stock actualizado: '{}' ({} → {})", producto.getNombre(), stockActual, nuevoStock);
            }

            log.info("✅ Todos los stocks de productos fueron actualizados correctamente.");

            // 🧩 9. Vaciar carrito después de la compra
            itemCarritoServicio.vaciarCarrito(usuario);
            log.info("🛒 Carrito vaciado correctamente para el usuario {}", usuario.getEmail());

            // 🧩 10. Enviar datos a la vista
            model.addAttribute("estado", estadoPago);
            model.addAttribute("paymentId", payment_id);
            model.addAttribute("orderId", factura.getId());
            model.addAttribute("factura", factura);
            model.addAttribute("mensaje", "¡Tu compra fue exitosa! La factura fue generada correctamente.");

            return "pagos/resultado-pago";

        } catch (Exception e) {
            log.error("❌ Error durante la confirmación de pago: {}", e.getMessage(), e);
            model.addAttribute("error", "Ocurrió un error al procesar el pago: " + e.getMessage());
            return "pagos/resultado-pago";
        }
    }


    @GetMapping("/checkout/failure")
    @LogAction("El usuario tiene un pago fallido")
    public String checkoutFailure(@RequestParam(required = false) String payment_id,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) String merchant_order_id,
                                  HttpSession session,
                                  Model model) {
        log.warn("❌ Pago fallido detectado: payment_id={}, status={}", payment_id, status);

        procesarFacturaPostPago(session, status != null ? status : "Fallido");

        model.addAttribute("estado", "failure");
        model.addAttribute("paymentId", payment_id);
        model.addAttribute("status", status);
        model.addAttribute("orderId", merchant_order_id);
        return "pagos/resultado-pago";
    }

    @GetMapping("/checkout/pending")
    @LogAction("El usuario tiene un pago pendiente")
    public String checkoutPending(@RequestParam(required = false) String payment_id,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) String merchant_order_id,
                                  HttpSession session,
                                  Model model) {
        log.info("⏳ Pago pendiente detectado: payment_id={}, status={}", payment_id, status);

        procesarFacturaPostPago(session, status != null ? status : "Pendiente");

        model.addAttribute("estado", "pending");
        model.addAttribute("paymentId", payment_id);
        model.addAttribute("status", status);
        model.addAttribute("orderId", merchant_order_id);
        return "pagos/resultado-pago";
    }

    // ========================
    // 💾 MÉTODO CENTRAL DE FACTURACIÓN
    // ========================

    private void procesarFacturaPostPago(HttpSession session, String estadoPago) {
        try {
            List<ItemCarrito> carrito = (List<ItemCarrito>) session.getAttribute("carrito");
            ClienteDetalle cliente = (ClienteDetalle) session.getAttribute("cliente");

            if (carrito == null || carrito.isEmpty()) {
                log.warn("⚠️ Carrito vacío, no se puede generar factura.");
                return;
            }

            if (cliente == null) {
                log.warn("⚠️ Cliente no encontrado en sesión, no se puede registrar factura.");
                return;
            }

            Factura factura = facturaServicio.registrarFactura(cliente, carrito, "Tarjeta MercadoPago", estadoPago);
            if (factura != null) {
                log.info("🧾 Factura registrada correctamente (ID: {}) - Estado: {}", factura.getId(), factura.getEstadoPago());
            }

            // 🧹 Limpiar carrito después de la compra
            session.removeAttribute("carrito");

        } catch (Exception e) {
            log.error("💥 Error al procesar factura post-pago: {}", e.getMessage(), e);
        }
    }

    // ========================
    // 🛒 CREAR PREFERENCIA DESDE CARRITO
    // ========================

    @GetMapping("/checkout")
    @LogAction("El usuario inició el proceso de checkout")
    public String procesarPago(HttpSession session, Model model) {
        try {
            com.mercadopago.MercadoPagoConfig.setAccessToken("APP_USR-5009294535474344-111000-a511b53806cb1fd5d4844c8ee2985d1e-2979372608");

            List<Productos> carrito = (List<Productos>) session.getAttribute("carrito");
            if (carrito == null || carrito.isEmpty()) {
                model.addAttribute("error", "El carrito está vacío.");
                return "redirect:/cliente/carrito";
            }

            List<com.mercadopago.client.preference.PreferenceItemRequest> items = new ArrayList<>();
            for (Productos producto : carrito) {
                items.add(com.mercadopago.client.preference.PreferenceItemRequest.builder()
                        .title(producto.getNombre())
                        .quantity(1)
                        .unitPrice(BigDecimal.valueOf(producto.getPrecio()))
                        .build());
            }

            com.mercadopago.client.preference.PreferenceBackUrlsRequest backUrls =
                    com.mercadopago.client.preference.PreferenceBackUrlsRequest.builder()
                            .success("https://unskeptical-furrowy-felice.ngrok-free.dev/pago/checkout/success")
                            .failure("https://unskeptical-furrowy-felice.ngrok-free.dev/pago/checkout/failure")
                            .pending("https://unskeptical-furrowy-felice.ngrok-free.dev/pago/checkout/pending")
                            .build();

            com.mercadopago.client.preference.PreferenceRequest preferenceRequest =
                    com.mercadopago.client.preference.PreferenceRequest.builder()
                            .items(items)
                            .backUrls(backUrls)
                            .autoReturn("approved")
                            .build();

            com.mercadopago.client.preference.PreferenceClient preferenceClient = new com.mercadopago.client.preference.PreferenceClient();
            com.mercadopago.resources.preference.Preference preference = preferenceClient.create(preferenceRequest);

            model.addAttribute("productos", carrito);
            model.addAttribute("preferenceId", preference.getId());
            model.addAttribute("initPoint", preference.getInitPoint());

            log.info("🧾 Preferencia creada correctamente con ID {}", preference.getId());

            return "pagos/checkout";
        } catch (Exception e) {
            log.error("💥 Error al procesar el pago: {}", e.getMessage());
            model.addAttribute("error", "Error al procesar el pago: " + e.getMessage());
            return "redirect:/cliente/carrito";
        }
    }
}

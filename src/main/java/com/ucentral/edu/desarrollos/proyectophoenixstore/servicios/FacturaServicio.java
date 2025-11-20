package com.ucentral.edu.desarrollos.proyectophoenixstore.servicios;

import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.*;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.DetalleFacturaRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.FacturaRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.IvaRepositorio;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class FacturaServicio {

    private final FacturaRepositorio facturaRepo;
    private final FacturaPdfServicio facturaPdfServicio;
    private final EmailServicio emailServicio; // 🧩 nuevo

    public FacturaServicio(FacturaRepositorio facturaRepo,
                           DetalleFacturaRepositorio detalleRepo,
                           IvaRepositorio ivaRepo,
                           FacturaPdfServicio facturaPdfServicio,
                           EmailServicio emailServicio) {
        this.facturaRepo = facturaRepo;
        this.facturaPdfServicio = facturaPdfServicio;
        this.emailServicio = emailServicio;
    }

    /**
     * Registra una factura completa, genera el PDF y lo envía por correo.
     */
    @Transactional
    public Factura registrarFactura(ClienteDetalle cliente,
                                    List<ItemCarrito> carrito,
                                    String metodoPago,
                                    String estadoPago) {
        try {
            if (cliente == null) {
                log.warn("⚠️ Cliente nulo, no se puede generar factura.");
                return null;
            }
            if (carrito == null || carrito.isEmpty()) {
                log.warn("⚠️ Carrito vacío, no se puede generar factura.");
                return null;
            }

            int totalBruto = 0;
            int totalIva = 0;
            int totalNeto = 0;
            List<DetalleFactura> detalles = new ArrayList<>();

            // Calculamos los valores
            for (ItemCarrito item : carrito) {
                Productos producto = item.getProducto();
                int cantidad = item.getCantidad();
                Iva iva = producto.getIva();

                double porcentajeIva = (iva != null) ? iva.getPorcentaje() : 0.0;
                double divisor = 1 + (porcentajeIva / 100.0);

                int precioConIva = producto.getPrecio();
                int precioSinIva = (int) Math.round(precioConIva / divisor);
                int valorIvaUnitario = precioConIva - precioSinIva;

                int subtotalSinIva = precioSinIva * cantidad;
                int subtotalIva = valorIvaUnitario * cantidad;
                int subtotalTotal = precioConIva * cantidad;

                totalBruto += subtotalSinIva;
                totalIva += subtotalIva;
                totalNeto += subtotalTotal;

                DetalleFactura detalle = DetalleFactura.builder()
                        .productos(producto)
                        .cantidad(cantidad)
                        .precioUnitario(precioSinIva)
                        .subtotal(subtotalTotal)
                        .iva(iva)
                        .build();

                detalles.add(detalle);
            }

            // Creamos la factura (todavía sin guardar)
            Factura factura = Factura.builder()
                    .cliente(cliente)
                    .fechaEmision(LocalDateTime.now())
                    .totalBruto(totalBruto)
                    .totalIVA(totalIva)
                    .totalNeto(totalNeto)
                    .metodoPago(metodoPago)
                    .estadoPago(estadoPago != null ? estadoPago.toUpperCase() : "PENDIENTE")
                    .build();

            // 🔗 Vinculamos ambos lados antes de guardar
            for (DetalleFactura detalle : detalles) {
                detalle.setFactura(factura);
            }
            factura.setDetalles(detalles);

            // Ahora se guarda todo junto (gracias al Cascade)
            facturaRepo.save(factura);

            log.info("✅ Factura registrada correctamente (ID={}) con {} detalles y total={}",
                    factura.getId(), detalles.size(), totalNeto);

            // 📄 Generar PDF
            File pdf = facturaPdfServicio.generarFacturaPDF(factura);
            log.info("🧾 Factura PDF generada: {}", pdf.getAbsolutePath());

            // ✉️ Enviar correo
            try {
                String asunto = "Tu factura PhoenixStore #" + factura.getId();
                String cuerpo = String.format("""
                                Hola %s,
                                
                                Gracias por tu compra en PhoenixStore.
                                Adjuntamos la factura de tu pedido.
                                
                                Total pagado: $%,d
                                Método de pago: %s
                                
                                ¡Esperamos verte pronto!
                                """,
                        cliente.getUsuarios().getNombres(),
                        factura.getTotalNeto(),
                        factura.getMetodoPago());

                emailServicio.enviarFacturaConPDF(
                        cliente.getUsuarios().getEmail(),
                        asunto,
                        cuerpo,
                        pdf
                );

                log.info("📩 Correo enviado correctamente a {}", cliente.getUsuarios().getEmail());
            } catch (Exception e) {
                log.error("💥 Error enviando correo: {}", e.getMessage(), e);
            }

            return factura;

        } catch (Exception e) {
            log.error("💥 Error al registrar factura: {}", e.getMessage(), e);
            throw new RuntimeException("Error al registrar factura: " + e.getMessage());
        }
    }
}

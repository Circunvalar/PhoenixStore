package com.ucentral.edu.desarrollos.proyectophoenixstore.servicios;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.draw.LineSeparator;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ClienteDetalle;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.DetalleFactura;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Factura;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class FacturaPdfServicio {

    @Value("${phoenixstore.facturas.path:facturas}")
    private String facturasPath;

    /**
     * Genera una factura PDF cumpliendo lineamientos de la DIAN.
     */

    public File generarFacturaPDF(Factura factura) {
        log.info("🧾 Iniciando generación de factura PDF para factura ID: {}", factura.getId());

        try {
            // Crear carpeta si no existe
            File directorio = new File(facturasPath);
            if (!directorio.exists()) {
                if (directorio.mkdirs()) {
                    log.info("📁 Carpeta creada en ruta: {}", directorio.getAbsolutePath());
                } else {
                    log.error("❌ No se pudo crear el directorio de facturas: {}", facturasPath);
                    throw new IOException("Error al crear directorio de facturas");
                }
            }

            String nombreArchivo = String.format("Factura_%06d.pdf", factura.getId());
            File archivo = new File(directorio, nombreArchivo);
            log.info("📄 Archivo de factura: {}", archivo.getAbsolutePath());

            Document documento = new Document(PageSize.A4, 40, 40, 50, 50);
            PdfWriter.getInstance(documento, new FileOutputStream(archivo));
            documento.open();

            // ------------------------------
            // ENCABEZADO
            // ------------------------------
            log.debug("✍️ Escribiendo encabezado de factura...");
            Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font fontBold = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            Font fontNormal = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);

            Paragraph titulo = new Paragraph("FACTURA DE VENTA", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            documento.add(titulo);
            documento.add(new Paragraph(" "));

            documento.add(new Paragraph("PhoenixStore S.A.S", fontBold));
            documento.add(new Paragraph("NIT: 901.999.888-1", fontNormal));
            documento.add(new Paragraph("Dirección: Cra 10 # 25-30, Bogotá D.C.", fontNormal));
            documento.add(new Paragraph("Tel: +57 320 555 1234 | contacto@phoenixstore.com", fontNormal));
            documento.add(new Paragraph("Resolución DIAN No. 187640000111 (2024)", fontNormal));
            documento.add(new Paragraph("Prefijo: PSX", fontNormal));
            documento.add(new Paragraph("Número de Factura: PSX-" + factura.getId(), fontNormal));
            documento.add(new Paragraph("Fecha emisión: " + factura.getFechaEmision()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")), fontNormal));
            documento.add(new Paragraph(" "));
            documento.add(new LineSeparator());

            // ------------------------------
            // CLIENTE
            // ------------------------------
            log.debug("👤 Agregando datos del cliente...");
            documento.add(new Paragraph("DATOS DEL CLIENTE", fontBold));
            ClienteDetalle cliente = factura.getCliente();

            if (cliente != null && cliente.getUsuarios() != null) {
                documento.add(new Paragraph("Nombre: " +
                        cliente.getUsuarios().getNombres() + " " + cliente.getUsuarios().getApellidos(), fontNormal));
                documento.add(new Paragraph("Correo: " + cliente.getUsuarios().getEmail(), fontNormal));

                if (cliente.getNumerodocumento() != null)
                    documento.add(new Paragraph("Identificación: " + cliente.getNumerodocumento(), fontNormal));
                if (cliente.getDireccion() != null)
                    documento.add(new Paragraph("Dirección: " + cliente.getDireccion(), fontNormal));
            } else {
                log.warn("⚠️ No se encontraron datos completos del cliente.");
                documento.add(new Paragraph("Cliente: [Datos no disponibles]", fontNormal));
            }

            documento.add(new Paragraph(" "));
            documento.add(new LineSeparator());

            // ------------------------------
            // DETALLES DE PRODUCTOS
            // ------------------------------
            log.debug("🛍️ Agregando detalle de productos...");
            documento.add(new Paragraph("DETALLE DE PRODUCTOS", fontBold));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(5);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{4, 1, 2, 2, 2});

            agregarCeldaEncabezado(tabla, "Producto", fontBold);
            agregarCeldaEncabezado(tabla, "Cant.", fontBold);
            agregarCeldaEncabezado(tabla, "V. Unit.", fontBold);
            agregarCeldaEncabezado(tabla, "IVA", fontBold);
            agregarCeldaEncabezado(tabla, "Subtotal", fontBold);

            if (factura.getDetalles() == null || factura.getDetalles().isEmpty()) {
                log.warn("⚠️ La factura no tiene detalles asociados.");
                PdfPCell celda = new PdfPCell(new Phrase("Sin productos", fontNormal));
                celda.setColspan(5);
                celda.setHorizontalAlignment(Element.ALIGN_CENTER);
                tabla.addCell(celda);
            } else {
                for (DetalleFactura detalle : factura.getDetalles()) {
                    tabla.addCell(new Phrase(detalle.getProductos().getNombre(), fontNormal));
                    tabla.addCell(new Phrase(detalle.getCantidad().toString(), fontNormal));
                    tabla.addCell(new Phrase(String.format("$%,d", detalle.getPrecioUnitario()), fontNormal));
                    tabla.addCell(new Phrase(detalle.getIva() != null ? detalle.getIva().getPorcentaje() + "%" : "0%", fontNormal));
                    tabla.addCell(new Phrase(String.format("$%,d", detalle.getSubtotal()), fontNormal));
                }
            }

            documento.add(tabla);
            documento.add(new Paragraph(" "));
            documento.add(new LineSeparator());

            // ------------------------------
            // TOTALES
            // ------------------------------
            log.debug("💰 Agregando totales...");
            PdfPTable tablaTotales = new PdfPTable(2);
            tablaTotales.setWidthPercentage(40);
            tablaTotales.setHorizontalAlignment(Element.ALIGN_RIGHT);
            tablaTotales.setSpacingBefore(10);

            agregarCeldaTotal(tablaTotales, "Subtotal (sin IVA):", "$" + String.format("%,d", factura.getTotalBruto()), fontBold, fontNormal);
            agregarCeldaTotal(tablaTotales, "IVA total:", "$" + String.format("%,d", factura.getTotalIVA()), fontBold, fontNormal);
            agregarCeldaTotal(tablaTotales, "Total a pagar:", "$" + String.format("%,d", factura.getTotalNeto()), fontBold, fontBold);

            documento.add(tablaTotales);
            documento.add(new Paragraph(" "));

            // ------------------------------
            // PIE DE FACTURA
            // ------------------------------
            log.debug("📜 Agregando información legal y pie...");
            documento.add(new Paragraph("Método de pago: " + factura.getMetodoPago(), fontNormal));
            documento.add(new Paragraph("Estado del pago: " + factura.getEstadoPago(), fontNormal));
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph("Documento generado automáticamente por PhoenixStore.", fontNormal));
            documento.add(new Paragraph("Cumple con el Artículo 617 del Estatuto Tributario Colombiano.", fontNormal));

            documento.add(new Paragraph("\n\n________________________________________", fontNormal));
            documento.add(new Paragraph("Firma responsable PhoenixStore S.A.S", fontNormal));

            documento.close();
            log.info("✅ Factura PDF generada exitosamente: {}", archivo.getAbsolutePath());


            return archivo;

        } catch (Exception e) {
            log.error("❌ Error generando factura PDF: {}", e.getMessage(), e);
            return null;
        }
    }

    // ------------------------------
    // MÉTODOS AUXILIARES
    // ------------------------------
    private void agregarCeldaEncabezado(PdfPTable tabla, String texto, Font fuente) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        celda.setBackgroundColor(BaseColor.LIGHT_GRAY);
        celda.setPadding(6);
        tabla.addCell(celda);
    }

    private void agregarCeldaTotal(PdfPTable tabla, String label, String valor, Font fontLabel, Font fontValor) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, fontLabel));
        c1.setBorder(Rectangle.NO_BORDER);
        c1.setHorizontalAlignment(Element.ALIGN_RIGHT);
        PdfPCell c2 = new PdfPCell(new Phrase(valor, fontValor));
        c2.setBorder(Rectangle.NO_BORDER);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        tabla.addCell(c1);
        tabla.addCell(c2);
    }
}

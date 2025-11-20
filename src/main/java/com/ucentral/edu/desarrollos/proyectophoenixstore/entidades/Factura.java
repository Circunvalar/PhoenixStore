package com.ucentral.edu.desarrollos.proyectophoenixstore.entidades;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relación con el cliente que realiza la compra
    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id")
    private ClienteDetalle cliente;

    @Column(nullable = false)
    private LocalDateTime fechaEmision = LocalDateTime.now();

    @Column(nullable = false)
    private Integer totalBruto; // total sin IVA

    @Column(nullable = false)
    private Integer totalIVA; // valor total del IVA

    @Column(nullable = false)
    private Integer totalNeto; // total con IVA

    @Column(nullable = false)
    private String metodoPago; // ejemplo: "Tarjeta", "Efectivo", "Nequi"

    @Column(nullable = false)
    private String estadoPago;

    @OneToMany(mappedBy = "factura", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleFactura> detalles = new ArrayList<>();

}

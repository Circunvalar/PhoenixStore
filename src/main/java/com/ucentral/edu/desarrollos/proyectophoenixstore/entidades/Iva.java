package com.ucentral.edu.desarrollos.proyectophoenixstore.entidades;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "IVA")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Iva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String descripcion; // Ej: "General", "Exento", "Reducido"

    @Column(nullable = false)
    private Double porcentaje; // Ej: 0.19 para 19%

    // Puede aplicarse por categoría
    @OneToMany(mappedBy = "iva")
    private java.util.List<Productos> productos;
}

package com.ucentral.edu.desarrollos.proyectophoenixstore.entidades;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClienteDetalle {

    @Id
    private Long id; // mismo ID que el usuario

    @OneToOne
    @MapsId // usa el mismo ID del usuario
    @JoinColumn(name = "usuario_id")
    private Usuarios usuarios;

    @Column()
    private String numerodocumento;

    @Column()
    private String direccion;

    @Column()
    private String telefono;

    @Column()
    private String ciudad;

    @Column()
    private Integer puntosLealtad = 0;
}

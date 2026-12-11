package com.edu.preicfesGratuito.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Salon o aula fisica perteneciente a un nodo operativo.
 */
@Entity
@Table(
        name = "salon",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_salon_nodo_nombre", columnNames = {"id_nodo", "nombre"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "nodo")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Salon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_salon")
    @EqualsAndHashCode.Include
    private Long idSalon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nodo", nullable = false)
    private Nodo nodo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "capacidad", nullable = false)
    private Integer capacidad;

    @Column(name = "activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}

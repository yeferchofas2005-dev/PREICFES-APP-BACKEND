package com.edu.preicfesGratuito.entity;

import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Programacion de un simulacro para un nodo en una fecha y franja horaria especifica.
 */
@Entity
@Table(name = "agendamiento_simulacro")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"simulacro", "nodo"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class AgendamientoSimulacro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_agendamiento")
    @EqualsAndHashCode.Include
    private Long idAgendamiento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_simulacro", nullable = false)
    private Simulacro simulacro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nodo", nullable = false)
    private Nodo nodo;

    @Column(name = "fecha_programada", nullable = false)
    private LocalDate fechaProgramada;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    @Builder.Default
    private EstadoAgendamiento estado = EstadoAgendamiento.PROGRAMADO;

    @Column(name = "observacion", length = 500)
    private String observacion;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}

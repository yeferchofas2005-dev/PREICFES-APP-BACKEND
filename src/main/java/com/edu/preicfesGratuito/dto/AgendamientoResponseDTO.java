package com.edu.preicfesGratuito.dto;

import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DTO de respuesta con el detalle completo de un agendamiento de simulacro.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendamientoResponseDTO {

    private Long idAgendamiento;
    private Long idSimulacro;
    private String nombreSimulacro;
    private Integer tiempoLimiteMinutos;
    private Long idPeriodo;
    private String nombrePeriodo;
    private Long idNodo;
    private String nombreNodo;
    private String localidadNodo;
    private LocalDate fechaProgramada;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private EstadoAgendamiento estado;
    private String observacion;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
}

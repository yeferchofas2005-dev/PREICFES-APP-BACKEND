package com.edu.preicfesGratuito.dto;

import com.edu.preicfesGratuito.entity.AgendamientoSimulacro;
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

    public static AgendamientoResponseDTO fromEntity(AgendamientoSimulacro a) {
        return AgendamientoResponseDTO.builder()
                .idAgendamiento(a.getIdAgendamiento())
                .idSimulacro(a.getSimulacro().getIdSimulacro())
                .nombreSimulacro(a.getSimulacro().getNombre())
                .tiempoLimiteMinutos(a.getSimulacro().getTiempoLimiteMinutos())
                .idPeriodo(a.getSimulacro().getPeriodo() != null ? a.getSimulacro().getPeriodo().getIdPeriodo() : null)
                .nombrePeriodo(a.getSimulacro().getPeriodo() != null ? a.getSimulacro().getPeriodo().getNombre() : null)
                .idNodo(a.getNodo().getIdNodo())
                .nombreNodo(a.getNodo().getNombre())
                .localidadNodo(a.getNodo().getLocalidad() != null ? a.getNodo().getLocalidad().getNombre() : null)
                .fechaProgramada(a.getFechaProgramada())
                .horaInicio(a.getHoraInicio())
                .horaFin(a.getHoraFin())
                .estado(a.getEstado())
                .observacion(a.getObservacion())
                .fechaCreacion(a.getFechaCreacion())
                .fechaActualizacion(a.getFechaActualizacion())
                .build();
    }
}

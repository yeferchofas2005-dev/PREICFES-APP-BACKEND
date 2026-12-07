package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de entrada para reprogramar o modificar un agendamiento existente.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendamientoActualizarDTO {

    @NotNull(message = "El nodo es obligatorio")
    private Long idNodo;

    @NotNull(message = "La fecha programada es obligatoria")
    private LocalDate fechaProgramada;

    @NotNull(message = "La hora de inicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "La hora de fin es obligatoria")
    private LocalTime horaFin;

    @Size(max = 500, message = "La observación no puede superar los 500 caracteres")
    private String observacion;
}

package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * DTO de entrada para agendar un simulacro en una fecha para uno o varios nodos.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendamientoCrearDTO {

    @NotNull(message = "El simulacro es obligatorio")
    private Long idSimulacro;

    @NotNull(message = "La fecha programada es obligatoria")
    private LocalDate fechaProgramada;

    @NotNull(message = "La hora de inicio es obligatoria")
    private LocalTime horaInicio;

    private LocalTime horaFin;

    @NotEmpty(message = "Debes seleccionar al menos un nodo")
    private List<Long> idsNodos;

    @Size(max = 500, message = "La observación no puede superar los 500 caracteres")
    private String observacion;
}

package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO de entrada para crear o actualizar un periodo academico.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeriodoAcademicoRequestDTO {

    @NotBlank(message = "El nombre del periodo es obligatorio")
    @Size(max = 20, message = "El nombre del periodo no puede superar los 20 caracteres")
    private String nombre;

    @NotNull(message = "La fecha de inicio es obligatoria")
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria")
    private LocalDate fechaFin;

    private Boolean activo;
}

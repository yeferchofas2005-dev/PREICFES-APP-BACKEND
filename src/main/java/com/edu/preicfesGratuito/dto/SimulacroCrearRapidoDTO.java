package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para crear un simulacro en el periodo academico activo.
 * Si {@code tiempoLimiteMinutos} es nulo, aplica {@code DURACION_SIMULACRO_MINUTOS}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulacroCrearRapidoDTO {

    @NotBlank(message = "El nombre del simulacro es obligatorio")
    @Size(max = 200, message = "El nombre no puede superar los 200 caracteres")
    private String nombre;

    @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
    private String descripcion;

    @Min(value = 1, message = "La duración debe ser mayor o igual a 1 minuto")
    private Integer tiempoLimiteMinutos;
}

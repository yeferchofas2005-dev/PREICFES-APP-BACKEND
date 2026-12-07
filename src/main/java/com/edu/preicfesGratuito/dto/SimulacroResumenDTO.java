package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Informacion resumida de un simulacro activo para catalogos de agendamiento.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulacroResumenDTO {

    private Long idSimulacro;
    private String nombre;
    private String descripcion;
    private Integer tiempoLimiteMinutos;
    private Long idPeriodo;
    private String nombrePeriodo;
}

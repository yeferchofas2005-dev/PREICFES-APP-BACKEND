package com.edu.preicfesGratuito.dto;

import lombok.*;
import java.time.LocalDate;

/**
 * Representacion de un periodo academico con su estado y conteo de recursos asociados.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PeriodoAcademicoDTO {

    private Long idPeriodo;
    private String nombre;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private boolean activo;
    private long totalBancos;
    private long totalSimulacros;
}

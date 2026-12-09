package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Catalogos y parametros informativos para el calendario de simulacros en solo lectura.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarioCatalogosDTO {

    private PeriodoAcademicoDTO periodoActivo;
    private List<PeriodoAcademicoDTO> periodos;
    private List<SimulacroResumenDTO> simulacros;
    private List<NodoSimpleDTO> nodos;
    private int maxNodosConcurrentesDia;
    private int duracionSimulacroMinutos;
}

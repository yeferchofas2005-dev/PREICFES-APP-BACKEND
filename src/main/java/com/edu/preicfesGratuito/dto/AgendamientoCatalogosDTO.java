package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Catalogos y parametros operativos requeridos por la pantalla de agendamiento.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendamientoCatalogosDTO {

    private PeriodoAcademicoDTO periodoActivo;
    private List<SimulacroResumenDTO> simulacros;
    private List<NodoSimpleDTO> nodos;
    private int maxNodosConcurrentesDia;
    private int duracionSimulacroMinutos;
}

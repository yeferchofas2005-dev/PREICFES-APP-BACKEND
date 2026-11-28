package com.edu.preicfesGratuito.repository;

import java.time.LocalDate;

/**
 * Proyeccion agregada con los datos de un periodo academico y el conteo
 * de bancos de preguntas y simulacros asociados.
 */
public interface PeriodoResumenProjection {

    Long getIdPeriodo();

    String getNombre();

    LocalDate getFechaInicio();

    LocalDate getFechaFin();

    Boolean getActivo();

    long getTotalBancos();

    long getTotalSimulacros();
}

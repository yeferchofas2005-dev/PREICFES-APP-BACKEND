package com.edu.preicfesGratuito.repository;

/**
 * Proyeccion agregada para contar salones totales y activos por nodo sin N+1 queries.
 */
public interface SalonConteoProjection {

    Long getIdNodo();

    Long getTotalSalones();

    Long getSalonesActivos();
}

package com.edu.preicfesGratuito.repository;

/**
 * Proyeccion agregada para contar nodos por localidad sin N+1 queries.
 */
public interface NodoConteoLocalidadProjection {

    Long getIdLocalidad();

    Long getTotalNodos();
}

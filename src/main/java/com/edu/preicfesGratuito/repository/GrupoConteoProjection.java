package com.edu.preicfesGratuito.repository;

/**
 * Proyeccion agregada para contar estudiantes inscritos por grupo sin N+1 queries.
 */
public interface GrupoConteoProjection {

    Long getIdGrupo();

    Long getTotalEstudiantes();
}

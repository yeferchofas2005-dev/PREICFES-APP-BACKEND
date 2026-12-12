package com.edu.preicfesGratuito.repository;

/**
 * Proyeccion nativa para listar estudiantes de un nodo junto con su grupo en el periodo activo.
 */
public interface EstudianteGrupoProjection {

    Long getIdUsuario();

    String getNombres();

    String getApellidos();

    String getDocumento();

    String getCorreo();

    Boolean getActivo();

    Long getIdGrupo();

    String getNombreGrupo();
}

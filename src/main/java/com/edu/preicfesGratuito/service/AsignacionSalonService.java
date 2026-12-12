package com.edu.preicfesGratuito.service;

import com.edu.preicfesGratuito.dto.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de negocio para que el Coordinador de nodo gestione grupos,
 * vinculacion de estudiantes y asignaciones fijas o por fin de semana.
 */
public interface AsignacionSalonService {

    AsignacionCatalogosDTO obtenerCatalogos(Long idCoordinador);

    // ===== Grupos y Estudiantes del Nodo =====

    List<GrupoAsignacionDTO> listarGruposPeriodoActivo(Long idCoordinador);

    GrupoAsignacionDTO crearGrupo(Long idCoordinador, GrupoRequestDTO request);

    GrupoAsignacionDTO actualizarGrupo(Long idCoordinador, Long idGrupo, GrupoRequestDTO request);

    GrupoAsignacionDTO cambiarEstadoGrupo(Long idCoordinador, Long idGrupo, CambiarEstadoDTO request);

    PaginaResponseDTO<EstudianteGrupoItemDTO> listarEstudiantesNodo(
            Long idCoordinador,
            String busqueda,
            Long idGrupo,
            boolean soloSinGrupo,
            int page,
            int size
    );

    GrupoAsignacionDTO vincularEstudiantesAGrupo(
            Long idCoordinador,
            Long idGrupo,
            VincularEstudiantesGrupoDTO request
    );

    GrupoAsignacionDTO removerEstudiantesDeGrupo(
            Long idCoordinador,
            Long idGrupo,
            VincularEstudiantesGrupoDTO request
    );

    // ===== Asignaciones Fijas y Temporales =====

    List<AsignacionSalonDTO> listarAsignacionesFijas(Long idCoordinador);

    List<AsignacionSalonDTO> listarAsignacionesTemporales(Long idCoordinador);

    ProgramacionFinSemanaDTO obtenerProgramacionPorFecha(Long idCoordinador, LocalDate fecha);

    AsignacionSalonDTO crearAsignacion(Long idCoordinador, AsignacionSalonRequestDTO request);

    AsignacionSalonDTO actualizarAsignacion(Long idCoordinador, Long idAsignacion, AsignacionSalonRequestDTO request);

    AsignacionSalonDTO cambiarEstadoAsignacion(Long idCoordinador, Long idAsignacion, CambiarEstadoDTO request);
}

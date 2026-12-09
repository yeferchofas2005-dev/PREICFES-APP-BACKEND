package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.AgendamientoSimulacro;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio para consultar y validar agendamientos de simulacros por fecha y nodo.
 */
@Repository
public interface AgendamientoSimulacroRepository extends JpaRepository<AgendamientoSimulacro, Long> {

    @Query("""
            SELECT a FROM AgendamientoSimulacro a
            JOIN FETCH a.nodo n
            JOIN FETCH n.localidad
            JOIN FETCH a.simulacro s
            WHERE a.fechaProgramada = :fecha
              AND a.estado = com.edu.preicfesGratuito.enums.EstadoAgendamiento.PROGRAMADO
              AND (:excluirId IS NULL OR a.idAgendamiento <> :excluirId)
            ORDER BY a.horaInicio ASC, n.nombre ASC
            """)
    List<AgendamientoSimulacro> findProgramadosEnFecha(
            @Param("fecha") LocalDate fecha,
            @Param("excluirId") Long excluirId
    );

    @Query("""
            SELECT a FROM AgendamientoSimulacro a
            JOIN FETCH a.nodo n
            JOIN FETCH a.simulacro s
            WHERE n.idNodo IN :idsNodos
              AND a.fechaProgramada = :fecha
              AND a.estado = com.edu.preicfesGratuito.enums.EstadoAgendamiento.PROGRAMADO
              AND a.horaInicio < :horaFin
              AND a.horaFin > :horaInicio
              AND (:excluirId IS NULL OR a.idAgendamiento <> :excluirId)
            ORDER BY n.nombre ASC, a.horaInicio ASC
            """)
    List<AgendamientoSimulacro> findSolapamientos(
            @Param("idsNodos") List<Long> idsNodos,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin,
            @Param("excluirId") Long excluirId
    );

    @Query("""
            SELECT a FROM AgendamientoSimulacro a
            JOIN FETCH a.simulacro s
            JOIN FETCH s.periodo
            JOIN FETCH a.nodo n
            JOIN FETCH n.localidad
            WHERE a.idAgendamiento = :idAgendamiento
            """)
    Optional<AgendamientoSimulacro> findByIdWithDetalles(@Param("idAgendamiento") Long idAgendamiento);

    @Query("""
            SELECT a FROM AgendamientoSimulacro a
            JOIN FETCH a.simulacro s
            JOIN FETCH s.periodo
            JOIN FETCH a.nodo n
            JOIN FETCH n.localidad
            WHERE (:fechaDesde IS NULL OR a.fechaProgramada >= :fechaDesde)
              AND (:fechaHasta IS NULL OR a.fechaProgramada <= :fechaHasta)
              AND (:idNodo IS NULL OR n.idNodo = :idNodo)
              AND (:idSimulacro IS NULL OR s.idSimulacro = :idSimulacro)
              AND (:estado IS NULL OR a.estado = :estado)
            ORDER BY a.fechaProgramada ASC, a.horaInicio ASC, n.nombre ASC
            """)
    List<AgendamientoSimulacro> buscarConFiltros(
            @Param("fechaDesde") LocalDate fechaDesde,
            @Param("fechaHasta") LocalDate fechaHasta,
            @Param("idNodo") Long idNodo,
            @Param("idSimulacro") Long idSimulacro,
            @Param("estado") EstadoAgendamiento estado
    );

    @Query("""
            SELECT a FROM AgendamientoSimulacro a
            JOIN FETCH a.simulacro s
            JOIN FETCH s.periodo p
            JOIN FETCH a.nodo n
            JOIN FETCH n.localidad
            WHERE (:fechaDesde IS NULL OR a.fechaProgramada >= :fechaDesde)
              AND (:fechaHasta IS NULL OR a.fechaProgramada <= :fechaHasta)
              AND (:idNodo IS NULL OR n.idNodo = :idNodo)
              AND (:idSimulacro IS NULL OR s.idSimulacro = :idSimulacro)
              AND (:idPeriodo IS NULL OR p.idPeriodo = :idPeriodo)
              AND (:estado IS NULL OR a.estado = :estado)
            ORDER BY a.fechaProgramada ASC, a.horaInicio ASC, n.nombre ASC
            """)
    List<AgendamientoSimulacro> buscarCalendarioConFiltros(
            @Param("fechaDesde") LocalDate fechaDesde,
            @Param("fechaHasta") LocalDate fechaHasta,
            @Param("idNodo") Long idNodo,
            @Param("idSimulacro") Long idSimulacro,
            @Param("idPeriodo") Long idPeriodo,
            @Param("estado") EstadoAgendamiento estado
    );

    @Query("""
            SELECT DISTINCT a FROM AgendamientoSimulacro a
            JOIN FETCH a.simulacro s
            JOIN FETCH s.periodo p
            JOIN FETCH a.nodo n
            JOIN FETCH n.localidad
            WHERE a.estado = com.edu.preicfesGratuito.enums.EstadoAgendamiento.PROGRAMADO
              AND s.activo = true
              AND p.activo = true
              AND EXISTS (
                  SELECT 1 FROM GrupoEstudiante ge
                  JOIN ge.estudiante u
                  JOIN ge.grupo g
                  WHERE ge.idEstudiante = :idEstudiante
                    AND u.activo = true
                    AND g.activo = true
                    AND g.nodo.idNodo = n.idNodo
                    AND g.periodo.idPeriodo = p.idPeriodo
              )
            ORDER BY a.fechaProgramada ASC, a.horaInicio ASC
            """)
    List<AgendamientoSimulacro> findCalendarioEstudiantePeriodoActivo(@Param("idEstudiante") Long idEstudiante);
}

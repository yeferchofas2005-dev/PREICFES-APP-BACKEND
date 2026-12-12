package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.AsignacionSalon;
import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio para gestionar asignaciones fijas y temporales de salones,
 * profesores y grupos dentro de un nodo y periodo academico.
 */
@Repository
public interface AsignacionSalonRepository extends JpaRepository<AsignacionSalon, Long> {

    @Query("""
            SELECT a FROM AsignacionSalon a
            JOIN FETCH a.nodo n
            JOIN FETCH a.periodo per
            JOIN FETCH a.grupo g
            JOIN FETCH a.salon s
            JOIN FETCH a.profesor p
            WHERE a.idAsignacion = :idAsignacion
            """)
    Optional<AsignacionSalon> findByIdWithDetalles(@Param("idAsignacion") Long idAsignacion);

    @Query("""
            SELECT a FROM AsignacionSalon a
            JOIN FETCH a.nodo n
            JOIN FETCH a.periodo per
            JOIN FETCH a.grupo g
            JOIN FETCH a.salon s
            JOIN FETCH a.profesor p
            WHERE a.nodo.idNodo = :idNodo
              AND a.periodo.idPeriodo = :idPeriodo
              AND a.tipoAsignacion = :tipo
            ORDER BY a.activo DESC, a.diaSemana ASC, a.fechaEspecifica DESC, a.horaInicio ASC, s.nombre ASC
            """)
    List<AsignacionSalon> findByNodoAndPeriodoAndTipo(
            @Param("idNodo") Long idNodo,
            @Param("idPeriodo") Long idPeriodo,
            @Param("tipo") TipoAsignacionSalon tipo
    );

    @Query("""
            SELECT a FROM AsignacionSalon a
            JOIN FETCH a.nodo n
            JOIN FETCH a.periodo per
            JOIN FETCH a.grupo g
            JOIN FETCH a.salon s
            JOIN FETCH a.profesor p
            WHERE a.nodo.idNodo = :idNodo
              AND a.periodo.idPeriodo = :idPeriodo
              AND a.activo = true
              AND a.tipoAsignacion = com.edu.preicfesGratuito.enums.TipoAsignacionSalon.FIJA
              AND a.diaSemana = :diaSemana
            ORDER BY a.horaInicio ASC, s.nombre ASC
            """)
    List<AsignacionSalon> findActivasFijasByNodoAndPeriodoAndDia(
            @Param("idNodo") Long idNodo,
            @Param("idPeriodo") Long idPeriodo,
            @Param("diaSemana") DiaClaseFinSemana diaSemana
    );

    @Query("""
            SELECT a FROM AsignacionSalon a
            JOIN FETCH a.nodo n
            JOIN FETCH a.periodo per
            JOIN FETCH a.grupo g
            JOIN FETCH a.salon s
            JOIN FETCH a.profesor p
            WHERE a.nodo.idNodo = :idNodo
              AND a.periodo.idPeriodo = :idPeriodo
              AND a.activo = true
              AND g.activo = true
              AND s.activo = true
              AND (
                    (a.tipoAsignacion = com.edu.preicfesGratuito.enums.TipoAsignacionSalon.TEMPORAL AND a.fechaEspecifica = :fecha)
                 OR (:diaSemana IS NOT NULL AND a.tipoAsignacion = com.edu.preicfesGratuito.enums.TipoAsignacionSalon.FIJA AND a.diaSemana = :diaSemana)
              )
            ORDER BY a.horaInicio ASC, s.nombre ASC, g.nombre ASC
            """)
    List<AsignacionSalon> findActivasParaEvaluarFecha(
            @Param("idNodo") Long idNodo,
            @Param("idPeriodo") Long idPeriodo,
            @Param("fecha") LocalDate fecha,
            @Param("diaSemana") DiaClaseFinSemana diaSemana
    );
}

package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de periodos academicos que delimitan bancos y simulacros.
 */
@Repository
public interface PeriodoAcademicoRepository extends JpaRepository<PeriodoAcademico, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdPeriodoNot(String nombre, Long idPeriodo);

    Optional<PeriodoAcademico> findFirstByActivoTrue();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE PeriodoAcademico p SET p.activo = false WHERE p.activo = true AND (:idPeriodo IS NULL OR p.idPeriodo <> :idPeriodo)")
    int desactivarOtrosPeriodos(@Param("idPeriodo") Long idPeriodo);

    @Query(value = """
            SELECT
                p.id_periodo AS idPeriodo,
                p.nombre AS nombre,
                p.fecha_inicio AS fechaInicio,
                p.fecha_fin AS fechaFin,
                p.activo AS activo,
                COUNT(DISTINCT b.id_banco) AS totalBancos,
                COUNT(DISTINCT s.id_simulacro) AS totalSimulacros
            FROM periodo_academico p
            LEFT JOIN banco_preguntas b ON b.id_periodo = p.id_periodo
            LEFT JOIN simulacro s ON s.id_periodo = p.id_periodo
            GROUP BY p.id_periodo, p.nombre, p.fecha_inicio, p.fecha_fin, p.activo
            ORDER BY p.activo DESC, p.fecha_inicio DESC, p.id_periodo DESC
            """, nativeQuery = true)
    List<PeriodoResumenProjection> findResumenPeriodos();

    @Query(value = """
            SELECT
                p.id_periodo AS idPeriodo,
                p.nombre AS nombre,
                p.fecha_inicio AS fechaInicio,
                p.fecha_fin AS fechaFin,
                p.activo AS activo,
                COUNT(DISTINCT b.id_banco) AS totalBancos,
                COUNT(DISTINCT s.id_simulacro) AS totalSimulacros
            FROM periodo_academico p
            LEFT JOIN banco_preguntas b ON b.id_periodo = p.id_periodo
            LEFT JOIN simulacro s ON s.id_periodo = p.id_periodo
            WHERE p.id_periodo = :idPeriodo
            GROUP BY p.id_periodo, p.nombre, p.fecha_inicio, p.fecha_fin, p.activo
            """, nativeQuery = true)
    Optional<PeriodoResumenProjection> findResumenPeriodoById(@Param("idPeriodo") Long idPeriodo);
}

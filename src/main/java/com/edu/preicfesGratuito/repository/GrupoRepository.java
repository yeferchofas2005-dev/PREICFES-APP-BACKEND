package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de grupos academicos dirigidos por un profesor en un nodo.
 */
@Repository
public interface GrupoRepository extends JpaRepository<Grupo, Long> {

    /**
     * Lista los grupos activos de un nodo pertenecientes al periodo academico activo.
     */
    @Query("""
            SELECT g FROM Grupo g
            WHERE g.nodo.idNodo = :idNodo
              AND g.activo = true
              AND g.periodo.activo = true
            """)
    List<Grupo> findByNodoIdNodoAndActivoTrue(@Param("idNodo") Long idNodo);

    @Query("""
            SELECT g FROM Grupo g
            JOIN FETCH g.nodo n
            JOIN FETCH g.profesor p
            JOIN FETCH g.periodo per
            WHERE g.nodo.idNodo = :idNodo
              AND g.periodo.idPeriodo = :idPeriodo
            ORDER BY g.activo DESC, g.nombre ASC
            """)
    List<Grupo> findWithDetallesByNodoAndPeriodo(
            @Param("idNodo") Long idNodo,
            @Param("idPeriodo") Long idPeriodo
    );

    @Query("""
            SELECT g FROM Grupo g
            JOIN FETCH g.nodo n
            JOIN FETCH g.profesor p
            JOIN FETCH g.periodo per
            WHERE g.idGrupo = :idGrupo
            """)
    Optional<Grupo> findWithDetallesByIdGrupo(@Param("idGrupo") Long idGrupo);

    boolean existsByNodoIdNodoAndPeriodoIdPeriodoAndNombreIgnoreCase(Long idNodo, Long idPeriodo, String nombre);

    boolean existsByNodoIdNodoAndPeriodoIdPeriodoAndNombreIgnoreCaseAndIdGrupoNot(
            Long idNodo,
            Long idPeriodo,
            String nombre,
            Long idGrupo
    );
}

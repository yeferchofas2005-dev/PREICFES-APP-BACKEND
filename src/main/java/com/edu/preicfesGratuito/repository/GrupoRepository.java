package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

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
}

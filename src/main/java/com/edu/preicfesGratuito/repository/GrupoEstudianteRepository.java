package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.GrupoEstudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio de la relacion estudiante-grupo.
 *
 * <p>Cada estudiante pertenece a un unico grupo; la llave primaria es
 * {@code id_estudiante}.</p>
 */
@Repository
public interface GrupoEstudianteRepository extends JpaRepository<GrupoEstudiante, Long> {

    @Query("""
            SELECT ge FROM GrupoEstudiante ge
            JOIN FETCH ge.grupo g
            JOIN FETCH g.periodo
            WHERE ge.idEstudiante = :idEstudiante
            """)
    Optional<GrupoEstudiante> findByIdWithGrupoAndPeriodo(@Param("idEstudiante") Long idEstudiante);
}

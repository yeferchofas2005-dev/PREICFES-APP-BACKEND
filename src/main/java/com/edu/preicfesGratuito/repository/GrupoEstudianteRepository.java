package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.GrupoEstudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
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

    @Query("""
            SELECT ge.grupo.idGrupo AS idGrupo, COUNT(ge) AS totalEstudiantes
            FROM GrupoEstudiante ge
            WHERE ge.grupo.idGrupo IN :idsGrupo
            GROUP BY ge.grupo.idGrupo
            """)
    List<GrupoConteoProjection> countEstudiantesPorGrupos(@Param("idsGrupo") Collection<Long> idsGrupo);

    @Query("""
            SELECT ge FROM GrupoEstudiante ge
            JOIN FETCH ge.grupo g
            WHERE ge.idEstudiante IN :idsEstudiante
            """)
    List<GrupoEstudiante> findByIdEstudianteInWithGrupo(@Param("idsEstudiante") Collection<Long> idsEstudiante);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM GrupoEstudiante ge WHERE ge.grupo.idGrupo = :idGrupo AND ge.idEstudiante IN :idsEstudiante")
    int deleteByGrupoIdAndEstudianteIds(
            @Param("idGrupo") Long idGrupo,
            @Param("idsEstudiante") Collection<Long> idsEstudiante
    );
}

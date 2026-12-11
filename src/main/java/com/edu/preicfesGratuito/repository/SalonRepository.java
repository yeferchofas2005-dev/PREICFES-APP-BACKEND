package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Salon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio para gestionar salones/aulas vinculados a un nodo.
 */
@Repository
public interface SalonRepository extends JpaRepository<Salon, Long> {

    @Query("SELECT s FROM Salon s JOIN FETCH s.nodo WHERE s.nodo.idNodo = :idNodo ORDER BY s.nombre ASC")
    List<Salon> findByNodoIdNodoOrderByNombreAsc(@Param("idNodo") Long idNodo);

    @Query("SELECT s FROM Salon s JOIN FETCH s.nodo WHERE s.idSalon = :idSalon")
    Optional<Salon> findWithNodoByIdSalon(@Param("idSalon") Long idSalon);

    boolean existsByNodoIdNodoAndNombreIgnoreCase(Long idNodo, String nombre);

    boolean existsByNodoIdNodoAndNombreIgnoreCaseAndIdSalonNot(Long idNodo, String nombre, Long idSalon);

    @Query("""
            SELECT
                s.nodo.idNodo AS idNodo,
                COUNT(s) AS totalSalones,
                SUM(CASE WHEN s.activo = true THEN 1 ELSE 0 END) AS salonesActivos
            FROM Salon s
            GROUP BY s.nodo.idNodo
            """)
    List<SalonConteoProjection> countSalonesPorNodo();
}

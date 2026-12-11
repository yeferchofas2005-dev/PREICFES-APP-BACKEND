package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Nodo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de nodos o sedes operativas asociadas a una localidad.
 */
@Repository
public interface NodoRepository extends JpaRepository<Nodo, Long> {

    /**
     * Lista nodos activos con su localidad cargada para evitar consultas N+1.
     */
    @Query("SELECT n FROM Nodo n JOIN FETCH n.localidad WHERE n.activo = true ORDER BY n.nombre ASC")
    List<Nodo> findAllActivosWithLocalidad();

    @Query("SELECT n FROM Nodo n JOIN FETCH n.localidad ORDER BY n.nombre ASC")
    List<Nodo> findAllWithLocalidadOrderByNombre();

    @Query("SELECT n FROM Nodo n JOIN FETCH n.localidad WHERE n.idNodo = :idNodo")
    Optional<Nodo> findWithLocalidadByIdNodo(@Param("idNodo") Long idNodo);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNodoNot(String nombre, Long idNodo);

    @Query("""
            SELECT n.localidad.idLocalidad AS idLocalidad, COUNT(n) AS totalNodos
            FROM Nodo n
            GROUP BY n.localidad.idLocalidad
            """)
    List<NodoConteoLocalidadProjection> countNodosPorLocalidad();
}

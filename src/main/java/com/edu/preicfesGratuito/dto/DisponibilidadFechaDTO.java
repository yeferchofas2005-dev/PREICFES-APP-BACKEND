package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Resumen de ocupacion de nodos y cupos disponibles para una fecha especifica.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DisponibilidadFechaDTO {

    private LocalDate fecha;
    private int maxNodosConcurrentesDia;
    private int totalNodosOcupados;
    private int cuposDisponibles;
    private List<NodoSimpleDTO> nodosOcupados;
}

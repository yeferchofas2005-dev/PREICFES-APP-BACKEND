package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionCatalogosDTO {

    private Long idNodo;
    private String nombreNodo;
    private Long idPeriodoActivo;
    private String nombrePeriodoActivo;
    private LocalDate fechaInicioPeriodo;
    private LocalDate fechaFinPeriodo;
    private boolean permitirCodocenciaSalon;
    private List<SalonDTO> salones;
    private List<ProfesorResumenDTO> profesores;
}

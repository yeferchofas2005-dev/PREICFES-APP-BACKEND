package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodoGestionDTO {

    private Long idNodo;
    private Long idLocalidad;
    private String nombreLocalidad;
    private String nombre;
    private String descripcion;
    private Boolean activo;
    private long totalSalones;
    private long salonesActivos;
    private List<CoordinadorResumenDTO> coordinadores;
}

package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrupoAsignacionDTO {

    private Long idGrupo;
    private Long idNodo;
    private Long idPeriodo;
    private String nombrePeriodo;
    private Long idProfesorBase;
    private String nombreProfesorBase;
    private String nombre;
    private Boolean activo;
    private Long totalEstudiantes;
}

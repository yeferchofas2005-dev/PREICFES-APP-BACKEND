package com.edu.preicfesGratuito.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstudianteGrupoItemDTO {

    private Long idUsuario;
    private String nombres;
    private String apellidos;
    private String documento;
    private String correo;
    private Boolean activo;
    private Long idGrupo;
    private String nombreGrupo;
}

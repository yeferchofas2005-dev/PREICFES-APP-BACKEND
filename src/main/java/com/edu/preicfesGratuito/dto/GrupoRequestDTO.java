package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrupoRequestDTO {

    @NotBlank(message = "El nombre del grupo es obligatorio")
    @Size(max = 100, message = "El nombre del grupo no puede superar 100 caracteres")
    private String nombre;

    @NotNull(message = "El profesor base del grupo es obligatorio")
    private Long idProfesorBase;

    private Boolean activo;
}

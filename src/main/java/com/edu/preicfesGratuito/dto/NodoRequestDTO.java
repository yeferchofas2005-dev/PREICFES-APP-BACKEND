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
public class NodoRequestDTO {

    @NotNull(message = "La localidad es obligatoria")
    private Long idLocalidad;

    @NotBlank(message = "El nombre del nodo es obligatorio")
    @Size(max = 150, message = "El nombre del nodo no puede superar los 150 caracteres")
    private String nombre;

    @Size(max = 2000, message = "La descripcion no puede superar los 2000 caracteres")
    private String descripcion;

    private Boolean activo;
}

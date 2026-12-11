package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class SalonRequestDTO {

    @NotBlank(message = "El nombre o codigo del salon es obligatorio")
    @Size(max = 100, message = "El nombre del salon no puede superar los 100 caracteres")
    private String nombre;

    @NotNull(message = "La capacidad del salon es obligatoria")
    @Min(value = 1, message = "La capacidad minima es 1 estudiante")
    @Max(value = 500, message = "La capacidad maxima permitida es 500 estudiantes")
    private Integer capacidad;

    private Boolean activo;
}

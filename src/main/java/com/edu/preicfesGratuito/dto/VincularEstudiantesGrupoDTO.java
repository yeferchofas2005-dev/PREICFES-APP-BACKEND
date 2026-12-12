package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VincularEstudiantesGrupoDTO {

    @NotEmpty(message = "Debes seleccionar al menos un estudiante")
    private List<Long> idsEstudiantes;
}

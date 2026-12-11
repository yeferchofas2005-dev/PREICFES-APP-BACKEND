package com.edu.preicfesGratuito.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodoCoordinadoresRequestDTO {

    @NotNull(message = "La lista de coordinadores es obligatoria")
    private List<Long> idsCoordinadores;
}

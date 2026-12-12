package com.edu.preicfesGratuito.dto;

import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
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
public class ProgramacionFinSemanaDTO {

    private LocalDate fecha;
    private DiaClaseFinSemana diaSemana;
    private int totalAsignaciones;
    private int totalTemporales;
    private int totalFijasAplicadas;
    private List<AsignacionSalonDTO> asignaciones;
}

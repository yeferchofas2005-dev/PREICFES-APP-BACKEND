package com.edu.preicfesGratuito.dto;

import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionSalonRequestDTO {

    @NotNull(message = "El grupo es obligatorio")
    private Long idGrupo;

    @NotNull(message = "El salon es obligatorio")
    private Long idSalon;

    @NotNull(message = "El profesor es obligatorio")
    private Long idProfesor;

    @NotNull(message = "El tipo de asignacion (FIJA o TEMPORAL) es obligatorio")
    private TipoAsignacionSalon tipoAsignacion;

    private DiaClaseFinSemana diaSemana;

    private LocalDate fechaEspecifica;

    @NotNull(message = "La hora de inicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "La hora de fin es obligatoria")
    private LocalTime horaFin;

    private Boolean codocenciaAutorizada;

    @Size(max = 255, message = "Las observaciones no pueden superar 255 caracteres")
    private String observaciones;
}

package com.edu.preicfesGratuito.dto;

import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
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
public class AsignacionSalonDTO {

    private Long idAsignacion;
    private Long idNodo;
    private Long idPeriodo;
    private Long idGrupo;
    private String nombreGrupo;
    private Long totalEstudiantesGrupo;
    private Long idSalon;
    private String nombreSalon;
    private Integer capacidadSalon;
    private boolean superaCapacidad;
    private Long idProfesor;
    private String nombreProfesor;
    private TipoAsignacionSalon tipoAsignacion;
    private DiaClaseFinSemana diaSemana;
    private LocalDate fechaEspecifica;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private Boolean codocenciaAutorizada;
    private String observaciones;
    private Boolean activo;
    private boolean esCambioTemporal;
}

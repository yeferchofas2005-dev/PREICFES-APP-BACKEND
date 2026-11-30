package com.edu.preicfesGratuito.service;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoRequestDTO;

import java.util.List;

/**
 * Contrato de negocio para la gestion de periodos academicos.
 */
public interface PeriodoAcademicoService {

    List<PeriodoAcademicoDTO> listarTodos();

    PeriodoAcademicoDTO obtenerPorId(Long idPeriodo);

    PeriodoAcademicoDTO obtenerPeriodoActivo();

    PeriodoAcademicoDTO crear(PeriodoAcademicoRequestDTO request);

    PeriodoAcademicoDTO actualizar(Long idPeriodo, PeriodoAcademicoRequestDTO request);

    PeriodoAcademicoDTO cambiarEstado(Long idPeriodo, CambiarEstadoDTO request);
}

package com.edu.preicfesGratuito.service;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de negocio para el agendamiento de simulacros por dia y nodo
 * con control de concurrencia y solapamientos.
 */
public interface AgendamientoSimulacroService {

    AgendamientoCatalogosDTO obtenerCatalogos();

    DisponibilidadFechaDTO consultarDisponibilidadFecha(LocalDate fecha);

    List<AgendamientoResponseDTO> listar(
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            Long idNodo,
            Long idSimulacro,
            EstadoAgendamiento estado
    );

    List<AgendamientoResponseDTO> agendar(AgendamientoCrearDTO request);

    AgendamientoResponseDTO actualizar(Long idAgendamiento, AgendamientoActualizarDTO request);

    AgendamientoResponseDTO cancelar(Long idAgendamiento);

    SimulacroResumenDTO crearSimulacroRapido(SimulacroCrearRapidoDTO request);

    SimulacroResumenDTO actualizarSimulacroRapido(Long idSimulacro, SimulacroCrearRapidoDTO request);

    CalendarioCatalogosDTO obtenerCatalogosCalendario();

    List<AgendamientoResponseDTO> listarCalendario(
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            Long idNodo,
            Long idSimulacro,
            Long idPeriodo,
            EstadoAgendamiento estado
    );
}

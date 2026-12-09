package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.service.AgendamientoSimulacroService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CalendarioSimulacroControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AgendamientoSimulacroService agendamientoService;

    @InjectMocks
    private CalendarioSimulacroController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void catalogosYListarCalendario_retornan200Y400SiRangoInvalido() throws Exception {
        when(agendamientoService.obtenerCatalogosCalendario()).thenReturn(
                CalendarioCatalogosDTO.builder()
                        .maxNodosConcurrentesDia(3)
                        .duracionSimulacroMinutos(240)
                        .periodos(List.of(PeriodoAcademicoDTO.builder().idPeriodo(1L).nombre("2026-1").activo(true).build()))
                        .simulacros(List.of())
                        .nodos(List.of(new NodoSimpleDTO(1L, "Kennedy Central", "KENNEDY")))
                        .build()
        );
        when(agendamientoService.listarCalendario(null, null, null, null, 1L, EstadoAgendamiento.PROGRAMADO))
                .thenReturn(List.of(
                        AgendamientoResponseDTO.builder()
                                .idAgendamiento(10L)
                                .nombreSimulacro("Simulacro 1")
                                .nombreNodo("Kennedy Central")
                                .fechaProgramada(LocalDate.of(2026, 6, 6))
                                .horaInicio(LocalTime.of(7, 0))
                                .horaFin(LocalTime.of(11, 0))
                                .estado(EstadoAgendamiento.PROGRAMADO)
                                .build()
                ));
        when(agendamientoService.listarCalendario(
                LocalDate.of(2026, 7, 1), LocalDate.of(2026, 6, 1), null, null, null, null
        )).thenThrow(new BadRequestException("Rango inválido"));

        mockMvc.perform(get("/api/profesor/calendario-simulacros/catalogos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodos[0].nombre").value("2026-1"))
                .andExpect(jsonPath("$.nodos[0].nombre").value("Kennedy Central"));

        mockMvc.perform(get("/api/profesor/calendario-simulacros?idPeriodo=1&estado=PROGRAMADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreNodo").value("Kennedy Central"));

        mockMvc.perform(get("/api/profesor/calendario-simulacros?fechaDesde=2026-07-01&fechaHasta=2026-06-01"))
                .andExpect(status().isBadRequest());
    }
}

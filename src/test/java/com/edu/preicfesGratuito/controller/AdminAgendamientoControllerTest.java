package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.service.AgendamientoSimulacroService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminAgendamientoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AgendamientoSimulacroService agendamientoService;

    @InjectMocks
    private AdminAgendamientoController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void catalogosDisponibilidadYListar_retornan200() throws Exception {
        when(agendamientoService.obtenerCatalogos()).thenReturn(
                AgendamientoCatalogosDTO.builder()
                        .maxNodosConcurrentesDia(2)
                        .duracionSimulacroMinutos(240)
                        .simulacros(List.of())
                        .nodos(List.of())
                        .build()
        );
        when(agendamientoService.consultarDisponibilidadFecha(LocalDate.of(2026, 6, 6))).thenReturn(
                DisponibilidadFechaDTO.builder()
                        .fecha(LocalDate.of(2026, 6, 6))
                        .maxNodosConcurrentesDia(2)
                        .totalNodosOcupados(1)
                        .cuposDisponibles(1)
                        .nodosOcupados(List.of(new NodoSimpleDTO(1L, "Kennedy Central", "KENNEDY")))
                        .build()
        );
        when(agendamientoService.listar(null, null, null, null, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/agendamientos/catalogos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxNodosConcurrentesDia").value(2));

        mockMvc.perform(get("/api/admin/agendamientos/disponibilidad?fecha=2026-06-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuposDisponibles").value(1))
                .andExpect(jsonPath("$.nodosOcupados[0].nombre").value("Kennedy Central"));

        mockMvc.perform(get("/api/admin/agendamientos"))
                .andExpect(status().isOk());
    }

    @Test
    void agendar_retorna201Y400ConPayloadInvalidoY409ConConflicto() throws Exception {
        when(agendamientoService.agendar(any(AgendamientoCrearDTO.class))).thenReturn(List.of(
                AgendamientoResponseDTO.builder()
                        .idAgendamiento(10L)
                        .nombreNodo("Kennedy Central")
                        .estado(EstadoAgendamiento.PROGRAMADO)
                        .horaInicio(LocalTime.of(8, 0))
                        .horaFin(LocalTime.of(12, 0))
                        .build()
        ));

        String payloadValido = """
                {"idSimulacro":1,"fechaProgramada":"2026-06-06","horaInicio":"08:00","idsNodos":[1]}
                """;
        mockMvc.perform(post("/api/admin/agendamientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadValido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].idAgendamiento").value(10L));

        String sinNodos = """
                {"idSimulacro":1,"fechaProgramada":"2026-06-06","horaInicio":"08:00","idsNodos":[]}
                """;
        mockMvc.perform(post("/api/admin/agendamientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinNodos))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.idsNodos").exists());

        when(agendamientoService.agendar(any(AgendamientoCrearDTO.class)))
                .thenThrow(new IllegalStateException("Nodos que ya ocupan esa fecha: Kennedy Central"));
        mockMvc.perform(post("/api/admin/agendamientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadValido))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Nodos que ya ocupan esa fecha: Kennedy Central"));
    }

    @Test
    void actualizarCancelarYCrearSimulacro_retornanCodigosEsperados() throws Exception {
        when(agendamientoService.actualizar(eq(10L), any(AgendamientoActualizarDTO.class))).thenReturn(
                AgendamientoResponseDTO.builder().idAgendamiento(10L).estado(EstadoAgendamiento.PROGRAMADO).build()
        );
        when(agendamientoService.cancelar(10L)).thenReturn(
                AgendamientoResponseDTO.builder().idAgendamiento(10L).estado(EstadoAgendamiento.CANCELADO).build()
        );
        when(agendamientoService.cancelar(99L)).thenThrow(new ResourceNotFoundException("No encontrado"));
        when(agendamientoService.crearSimulacroRapido(any(SimulacroCrearRapidoDTO.class))).thenReturn(
                SimulacroResumenDTO.builder().idSimulacro(5L).nombre("Simulacro 2").tiempoLimiteMinutos(240).build()
        );
        when(agendamientoService.actualizarSimulacroRapido(eq(5L), any(SimulacroCrearRapidoDTO.class))).thenReturn(
                SimulacroResumenDTO.builder().idSimulacro(5L).nombre("Simulacro 2 Editado").tiempoLimiteMinutos(360).build()
        );

        mockMvc.perform(put("/api/admin/agendamientos/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idNodo\":1,\"fechaProgramada\":\"2026-06-06\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/agendamientos/10/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));

        mockMvc.perform(patch("/api/admin/agendamientos/99/cancelar"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/admin/agendamientos/simulacros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Simulacro 2\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSimulacro").value(5L));

        mockMvc.perform(put("/api/admin/agendamientos/simulacros/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Simulacro 2 Editado\",\"tiempoLimiteMinutos\":360}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tiempoLimiteMinutos").value(360));
    }
}

package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoRequestDTO;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.service.PeriodoAcademicoService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminPeriodoAcademicoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PeriodoAcademicoService periodoAcademicoService;

    @InjectMocks
    private AdminPeriodoAcademicoController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listarYObtenerActivo_retornan200() throws Exception {
        PeriodoAcademicoDTO dto = PeriodoAcademicoDTO.builder()
                .idPeriodo(1L)
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 15))
                .fechaFin(LocalDate.of(2026, 6, 30))
                .activo(true)
                .totalBancos(2)
                .totalSimulacros(1)
                .build();
        when(periodoAcademicoService.listarTodos()).thenReturn(List.of(dto));
        when(periodoAcademicoService.obtenerPeriodoActivo()).thenReturn(dto);

        mockMvc.perform(get("/api/admin/periodos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("2026-1"))
                .andExpect(jsonPath("$[0].activo").value(true));

        mockMvc.perform(get("/api/admin/periodos/activo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("2026-1"));
    }

    @Test
    void crear_conDatosValidosRetorna201YConInvalidos400() throws Exception {
        when(periodoAcademicoService.crear(any(PeriodoAcademicoRequestDTO.class))).thenReturn(
                PeriodoAcademicoDTO.builder()
                        .idPeriodo(2L)
                        .nombre("2026-2")
                        .fechaInicio(LocalDate.of(2026, 7, 1))
                        .fechaFin(LocalDate.of(2026, 12, 15))
                        .activo(false)
                        .build()
        );

        String payloadValido = """
                {"nombre":"2026-2","fechaInicio":"2026-07-01","fechaFin":"2026-12-15","activo":false}
                """;
        mockMvc.perform(post("/api/admin/periodos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadValido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPeriodo").value(2L));

        String payloadSinNombre = """
                {"nombre":"   ","fechaInicio":"2026-07-01","fechaFin":"2026-12-15"}
                """;
        mockMvc.perform(post("/api/admin/periodos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadSinNombre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.nombre").exists());
    }

    @Test
    void actualizarYCambiarEstado_retornan200YErroresEsperados() throws Exception {
        when(periodoAcademicoService.actualizar(eq(1L), any(PeriodoAcademicoRequestDTO.class)))
                .thenThrow(new BadRequestException("La fecha de inicio debe ser estrictamente anterior a la fecha de fin"));

        String payloadFechas = """
                {"nombre":"2026-1","fechaInicio":"2026-08-01","fechaFin":"2026-07-01"}
                """;
        mockMvc.perform(put("/api/admin/periodos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadFechas))
                .andExpect(status().isBadRequest());

        when(periodoAcademicoService.cambiarEstado(eq(2L), any(CambiarEstadoDTO.class)))
                .thenReturn(PeriodoAcademicoDTO.builder().idPeriodo(2L).nombre("2026-2").activo(true).build());
        when(periodoAcademicoService.obtenerPorId(99L))
                .thenThrow(new ResourceNotFoundException("No encontrado"));

        mockMvc.perform(patch("/api/admin/periodos/2/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(get("/api/admin/periodos/99"))
                .andExpect(status().isNotFound());
    }
}

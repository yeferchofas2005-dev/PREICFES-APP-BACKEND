package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.Rol;
import com.edu.preicfesGratuito.entity.Usuario;
import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.security.UserDetailsImpl;
import com.edu.preicfesGratuito.service.AsignacionSalonService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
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
class CoordinadorAsignacionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AsignacionSalonService asignacionSalonService;

    @InjectMocks
    private CoordinadorAsignacionController controller;

    @BeforeEach
    void setUp() {
        Usuario usuario = Usuario.builder()
                .idUsuario(2L)
                .correo("directivo@preicfes.com")
                .passwordHash("hash")
                .rol(Rol.builder().idRol(2L).nombre("DIRECTIVO").build())
                .activo(true)
                .build();
        UserDetailsImpl principal = new UserDetailsImpl(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void endpointsAsignaciones_retornan200Y201YValidaciones400Y403Y409() throws Exception {
        when(asignacionSalonService.obtenerCatalogos(2L)).thenReturn(
                AsignacionCatalogosDTO.builder()
                        .idNodo(1L)
                        .nombreNodo("Kennedy Central")
                        .nombrePeriodoActivo("2026-1")
                        .permitirCodocenciaSalon(false)
                        .salones(List.of())
                        .profesores(List.of())
                        .build()
        );

        when(asignacionSalonService.obtenerProgramacionPorFecha(2L, LocalDate.of(2026, 3, 7)))
                .thenReturn(ProgramacionFinSemanaDTO.builder()
                        .fecha(LocalDate.of(2026, 3, 7))
                        .diaSemana(DiaClaseFinSemana.SABADO)
                        .totalAsignaciones(1)
                        .totalTemporales(1)
                        .totalFijasAplicadas(0)
                        .asignaciones(List.of(AsignacionSalonDTO.builder()
                                .idAsignacion(5L)
                                .nombreGrupo("Kennedy-1001")
                                .nombreSalon("Salón 101")
                                .nombreProfesor("Juan Profesor")
                                .tipoAsignacion(TipoAsignacionSalon.TEMPORAL)
                                .horaInicio(LocalTime.of(8, 0))
                                .horaFin(LocalTime.of(12, 0))
                                .esCambioTemporal(true)
                                .build()))
                        .build());

        when(asignacionSalonService.crearAsignacion(eq(2L), any(AsignacionSalonRequestDTO.class)))
                .thenThrow(new IllegalStateException("Salón ocupado"));
        when(asignacionSalonService.vincularEstudiantesAGrupo(eq(2L), eq(99L), any()))
                .thenThrow(new AccessDeniedException("Grupo de otro nodo"));

        mockMvc.perform(get("/api/directivo/asignaciones/catalogos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreNodo").value("Kennedy Central"))
                .andExpect(jsonPath("$.permitirCodocenciaSalon").value(false));

        mockMvc.perform(get("/api/directivo/asignaciones/fecha").param("fecha", "2026-03-07"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTemporales").value(1))
                .andExpect(jsonPath("$.asignaciones[0].esCambioTemporal").value(true));

        // 400 por payload invalido
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // 409 por conflicto de horario
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":1,\"idSalon\":1,\"idProfesor\":3,\"tipoAsignacion\":\"FIJA\",\"diaSemana\":\"SABADO\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\"}"))
                .andExpect(status().isConflict());

        // 403 por intentar vincular en grupo de otro nodo
        mockMvc.perform(put("/api/directivo/asignaciones/grupos/99/estudiantes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsEstudiantes\":[4]}"))
                .andExpect(status().isForbidden());
    }
}

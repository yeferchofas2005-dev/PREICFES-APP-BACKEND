package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.MiNodoSalonesDTO;
import com.edu.preicfesGratuito.dto.NodoGestionDTO;
import com.edu.preicfesGratuito.dto.SalonDTO;
import com.edu.preicfesGratuito.dto.SalonRequestDTO;
import com.edu.preicfesGratuito.entity.Rol;
import com.edu.preicfesGratuito.entity.Usuario;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.security.UserDetailsImpl;
import com.edu.preicfesGratuito.service.NodoSalonService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CoordinadorSalonControllerTest {

    private MockMvc mockMvc;

    @Mock
    private NodoSalonService nodoSalonService;

    @InjectMocks
    private CoordinadorSalonController controller;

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
    void crudSalonesMiNodo_retorna200Y201Y403SiEsDeOtroNodo() throws Exception {
        when(nodoSalonService.obtenerMiNodoConSalones(2L)).thenReturn(
                MiNodoSalonesDTO.builder()
                        .nodo(NodoGestionDTO.builder().idNodo(1L).nombre("Kennedy Central").build())
                        .salones(List.of(SalonDTO.builder().idSalon(10L).nombre("Salon 101").capacidad(35).activo(true).build()))
                        .build()
        );
        when(nodoSalonService.crearSalonEnMiNodo(eq(2L), any(SalonRequestDTO.class)))
                .thenReturn(SalonDTO.builder().idSalon(11L).nombre("Salon 102").capacidad(28).activo(true).build());
        when(nodoSalonService.cambiarEstadoSalonEnMiNodo(eq(2L), eq(99L), any(CambiarEstadoDTO.class)))
                .thenThrow(new AccessDeniedException("Solo puedes gestionar salones de tu nodo"));

        mockMvc.perform(get("/api/directivo/salones/mi-nodo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodo.nombre").value("Kennedy Central"))
                .andExpect(jsonPath("$.salones[0].nombre").value("Salon 101"));

        mockMvc.perform(post("/api/directivo/salones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Salon 102\",\"capacidad\":28}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSalon").value(11L));

        mockMvc.perform(patch("/api/directivo/salones/99/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isForbidden());
    }
}

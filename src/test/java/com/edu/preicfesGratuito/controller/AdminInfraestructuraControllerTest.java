package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.GlobalExceptionHandler;
import com.edu.preicfesGratuito.service.NodoSalonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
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
class AdminInfraestructuraControllerTest {

    private MockMvc mockMvc;

    @Mock
    private NodoSalonService nodoSalonService;

    @InjectMocks
    private AdminInfraestructuraController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void localidadesNodosCoordinadoresYSalones_retornanCodigosEsperados() throws Exception {
        when(nodoSalonService.listarLocalidades()).thenReturn(List.of(new LocalidadDTO(1L, "KENNEDY", 1L)));
        when(nodoSalonService.crearLocalidad(any(LocalidadRequestDTO.class)))
                .thenReturn(new LocalidadDTO(2L, "TEUSAQUILLO", 0L));
        when(nodoSalonService.crearNodo(any(NodoRequestDTO.class)))
                .thenReturn(NodoGestionDTO.builder().idNodo(5L).nombre("Nodo Nuevo").nombreLocalidad("KENNEDY").activo(true).build());
        when(nodoSalonService.asignarCoordinadoresANodo(eq(5L), any(NodoCoordinadoresRequestDTO.class)))
                .thenReturn(NodoGestionDTO.builder().idNodo(5L).nombre("Nodo Nuevo").coordinadores(List.of()).build());
        when(nodoSalonService.crearSalonEnNodo(eq(5L), any(SalonRequestDTO.class)))
                .thenReturn(SalonDTO.builder().idSalon(10L).idNodo(5L).nombre("Salon A").capacidad(35).activo(true).build());

        mockMvc.perform(get("/api/admin/localidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("KENNEDY"));

        mockMvc.perform(post("/api/admin/localidades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Teusaquillo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idLocalidad").value(2L));

        mockMvc.perform(post("/api/admin/nodos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idLocalidad\":1,\"nombre\":\"Nodo Nuevo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idNodo").value(5L));

        mockMvc.perform(put("/api/admin/nodos/5/coordinadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsCoordinadores\":[2]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/nodos/5/salones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Salon A\",\"capacidad\":35}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.capacidad").value(35));

        when(nodoSalonService.crearLocalidad(any(LocalidadRequestDTO.class)))
                .thenThrow(new BadRequestException("Duplicada"));
        mockMvc.perform(post("/api/admin/localidades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"KENNEDY\"}"))
                .andExpect(status().isBadRequest());
    }
}

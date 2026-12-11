package com.edu.preicfesGratuito.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class InfraestructuraIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    private String obtenerToken(String correo, String password) throws Exception {
        String body = String.format("{\"correo\":\"%s\",\"password\":\"%s\"}", correo, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void flujoCompletoAdminYCoordinador_aislaSalonesAlNodoDelCoordinador() throws Exception {
        String tokenAdmin = obtenerToken("admin@preicfes.com", "123456");
        String tokenDirectivo = obtenerToken("directivo@preicfes.com", "123456");
        String tokenProfesor = obtenerToken("profesor@preicfes.com", "123456");
        String tokenEstudiante = obtenerToken("estudiante@preicfes.com", "123456");

        // Seguridad: solo ADMIN accede a localidades y nodos
        for (String token : new String[]{tokenDirectivo, tokenProfesor, tokenEstudiante}) {
            mockMvc.perform(get("/api/admin/localidades")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/admin/nodos")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idLocalidad\":1,\"nombre\":\"Intento\"}"))
                    .andExpect(status().isForbidden());
        }

        // Seguridad: PROFESOR y ESTUDIANTE no pueden acceder a /api/directivo/salones
        for (String token : new String[]{tokenProfesor, tokenEstudiante}) {
            mockMvc.perform(get("/api/directivo/salones")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        // 1. ADMIN crea localidad, nodo y salon en ese otro nodo
        MvcResult locRes = mockMvc.perform(post("/api/admin/localidades")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"LA CANDELARIA PRUEBA\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idLocalidad = objectMapper.readTree(locRes.getResponse().getContentAsString())
                .get("idLocalidad").asLong();

        MvcResult nodoRes = mockMvc.perform(post("/api/admin/nodos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idLocalidad\":" + idLocalidad + ",\"nombre\":\"Nodo Candelaria\",\"descripcion\":\"Sede Centro\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idOtroNodo = objectMapper.readTree(nodoRes.getResponse().getContentAsString())
                .get("idNodo").asLong();

        MvcResult salonOtroRes = mockMvc.perform(post("/api/admin/nodos/" + idOtroNodo + "/salones")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Salon Candelaria 1\",\"capacidad\":40}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idSalonOtroNodo = objectMapper.readTree(salonOtroRes.getResponse().getContentAsString())
                .get("idSalon").asLong();

        // 2. ADMIN asigna y verifica coordinadores sobre el nodo creado (usando idUsuario=2 y luego devolviéndolo)
        mockMvc.perform(put("/api/admin/nodos/" + idOtroNodo + "/coordinadores")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsCoordinadores\":[2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coordinadores[0].idUsuario").value(2L));

        // Devolver coordinador id=2 a Kennedy Central (id=1)
        mockMvc.perform(put("/api/admin/nodos/1/coordinadores")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsCoordinadores\":[2]}"))
                .andExpect(status().isOk());

        // 3. COORDINADOR crea y actualiza un salón dentro de su nodo (Kennedy Central)
        MvcResult miSalonRes = mockMvc.perform(post("/api/directivo/salones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Aula Kennedy HU08\",\"capacidad\":36}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idNodo").value(1L))
                .andReturn();
        long idMiSalon = objectMapper.readTree(miSalonRes.getResponse().getContentAsString())
                .get("idSalon").asLong();

        mockMvc.perform(put("/api/directivo/salones/" + idMiSalon)
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Aula Kennedy HU08 Edit\",\"capacidad\":42,\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacidad").value(42));

        // 4. COORDINADOR intentando modificar un salón de OTRO nodo recibe 403 Forbidden
        mockMvc.perform(put("/api/directivo/salones/" + idSalonOtroNodo)
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Hack\",\"capacidad\":10}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/directivo/salones/" + idSalonOtroNodo + "/estado")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isForbidden());
    }
}

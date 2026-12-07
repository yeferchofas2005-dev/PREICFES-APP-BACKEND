package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.entity.Localidad;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.repository.LocalidadRepository;
import com.edu.preicfesGratuito.repository.NodoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AgendamientoIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private NodoRepository nodoRepository;

    @Autowired
    private LocalidadRepository localidadRepository;

    @Autowired
    private CacheManager cacheManager;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        limpiarCache();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void limpiarCache() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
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
    void seguridadPorRol_soloAdminPuedeCrearModificarOCancelarAgendamientos() throws Exception {
        mockMvc.perform(get("/api/admin/agendamientos"))
                .andExpect(status().isUnauthorized());

        String tokenDirectivo = obtenerToken("directivo@preicfes.com", "123456");
        String tokenProfesor = obtenerToken("profesor@preicfes.com", "123456");
        String tokenEstudiante = obtenerToken("estudiante@preicfes.com", "123456");

        for (String token : new String[]{tokenDirectivo, tokenProfesor, tokenEstudiante}) {
            mockMvc.perform(get("/api/admin/agendamientos")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/admin/agendamientos")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idSimulacro\":1,\"fechaProgramada\":\"2026-06-06\",\"horaInicio\":\"08:00\",\"idsNodos\":[1]}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void flujoCompletoAdmin_controlaMaxNodosConcurrenciaSolapamientoYCancelacion() throws Exception {
        String tokenAdmin = obtenerToken("admin@preicfes.com", "123456");
        Localidad loc = localidadRepository.findAll().get(0);
        Nodo nodoExtra1 = nodoRepository.saveAndFlush(
                Nodo.builder().localidad(loc).nombre("Suba Prueba").activo(true).build()
        );
        Nodo nodoExtra2 = nodoRepository.saveAndFlush(
                Nodo.builder().localidad(loc).nombre("Bosa Prueba").activo(true).build()
        );
        Nodo nodoExtra3 = nodoRepository.saveAndFlush(
                Nodo.builder().localidad(loc).nombre("Engativa Prueba").activo(true).build()
        );

        // Ajustar MAX_NODOS_CONCURRENTES_DIA = 2 en la transacción para probar límite exacto
        mockMvc.perform(put("/api/admin/parametros/MAX_NODOS_CONCURRENTES_DIA")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":\"2\"}"))
                .andExpect(status().isOk());

        // Obtener periodo activo para usar una fecha válida dentro del periodo (independiente del estado local de BD)
        MvcResult catalogosRes = mockMvc.perform(get("/api/admin/agendamientos/catalogos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn();
        String fechaValidaStr = objectMapper.readTree(catalogosRes.getResponse().getContentAsString())
                .get("periodoActivo").get("fechaInicio").asText();
        String fechaPrueba = java.time.LocalDate.parse(fechaValidaStr).plusDays(5).toString();

        // Crear un simulacro en el periodo activo actual para aislar el test
        MvcResult simulacroRes = mockMvc.perform(post("/api/admin/agendamientos/simulacros")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Simulacro Integracion HU-06\",\"descripcion\":\"Prueba agendamiento\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idSimulacro = objectMapper.readTree(simulacroRes.getResponse().getContentAsString())
                .get("idSimulacro").asLong();

        // Agenda 2 nodos en una fecha (permitido)
        String bodyDosNodos = String.format(
                "{\"idSimulacro\":%d,\"fechaProgramada\":\"%s\",\"horaInicio\":\"08:00\",\"idsNodos\":[1,%d]}",
                idSimulacro,
                fechaPrueba,
                nodoExtra1.getIdNodo()
        );
        MvcResult creadoRes = mockMvc.perform(post("/api/admin/agendamientos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyDosNodos))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();

        Long idPrimerAgendamiento = objectMapper.readTree(creadoRes.getResponse().getContentAsString())
                .get(0).get("idAgendamiento").asLong();

        // Intentar agendar un 3er nodo en esa fecha debe bloquear indicando los nodos ocupantes
        String bodyTercerNodo = String.format(
                "{\"idSimulacro\":%d,\"fechaProgramada\":\"%s\",\"horaInicio\":\"14:00\",\"horaFin\":\"18:00\",\"idsNodos\":[%d]}",
                idSimulacro,
                fechaPrueba,
                nodoExtra2.getIdNodo()
        );
        mockMvc.perform(post("/api/admin/agendamientos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyTercerNodo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Kennedy Central")))
                .andExpect(jsonPath("$.message", containsString("Suba Prueba")));

        // Intentar solapar Kennedy Central el mismo día (10:00 - 14:00) bloquea
        String bodySolapado = String.format(
                "{\"idSimulacro\":%d,\"fechaProgramada\":\"%s\",\"horaInicio\":\"10:00\",\"horaFin\":\"14:00\",\"idsNodos\":[1]}",
                idSimulacro,
                fechaPrueba
        );
        mockMvc.perform(post("/api/admin/agendamientos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodySolapado))
                .andExpect(status().isConflict());

        // Cancelar uno libera el cupo y permite agendar nodoExtra3
        mockMvc.perform(patch("/api/admin/agendamientos/" + idPrimerAgendamiento + "/cancelar")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));

        String bodyLiberado = String.format(
                "{\"idSimulacro\":%d,\"fechaProgramada\":\"%s\",\"horaInicio\":\"08:00\",\"idsNodos\":[%d]}",
                idSimulacro,
                fechaPrueba,
                nodoExtra3.getIdNodo()
        );
        mockMvc.perform(post("/api/admin/agendamientos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyLiberado))
                .andExpect(status().isCreated());
    }
}

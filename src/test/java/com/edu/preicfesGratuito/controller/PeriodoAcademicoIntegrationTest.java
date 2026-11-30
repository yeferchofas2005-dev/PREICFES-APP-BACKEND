package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.config.CacheConfig;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class PeriodoAcademicoIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CacheManager cacheManager;

    @MockitoSpyBean
    private PeriodoAcademicoRepository periodoAcademicoRepository;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        limpiarCache();
    }

    @AfterEach
    void tearDown() {
        limpiarCache();
    }

    private void limpiarCache() {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_PERIODO_ACTIVO);
        if (cache != null) {
            cache.clear();
        }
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
    void seguridadPorRol_soloAdminGestionaPeriodos() throws Exception {
        mockMvc.perform(get("/api/admin/periodos"))
                .andExpect(status().isUnauthorized());

        String tokenDirectivo = obtenerToken("directivo@preicfes.com", "123456");
        String tokenProfesor = obtenerToken("profesor@preicfes.com", "123456");
        String tokenEstudiante = obtenerToken("estudiante@preicfes.com", "123456");

        for (String token : new String[]{tokenDirectivo, tokenProfesor, tokenEstudiante}) {
            mockMvc.perform(get("/api/admin/periodos")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/admin/periodos")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\":\"2027-1\",\"fechaInicio\":\"2027-01-15\",\"fechaFin\":\"2027-06-30\"}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void flujoCompletoAdmin_validaFechasUnicidadCacheYExclusividadActivo() throws Exception {
        String tokenAdmin = obtenerToken("admin@preicfes.com", "123456");

        // Cache hit en lectura de periodo activo
        mockMvc.perform(get("/api/admin/periodos/activo")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("2026-1"));

        mockMvc.perform(get("/api/admin/periodos/activo")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk());

        verify(periodoAcademicoRepository, times(1)).findFirstByActivoTrue();

        // Rechaza fechaInicio >= fechaFin
        mockMvc.perform(post("/api/admin/periodos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"2026-BAD\",\"fechaInicio\":\"2026-08-01\",\"fechaFin\":\"2026-07-01\"}"))
                .andExpect(status().isBadRequest());

        // Rechaza nombre duplicado
        mockMvc.perform(post("/api/admin/periodos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"2026-1\",\"fechaInicio\":\"2026-07-01\",\"fechaFin\":\"2026-12-15\"}"))
                .andExpect(status().isBadRequest());

        // Crea nuevo periodo activo e invalida cache del periodo activo
        MvcResult creadoRes = mockMvc.perform(post("/api/admin/periodos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"2026-2-INT\",\"fechaInicio\":\"2026-07-01\",\"fechaFin\":\"2026-12-15\",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activo").value(true))
                .andReturn();

        Long idCreado = objectMapper.readTree(creadoRes.getResponse().getContentAsString()).get("idPeriodo").asLong();

        mockMvc.perform(get("/api/admin/periodos/activo")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("2026-2-INT"));

        verify(periodoAcademicoRepository, times(2)).findFirstByActivoTrue();

        // Cierra periodo creado
        mockMvc.perform(patch("/api/admin/periodos/" + idCreado + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }
}

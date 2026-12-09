package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.entity.Grupo;
import com.edu.preicfesGratuito.entity.GrupoEstudiante;
import com.edu.preicfesGratuito.entity.Localidad;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import com.edu.preicfesGratuito.entity.Rol;
import com.edu.preicfesGratuito.entity.Usuario;
import com.edu.preicfesGratuito.repository.GrupoEstudianteRepository;
import com.edu.preicfesGratuito.repository.GrupoRepository;
import com.edu.preicfesGratuito.repository.LocalidadRepository;
import com.edu.preicfesGratuito.repository.NodoRepository;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.edu.preicfesGratuito.repository.RolRepository;
import com.edu.preicfesGratuito.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class CalendarioSimulacroIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private NodoRepository nodoRepository;

    @Autowired
    private LocalidadRepository localidadRepository;

    @Autowired
    private PeriodoAcademicoRepository periodoAcademicoRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private GrupoEstudianteRepository grupoEstudianteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    void directivoYProfesorConsultanCalendarioDeTodosLosNodos_yModificacionesRetornan403() throws Exception {
        mockMvc.perform(get("/api/profesor/calendario-simulacros"))
                .andExpect(status().isUnauthorized());

        String tokenAdmin = obtenerToken("admin@preicfes.com", "123456");
        String tokenDirectivo = obtenerToken("directivo@preicfes.com", "123456");
        String tokenProfesor = obtenerToken("profesor@preicfes.com", "123456");
        String tokenEstudiante = obtenerToken("estudiante@preicfes.com", "123456");

        mockMvc.perform(get("/api/profesor/calendario-simulacros")
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());

        // Crear un simulacro y agendar dos nodos distintos en paralelo desde ADMIN
        MvcResult catRes = mockMvc.perform(get("/api/admin/agendamientos/catalogos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn();
        String fechaInicioPeriodo = objectMapper.readTree(catRes.getResponse().getContentAsString())
                .get("periodoActivo").get("fechaInicio").asText();
        String fechaPrueba = LocalDate.parse(fechaInicioPeriodo).plusDays(7).toString();

        Localidad loc = localidadRepository.findAll().get(0);
        Nodo otroNodo = nodoRepository.saveAndFlush(
                Nodo.builder().localidad(loc).nombre("Nodo Alterno Lectura").activo(true).build()
        );

        MvcResult simRes = mockMvc.perform(post("/api/admin/agendamientos/simulacros")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Simulacro Calendario Lectura\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idSimulacro = objectMapper.readTree(simRes.getResponse().getContentAsString())
                .get("idSimulacro").asLong();

        String bodyAgendar = String.format(
                "{\"idSimulacro\":%d,\"fechaProgramada\":\"%s\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\",\"idsNodos\":[1,%d]}",
                idSimulacro,
                fechaPrueba,
                otroNodo.getIdNodo()
        );
        MvcResult creadoRes = mockMvc.perform(post("/api/admin/agendamientos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyAgendar))
                .andExpect(status().isCreated())
                .andReturn();
        long idAgendamiento = objectMapper.readTree(creadoRes.getResponse().getContentAsString())
                .get(0).get("idAgendamiento").asLong();

        // DIRECTIVO y PROFESOR consultan GET catalogos y listado viendo tanto su nodo como otros nodos
        for (String token : new String[]{tokenDirectivo, tokenProfesor}) {
            mockMvc.perform(get("/api/profesor/calendario-simulacros/catalogos")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nodos").isArray());

            mockMvc.perform(get("/api/profesor/calendario-simulacros?fechaDesde=" + fechaPrueba + "&fechaHasta=" + fechaPrueba)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].nombreNodo", hasItem("Kennedy Central")))
                    .andExpect(jsonPath("$[*].nombreNodo", hasItem("Nodo Alterno Lectura")));

            // Intentos de modificación en /api/admin/agendamientos/** retornan 403 Forbidden
            mockMvc.perform(post("/api/admin/agendamientos")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyAgendar))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/admin/agendamientos/" + idAgendamiento)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idNodo\":1,\"fechaProgramada\":\"" + fechaPrueba + "\",\"horaInicio\":\"09:00\",\"horaFin\":\"13:00\"}"))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/admin/agendamientos/" + idAgendamiento + "/cancelar")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());

            // Intentos de mutación en /api/profesor/calendario-simulacros/** también retornan 403 Forbidden
            mockMvc.perform(post("/api/profesor/calendario-simulacros")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/profesor/calendario-simulacros/" + idAgendamiento)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        // Estudiante autenticado solo ve agendamientos de su nodo y periodo activo en /api/estudiante/calendario
        PeriodoAcademico periodoActivo = periodoAcademicoRepository.findFirstByActivoTrue().orElseThrow();
        Nodo nodoKennedy = nodoRepository.findById(1L).orElseThrow();
        Usuario profe = usuarioRepository.findByCorreo("profesor@preicfes.com").orElseThrow();
        Rol rolEstudiante = rolRepository.findByNombre("ESTUDIANTE").orElseThrow();

        Usuario estActivo = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolEstudiante)
                .nodo(nodoKennedy)
                .nombres("Sofia")
                .apellidos("CalPrueba")
                .documento("990011223")
                .correo("est.cal.hu07@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        Grupo grupoActivo = grupoRepository.saveAndFlush(Grupo.builder()
                .nodo(nodoKennedy)
                .profesor(profe)
                .periodo(periodoActivo)
                .nombre("Kennedy-Cal-Test")
                .activo(true)
                .build());

        grupoEstudianteRepository.saveAndFlush(GrupoEstudiante.builder()
                .idEstudiante(estActivo.getIdUsuario())
                .grupo(grupoActivo)
                .fechaIngreso(LocalDate.now())
                .build());

        String tokenEstActivo = obtenerToken("est.cal.hu07@preicfes.com", "123456");
        mockMvc.perform(get("/api/estudiante/calendario")
                        .header("Authorization", "Bearer " + tokenEstActivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombreNodo", hasItem("Kennedy Central")))
                .andExpect(jsonPath("$[*].nombreNodo", not(hasItem("Nodo Alterno Lectura"))));
    }
}

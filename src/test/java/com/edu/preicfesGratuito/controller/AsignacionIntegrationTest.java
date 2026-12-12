package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.repository.*;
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

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AsignacionIntegrationTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RolRepository rolRepository;
    @Autowired
    private LocalidadRepository localidadRepository;
    @Autowired
    private NodoRepository nodoRepository;
    @Autowired
    private SalonRepository salonRepository;
    @Autowired
    private PeriodoAcademicoRepository periodoAcademicoRepository;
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

    private LocalDate encontrarSabadoEnPeriodo(PeriodoAcademico periodo) {
        LocalDate fecha = periodo.getFechaInicio();
        while (!fecha.isAfter(periodo.getFechaFin())) {
            if (fecha.getDayOfWeek() == DayOfWeek.SATURDAY) {
                return fecha;
            }
            fecha = fecha.plusDays(1);
        }
        return periodo.getFechaInicio();
    }

    @Test
    void flujoCompletoAsignaciones_validaSeguridadPorRolYNodoYResolucionFinDeSemana() throws Exception {
        String tokenAdmin = obtenerToken("admin@preicfes.com", "123456");
        String tokenDirectivo = obtenerToken("directivo@preicfes.com", "123456");
        String tokenProfesor = obtenerToken("profesor@preicfes.com", "123456");
        String tokenEstudiante = obtenerToken("estudiante@preicfes.com", "123456");

        // 1. Seguridad: solo DIRECTIVO accede a /api/directivo/asignaciones/**
        mockMvc.perform(get("/api/directivo/asignaciones/catalogos"))
                .andExpect(status().isUnauthorized());

        for (String token : new String[]{tokenAdmin, tokenProfesor, tokenEstudiante}) {
            mockMvc.perform(get("/api/directivo/asignaciones/catalogos")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        // 2. Preparar datos deterministicos sobre el nodo del directivo y otro nodo aislado
        Usuario directivo = usuarioRepository.findByCorreo("directivo@preicfes.com").orElseThrow();
        Nodo nodoDirectivo = directivo.getNodo();
        PeriodoAcademico periodoActivo = periodoAcademicoRepository.findFirstByActivoTrue().orElseThrow();
        LocalDate fechaSabado = encontrarSabadoEnPeriodo(periodoActivo);

        Rol rolProfesor = rolRepository.findByNombre("PROFESOR").orElseThrow();
        Rol rolEstudiante = rolRepository.findByNombre("ESTUDIANTE").orElseThrow();
        Localidad localidad = localidadRepository.findAll().get(0);

        Nodo otroNodo = nodoRepository.saveAndFlush(Nodo.builder()
                .localidad(localidad)
                .nombre("Nodo Aislado Test HU09")
                .descripcion("Nodo para verificar aislamiento")
                .activo(true)
                .build());

        Salon salonLocal = salonRepository.saveAndFlush(Salon.builder()
                .nodo(nodoDirectivo)
                .nombre("Aula Integracion HU09")
                .capacidad(35)
                .activo(true)
                .build());

        Salon salonOtroNodo = salonRepository.saveAndFlush(Salon.builder()
                .nodo(otroNodo)
                .nombre("Salon Externo HU09")
                .capacidad(30)
                .activo(true)
                .build());

        Usuario profesorBase = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolProfesor)
                .nodo(nodoDirectivo)
                .nombres("Carlos")
                .apellidos("Titular")
                .documento("99001111")
                .correo("carlos.titular.hu09@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        Usuario profesorSuplente = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolProfesor)
                .nodo(nodoDirectivo)
                .nombres("Sofía")
                .apellidos("Suplente")
                .documento("99001122")
                .correo("sofia.suplente.hu09@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        Usuario profesorOtroNodo = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolProfesor)
                .nodo(otroNodo)
                .nombres("Andrés")
                .apellidos("Externo")
                .documento("99001133")
                .correo("andres.externo.hu09@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        Usuario estudianteLocal = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolEstudiante)
                .nodo(nodoDirectivo)
                .nombres("Laura")
                .apellidos("Local")
                .documento("99001144")
                .correo("laura.local.hu09@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        Usuario estudianteOtroNodo = usuarioRepository.saveAndFlush(Usuario.builder()
                .rol(rolEstudiante)
                .nodo(otroNodo)
                .nombres("Pedro")
                .apellidos("Foraneo")
                .documento("99001155")
                .correo("pedro.foraneo.hu09@preicfes.com")
                .passwordHash(passwordEncoder.encode("123456"))
                .activo(true)
                .build());

        // 3. Crear dos grupos en el nodo del coordinador y vincular estudiante local
        MvcResult g1Res = mockMvc.perform(post("/api/directivo/asignaciones/grupos")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Grupo-A-HU09\",\"idProfesorBase\":" + profesorBase.getIdUsuario() + ",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idGrupo1 = objectMapper.readTree(g1Res.getResponse().getContentAsString()).get("idGrupo").asLong();

        MvcResult g2Res = mockMvc.perform(post("/api/directivo/asignaciones/grupos")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Grupo-B-HU09\",\"idProfesorBase\":" + profesorSuplente.getIdUsuario() + ",\"activo\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idGrupo2 = objectMapper.readTree(g2Res.getResponse().getContentAsString()).get("idGrupo").asLong();

        mockMvc.perform(put("/api/directivo/asignaciones/grupos/" + idGrupo1 + "/estudiantes")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsEstudiantes\":[" + estudianteLocal.getIdUsuario() + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEstudiantes").value(1));

        // Intento de vincular estudiante de otro nodo -> 403 Forbidden
        mockMvc.perform(put("/api/directivo/asignaciones/grupos/" + idGrupo1 + "/estudiantes")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idsEstudiantes\":[" + estudianteOtroNodo.getIdUsuario() + "]}"))
                .andExpect(status().isForbidden());

        // 4. Intento de asignar profesor o salon de otro nodo -> 403 Forbidden
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":" + idGrupo1 + ",\"idSalon\":" + salonLocal.getIdSalon()
                                + ",\"idProfesor\":" + profesorOtroNodo.getIdUsuario()
                                + ",\"tipoAsignacion\":\"FIJA\",\"diaSemana\":\"SABADO\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/directivo/asignaciones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":" + idGrupo1 + ",\"idSalon\":" + salonOtroNodo.getIdSalon()
                                + ",\"idProfesor\":" + profesorBase.getIdUsuario()
                                + ",\"tipoAsignacion\":\"FIJA\",\"diaSemana\":\"SABADO\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\"}"))
                .andExpect(status().isForbidden());

        // 5. Crear asignacion fija base para Grupo 1 en salonLocal los sabados 08:00-12:00
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":" + idGrupo1 + ",\"idSalon\":" + salonLocal.getIdSalon()
                                + ",\"idProfesor\":" + profesorBase.getIdUsuario()
                                + ",\"tipoAsignacion\":\"FIJA\",\"diaSemana\":\"SABADO\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esCambioTemporal").value(false));

        // 6. Conflicto 409 al intentar asignar otro grupo/profesor al mismo salon/franja (PERMITIR_CODOCENCIA_SALON = false)
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":" + idGrupo2 + ",\"idSalon\":" + salonLocal.getIdSalon()
                                + ",\"idProfesor\":" + profesorSuplente.getIdUsuario()
                                + ",\"tipoAsignacion\":\"FIJA\",\"diaSemana\":\"SABADO\",\"horaInicio\":\"09:00\",\"horaFin\":\"11:00\"}"))
                .andExpect(status().isConflict());

        // 7. Registrar cambio temporal para Grupo 1 en fechaSabado con profesorSuplente
        mockMvc.perform(post("/api/directivo/asignaciones")
                        .header("Authorization", "Bearer " + tokenDirectivo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idGrupo\":" + idGrupo1 + ",\"idSalon\":" + salonLocal.getIdSalon()
                                + ",\"idProfesor\":" + profesorSuplente.getIdUsuario()
                                + ",\"tipoAsignacion\":\"TEMPORAL\",\"fechaEspecifica\":\"" + fechaSabado
                                + "\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:00\",\"observaciones\":\"Reemplazo sabatino\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.esCambioTemporal").value(true));

        // 8. Consultar programacion de fechaSabado y verificar que aplica la temporal sobre la fija del Grupo 1
        mockMvc.perform(get("/api/directivo/asignaciones/fecha")
                        .param("fecha", fechaSabado.toString())
                        .header("Authorization", "Bearer " + tokenDirectivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asignaciones[?(@.idGrupo == " + idGrupo1 + ")].idProfesor")
                        .value(profesorSuplente.getIdUsuario().intValue()))
                .andExpect(jsonPath("$.asignaciones[?(@.idGrupo == " + idGrupo1 + ")].esCambioTemporal")
                        .value(true));
    }
}

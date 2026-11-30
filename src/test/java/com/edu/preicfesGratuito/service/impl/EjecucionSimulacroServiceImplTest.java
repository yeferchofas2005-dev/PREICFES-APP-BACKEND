package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.GuardarRespuestasRequestDTO;
import com.edu.preicfesGratuito.dto.RespuestaItemDTO;
import com.edu.preicfesGratuito.dto.SimulacroAccesoRequestDTO;
import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EjecucionSimulacroServiceImplTest {

    @Mock private IntentoSimulacroRepository intentoSimulacroRepository;
    @Mock private GrupoEstudianteRepository grupoEstudianteRepository;
    @Mock private SimulacroGrupoRepository simulacroGrupoRepository;
    @Mock private SimulacroRepository simulacroRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AreaRepository areaRepository;
    @Mock private PreguntaRepository preguntaRepository;
    @Mock private RespuestaEstudianteRepository respuestaEstudianteRepository;
    @Mock private EstadisticaGrupoRepository estadisticaGrupoRepository;
    @Mock private OpcionRespuestaRepository opcionRespuestaRepository;

    @InjectMocks
    private EjecucionSimulacroServiceImpl service;

    private PeriodoAcademico periodo2026_1;
    private PeriodoAcademico periodo2026_2;
    private Usuario estudiante;
    private Grupo grupo;
    private GrupoEstudiante grupoEstudiante;
    private Simulacro simulacro;
    private SimulacroGrupo simulacroGrupo;

    @BeforeEach
    void setUp() {
        periodo2026_1 = PeriodoAcademico.builder()
                .idPeriodo(1L)
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 15))
                .fechaFin(LocalDate.of(2026, 6, 30))
                .activo(true)
                .build();

        periodo2026_2 = PeriodoAcademico.builder()
                .idPeriodo(2L)
                .nombre("2026-2")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 15))
                .activo(true)
                .build();

        estudiante = Usuario.builder()
                .idUsuario(10L)
                .nombres("Maria")
                .apellidos("Estudiante")
                .activo(true)
                .build();

        grupo = Grupo.builder()
                .idGrupo(5L)
                .nombre("Kennedy-1001")
                .periodo(periodo2026_1)
                .activo(true)
                .build();

        grupoEstudiante = GrupoEstudiante.builder()
                .idEstudiante(10L)
                .estudiante(estudiante)
                .grupo(grupo)
                .build();

        simulacro = Simulacro.builder()
                .idSimulacro(20L)
                .nombre("Simulacro 1")
                .periodo(periodo2026_1)
                .tiempoLimiteMinutos(240)
                .activo(true)
                .build();

        simulacroGrupo = SimulacroGrupo.builder()
                .idSimulacro(20L)
                .idGrupo(5L)
                .codigoAcceso("12345")
                .build();
    }

    @Test
    void iniciarSimulacro_cuandoTodoEsValido_creaIntento() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(estudiante));
        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.of(grupoEstudiante));
        when(simulacroRepository.findWithPeriodoByIdSimulacro(20L)).thenReturn(Optional.of(simulacro));
        when(simulacroGrupoRepository.findById(new SimulacroGrupoId(20L, 5L))).thenReturn(Optional.of(simulacroGrupo));
        when(intentoSimulacroRepository.findByEstudianteIdUsuarioAndSimulacroIdSimulacro(10L, 20L))
                .thenReturn(Optional.empty());
        when(intentoSimulacroRepository.save(any(IntentoSimulacro.class))).thenAnswer(inv -> {
            IntentoSimulacro i = inv.getArgument(0);
            i.setIdIntento(99L);
            return i;
        });

        Long idIntento = service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345"));

        assertThat(idIntento).isEqualTo(99L);
    }

    @Test
    void iniciarSimulacro_bloqueaEstudianteInactivoOGrupoInactivo() {
        estudiante.setActivo(false);
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(estudiante));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(AccessDeniedException.class);

        estudiante.setActivo(true);
        grupo.setActivo(false);
        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.of(grupoEstudiante));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void iniciarSimulacro_bloqueaGrupoDeOtroPeriodoOPeriodoCerrado() {
        // Grupo de 2026-1 (cerrado) intentando entrar a simulacro de 2026-2 (activo)
        periodo2026_1.setActivo(false);
        simulacro.setPeriodo(periodo2026_2);

        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(estudiante));
        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.of(grupoEstudiante));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(AccessDeniedException.class);

        // Incluso si ambos periodos estuvieran activos pero no coinciden entre grupo y simulacro
        periodo2026_1.setActivo(true);
        when(simulacroRepository.findWithPeriodoByIdSimulacro(20L)).thenReturn(Optional.of(simulacro));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("periodo académico");
    }

    @Test
    void iniciarSimulacro_bloqueaSimulacroInactivoOPeriodoDelSimulacroCerrado() {
        simulacro.setActivo(false);
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(estudiante));
        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.of(grupoEstudiante));
        when(simulacroRepository.findWithPeriodoByIdSimulacro(20L)).thenReturn(Optional.of(simulacro));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(IllegalStateException.class);

        simulacro.setActivo(true);
        periodo2026_1.setActivo(false);
        // Si el grupo tuviera otro periodo activo pero el simulacro pertenece a periodo cerrado
        grupo.setPeriodo(periodo2026_2);
        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void iniciarSimulacro_codigoIncorrectoOEstudianteSinGrupo_lanzaExcepcion() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(estudiante));
        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("12345")))
                .isInstanceOf(ResourceNotFoundException.class);

        when(grupoEstudianteRepository.findByIdWithGrupoAndPeriodo(10L)).thenReturn(Optional.of(grupoEstudiante));
        when(simulacroRepository.findWithPeriodoByIdSimulacro(20L)).thenReturn(Optional.of(simulacro));
        when(simulacroGrupoRepository.findById(new SimulacroGrupoId(20L, 5L))).thenReturn(Optional.of(simulacroGrupo));

        assertThatThrownBy(() -> service.iniciarSimulacro(10L, 20L, new SimulacroAccesoRequestDTO("99999")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void guardarRespuestas_cuandoPeriodoSeCierraOEstudianteSeInactiva_bloqueaOperacion() {
        IntentoSimulacro intento = IntentoSimulacro.builder()
                .idIntento(50L)
                .estudiante(estudiante)
                .simulacro(simulacro)
                .fechaInicio(LocalDateTime.now())
                .build();

        when(intentoSimulacroRepository.findByEstudianteIdUsuarioAndSimulacroIdSimulacro(10L, 20L))
                .thenReturn(Optional.of(intento));

        GuardarRespuestasRequestDTO req = new GuardarRespuestasRequestDTO();
        req.setRespuestas(List.of(new RespuestaItemDTO(1L, 2L, 10)));

        periodo2026_1.setActivo(false);
        assertThatThrownBy(() -> service.guardarRespuestas(10L, 20L, 1L, req))
                .isInstanceOf(IllegalStateException.class);

        periodo2026_1.setActivo(true);
        estudiante.setActivo(false);
        assertThatThrownBy(() -> service.guardarRespuestas(10L, 20L, 1L, req))
                .isInstanceOf(AccessDeniedException.class);

        verify(respuestaEstudianteRepository, never()).saveAll(any());
    }
}

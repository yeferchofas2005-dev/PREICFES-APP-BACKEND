package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.repository.*;
import com.edu.preicfesGratuito.service.ParametroGeneralService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AsignacionSalonServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PeriodoAcademicoRepository periodoAcademicoRepository;
    @Mock
    private SalonRepository salonRepository;
    @Mock
    private GrupoRepository grupoRepository;
    @Mock
    private GrupoEstudianteRepository grupoEstudianteRepository;
    @Mock
    private AsignacionSalonRepository asignacionSalonRepository;
    @Mock
    private ParametroGeneralService parametroGeneralService;

    @InjectMocks
    private AsignacionSalonServiceImpl service;

    private Nodo nodoKennedy;
    private Nodo nodoSuba;
    private PeriodoAcademico periodoActivo;
    private Usuario coordinador;
    private Usuario profesor1;
    private Usuario profesor2;
    private Usuario estudiante1;
    private Salon salon101;
    private Salon salon102;
    private Grupo grupo1;
    private Grupo grupo2;

    @BeforeEach
    void setUp() {
        nodoKennedy = Nodo.builder().idNodo(1L).nombre("Kennedy Central").activo(true).build();
        nodoSuba = Nodo.builder().idNodo(6L).nombre("Nodo Suba").activo(true).build();

        periodoActivo = PeriodoAcademico.builder()
                .idPeriodo(1L)
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 15))
                .fechaFin(LocalDate.of(2026, 6, 30))
                .activo(true)
                .build();

        coordinador = Usuario.builder()
                .idUsuario(2L)
                .nombres("Carlos")
                .apellidos("Directivo")
                .rol(Rol.builder().idRol(2L).nombre("DIRECTIVO").build())
                .nodo(nodoKennedy)
                .activo(true)
                .build();

        profesor1 = Usuario.builder()
                .idUsuario(3L)
                .nombres("Juan")
                .apellidos("Profesor")
                .documento("100003")
                .correo("profesor@preicfes.com")
                .rol(Rol.builder().idRol(3L).nombre("PROFESOR").build())
                .nodo(nodoKennedy)
                .activo(true)
                .build();

        profesor2 = Usuario.builder()
                .idUsuario(30L)
                .nombres("Laura")
                .apellidos("Docente")
                .documento("100030")
                .correo("laura@preicfes.com")
                .rol(Rol.builder().idRol(3L).nombre("PROFESOR").build())
                .nodo(nodoKennedy)
                .activo(true)
                .build();

        estudiante1 = Usuario.builder()
                .idUsuario(4L)
                .nombres("Maria")
                .apellidos("Estudiante")
                .documento("100004")
                .correo("estudiante@preicfes.com")
                .rol(Rol.builder().idRol(4L).nombre("ESTUDIANTE").build())
                .nodo(nodoKennedy)
                .activo(true)
                .build();

        salon101 = Salon.builder().idSalon(1L).nodo(nodoKennedy).nombre("Salón 101").capacidad(35).activo(true).build();
        salon102 = Salon.builder().idSalon(2L).nodo(nodoKennedy).nombre("Salón 102").capacidad(30).activo(true).build();

        grupo1 = Grupo.builder()
                .idGrupo(1L)
                .nodo(nodoKennedy)
                .periodo(periodoActivo)
                .profesor(profesor1)
                .nombre("Kennedy-1001")
                .activo(true)
                .build();

        grupo2 = Grupo.builder()
                .idGrupo(2L)
                .nodo(nodoKennedy)
                .periodo(periodoActivo)
                .profesor(profesor2)
                .nombre("Kennedy-1002")
                .activo(true)
                .build();
    }

    @Test
    void obtenerCatalogos_retornaSalonesProfesoresYParametroCodocencia() {
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordinador));
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodoActivo));
        when(salonRepository.findByNodoIdNodoOrderByNombreAsc(1L)).thenReturn(List.of(salon101, salon102));
        when(usuarioRepository.findActivosByNodoAndRol(1L, "PROFESOR")).thenReturn(List.of(profesor1, profesor2));
        when(parametroGeneralService.obtenerValorBooleano("PERMITIR_CODOCENCIA_SALON", false)).thenReturn(true);

        AsignacionCatalogosDTO res = service.obtenerCatalogos(2L);

        assertThat(res.getIdNodo()).isEqualTo(1L);
        assertThat(res.getNombrePeriodoActivo()).isEqualTo("2026-1");
        assertThat(res.isPermitirCodocenciaSalon()).isTrue();
        assertThat(res.getSalones()).hasSize(2);
        assertThat(res.getProfesores()).hasSize(2);
    }

    @Test
    void crudGruposYVincularEstudiantes_validaNodoYActualizaEnLote() {
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordinador));
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodoActivo));

        when(grupoRepository.existsByNodoIdNodoAndPeriodoIdPeriodoAndNombreIgnoreCase(1L, 1L, "Kennedy-1002"))
                .thenReturn(false);
        when(usuarioRepository.findByIdWithRolAndNodo(30L)).thenReturn(Optional.of(profesor2));
        when(grupoRepository.save(any(Grupo.class))).thenReturn(grupo2);

        GrupoAsignacionDTO creado = service.crearGrupo(2L, GrupoRequestDTO.builder()
                .nombre("Kennedy-1002").idProfesorBase(30L).activo(true).build());
        assertThat(creado.getNombre()).isEqualTo("Kennedy-1002");

        // Vincular estudiante del mismo nodo
        when(grupoRepository.findWithDetallesByIdGrupo(2L)).thenReturn(Optional.of(grupo2));
        when(usuarioRepository.findByIdUsuarioInWithRol(List.of(4L))).thenReturn(List.of(estudiante1));
        when(grupoEstudianteRepository.findByIdEstudianteInWithGrupo(List.of(4L))).thenReturn(List.of());
        when(grupoEstudianteRepository.countEstudiantesPorGrupos(List.of(2L))).thenReturn(List.of(
                new GrupoConteoProjection() {
                    @Override public Long getIdGrupo() { return 2L; }
                    @Override public Long getTotalEstudiantes() { return 1L; }
                }
        ));

        GrupoAsignacionDTO conEstudiante = service.vincularEstudiantesAGrupo(
                2L, 2L, VincularEstudiantesGrupoDTO.builder().idsEstudiantes(List.of(4L)).build()
        );
        assertThat(conEstudiante.getTotalEstudiantes()).isEqualTo(1L);
        verify(grupoEstudianteRepository).saveAllAndFlush(anyList());

        // Estudiante de otro nodo -> AccessDeniedException
        Usuario estudianteSuba = Usuario.builder()
                .idUsuario(99L).nombres("Pedro").apellidos("Suba")
                .rol(Rol.builder().idRol(4L).nombre("ESTUDIANTE").build())
                .nodo(nodoSuba).activo(true).build();
        when(usuarioRepository.findByIdUsuarioInWithRol(List.of(99L))).thenReturn(List.of(estudianteSuba));

        assertThatThrownBy(() -> service.vincularEstudiantesAGrupo(
                2L, 2L, VincularEstudiantesGrupoDTO.builder().idsEstudiantes(List.of(99L)).build()
        )).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void crearAsignacion_controlaSolapamientoYCodocenciaSegunParametroGeneral() {
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordinador));
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodoActivo));
        when(grupoRepository.findWithDetallesByIdGrupo(2L)).thenReturn(Optional.of(grupo2));
        when(salonRepository.findWithNodoByIdSalon(1L)).thenReturn(Optional.of(salon101));
        when(usuarioRepository.findByIdWithRolAndNodo(30L)).thenReturn(Optional.of(profesor2));

        AsignacionSalon fijaExistente = AsignacionSalon.builder()
                .idAsignacion(10L)
                .nodo(nodoKennedy)
                .periodo(periodoActivo)
                .grupo(grupo1)
                .salon(salon101)
                .profesor(profesor1)
                .tipoAsignacion(TipoAsignacionSalon.FIJA)
                .diaSemana(DiaClaseFinSemana.SABADO)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(12, 0))
                .activo(true)
                .build();

        when(asignacionSalonRepository.findActivasFijasByNodoAndPeriodoAndDia(1L, 1L, DiaClaseFinSemana.SABADO))
                .thenReturn(List.of(fijaExistente));

        AsignacionSalonRequestDTO solapadaSinCodoc = AsignacionSalonRequestDTO.builder()
                .idGrupo(2L).idSalon(1L).idProfesor(30L)
                .tipoAsignacion(TipoAsignacionSalon.FIJA).diaSemana(DiaClaseFinSemana.SABADO)
                .horaInicio(LocalTime.of(9, 0)).horaFin(LocalTime.of(11, 0))
                .codocenciaAutorizada(false)
                .build();

        // 1. PERMITIR_CODOCENCIA_SALON = false -> 409 Conflict (IllegalStateException)
        when(parametroGeneralService.obtenerValorBooleano("PERMITIR_CODOCENCIA_SALON", false)).thenReturn(false);
        assertThatThrownBy(() -> service.crearAsignacion(2L, solapadaSinCodoc))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("co-docencia deshabilitada");

        // 2. Si envia codocenciaAutorizada=true cuando esta deshabilitado -> BadRequestException
        solapadaSinCodoc.setCodocenciaAutorizada(true);
        assertThatThrownBy(() -> service.crearAsignacion(2L, solapadaSinCodoc))
                .isInstanceOf(BadRequestException.class);

        // 3. Cuando PERMITIR_CODOCENCIA_SALON = true y codocenciaAutorizada = true -> permite guardar
        when(parametroGeneralService.obtenerValorBooleano("PERMITIR_CODOCENCIA_SALON", false)).thenReturn(true);
        when(asignacionSalonRepository.save(any(AsignacionSalon.class))).thenAnswer(inv -> {
            AsignacionSalon a = inv.getArgument(0);
            a.setIdAsignacion(20L);
            return a;
        });

        AsignacionSalonDTO res = service.crearAsignacion(2L, solapadaSinCodoc);
        assertThat(res.getIdAsignacion()).isEqualTo(20L);
        assertThat(res.getCodocenciaAutorizada()).isTrue();
    }

    @Test
    void obtenerProgramacionPorFecha_priorizaTemporalSobreFijaDelMismoGrupo() {
        LocalDate sabado = LocalDate.of(2026, 3, 7); // Saturday
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordinador));
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodoActivo));

        AsignacionSalon fijaGrupo1 = AsignacionSalon.builder()
                .idAsignacion(1L).nodo(nodoKennedy).periodo(periodoActivo)
                .grupo(grupo1).salon(salon101).profesor(profesor1)
                .tipoAsignacion(TipoAsignacionSalon.FIJA).diaSemana(DiaClaseFinSemana.SABADO)
                .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).activo(true).build();

        AsignacionSalon tempGrupo1 = AsignacionSalon.builder()
                .idAsignacion(5L).nodo(nodoKennedy).periodo(periodoActivo)
                .grupo(grupo1).salon(salon101).profesor(profesor2)
                .tipoAsignacion(TipoAsignacionSalon.TEMPORAL).diaSemana(DiaClaseFinSemana.SABADO)
                .fechaEspecifica(sabado)
                .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).activo(true).build();

        AsignacionSalon fijaGrupo2 = AsignacionSalon.builder()
                .idAsignacion(2L).nodo(nodoKennedy).periodo(periodoActivo)
                .grupo(grupo2).salon(salon102).profesor(profesor1)
                .tipoAsignacion(TipoAsignacionSalon.FIJA).diaSemana(DiaClaseFinSemana.SABADO)
                .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(12, 0)).activo(true).build();

        when(asignacionSalonRepository.findActivasParaEvaluarFecha(1L, 1L, sabado, DiaClaseFinSemana.SABADO))
                .thenReturn(List.of(fijaGrupo1, tempGrupo1, fijaGrupo2));

        ProgramacionFinSemanaDTO prog = service.obtenerProgramacionPorFecha(2L, sabado);

        assertThat(prog.getTotalAsignaciones()).isEqualTo(2);
        assertThat(prog.getTotalTemporales()).isEqualTo(1);
        assertThat(prog.getTotalFijasAplicadas()).isEqualTo(1);
        assertThat(prog.getAsignaciones()).extracting(AsignacionSalonDTO::getIdAsignacion)
                .containsExactlyInAnyOrder(5L, 2L);
    }

    @Test
    void listarEstudiantesNodoYRemover_retornaPaginacionYRemueveEnLote() {
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordinador));
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodoActivo));

        EstudianteGrupoProjection proj = new EstudianteGrupoProjection() {
            @Override public Long getIdUsuario() { return 4L; }
            @Override public String getNombres() { return "Maria"; }
            @Override public String getApellidos() { return "Estudiante"; }
            @Override public String getDocumento() { return "100004"; }
            @Override public String getCorreo() { return "est@preicfes.com"; }
            @Override public Boolean getActivo() { return true; }
            @Override public Long getIdGrupo() { return 1L; }
            @Override public String getNombreGrupo() { return "Kennedy-1001"; }
        };

        when(usuarioRepository.findEstudiantesNodoConGrupo(eq(1L), eq(1L), eq("%maria%"), isNull(), eq(false), eq(PageRequest.of(0, 15))))
                .thenReturn(new PageImpl<>(List.of(proj), PageRequest.of(0, 15), 1));

        PaginaResponseDTO<EstudianteGrupoItemDTO> page = service.listarEstudiantesNodo(2L, "Maria", null, false, 0, 15);
        assertThat(page.getTotalElementos()).isEqualTo(1);
        assertThat(page.getContenido().get(0).getNombreGrupo()).isEqualTo("Kennedy-1001");

        when(grupoRepository.findWithDetallesByIdGrupo(1L)).thenReturn(Optional.of(grupo1));
        service.removerEstudiantesDeGrupo(2L, 1L, VincularEstudiantesGrupoDTO.builder().idsEstudiantes(List.of(4L)).build());
        verify(grupoEstudianteRepository).deleteByGrupoIdAndEstudianteIds(1L, List.of(4L));
    }
}

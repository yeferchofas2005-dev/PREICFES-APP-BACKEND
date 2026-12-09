package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.repository.AgendamientoSimulacroRepository;
import com.edu.preicfesGratuito.repository.NodoRepository;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.edu.preicfesGratuito.repository.SimulacroRepository;
import com.edu.preicfesGratuito.service.ParametroGeneralService;
import com.edu.preicfesGratuito.service.PeriodoAcademicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendamientoSimulacroServiceImplTest {

    @Mock private AgendamientoSimulacroRepository agendamientoRepository;
    @Mock private SimulacroRepository simulacroRepository;
    @Mock private NodoRepository nodoRepository;
    @Mock private PeriodoAcademicoRepository periodoAcademicoRepository;
    @Mock private PeriodoAcademicoService periodoAcademicoService;
    @Mock private ParametroGeneralService parametroGeneralService;

    @InjectMocks
    private AgendamientoSimulacroServiceImpl service;

    private PeriodoAcademico periodo;
    private Simulacro simulacro;
    private Nodo nodoKennedy;
    private Nodo nodoSuba;
    private Nodo nodoBosa;

    @BeforeEach
    void setUp() {
        periodo = PeriodoAcademico.builder()
                .idPeriodo(1L)
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 15))
                .fechaFin(LocalDate.of(2026, 12, 31))
                .activo(true)
                .build();

        simulacro = Simulacro.builder()
                .idSimulacro(1L)
                .nombre("Simulacro Saber 11")
                .periodo(periodo)
                .tiempoLimiteMinutos(240)
                .activo(true)
                .build();

        Localidad locKennedy = Localidad.builder().idLocalidad(1L).nombre("KENNEDY").build();
        Localidad locSuba = Localidad.builder().idLocalidad(2L).nombre("SUBA").build();
        Localidad locBosa = Localidad.builder().idLocalidad(3L).nombre("BOSA").build();

        nodoKennedy = Nodo.builder().idNodo(1L).nombre("Kennedy Central").localidad(locKennedy).activo(true).build();
        nodoSuba = Nodo.builder().idNodo(2L).nombre("Suba Norte").localidad(locSuba).activo(true).build();
        nodoBosa = Nodo.builder().idNodo(3L).nombre("Bosa Porvenir").localidad(locBosa).activo(true).build();
    }

    @Test
    void obtenerCatalogos_consultaParametrosGeneralesEnTiempoReal() {
        when(periodoAcademicoService.obtenerPeriodoActivo()).thenReturn(
                PeriodoAcademicoDTO.builder().idPeriodo(1L).nombre("2026-1").activo(true).build()
        );
        when(simulacroRepository.findActivosPeriodoActivoOrderByNombre()).thenReturn(List.of(simulacro));
        when(nodoRepository.findAllActivosWithLocalidad()).thenReturn(List.of(nodoKennedy, nodoSuba));
        when(parametroGeneralService.obtenerValorEntero("MAX_NODOS_CONCURRENTES_DIA", 2)).thenReturn(3);
        when(parametroGeneralService.obtenerValorEntero("DURACION_SIMULACRO_MINUTOS", 240)).thenReturn(300);

        AgendamientoCatalogosDTO cat = service.obtenerCatalogos();

        assertThat(cat.getMaxNodosConcurrentesDia()).isEqualTo(3);
        assertThat(cat.getDuracionSimulacroMinutos()).isEqualTo(300);
        assertThat(cat.getSimulacros()).hasSize(1);
        assertThat(cat.getNodos()).hasSize(2);
    }

    @Test
    void agendar_multiNodoSinHoraFin_calculaHoraFinYGuarda() {
        LocalDate fecha = LocalDate.of(2026, 6, 6);
        when(simulacroRepository.findWithPeriodoByIdSimulacro(1L)).thenReturn(Optional.of(simulacro));
        when(parametroGeneralService.obtenerValorEntero("DURACION_SIMULACRO_MINUTOS", 240)).thenReturn(240);
        when(parametroGeneralService.obtenerValorEntero("MAX_NODOS_CONCURRENTES_DIA", 2)).thenReturn(2);
        when(nodoRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(nodoKennedy, nodoSuba));
        when(agendamientoRepository.findSolapamientos(anyList(), eq(fecha), any(), any(), isNull()))
                .thenReturn(List.of());
        when(agendamientoRepository.findProgramadosEnFecha(fecha, null)).thenReturn(List.of());
        when(agendamientoRepository.saveAllAndFlush(anyList())).thenAnswer(inv -> {
            List<AgendamientoSimulacro> items = inv.getArgument(0);
            for (int i = 0; i < items.size(); i++) {
                items.get(i).setIdAgendamiento((long) (i + 10));
            }
            return items;
        });

        AgendamientoCrearDTO req = AgendamientoCrearDTO.builder()
                .idSimulacro(1L)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(8, 0))
                .idsNodos(List.of(1L, 2L, 1L))
                .observacion("Jornada sabatina")
                .build();

        List<AgendamientoResponseDTO> res = service.agendar(req);

        assertThat(res).hasSize(2);
        assertThat(res.get(0).getHoraFin()).isEqualTo(LocalTime.of(12, 0));
        assertThat(res.get(1).getNombreNodo()).isEqualTo("Suba Norte");
    }

    @Test
    void agendar_superaMaxNodosConcurrentesDia_bloqueaIndicandoNodosOcupantes() {
        LocalDate fecha = LocalDate.of(2026, 6, 13);
        AgendamientoSimulacro yaOcupado = AgendamientoSimulacro.builder()
                .idAgendamiento(1L)
                .simulacro(simulacro)
                .nodo(nodoKennedy)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(7, 0))
                .horaFin(LocalTime.of(11, 0))
                .estado(EstadoAgendamiento.PROGRAMADO)
                .build();

        when(simulacroRepository.findWithPeriodoByIdSimulacro(1L)).thenReturn(Optional.of(simulacro));
        when(parametroGeneralService.obtenerValorEntero("MAX_NODOS_CONCURRENTES_DIA", 2)).thenReturn(2);
        when(nodoRepository.findAllById(List.of(2L, 3L))).thenReturn(List.of(nodoSuba, nodoBosa));
        when(agendamientoRepository.findSolapamientos(anyList(), eq(fecha), any(), any(), isNull()))
                .thenReturn(List.of());
        when(agendamientoRepository.findProgramadosEnFecha(fecha, null)).thenReturn(List.of(yaOcupado));

        AgendamientoCrearDTO req = AgendamientoCrearDTO.builder()
                .idSimulacro(1L)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(13, 0))
                .horaFin(LocalTime.of(17, 0))
                .idsNodos(List.of(2L, 3L))
                .build();

        assertThatThrownBy(() -> service.agendar(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2")
                .hasMessageContaining("Kennedy Central");

        verify(agendamientoRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void agendar_mismoNodoSolapado_bloqueaAgendamiento() {
        LocalDate fecha = LocalDate.of(2026, 6, 20);
        AgendamientoSimulacro conflicto = AgendamientoSimulacro.builder()
                .idAgendamiento(5L)
                .simulacro(simulacro)
                .nodo(nodoKennedy)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(12, 0))
                .estado(EstadoAgendamiento.PROGRAMADO)
                .build();

        when(simulacroRepository.findWithPeriodoByIdSimulacro(1L)).thenReturn(Optional.of(simulacro));
        when(nodoRepository.findAllById(List.of(1L))).thenReturn(List.of(nodoKennedy));
        when(agendamientoRepository.findSolapamientos(
                List.of(1L), fecha, LocalTime.of(11, 0), LocalTime.of(15, 0), null
        )).thenReturn(List.of(conflicto));

        AgendamientoCrearDTO req = AgendamientoCrearDTO.builder()
                .idSimulacro(1L)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(11, 0))
                .horaFin(LocalTime.of(15, 0))
                .idsNodos(List.of(1L))
                .build();

        assertThatThrownBy(() -> service.agendar(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Kennedy Central")
                .hasMessageContaining("08:00");
    }

    @Test
    void agendar_fechaFueraDePeriodo_lanzaBadRequest() {
        when(simulacroRepository.findWithPeriodoByIdSimulacro(1L)).thenReturn(Optional.of(simulacro));

        AgendamientoCrearDTO req = AgendamientoCrearDTO.builder()
                .idSimulacro(1L)
                .fechaProgramada(LocalDate.of(2027, 2, 1))
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(12, 0))
                .idsNodos(List.of(1L))
                .build();

        assertThatThrownBy(() -> service.agendar(req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void actualizarYCancelar_funcionanCorrectamente() {
        LocalDate fecha = LocalDate.of(2026, 6, 27);
        AgendamientoSimulacro existente = AgendamientoSimulacro.builder()
                .idAgendamiento(10L)
                .simulacro(simulacro)
                .nodo(nodoKennedy)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(7, 0))
                .horaFin(LocalTime.of(11, 0))
                .estado(EstadoAgendamiento.PROGRAMADO)
                .build();

        when(agendamientoRepository.findByIdWithDetalles(10L)).thenReturn(Optional.of(existente));
        when(nodoRepository.findAllById(List.of(2L))).thenReturn(List.of(nodoSuba));
        when(agendamientoRepository.findSolapamientos(anyList(), eq(fecha), any(), any(), eq(10L)))
                .thenReturn(List.of());
        when(agendamientoRepository.findProgramadosEnFecha(fecha, 10L)).thenReturn(List.of());
        when(parametroGeneralService.obtenerValorEntero("MAX_NODOS_CONCURRENTES_DIA", 2)).thenReturn(2);
        when(agendamientoRepository.saveAndFlush(any(AgendamientoSimulacro.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AgendamientoResponseDTO editado = service.actualizar(10L, AgendamientoActualizarDTO.builder()
                .idNodo(2L)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(12, 0))
                .observacion("Reasignado a Suba")
                .build());
        assertThat(editado.getNombreNodo()).isEqualTo("Suba Norte");

        AgendamientoResponseDTO cancelado = service.cancelar(10L);
        assertThat(cancelado.getEstado()).isEqualTo(EstadoAgendamiento.CANCELADO);
    }

    @Test
    void crearSimulacroRapido_usaDuracionParametrizadaPorDefecto() {
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.of(periodo));
        when(parametroGeneralService.obtenerValorEntero("DURACION_SIMULACRO_MINUTOS", 240)).thenReturn(300);
        when(simulacroRepository.saveAndFlush(any(Simulacro.class))).thenAnswer(inv -> {
            Simulacro s = inv.getArgument(0);
            s.setIdSimulacro(15L);
            return s;
        });

        SimulacroResumenDTO res = service.crearSimulacroRapido(
                SimulacroCrearRapidoDTO.builder().nombre("Simulacro 2").build()
        );

        assertThat(res.getIdSimulacro()).isEqualTo(15L);
        assertThat(res.getTiempoLimiteMinutos()).isEqualTo(300);
    }

    @Test
    void actualizarSimulacroRapido_respetaDuracionPersonalizadaOYPorDefecto() {
        when(simulacroRepository.findWithPeriodoByIdSimulacro(1L)).thenReturn(Optional.of(simulacro));
        when(parametroGeneralService.obtenerValorEntero("DURACION_SIMULACRO_MINUTOS", 240)).thenReturn(300);
        when(simulacroRepository.saveAndFlush(any(Simulacro.class))).thenAnswer(inv -> inv.getArgument(0));

        SimulacroResumenDTO personalizado = service.actualizarSimulacroRapido(1L,
                SimulacroCrearRapidoDTO.builder()
                        .nombre("Simulacro Extendido")
                        .tiempoLimiteMinutos(360)
                        .build());
        assertThat(personalizado.getNombre()).isEqualTo("Simulacro Extendido");
        assertThat(personalizado.getTiempoLimiteMinutos()).isEqualTo(360);

        SimulacroResumenDTO estandar = service.actualizarSimulacroRapido(1L,
                SimulacroCrearRapidoDTO.builder()
                        .nombre("Simulacro Estandar")
                        .tiempoLimiteMinutos(null)
                        .build());
        assertThat(estandar.getTiempoLimiteMinutos()).isEqualTo(300);
    }

    @Test
    void obtenerCatalogosCalendarioYListarCalendario_retornanTodosLosNodosYFiltranPorPeriodo() {
        PeriodoAcademicoDTO periodoDTO = PeriodoAcademicoDTO.builder()
                .idPeriodo(1L)
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 15))
                .fechaFin(LocalDate.of(2026, 12, 31))
                .activo(true)
                .build();

        when(periodoAcademicoService.obtenerPeriodoActivo()).thenReturn(periodoDTO);
        when(periodoAcademicoService.listarTodos()).thenReturn(List.of(periodoDTO));
        when(simulacroRepository.findActivosWithPeriodoOrderByNombre()).thenReturn(List.of(simulacro));
        when(nodoRepository.findAllActivosWithLocalidad()).thenReturn(List.of(nodoKennedy, nodoSuba));
        when(parametroGeneralService.obtenerValorEntero("MAX_NODOS_CONCURRENTES_DIA", 2)).thenReturn(3);
        when(parametroGeneralService.obtenerValorEntero("DURACION_SIMULACRO_MINUTOS", 240)).thenReturn(240);

        CalendarioCatalogosDTO catalogos = service.obtenerCatalogosCalendario();
        assertThat(catalogos.getPeriodos()).hasSize(1);
        assertThat(catalogos.getNodos()).hasSize(2);
        assertThat(catalogos.getMaxNodosConcurrentesDia()).isEqualTo(3);

        AgendamientoSimulacro item = AgendamientoSimulacro.builder()
                .idAgendamiento(20L)
                .simulacro(simulacro)
                .nodo(nodoSuba)
                .fechaProgramada(LocalDate.of(2026, 6, 6))
                .horaInicio(LocalTime.of(8, 0))
                .horaFin(LocalTime.of(12, 0))
                .estado(EstadoAgendamiento.PROGRAMADO)
                .build();
        when(agendamientoRepository.buscarCalendarioConFiltros(
                null, null, null, null, 1L, EstadoAgendamiento.PROGRAMADO
        )).thenReturn(List.of(item));

        List<AgendamientoResponseDTO> lista = service.listarCalendario(
                null, null, null, null, 1L, EstadoAgendamiento.PROGRAMADO
        );
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).getNombreNodo()).isEqualTo("Suba Norte");
    }
}

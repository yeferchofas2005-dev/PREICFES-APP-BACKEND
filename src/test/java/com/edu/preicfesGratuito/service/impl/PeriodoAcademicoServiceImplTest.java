package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoRequestDTO;
import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.edu.preicfesGratuito.repository.PeriodoResumenProjection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PeriodoAcademicoServiceImplTest {

    @Mock
    private PeriodoAcademicoRepository periodoAcademicoRepository;

    @InjectMocks
    private PeriodoAcademicoServiceImpl periodoAcademicoService;

    @Test
    void listarTodos_mapeaProyeccionesConConteos() {
        PeriodoResumenProjection proj = mock(PeriodoResumenProjection.class);
        when(proj.getIdPeriodo()).thenReturn(1L);
        when(proj.getNombre()).thenReturn("2026-1");
        when(proj.getFechaInicio()).thenReturn(LocalDate.of(2026, 1, 15));
        when(proj.getFechaFin()).thenReturn(LocalDate.of(2026, 6, 30));
        when(proj.getActivo()).thenReturn(true);
        when(proj.getTotalBancos()).thenReturn(3L);
        when(proj.getTotalSimulacros()).thenReturn(2L);

        when(periodoAcademicoRepository.findResumenPeriodos()).thenReturn(List.of(proj));

        List<PeriodoAcademicoDTO> lista = periodoAcademicoService.listarTodos();

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).getNombre()).isEqualTo("2026-1");
        assertThat(lista.get(0).getTotalBancos()).isEqualTo(3L);
        assertThat(lista.get(0).getTotalSimulacros()).isEqualTo(2L);
    }

    @Test
    void crear_periodoValidoYActivo_desactivaAnterioresYGuarda() {
        PeriodoAcademicoRequestDTO req = PeriodoAcademicoRequestDTO.builder()
                .nombre("  2026-2  ")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 15))
                .activo(true)
                .build();

        when(periodoAcademicoRepository.existsByNombreIgnoreCase("2026-2")).thenReturn(false);
        when(periodoAcademicoRepository.saveAndFlush(any(PeriodoAcademico.class))).thenAnswer(inv -> {
            PeriodoAcademico p = inv.getArgument(0);
            p.setIdPeriodo(2L);
            return p;
        });

        PeriodoAcademicoDTO creado = periodoAcademicoService.crear(req);

        assertThat(creado.getIdPeriodo()).isEqualTo(2L);
        assertThat(creado.getNombre()).isEqualTo("2026-2");
        assertThat(creado.isActivo()).isTrue();
        verify(periodoAcademicoRepository).desactivarOtrosPeriodos(null);
    }

    @Test
    void crear_fechaInicioNoAnteriorAFin_lanzaBadRequest() {
        PeriodoAcademicoRequestDTO reqIgual = PeriodoAcademicoRequestDTO.builder()
                .nombre("2026-2")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 7, 1))
                .build();

        assertThatThrownBy(() -> periodoAcademicoService.crear(reqIgual))
                .isInstanceOf(BadRequestException.class);
        verify(periodoAcademicoRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_nombreDuplicado_lanzaBadRequest() {
        when(periodoAcademicoRepository.existsByNombreIgnoreCase("2026-1")).thenReturn(true);

        PeriodoAcademicoRequestDTO req = PeriodoAcademicoRequestDTO.builder()
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 1, 10))
                .fechaFin(LocalDate.of(2026, 6, 10))
                .build();

        assertThatThrownBy(() -> periodoAcademicoService.crear(req))
                .isInstanceOf(BadRequestException.class);
        verify(periodoAcademicoRepository, never()).saveAndFlush(any());
    }

    @Test
    void actualizar_conNombreDuplicadoOInexistente_lanzaExcepcion() {
        PeriodoAcademico existente = PeriodoAcademico.builder()
                .idPeriodo(2L)
                .nombre("2026-2")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 1))
                .activo(false)
                .build();
        when(periodoAcademicoRepository.findById(2L)).thenReturn(Optional.of(existente));
        when(periodoAcademicoRepository.findById(99L)).thenReturn(Optional.empty());
        when(periodoAcademicoRepository.existsByNombreIgnoreCaseAndIdPeriodoNot("2026-1", 2L)).thenReturn(true);

        PeriodoAcademicoRequestDTO req = PeriodoAcademicoRequestDTO.builder()
                .nombre("2026-1")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 1))
                .build();

        assertThatThrownBy(() -> periodoAcademicoService.actualizar(2L, req))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> periodoAcademicoService.actualizar(99L, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cambiarEstado_activarYCerrar_actualizaCorrectamente() {
        PeriodoAcademico p = PeriodoAcademico.builder()
                .idPeriodo(2L)
                .nombre("2026-2")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 15))
                .activo(false)
                .build();
        when(periodoAcademicoRepository.findById(2L)).thenReturn(Optional.of(p));
        when(periodoAcademicoRepository.saveAndFlush(any(PeriodoAcademico.class))).thenAnswer(inv -> inv.getArgument(0));
        when(periodoAcademicoRepository.findResumenPeriodoById(2L)).thenReturn(Optional.empty());

        PeriodoAcademicoDTO activado = periodoAcademicoService.cambiarEstado(2L, new CambiarEstadoDTO(true));
        assertThat(activado.isActivo()).isTrue();
        verify(periodoAcademicoRepository).desactivarOtrosPeriodos(2L);

        PeriodoAcademicoDTO cerrado = periodoAcademicoService.cambiarEstado(2L, new CambiarEstadoDTO(false));
        assertThat(cerrado.isActivo()).isFalse();
    }

    @Test
    void obtenerPeriodoActivo_cuandoNoHayActivo_lanzaResourceNotFound() {
        when(periodoAcademicoRepository.findFirstByActivoTrue()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> periodoAcademicoService.obtenerPeriodoActivo())
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

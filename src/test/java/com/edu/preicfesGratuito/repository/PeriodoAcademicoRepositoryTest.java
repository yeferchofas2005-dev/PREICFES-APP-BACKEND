package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Grupo;
import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class PeriodoAcademicoRepositoryTest {

    @Autowired
    private PeriodoAcademicoRepository periodoAcademicoRepository;

    @Autowired
    private SimulacroRepository simulacroRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private GrupoRepository grupoRepository;

    @Test
    void unicidadYResumenAgregado_retornanDatosEsperados() {
        assertThat(periodoAcademicoRepository.existsByNombreIgnoreCase("2026-1")).isTrue();
        assertThat(periodoAcademicoRepository.existsByNombreIgnoreCase("2099-9")).isFalse();

        List<PeriodoResumenProjection> resumen = periodoAcademicoRepository.findResumenPeriodos();
        assertThat(resumen).isNotEmpty();

        PeriodoResumenProjection semilla = resumen.stream()
                .filter(p -> "2026-1".equals(p.getNombre()))
                .findFirst()
                .orElseThrow();
        assertThat(semilla.getTotalBancos()).isGreaterThanOrEqualTo(1L);
        assertThat(semilla.getTotalSimulacros()).isGreaterThanOrEqualTo(1L);
        assertThat(periodoAcademicoRepository.existsByNombreIgnoreCaseAndIdPeriodoNot("2026-1", semilla.getIdPeriodo()))
                .isFalse();
    }

    @Test
    void desactivarOtrosPeriodos_yFiltroSimulacroPorPeriodoActivo_funcionanCorrectamente() {
        PeriodoAcademico segundo = periodoAcademicoRepository.saveAndFlush(PeriodoAcademico.builder()
                .nombre("2026-2-TEST")
                .fechaInicio(LocalDate.of(2026, 7, 1))
                .fechaFin(LocalDate.of(2026, 12, 15))
                .activo(true)
                .build());

        Long idEstudiante = usuarioRepository.findByCorreo("estudiante@preicfes.com")
                .orElseThrow()
                .getIdUsuario();

        periodoAcademicoRepository.desactivarOtrosPeriodos(segundo.getIdPeriodo());

        PeriodoAcademico primero = periodoAcademicoRepository.findById(1L).orElseThrow();
        assertThat(primero.getActivo()).isFalse();
        assertThat(simulacroRepository.findSimulacrosPeriodoActivoByEstudianteId(idEstudiante)).isEmpty();

        periodoAcademicoRepository.desactivarOtrosPeriodos(primero.getIdPeriodo());
        primero.setActivo(true);
        periodoAcademicoRepository.saveAndFlush(primero);

        assertThat(simulacroRepository.findSimulacrosPeriodoActivoByEstudianteId(idEstudiante)).isNotEmpty();

        // Si el grupo pertenece al periodo 2 (activo) pero el simulacro es del periodo 1, no debe verse
        Grupo grupo = grupoRepository.findById(1L).orElseThrow();
        grupo.setPeriodo(segundo);
        grupoRepository.saveAndFlush(grupo);

        assertThat(simulacroRepository.findSimulacrosPeriodoActivoByEstudianteId(idEstudiante)).isEmpty();
    }
}

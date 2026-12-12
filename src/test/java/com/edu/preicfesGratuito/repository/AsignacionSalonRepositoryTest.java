package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AsignacionSalonRepositoryTest {

    @Autowired
    private AsignacionSalonRepository asignacionSalonRepository;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private GrupoEstudianteRepository grupoEstudianteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private NodoRepository nodoRepository;

    @Autowired
    private PeriodoAcademicoRepository periodoAcademicoRepository;

    @Autowired
    private SalonRepository salonRepository;

    @Test
    void consultasPersonalizadasYConteos_funcionanContraMySql() {
        Nodo kennedy = nodoRepository.findById(1L).orElseThrow();
        PeriodoAcademico periodo = periodoAcademicoRepository.findFirstByActivoTrue().orElseThrow();
        Grupo grupo = grupoRepository.findWithDetallesByIdGrupo(1L).orElseThrow();
        Salon salon = salonRepository.findByNodoIdNodoOrderByNombreAsc(1L).get(0);
        Usuario profesor = usuarioRepository.findActivosByNodoAndRol(1L, "PROFESOR").get(0);

        LocalDate fechaTemporal = periodo.getFechaInicio().plusDays(7);

        AsignacionSalon temporal = asignacionSalonRepository.saveAndFlush(AsignacionSalon.builder()
                .nodo(kennedy)
                .periodo(periodo)
                .grupo(grupo)
                .salon(salon)
                .profesor(profesor)
                .tipoAsignacion(TipoAsignacionSalon.TEMPORAL)
                .diaSemana(DiaClaseFinSemana.SABADO)
                .fechaEspecifica(fechaTemporal)
                .horaInicio(LocalTime.of(14, 0))
                .horaFin(LocalTime.of(17, 0))
                .codocenciaAutorizada(false)
                .observaciones("Prueba repo")
                .activo(true)
                .build());

        assertThat(asignacionSalonRepository.findByIdWithDetalles(temporal.getIdAsignacion())).isPresent();
        assertThat(asignacionSalonRepository.findByNodoAndPeriodoAndTipo(
                kennedy.getIdNodo(), periodo.getIdPeriodo(), TipoAsignacionSalon.TEMPORAL
        )).isNotEmpty();
        assertThat(asignacionSalonRepository.findActivasParaEvaluarFecha(
                kennedy.getIdNodo(), periodo.getIdPeriodo(), fechaTemporal, DiaClaseFinSemana.SABADO
        )).anyMatch(a -> a.getIdAsignacion().equals(temporal.getIdAsignacion()));

        assertThat(grupoEstudianteRepository.countEstudiantesPorGrupos(List.of(grupo.getIdGrupo()))).isNotEmpty();

        Page<EstudianteGrupoProjection> estudiantes = usuarioRepository.findEstudiantesNodoConGrupo(
                kennedy.getIdNodo(), periodo.getIdPeriodo(), null, null, false, PageRequest.of(0, 10)
        );
        assertThat(estudiantes.getContent()).isNotEmpty();

        // Caso sin resultados en nodo inexistente
        assertThat(asignacionSalonRepository.findActivasFijasByNodoAndPeriodoAndDia(
                99999L, periodo.getIdPeriodo(), DiaClaseFinSemana.SABADO
        )).isEmpty();
    }
}

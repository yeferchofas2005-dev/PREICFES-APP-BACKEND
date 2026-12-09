package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.AgendamientoSimulacro;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.Simulacro;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AgendamientoSimulacroRepositoryTest {

    @Autowired
    private AgendamientoSimulacroRepository agendamientoRepository;

    @Autowired
    private SimulacroRepository simulacroRepository;

    @Autowired
    private NodoRepository nodoRepository;

    @Test
    void consultasPorFechaYSolapamiento_funcionanContraMySql() {
        Simulacro simulacro = simulacroRepository.findById(1L).orElseThrow();
        Nodo nodoKennedy = nodoRepository.findById(1L).orElseThrow();
        LocalDate fecha = LocalDate.of(2026, 5, 16);

        AgendamientoSimulacro programado = agendamientoRepository.saveAndFlush(AgendamientoSimulacro.builder()
                .simulacro(simulacro)
                .nodo(nodoKennedy)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(7, 0))
                .horaFin(LocalTime.of(11, 0))
                .estado(EstadoAgendamiento.PROGRAMADO)
                .build());

        agendamientoRepository.saveAndFlush(AgendamientoSimulacro.builder()
                .simulacro(simulacro)
                .nodo(nodoKennedy)
                .fechaProgramada(fecha)
                .horaInicio(LocalTime.of(13, 0))
                .horaFin(LocalTime.of(17, 0))
                .estado(EstadoAgendamiento.CANCELADO)
                .build());

        List<AgendamientoSimulacro> enFecha = agendamientoRepository.findProgramadosEnFecha(fecha, null);
        assertThat(enFecha).hasSize(1);
        assertThat(enFecha.get(0).getNodo().getNombre()).isEqualTo("Kennedy Central");

        // Borde exacto 11:00 -> 15:00 NO debe solapar con 07:00 -> 11:00
        assertThat(agendamientoRepository.findSolapamientos(
                List.of(1L), fecha, LocalTime.of(11, 0), LocalTime.of(15, 0), null
        )).isEmpty();

        // Cruce 10:30 -> 14:30 SÍ debe solapar
        assertThat(agendamientoRepository.findSolapamientos(
                List.of(1L), fecha, LocalTime.of(10, 30), LocalTime.of(14, 30), null
        )).hasSize(1);

        // Excluyendo el propio registro en edición no debe reportar solapamiento
        assertThat(agendamientoRepository.findSolapamientos(
                List.of(1L), fecha, LocalTime.of(10, 30), LocalTime.of(14, 30), programado.getIdAgendamiento()
        )).isEmpty();

        List<AgendamientoSimulacro> filtrados = agendamientoRepository.buscarConFiltros(
                fecha, fecha, 1L, 1L, EstadoAgendamiento.PROGRAMADO
        );
        assertThat(filtrados).hasSize(1);
        assertThat(filtrados.get(0).getSimulacro().getPeriodo().getNombre()).isNotBlank();

        Long idPeriodoSimulacro = simulacro.getPeriodo().getIdPeriodo();
        List<AgendamientoSimulacro> calendario = agendamientoRepository.buscarCalendarioConFiltros(
                fecha, fecha, null, null, idPeriodoSimulacro, EstadoAgendamiento.PROGRAMADO
        );
        assertThat(calendario).hasSize(1);
        assertThat(calendario.get(0).getNodo().getNombre()).isEqualTo("Kennedy Central");
    }
}

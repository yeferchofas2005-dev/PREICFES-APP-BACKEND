package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.AgendamientoSimulacro;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import com.edu.preicfesGratuito.entity.Simulacro;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.AgendamientoSimulacroRepository;
import com.edu.preicfesGratuito.repository.NodoRepository;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.edu.preicfesGratuito.repository.SimulacroRepository;
import com.edu.preicfesGratuito.service.AgendamientoSimulacroService;
import com.edu.preicfesGratuito.service.ParametroGeneralService;
import com.edu.preicfesGratuito.service.PeriodoAcademicoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implementacion del agendamiento de simulacros con control de concurrencia
 * por dia ({@code MAX_NODOS_CONCURRENTES_DIA}), deteccion de solapamientos y
 * calculo por defecto basado en {@code DURACION_SIMULACRO_MINUTOS}.
 */
@Service
@RequiredArgsConstructor
public class AgendamientoSimulacroServiceImpl implements AgendamientoSimulacroService {

    private static final int DEFAULT_MAX_NODOS_DIA = 2;
    private static final int DEFAULT_DURACION_MINUTOS = 240;
    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final AgendamientoSimulacroRepository agendamientoRepository;
    private final SimulacroRepository simulacroRepository;
    private final NodoRepository nodoRepository;
    private final PeriodoAcademicoRepository periodoAcademicoRepository;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final ParametroGeneralService parametroGeneralService;

    private final ConcurrentHashMap<LocalDate, Object> locksPorFecha = new ConcurrentHashMap<>();

    @Override
    @Transactional(readOnly = true)
    public AgendamientoCatalogosDTO obtenerCatalogos() {
        PeriodoAcademicoDTO periodoActivo = null;
        try {
            periodoActivo = periodoAcademicoService.obtenerPeriodoActivo();
        } catch (ResourceNotFoundException ignored) {
            // Permite cargar catalogos informando ausencia de periodo activo
        }

        List<SimulacroResumenDTO> simulacros = simulacroRepository.findActivosPeriodoActivoOrderByNombre()
                .stream()
                .map(this::toSimulacroResumenDTO)
                .toList();

        List<NodoSimpleDTO> nodos = nodoRepository.findAllActivosWithLocalidad()
                .stream()
                .map(this::toNodoSimpleDTO)
                .toList();

        int maxNodos = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_MAX_NODOS_CONCURRENTES_DIA, DEFAULT_MAX_NODOS_DIA
        ));
        int duracionMinutos = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_DURACION_SIMULACRO_MINUTOS, DEFAULT_DURACION_MINUTOS
        ));

        return AgendamientoCatalogosDTO.builder()
                .periodoActivo(periodoActivo)
                .simulacros(simulacros)
                .nodos(nodos)
                .maxNodosConcurrentesDia(maxNodos)
                .duracionSimulacroMinutos(duracionMinutos)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DisponibilidadFechaDTO consultarDisponibilidadFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new BadRequestException("La fecha a consultar es obligatoria");
        }

        int maxNodos = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_MAX_NODOS_CONCURRENTES_DIA, DEFAULT_MAX_NODOS_DIA
        ));

        List<AgendamientoSimulacro> programados = agendamientoRepository.findProgramadosEnFecha(fecha, null);
        Map<Long, NodoSimpleDTO> ocupadosPorId = new LinkedHashMap<>();
        for (AgendamientoSimulacro a : programados) {
            ocupadosPorId.putIfAbsent(a.getNodo().getIdNodo(), toNodoSimpleDTO(a.getNodo()));
        }

        int totalOcupados = ocupadosPorId.size();
        int cuposDisponibles = Math.max(0, maxNodos - totalOcupados);

        return DisponibilidadFechaDTO.builder()
                .fecha(fecha)
                .maxNodosConcurrentesDia(maxNodos)
                .totalNodosOcupados(totalOcupados)
                .cuposDisponibles(cuposDisponibles)
                .nodosOcupados(List.copyOf(ocupadosPorId.values()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgendamientoResponseDTO> listar(
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            Long idNodo,
            Long idSimulacro,
            EstadoAgendamiento estado
    ) {
        validarRangoFechasFiltro(fechaDesde, fechaHasta);
        return agendamientoRepository.buscarConFiltros(fechaDesde, fechaHasta, idNodo, idSimulacro, estado)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CalendarioCatalogosDTO obtenerCatalogosCalendario() {
        PeriodoAcademicoDTO periodoActivo = null;
        try {
            periodoActivo = periodoAcademicoService.obtenerPeriodoActivo();
        } catch (ResourceNotFoundException ignored) {
            // Permite consultar calendario incluso si no existe periodo activo en ese instante
        }

        List<PeriodoAcademicoDTO> periodos = periodoAcademicoService.listarTodos();
        List<SimulacroResumenDTO> simulacros = simulacroRepository.findActivosWithPeriodoOrderByNombre()
                .stream()
                .map(this::toSimulacroResumenDTO)
                .toList();
        List<NodoSimpleDTO> nodos = nodoRepository.findAllActivosWithLocalidad()
                .stream()
                .map(this::toNodoSimpleDTO)
                .toList();

        int maxNodos = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_MAX_NODOS_CONCURRENTES_DIA, DEFAULT_MAX_NODOS_DIA
        ));
        int duracionMinutos = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_DURACION_SIMULACRO_MINUTOS, DEFAULT_DURACION_MINUTOS
        ));

        return CalendarioCatalogosDTO.builder()
                .periodoActivo(periodoActivo)
                .periodos(periodos)
                .simulacros(simulacros)
                .nodos(nodos)
                .maxNodosConcurrentesDia(maxNodos)
                .duracionSimulacroMinutos(duracionMinutos)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgendamientoResponseDTO> listarCalendario(
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            Long idNodo,
            Long idSimulacro,
            Long idPeriodo,
            EstadoAgendamiento estado
    ) {
        validarRangoFechasFiltro(fechaDesde, fechaHasta);
        return agendamientoRepository.buscarCalendarioConFiltros(
                        fechaDesde, fechaHasta, idNodo, idSimulacro, idPeriodo, estado
                )
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    private void validarRangoFechasFiltro(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new BadRequestException("La fecha inicial del filtro no puede ser posterior a la fecha final");
        }
    }

    @Override
    @Transactional
    public List<AgendamientoResponseDTO> agendar(AgendamientoCrearDTO request) {
        Simulacro simulacro = simulacroRepository.findWithPeriodoByIdSimulacro(request.getIdSimulacro())
                .orElseThrow(() -> new ResourceNotFoundException("Simulacro no encontrado con id: " + request.getIdSimulacro()));

        validarSimulacroYFechaEnPeriodo(simulacro, request.getFechaProgramada());

        LocalTime horaInicio = request.getHoraInicio();
        LocalTime horaFin = resolverHoraFin(horaInicio, request.getHoraFin(), simulacro);
        validarRangoHorario(horaInicio, horaFin);

        List<Long> idsNodosUnicos = request.getIdsNodos().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (idsNodosUnicos.isEmpty()) {
            throw new BadRequestException("Debes seleccionar al menos un nodo válido");
        }

        List<Nodo> nodos = cargarYValidarNodosActivos(idsNodosUnicos);
        String observacion = normalizarObservacion(request.getObservacion());

        Object lock = locksPorFecha.computeIfAbsent(request.getFechaProgramada(), k -> new Object());
        synchronized (lock) {
            validarReglasDeConcurrenciaYSolapamiento(
                    request.getFechaProgramada(), horaInicio, horaFin, idsNodosUnicos, null
            );

            List<AgendamientoSimulacro> porGuardar = nodos.stream()
                    .map(nodo -> AgendamientoSimulacro.builder()
                            .simulacro(simulacro)
                            .nodo(nodo)
                            .fechaProgramada(request.getFechaProgramada())
                            .horaInicio(horaInicio)
                            .horaFin(horaFin)
                            .estado(EstadoAgendamiento.PROGRAMADO)
                            .observacion(observacion)
                            .build())
                    .toList();

            return agendamientoRepository.saveAllAndFlush(porGuardar)
                    .stream()
                    .map(this::toResponseDTO)
                    .toList();
        }
    }

    @Override
    @Transactional
    public AgendamientoResponseDTO actualizar(Long idAgendamiento, AgendamientoActualizarDTO request) {
        AgendamientoSimulacro existente = agendamientoRepository.findByIdWithDetalles(idAgendamiento)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamiento no encontrado con id: " + idAgendamiento));

        if (existente.getEstado() == EstadoAgendamiento.CANCELADO) {
            throw new IllegalStateException("No se puede modificar un agendamiento cancelado");
        }

        Simulacro simulacro = existente.getSimulacro();
        validarSimulacroYFechaEnPeriodo(simulacro, request.getFechaProgramada());
        validarRangoHorario(request.getHoraInicio(), request.getHoraFin());

        Nodo nodo = cargarYValidarNodosActivos(List.of(request.getIdNodo())).get(0);
        String observacion = normalizarObservacion(request.getObservacion());

        Object lock = locksPorFecha.computeIfAbsent(request.getFechaProgramada(), k -> new Object());
        synchronized (lock) {
            validarReglasDeConcurrenciaYSolapamiento(
                    request.getFechaProgramada(),
                    request.getHoraInicio(),
                    request.getHoraFin(),
                    List.of(nodo.getIdNodo()),
                    idAgendamiento
            );

            existente.setNodo(nodo);
            existente.setFechaProgramada(request.getFechaProgramada());
            existente.setHoraInicio(request.getHoraInicio());
            existente.setHoraFin(request.getHoraFin());
            existente.setObservacion(observacion);

            AgendamientoSimulacro actualizado = agendamientoRepository.saveAndFlush(existente);
            return toResponseDTO(actualizado);
        }
    }

    @Override
    @Transactional
    public AgendamientoResponseDTO cancelar(Long idAgendamiento) {
        AgendamientoSimulacro existente = agendamientoRepository.findByIdWithDetalles(idAgendamiento)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamiento no encontrado con id: " + idAgendamiento));

        if (existente.getEstado() == EstadoAgendamiento.CANCELADO) {
            throw new IllegalStateException("El agendamiento ya se encuentra cancelado");
        }

        existente.setEstado(EstadoAgendamiento.CANCELADO);
        AgendamientoSimulacro guardado = agendamientoRepository.saveAndFlush(existente);
        return toResponseDTO(guardado);
    }

    @Override
    @Transactional
    public SimulacroResumenDTO crearSimulacroRapido(SimulacroCrearRapidoDTO request) {
        PeriodoAcademico periodoActivo = periodoAcademicoRepository.findFirstByActivoTrue()
                .orElseThrow(() -> new BadRequestException("No hay ningún periodo académico activo para asociar el simulacro"));

        Simulacro nuevo = Simulacro.builder()
                .periodo(periodoActivo)
                .activo(true)
                .build();
        aplicarDatosSimulacroRapido(nuevo, request);

        Simulacro guardado = simulacroRepository.saveAndFlush(nuevo);
        return toSimulacroResumenDTO(guardado);
    }

    @Override
    @Transactional
    public SimulacroResumenDTO actualizarSimulacroRapido(Long idSimulacro, SimulacroCrearRapidoDTO request) {
        Simulacro existente = simulacroRepository.findWithPeriodoByIdSimulacro(idSimulacro)
                .orElseThrow(() -> new ResourceNotFoundException("Simulacro no encontrado con id: " + idSimulacro));

        aplicarDatosSimulacroRapido(existente, request);

        Simulacro guardado = simulacroRepository.saveAndFlush(existente);
        return toSimulacroResumenDTO(guardado);
    }

    private void aplicarDatosSimulacroRapido(Simulacro simulacro, SimulacroCrearRapidoDTO request) {
        String nombre = request.getNombre().trim();
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre del simulacro es obligatorio");
        }

        int duracionDefault = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_DURACION_SIMULACRO_MINUTOS, DEFAULT_DURACION_MINUTOS
        ));
        int tiempoLimite = request.getTiempoLimiteMinutos() != null
                ? request.getTiempoLimiteMinutos()
                : duracionDefault;

        String descripcion = request.getDescripcion() != null && !request.getDescripcion().trim().isEmpty()
                ? request.getDescripcion().trim()
                : null;

        simulacro.setNombre(nombre);
        simulacro.setDescripcion(descripcion);
        simulacro.setTiempoLimiteMinutos(tiempoLimite);
    }

    private void validarSimulacroYFechaEnPeriodo(Simulacro simulacro, LocalDate fechaProgramada) {
        if (!Boolean.TRUE.equals(simulacro.getActivo())) {
            throw new IllegalStateException("El simulacro seleccionado no se encuentra activo");
        }
        PeriodoAcademico periodo = simulacro.getPeriodo();
        if (periodo == null || !Boolean.TRUE.equals(periodo.getActivo())) {
            throw new IllegalStateException("El periodo académico del simulacro no está activo");
        }
        if (fechaProgramada.isBefore(periodo.getFechaInicio()) || fechaProgramada.isAfter(periodo.getFechaFin())) {
            throw new BadRequestException(
                    "La fecha programada (" + fechaProgramada + ") debe estar dentro del periodo activo "
                            + periodo.getNombre() + " (" + periodo.getFechaInicio() + " a " + periodo.getFechaFin() + ")"
            );
        }
    }

    private LocalTime resolverHoraFin(LocalTime horaInicio, LocalTime horaFinSolicitada, Simulacro simulacro) {
        if (horaFinSolicitada != null) {
            return horaFinSolicitada;
        }
        int duracionDefault = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_DURACION_SIMULACRO_MINUTOS, DEFAULT_DURACION_MINUTOS
        ));
        int duracion = (simulacro.getTiempoLimiteMinutos() != null && simulacro.getTiempoLimiteMinutos() > 0)
                ? simulacro.getTiempoLimiteMinutos()
                : duracionDefault;

        LocalTime calculada = horaInicio.plusMinutes(duracion);
        if (!horaInicio.isBefore(calculada)) {
            throw new BadRequestException("La duración del simulacro excede el mismo día; ajusta la hora de inicio o indica una hora de fin");
        }
        return calculada;
    }

    private void validarRangoHorario(LocalTime horaInicio, LocalTime horaFin) {
        if (horaInicio == null || horaFin == null || !horaInicio.isBefore(horaFin)) {
            throw new BadRequestException("La hora de inicio debe ser estrictamente anterior a la hora de fin");
        }
    }

    private List<Nodo> cargarYValidarNodosActivos(List<Long> idsNodosUnicos) {
        List<Nodo> encontrados = nodoRepository.findAllById(idsNodosUnicos);
        Map<Long, Nodo> porId = encontrados.stream()
                .collect(Collectors.toMap(Nodo::getIdNodo, Function.identity()));

        List<Nodo> ordenados = new ArrayList<>(idsNodosUnicos.size());
        for (Long idNodo : idsNodosUnicos) {
            Nodo nodo = porId.get(idNodo);
            if (nodo == null) {
                throw new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo);
            }
            if (!Boolean.TRUE.equals(nodo.getActivo())) {
                throw new BadRequestException("El nodo \"" + nodo.getNombre() + "\" no se encuentra activo");
            }
            ordenados.add(nodo);
        }
        return ordenados;
    }

    private void validarReglasDeConcurrenciaYSolapamiento(
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin,
            List<Long> idsNodosNuevos,
            Long excluirId
    ) {
        // 1. Validar solapamientos de un mismo nodo en esa fecha y horario
        List<AgendamientoSimulacro> solapados = agendamientoRepository.findSolapamientos(
                idsNodosNuevos, fecha, horaInicio, horaFin, excluirId
        );
        if (!solapados.isEmpty()) {
            AgendamientoSimulacro primero = solapados.get(0);
            throw new IllegalStateException(
                    "El nodo \"" + primero.getNodo().getNombre() + "\" ya tiene el simulacro \""
                            + primero.getSimulacro().getNombre() + "\" programado el " + fecha
                            + " entre " + primero.getHoraInicio().format(HORA_FMT)
                            + " y " + primero.getHoraFin().format(HORA_FMT)
            );
        }

        // 2. Validar limite maximo de nodos concurrentes en esa fecha (MAX_NODOS_CONCURRENTES_DIA)
        int maxNodosDia = Math.max(1, parametroGeneralService.obtenerValorEntero(
                ParametroGeneralServiceImpl.CLAVE_MAX_NODOS_CONCURRENTES_DIA, DEFAULT_MAX_NODOS_DIA
        ));

        List<AgendamientoSimulacro> programadosEnFecha = agendamientoRepository.findProgramadosEnFecha(fecha, excluirId);
        Map<Long, String> nodosExistentes = new LinkedHashMap<>();
        for (AgendamientoSimulacro a : programadosEnFecha) {
            nodosExistentes.putIfAbsent(a.getNodo().getIdNodo(), a.getNodo().getNombre());
        }

        Set<Long> unionNodos = new LinkedHashSet<>(nodosExistentes.keySet());
        unionNodos.addAll(idsNodosNuevos);

        if (unionNodos.size() > maxNodosDia) {
            if (nodosExistentes.isEmpty()) {
                throw new IllegalStateException(
                        "Seleccionaste " + idsNodosNuevos.size() + " nodos, lo cual supera el máximo permitido por día ("
                                + maxNodosDia + ")."
                );
            }
            String nombresOcupantes = String.join(", ", nodosExistentes.values());
            throw new IllegalStateException(
                    "No es posible agendar: se supera el máximo de " + maxNodosDia
                            + " nodo(s) concurrente(s) para el " + fecha
                            + ". Nodos que ya ocupan esa fecha: " + nombresOcupantes
            );
        }
    }

    private String normalizarObservacion(String observacion) {
        if (observacion == null) {
            return null;
        }
        String trimmed = observacion.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private NodoSimpleDTO toNodoSimpleDTO(Nodo nodo) {
        return NodoSimpleDTO.builder()
                .idNodo(nodo.getIdNodo())
                .nombre(nodo.getNombre())
                .localidad(nodo.getLocalidad() != null ? nodo.getLocalidad().getNombre() : null)
                .build();
    }

    private SimulacroResumenDTO toSimulacroResumenDTO(Simulacro s) {
        return SimulacroResumenDTO.builder()
                .idSimulacro(s.getIdSimulacro())
                .nombre(s.getNombre())
                .descripcion(s.getDescripcion())
                .tiempoLimiteMinutos(s.getTiempoLimiteMinutos())
                .idPeriodo(s.getPeriodo() != null ? s.getPeriodo().getIdPeriodo() : null)
                .nombrePeriodo(s.getPeriodo() != null ? s.getPeriodo().getNombre() : null)
                .build();
    }

    private AgendamientoResponseDTO toResponseDTO(AgendamientoSimulacro a) {
        return AgendamientoResponseDTO.fromEntity(a);
    }
}

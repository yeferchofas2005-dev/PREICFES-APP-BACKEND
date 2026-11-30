package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.config.CacheConfig;
import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoRequestDTO;
import com.edu.preicfesGratuito.entity.PeriodoAcademico;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.PeriodoAcademicoRepository;
import com.edu.preicfesGratuito.repository.PeriodoResumenProjection;
import com.edu.preicfesGratuito.service.PeriodoAcademicoService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementacion de la gestion de periodos academicos con validacion de fechas,
 * unicidad de nombre, exclusividad de periodo activo y cache en memoria.
 */
@Service
@RequiredArgsConstructor
public class PeriodoAcademicoServiceImpl implements PeriodoAcademicoService {

    private final PeriodoAcademicoRepository periodoAcademicoRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PeriodoAcademicoDTO> listarTodos() {
        return periodoAcademicoRepository.findResumenPeriodos()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PeriodoAcademicoDTO obtenerPorId(Long idPeriodo) {
        return periodoAcademicoRepository.findResumenPeriodoById(idPeriodo)
                .map(this::toDTO)
                .orElseGet(() -> toDTO(buscarEntidadPorId(idPeriodo), 0L, 0L));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(CacheConfig.CACHE_PERIODO_ACTIVO)
    public PeriodoAcademicoDTO obtenerPeriodoActivo() {
        PeriodoAcademico activo = periodoAcademicoRepository.findFirstByActivoTrue()
                .orElseThrow(() -> new ResourceNotFoundException("No hay ningún periodo académico activo en este momento"));

        return periodoAcademicoRepository.findResumenPeriodoById(activo.getIdPeriodo())
                .map(this::toDTO)
                .orElseGet(() -> toDTO(activo, 0L, 0L));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_PERIODO_ACTIVO, allEntries = true)
    public PeriodoAcademicoDTO crear(PeriodoAcademicoRequestDTO request) {
        String nombreNormalizado = normalizarNombre(request.getNombre());
        validarRangoFechas(request.getFechaInicio(), request.getFechaFin());

        if (periodoAcademicoRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new BadRequestException("Ya existe un periodo académico con el nombre: " + nombreNormalizado);
        }

        boolean activar = Boolean.TRUE.equals(request.getActivo());
        if (activar) {
            periodoAcademicoRepository.desactivarOtrosPeriodos(null);
        }

        PeriodoAcademico nuevo = PeriodoAcademico.builder()
                .nombre(nombreNormalizado)
                .fechaInicio(request.getFechaInicio())
                .fechaFin(request.getFechaFin())
                .activo(activar)
                .build();

        PeriodoAcademico guardado = periodoAcademicoRepository.saveAndFlush(nuevo);
        return toDTO(guardado, 0L, 0L);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_PERIODO_ACTIVO, allEntries = true)
    public PeriodoAcademicoDTO actualizar(Long idPeriodo, PeriodoAcademicoRequestDTO request) {
        PeriodoAcademico periodo = buscarEntidadPorId(idPeriodo);
        String nombreNormalizado = normalizarNombre(request.getNombre());
        validarRangoFechas(request.getFechaInicio(), request.getFechaFin());

        if (periodoAcademicoRepository.existsByNombreIgnoreCaseAndIdPeriodoNot(nombreNormalizado, idPeriodo)) {
            throw new BadRequestException("Ya existe otro periodo académico con el nombre: " + nombreNormalizado);
        }

        periodo.setNombre(nombreNormalizado);
        periodo.setFechaInicio(request.getFechaInicio());
        periodo.setFechaFin(request.getFechaFin());

        if (request.getActivo() != null) {
            if (Boolean.TRUE.equals(request.getActivo())) {
                periodoAcademicoRepository.desactivarOtrosPeriodos(idPeriodo);
            }
            periodo.setActivo(request.getActivo());
        }

        PeriodoAcademico guardado = periodoAcademicoRepository.saveAndFlush(periodo);
        return periodoAcademicoRepository.findResumenPeriodoById(guardado.getIdPeriodo())
                .map(this::toDTO)
                .orElseGet(() -> toDTO(guardado, 0L, 0L));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_PERIODO_ACTIVO, allEntries = true)
    public PeriodoAcademicoDTO cambiarEstado(Long idPeriodo, CambiarEstadoDTO request) {
        if (request == null || request.getActivo() == null) {
            throw new BadRequestException("El estado activo es requerido");
        }

        PeriodoAcademico periodo = buscarEntidadPorId(idPeriodo);
        boolean activar = Boolean.TRUE.equals(request.getActivo());
        if (activar) {
            periodoAcademicoRepository.desactivarOtrosPeriodos(idPeriodo);
        }
        periodo.setActivo(activar);

        PeriodoAcademico guardado = periodoAcademicoRepository.saveAndFlush(periodo);
        return periodoAcademicoRepository.findResumenPeriodoById(guardado.getIdPeriodo())
                .map(this::toDTO)
                .orElseGet(() -> toDTO(guardado, 0L, 0L));
    }

    private PeriodoAcademico buscarEntidadPorId(Long idPeriodo) {
        return periodoAcademicoRepository.findById(idPeriodo)
                .orElseThrow(() -> new ResourceNotFoundException("Periodo académico no encontrado con id: " + idPeriodo));
    }

    private String normalizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new BadRequestException("El nombre del periodo es obligatorio");
        }
        String trimmed = nombre.trim();
        if (trimmed.length() > 20) {
            throw new BadRequestException("El nombre del periodo no puede superar los 20 caracteres");
        }
        return trimmed;
    }

    private void validarRangoFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio == null || fechaFin == null) {
            throw new BadRequestException("Las fechas de inicio y fin son obligatorias");
        }
        if (!fechaInicio.isBefore(fechaFin)) {
            throw new BadRequestException("La fecha de inicio debe ser estrictamente anterior a la fecha de fin");
        }
    }

    private PeriodoAcademicoDTO toDTO(PeriodoResumenProjection p) {
        return PeriodoAcademicoDTO.builder()
                .idPeriodo(p.getIdPeriodo())
                .nombre(p.getNombre())
                .fechaInicio(p.getFechaInicio())
                .fechaFin(p.getFechaFin())
                .activo(Boolean.TRUE.equals(p.getActivo()))
                .totalBancos(p.getTotalBancos())
                .totalSimulacros(p.getTotalSimulacros())
                .build();
    }

    private PeriodoAcademicoDTO toDTO(PeriodoAcademico entity, long totalBancos, long totalSimulacros) {
        return PeriodoAcademicoDTO.builder()
                .idPeriodo(entity.getIdPeriodo())
                .nombre(entity.getNombre())
                .fechaInicio(entity.getFechaInicio())
                .fechaFin(entity.getFechaFin())
                .activo(Boolean.TRUE.equals(entity.getActivo()))
                .totalBancos(totalBancos)
                .totalSimulacros(totalSimulacros)
                .build();
    }
}

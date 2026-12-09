package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.AgendamientoResponseDTO;
import com.edu.preicfesGratuito.dto.CalendarioCatalogosDTO;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.service.AgendamientoSimulacroService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST de solo lectura para consultar el calendario de simulacros agendados.
 *
 * <p>Accesible unicamente mediante operaciones {@code GET} para {@code DIRECTIVO} (Coordinador),
 * {@code PROFESOR} y {@code ADMIN}. Cualquier operacion de modificacion retorna {@code 403 Forbidden}.</p>
 */
@RestController
@RequestMapping("/api/profesor/calendario-simulacros")
@PreAuthorize("hasAnyRole('ADMIN', 'DIRECTIVO', 'PROFESOR')")
@RequiredArgsConstructor
public class CalendarioSimulacroController {

    private final AgendamientoSimulacroService agendamientoService;

    @GetMapping("/catalogos")
    public ResponseEntity<CalendarioCatalogosDTO> obtenerCatalogos() {
        return ResponseEntity.ok(agendamientoService.obtenerCatalogosCalendario());
    }

    @GetMapping
    public ResponseEntity<List<AgendamientoResponseDTO>> listarCalendario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) Long idNodo,
            @RequestParam(required = false) Long idSimulacro,
            @RequestParam(required = false) Long idPeriodo,
            @RequestParam(required = false) EstadoAgendamiento estado
    ) {
        return ResponseEntity.ok(
                agendamientoService.listarCalendario(fechaDesde, fechaHasta, idNodo, idSimulacro, idPeriodo, estado)
        );
    }
}

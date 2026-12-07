package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.enums.EstadoAgendamiento;
import com.edu.preicfesGratuito.service.AgendamientoSimulacroService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST para agendar, modificar y cancelar simulacros por fecha y nodo.
 *
 * <p>Acceso restringido exclusivamente al rol {@code ADMIN}.</p>
 */
@RestController
@RequestMapping("/api/admin/agendamientos")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAgendamientoController {

    private final AgendamientoSimulacroService agendamientoService;

    @GetMapping("/catalogos")
    public ResponseEntity<AgendamientoCatalogosDTO> obtenerCatalogos() {
        return ResponseEntity.ok(agendamientoService.obtenerCatalogos());
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<DisponibilidadFechaDTO> consultarDisponibilidad(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return ResponseEntity.ok(agendamientoService.consultarDisponibilidadFecha(fecha));
    }

    @GetMapping
    public ResponseEntity<List<AgendamientoResponseDTO>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) Long idNodo,
            @RequestParam(required = false) Long idSimulacro,
            @RequestParam(required = false) EstadoAgendamiento estado
    ) {
        return ResponseEntity.ok(agendamientoService.listar(fechaDesde, fechaHasta, idNodo, idSimulacro, estado));
    }

    @PostMapping
    public ResponseEntity<List<AgendamientoResponseDTO>> agendar(
            @Valid @RequestBody AgendamientoCrearDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agendamientoService.agendar(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AgendamientoResponseDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody AgendamientoActualizarDTO request
    ) {
        return ResponseEntity.ok(agendamientoService.actualizar(id, request));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<AgendamientoResponseDTO> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(agendamientoService.cancelar(id));
    }

    @PostMapping("/simulacros")
    public ResponseEntity<SimulacroResumenDTO> crearSimulacroRapido(
            @Valid @RequestBody SimulacroCrearRapidoDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agendamientoService.crearSimulacroRapido(request));
    }

    @PutMapping("/simulacros/{id}")
    public ResponseEntity<SimulacroResumenDTO> actualizarSimulacroRapido(
            @PathVariable Long id,
            @Valid @RequestBody SimulacroCrearRapidoDTO request
    ) {
        return ResponseEntity.ok(agendamientoService.actualizarSimulacroRapido(id, request));
    }
}

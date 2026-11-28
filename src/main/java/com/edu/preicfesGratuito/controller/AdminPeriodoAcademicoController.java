package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoDTO;
import com.edu.preicfesGratuito.dto.PeriodoAcademicoRequestDTO;
import com.edu.preicfesGratuito.service.PeriodoAcademicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para la administracion de periodos academicos.
 *
 * <p>Acceso restringido exclusivamente al rol {@code ADMIN}.</p>
 */
@RestController
@RequestMapping("/api/admin/periodos")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminPeriodoAcademicoController {

    private final PeriodoAcademicoService periodoAcademicoService;

    @GetMapping
    public ResponseEntity<List<PeriodoAcademicoDTO>> listar() {
        return ResponseEntity.ok(periodoAcademicoService.listarTodos());
    }

    @GetMapping("/activo")
    public ResponseEntity<PeriodoAcademicoDTO> obtenerActivo() {
        return ResponseEntity.ok(periodoAcademicoService.obtenerPeriodoActivo());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PeriodoAcademicoDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(periodoAcademicoService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<PeriodoAcademicoDTO> crear(@Valid @RequestBody PeriodoAcademicoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(periodoAcademicoService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PeriodoAcademicoDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PeriodoAcademicoRequestDTO request
    ) {
        return ResponseEntity.ok(periodoAcademicoService.actualizar(id, request));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<PeriodoAcademicoDTO> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoDTO request
    ) {
        return ResponseEntity.ok(periodoAcademicoService.cambiarEstado(id, request));
    }
}

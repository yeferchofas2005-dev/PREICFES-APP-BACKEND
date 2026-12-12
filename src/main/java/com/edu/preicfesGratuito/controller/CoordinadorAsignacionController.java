package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.security.UserDetailsImpl;
import com.edu.preicfesGratuito.service.AsignacionSalonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST para que el Coordinador de nodo ({@code DIRECTIVO})
 * gestione grupos, vinculacion de estudiantes y asignaciones fijas o por fin de semana.
 */
@RestController
@RequestMapping("/api/directivo/asignaciones")
@PreAuthorize("hasRole('DIRECTIVO')")
@RequiredArgsConstructor
public class CoordinadorAsignacionController {

    private final AsignacionSalonService asignacionSalonService;

    @GetMapping("/catalogos")
    public ResponseEntity<AsignacionCatalogosDTO> obtenerCatalogos(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.obtenerCatalogos(userDetails.getIdUsuario()));
    }

    // ===== Grupos y Estudiantes del Nodo =====

    @GetMapping("/grupos")
    public ResponseEntity<List<GrupoAsignacionDTO>> listarGrupos(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.listarGruposPeriodoActivo(userDetails.getIdUsuario()));
    }

    @PostMapping("/grupos")
    public ResponseEntity<GrupoAsignacionDTO> crearGrupo(
            @Valid @RequestBody GrupoRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(asignacionSalonService.crearGrupo(userDetails.getIdUsuario(), request));
    }

    @PutMapping("/grupos/{idGrupo}")
    public ResponseEntity<GrupoAsignacionDTO> actualizarGrupo(
            @PathVariable Long idGrupo,
            @Valid @RequestBody GrupoRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.actualizarGrupo(userDetails.getIdUsuario(), idGrupo, request));
    }

    @PatchMapping("/grupos/{idGrupo}/estado")
    public ResponseEntity<GrupoAsignacionDTO> cambiarEstadoGrupo(
            @PathVariable Long idGrupo,
            @Valid @RequestBody CambiarEstadoDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                asignacionSalonService.cambiarEstadoGrupo(userDetails.getIdUsuario(), idGrupo, request)
        );
    }

    @GetMapping("/estudiantes")
    public ResponseEntity<PaginaResponseDTO<EstudianteGrupoItemDTO>> listarEstudiantes(
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Long idGrupo,
            @RequestParam(defaultValue = "false") boolean soloSinGrupo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.listarEstudiantesNodo(
                userDetails.getIdUsuario(),
                busqueda,
                idGrupo,
                soloSinGrupo,
                page,
                size
        ));
    }

    @PutMapping("/grupos/{idGrupo}/estudiantes")
    public ResponseEntity<GrupoAsignacionDTO> vincularEstudiantes(
            @PathVariable Long idGrupo,
            @Valid @RequestBody VincularEstudiantesGrupoDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                asignacionSalonService.vincularEstudiantesAGrupo(userDetails.getIdUsuario(), idGrupo, request)
        );
    }

    @PostMapping("/grupos/{idGrupo}/estudiantes/remover")
    public ResponseEntity<GrupoAsignacionDTO> removerEstudiantes(
            @PathVariable Long idGrupo,
            @Valid @RequestBody VincularEstudiantesGrupoDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                asignacionSalonService.removerEstudiantesDeGrupo(userDetails.getIdUsuario(), idGrupo, request)
        );
    }

    // ===== Asignaciones Fijas y Temporales =====

    @GetMapping("/fijas")
    public ResponseEntity<List<AsignacionSalonDTO>> listarAsignacionesFijas(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.listarAsignacionesFijas(userDetails.getIdUsuario()));
    }

    @GetMapping("/temporales")
    public ResponseEntity<List<AsignacionSalonDTO>> listarAsignacionesTemporales(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.listarAsignacionesTemporales(userDetails.getIdUsuario()));
    }

    @GetMapping("/fecha")
    public ResponseEntity<ProgramacionFinSemanaDTO> obtenerProgramacionPorFecha(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(asignacionSalonService.obtenerProgramacionPorFecha(userDetails.getIdUsuario(), fecha));
    }

    @PostMapping
    public ResponseEntity<AsignacionSalonDTO> crearAsignacion(
            @Valid @RequestBody AsignacionSalonRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(asignacionSalonService.crearAsignacion(userDetails.getIdUsuario(), request));
    }

    @PutMapping("/{idAsignacion}")
    public ResponseEntity<AsignacionSalonDTO> actualizarAsignacion(
            @PathVariable Long idAsignacion,
            @Valid @RequestBody AsignacionSalonRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                asignacionSalonService.actualizarAsignacion(userDetails.getIdUsuario(), idAsignacion, request)
        );
    }

    @PatchMapping("/{idAsignacion}/estado")
    public ResponseEntity<AsignacionSalonDTO> cambiarEstadoAsignacion(
            @PathVariable Long idAsignacion,
            @Valid @RequestBody CambiarEstadoDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                asignacionSalonService.cambiarEstadoAsignacion(userDetails.getIdUsuario(), idAsignacion, request)
        );
    }
}

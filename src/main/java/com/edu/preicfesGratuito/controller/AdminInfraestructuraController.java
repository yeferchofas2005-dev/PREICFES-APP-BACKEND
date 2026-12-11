package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.service.NodoSalonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para que el Administrador gestione localidades, nodos,
 * coordinadores asignados a cada nodo y salones/aulas.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminInfraestructuraController {

    private final NodoSalonService nodoSalonService;

    // ===== Localidades =====

    @GetMapping("/localidades")
    public ResponseEntity<List<LocalidadDTO>> listarLocalidades() {
        return ResponseEntity.ok(nodoSalonService.listarLocalidades());
    }

    @PostMapping("/localidades")
    public ResponseEntity<LocalidadDTO> crearLocalidad(@Valid @RequestBody LocalidadRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nodoSalonService.crearLocalidad(request));
    }

    @PutMapping("/localidades/{idLocalidad}")
    public ResponseEntity<LocalidadDTO> actualizarLocalidad(
            @PathVariable Long idLocalidad,
            @Valid @RequestBody LocalidadRequestDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.actualizarLocalidad(idLocalidad, request));
    }

    // ===== Nodos y Coordinadores =====

    @GetMapping("/nodos")
    public ResponseEntity<List<NodoGestionDTO>> listarNodos() {
        return ResponseEntity.ok(nodoSalonService.listarNodos());
    }

    @PostMapping("/nodos")
    public ResponseEntity<NodoGestionDTO> crearNodo(@Valid @RequestBody NodoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nodoSalonService.crearNodo(request));
    }

    @PutMapping("/nodos/{idNodo}")
    public ResponseEntity<NodoGestionDTO> actualizarNodo(
            @PathVariable Long idNodo,
            @Valid @RequestBody NodoRequestDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.actualizarNodo(idNodo, request));
    }

    @PatchMapping("/nodos/{idNodo}/estado")
    public ResponseEntity<NodoGestionDTO> cambiarEstadoNodo(
            @PathVariable Long idNodo,
            @Valid @RequestBody CambiarEstadoDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.cambiarEstadoNodo(idNodo, request));
    }

    @GetMapping("/nodos/coordinadores")
    public ResponseEntity<List<CoordinadorResumenDTO>> listarCoordinadores() {
        return ResponseEntity.ok(nodoSalonService.listarCoordinadores());
    }

    @PutMapping("/nodos/{idNodo}/coordinadores")
    public ResponseEntity<NodoGestionDTO> asignarCoordinadores(
            @PathVariable Long idNodo,
            @Valid @RequestBody NodoCoordinadoresRequestDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.asignarCoordinadoresANodo(idNodo, request));
    }

    // ===== Salones por Nodo (Administración) =====

    @GetMapping("/nodos/{idNodo}/salones")
    public ResponseEntity<List<SalonDTO>> listarSalonesDeNodo(@PathVariable Long idNodo) {
        return ResponseEntity.ok(nodoSalonService.listarSalonesDeNodo(idNodo));
    }

    @PostMapping("/nodos/{idNodo}/salones")
    public ResponseEntity<SalonDTO> crearSalonEnNodo(
            @PathVariable Long idNodo,
            @Valid @RequestBody SalonRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nodoSalonService.crearSalonEnNodo(idNodo, request));
    }

    @PutMapping("/nodos/{idNodo}/salones/{idSalon}")
    public ResponseEntity<SalonDTO> actualizarSalonDeNodo(
            @PathVariable Long idNodo,
            @PathVariable Long idSalon,
            @Valid @RequestBody SalonRequestDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.actualizarSalonDeNodo(idNodo, idSalon, request));
    }

    @PatchMapping("/nodos/{idNodo}/salones/{idSalon}/estado")
    public ResponseEntity<SalonDTO> cambiarEstadoSalonDeNodo(
            @PathVariable Long idNodo,
            @PathVariable Long idSalon,
            @Valid @RequestBody CambiarEstadoDTO request
    ) {
        return ResponseEntity.ok(nodoSalonService.cambiarEstadoSalonDeNodo(idNodo, idSalon, request));
    }
}

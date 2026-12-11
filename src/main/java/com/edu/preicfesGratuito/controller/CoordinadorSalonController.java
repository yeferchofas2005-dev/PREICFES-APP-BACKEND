package com.edu.preicfesGratuito.controller;

import com.edu.preicfesGratuito.dto.CambiarEstadoDTO;
import com.edu.preicfesGratuito.dto.MiNodoSalonesDTO;
import com.edu.preicfesGratuito.dto.SalonDTO;
import com.edu.preicfesGratuito.dto.SalonRequestDTO;
import com.edu.preicfesGratuito.security.UserDetailsImpl;
import com.edu.preicfesGratuito.service.NodoSalonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para que el Coordinador de nodo ({@code DIRECTIVO})
 * administre exclusivamente los salones/aulas de su propio nodo.
 */
@RestController
@RequestMapping("/api/directivo/salones")
@PreAuthorize("hasRole('DIRECTIVO')")
@RequiredArgsConstructor
public class CoordinadorSalonController {

    private final NodoSalonService nodoSalonService;

    @GetMapping("/mi-nodo")
    public ResponseEntity<MiNodoSalonesDTO> obtenerMiNodoConSalones(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(nodoSalonService.obtenerMiNodoConSalones(userDetails.getIdUsuario()));
    }

    @GetMapping
    public ResponseEntity<List<SalonDTO>> listarSalonesMiNodo(
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(nodoSalonService.listarSalonesMiNodo(userDetails.getIdUsuario()));
    }

    @PostMapping
    public ResponseEntity<SalonDTO> crearSalon(
            @Valid @RequestBody SalonRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(nodoSalonService.crearSalonEnMiNodo(userDetails.getIdUsuario(), request));
    }

    @PutMapping("/{idSalon}")
    public ResponseEntity<SalonDTO> actualizarSalon(
            @PathVariable Long idSalon,
            @Valid @RequestBody SalonRequestDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                nodoSalonService.actualizarSalonEnMiNodo(userDetails.getIdUsuario(), idSalon, request)
        );
    }

    @PatchMapping("/{idSalon}/estado")
    public ResponseEntity<SalonDTO> cambiarEstadoSalon(
            @PathVariable Long idSalon,
            @Valid @RequestBody CambiarEstadoDTO request,
            @AuthenticationPrincipal UserDetailsImpl userDetails
    ) {
        return ResponseEntity.ok(
                nodoSalonService.cambiarEstadoSalonEnMiNodo(userDetails.getIdUsuario(), idSalon, request)
        );
    }
}

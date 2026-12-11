package com.edu.preicfesGratuito.service;

import com.edu.preicfesGratuito.dto.*;

import java.util.List;

/**
 * Contrato de negocio para la gestion de localidades, nodos, coordinadores asignados
 * y salones/aulas por nodo (HU-08).
 */
public interface NodoSalonService {

    // ===== ADMIN: Localidades =====

    List<LocalidadDTO> listarLocalidades();

    LocalidadDTO crearLocalidad(LocalidadRequestDTO request);

    LocalidadDTO actualizarLocalidad(Long idLocalidad, LocalidadRequestDTO request);

    // ===== ADMIN: Nodos y Coordinadores =====

    List<NodoGestionDTO> listarNodos();

    NodoGestionDTO crearNodo(NodoRequestDTO request);

    NodoGestionDTO actualizarNodo(Long idNodo, NodoRequestDTO request);

    NodoGestionDTO cambiarEstadoNodo(Long idNodo, CambiarEstadoDTO request);

    List<CoordinadorResumenDTO> listarCoordinadores();

    NodoGestionDTO asignarCoordinadoresANodo(Long idNodo, NodoCoordinadoresRequestDTO request);

    // ===== ADMIN: Salones de cualquier nodo =====

    List<SalonDTO> listarSalonesDeNodo(Long idNodo);

    SalonDTO crearSalonEnNodo(Long idNodo, SalonRequestDTO request);

    SalonDTO actualizarSalonDeNodo(Long idNodo, Long idSalon, SalonRequestDTO request);

    SalonDTO cambiarEstadoSalonDeNodo(Long idNodo, Long idSalon, CambiarEstadoDTO request);

    // ===== COORDINADOR (DIRECTIVO): Salones unicamente de su nodo =====

    MiNodoSalonesDTO obtenerMiNodoConSalones(Long idUsuarioCoordinador);

    List<SalonDTO> listarSalonesMiNodo(Long idUsuarioCoordinador);

    SalonDTO crearSalonEnMiNodo(Long idUsuarioCoordinador, SalonRequestDTO request);

    SalonDTO actualizarSalonEnMiNodo(Long idUsuarioCoordinador, Long idSalon, SalonRequestDTO request);

    SalonDTO cambiarEstadoSalonEnMiNodo(Long idUsuarioCoordinador, Long idSalon, CambiarEstadoDTO request);
}

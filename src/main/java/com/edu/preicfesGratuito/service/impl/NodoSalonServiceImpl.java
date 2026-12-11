package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.Localidad;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.Salon;
import com.edu.preicfesGratuito.entity.Usuario;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.*;
import com.edu.preicfesGratuito.service.NodoSalonService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementacion de la gestion administrativa de localidades, nodos y coordinadores,
 * asi como de salones/aulas con aislamiento estricto al nodo del coordinador.
 */
@Service
@RequiredArgsConstructor
public class NodoSalonServiceImpl implements NodoSalonService {

    private static final String ROL_DIRECTIVO = "DIRECTIVO";

    private final LocalidadRepository localidadRepository;
    private final NodoRepository nodoRepository;
    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;

    // ===== ADMIN: Localidades =====

    @Override
    @Transactional(readOnly = true)
    public List<LocalidadDTO> listarLocalidades() {
        Map<Long, Long> conteoPorLocalidad = nodoRepository.countNodosPorLocalidad()
                .stream()
                .collect(Collectors.toMap(
                        NodoConteoLocalidadProjection::getIdLocalidad,
                        NodoConteoLocalidadProjection::getTotalNodos
                ));

        return localidadRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(loc -> LocalidadDTO.builder()
                        .idLocalidad(loc.getIdLocalidad())
                        .nombre(loc.getNombre())
                        .totalNodos(conteoPorLocalidad.getOrDefault(loc.getIdLocalidad(), 0L))
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public LocalidadDTO crearLocalidad(LocalidadRequestDTO request) {
        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre de la localidad es obligatorio")
                .toUpperCase(Locale.ROOT);
        if (localidadRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BadRequestException("Ya existe una localidad con el nombre: " + nombre);
        }

        Localidad guardada = localidadRepository.saveAndFlush(
                Localidad.builder().nombre(nombre).build()
        );
        return LocalidadDTO.builder()
                .idLocalidad(guardada.getIdLocalidad())
                .nombre(guardada.getNombre())
                .totalNodos(0L)
                .build();
    }

    @Override
    @Transactional
    public LocalidadDTO actualizarLocalidad(Long idLocalidad, LocalidadRequestDTO request) {
        Localidad existente = localidadRepository.findById(idLocalidad)
                .orElseThrow(() -> new ResourceNotFoundException("Localidad no encontrada con id: " + idLocalidad));

        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre de la localidad es obligatorio")
                .toUpperCase(Locale.ROOT);
        if (localidadRepository.existsByNombreIgnoreCaseAndIdLocalidadNot(nombre, idLocalidad)) {
            throw new BadRequestException("Ya existe otra localidad con el nombre: " + nombre);
        }

        existente.setNombre(nombre);
        Localidad guardada = localidadRepository.saveAndFlush(existente);

        long totalNodos = nodoRepository.countNodosPorLocalidad().stream()
                .filter(c -> Objects.equals(c.getIdLocalidad(), idLocalidad))
                .mapToLong(NodoConteoLocalidadProjection::getTotalNodos)
                .findFirst()
                .orElse(0L);

        return LocalidadDTO.builder()
                .idLocalidad(guardada.getIdLocalidad())
                .nombre(guardada.getNombre())
                .totalNodos(totalNodos)
                .build();
    }

    // ===== ADMIN: Nodos y Coordinadores =====

    @Override
    @Transactional(readOnly = true)
    public List<NodoGestionDTO> listarNodos() {
        List<Nodo> nodos = nodoRepository.findAllWithLocalidadOrderByNombre();
        Map<Long, SalonConteoProjection> conteosSalones = salonRepository.countSalonesPorNodo()
                .stream()
                .collect(Collectors.toMap(SalonConteoProjection::getIdNodo, c -> c));

        Map<Long, List<CoordinadorResumenDTO>> coordsPorNodo = usuarioRepository.findCoordinadoresWithNodo()
                .stream()
                .filter(u -> u.getNodo() != null)
                .collect(Collectors.groupingBy(
                        u -> u.getNodo().getIdNodo(),
                        Collectors.mapping(this::toCoordinadorResumenDTO, Collectors.toList())
                ));

        return nodos.stream()
                .map(n -> toNodoGestionDTO(n, conteosSalones.get(n.getIdNodo()), coordsPorNodo.getOrDefault(n.getIdNodo(), List.of())))
                .toList();
    }

    @Override
    @Transactional
    public NodoGestionDTO crearNodo(NodoRequestDTO request) {
        Localidad localidad = localidadRepository.findById(request.getIdLocalidad())
                .orElseThrow(() -> new ResourceNotFoundException("Localidad no encontrada con id: " + request.getIdLocalidad()));

        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre del nodo es obligatorio");
        if (nodoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BadRequestException("Ya existe un nodo con el nombre: " + nombre);
        }

        Nodo nuevo = Nodo.builder()
                .localidad(localidad)
                .nombre(nombre)
                .descripcion(normalizarTextoOpcional(request.getDescripcion()))
                .activo(request.getActivo() == null || Boolean.TRUE.equals(request.getActivo()))
                .build();

        Nodo guardado = nodoRepository.saveAndFlush(nuevo);
        return toNodoGestionDTO(guardado, null, List.of());
    }

    @Override
    @Transactional
    public NodoGestionDTO actualizarNodo(Long idNodo, NodoRequestDTO request) {
        Nodo existente = nodoRepository.findWithLocalidadByIdNodo(idNodo)
                .orElseThrow(() -> new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo));

        Localidad localidad = localidadRepository.findById(request.getIdLocalidad())
                .orElseThrow(() -> new ResourceNotFoundException("Localidad no encontrada con id: " + request.getIdLocalidad()));

        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre del nodo es obligatorio");
        if (nodoRepository.existsByNombreIgnoreCaseAndIdNodoNot(nombre, idNodo)) {
            throw new BadRequestException("Ya existe otro nodo con el nombre: " + nombre);
        }

        existente.setLocalidad(localidad);
        existente.setNombre(nombre);
        existente.setDescripcion(normalizarTextoOpcional(request.getDescripcion()));
        if (request.getActivo() != null) {
            existente.setActivo(request.getActivo());
        }

        Nodo guardado = nodoRepository.saveAndFlush(existente);
        return construirNodoDetalle(guardado);
    }

    @Override
    @Transactional
    public NodoGestionDTO cambiarEstadoNodo(Long idNodo, CambiarEstadoDTO request) {
        Nodo existente = nodoRepository.findWithLocalidadByIdNodo(idNodo)
                .orElseThrow(() -> new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo));

        existente.setActivo(Boolean.TRUE.equals(request.getActivo()));
        Nodo guardado = nodoRepository.saveAndFlush(existente);
        return construirNodoDetalle(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoordinadorResumenDTO> listarCoordinadores() {
        return usuarioRepository.findCoordinadoresWithNodo()
                .stream()
                .map(this::toCoordinadorResumenDTO)
                .toList();
    }

    @Override
    @Transactional
    public NodoGestionDTO asignarCoordinadoresANodo(Long idNodo, NodoCoordinadoresRequestDTO request) {
        Nodo nodo = nodoRepository.findWithLocalidadByIdNodo(idNodo)
                .orElseThrow(() -> new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo));

        Set<Long> idsSolicitados = request.getIdsCoordinadores().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Usuario> todosCoordinadores = usuarioRepository.findCoordinadoresWithNodo();
        Map<Long, Usuario> coordinadoresPorId = todosCoordinadores.stream()
                .collect(Collectors.toMap(Usuario::getIdUsuario, u -> u));

        if (!idsSolicitados.isEmpty()) {
            List<Long> faltantes = idsSolicitados.stream()
                    .filter(id -> !coordinadoresPorId.containsKey(id))
                    .toList();
            if (!faltantes.isEmpty()) {
                List<Usuario> noCoordinadores = usuarioRepository.findByIdUsuarioInWithRol(faltantes);
                if (!noCoordinadores.isEmpty()) {
                    throw new BadRequestException("Solo se pueden asignar usuarios con rol Coordinador (DIRECTIVO)");
                }
                throw new ResourceNotFoundException("Coordinador no encontrado con id: " + faltantes.get(0));
            }
        }

        List<Usuario> porActualizar = new ArrayList<>();
        for (Usuario coord : todosCoordinadores) {
            boolean debeEstarEnNodo = idsSolicitados.contains(coord.getIdUsuario());
            boolean actualmenteEnNodo = coord.getNodo() != null && Objects.equals(coord.getNodo().getIdNodo(), idNodo);

            if (debeEstarEnNodo && !actualmenteEnNodo) {
                coord.setNodo(nodo);
                porActualizar.add(coord);
            } else if (!debeEstarEnNodo && actualmenteEnNodo) {
                coord.setNodo(null);
                porActualizar.add(coord);
            }
        }

        if (!porActualizar.isEmpty()) {
            usuarioRepository.saveAllAndFlush(porActualizar);
        }

        return construirNodoDetalle(nodo);
    }

    // ===== ADMIN: Salones de cualquier nodo =====

    @Override
    @Transactional(readOnly = true)
    public List<SalonDTO> listarSalonesDeNodo(Long idNodo) {
        validarNodoExiste(idNodo);
        return salonRepository.findByNodoIdNodoOrderByNombreAsc(idNodo)
                .stream()
                .map(this::toSalonDTO)
                .toList();
    }

    @Override
    @Transactional
    public SalonDTO crearSalonEnNodo(Long idNodo, SalonRequestDTO request) {
        Nodo nodo = nodoRepository.findWithLocalidadByIdNodo(idNodo)
                .orElseThrow(() -> new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo));
        return guardarNuevoSalon(nodo, request);
    }

    @Override
    @Transactional
    public SalonDTO actualizarSalonDeNodo(Long idNodo, Long idSalon, SalonRequestDTO request) {
        validarNodoExiste(idNodo);
        Salon salon = salonRepository.findWithNodoByIdSalon(idSalon)
                .orElseThrow(() -> new ResourceNotFoundException("Salon no encontrado con id: " + idSalon));
        if (!Objects.equals(salon.getNodo().getIdNodo(), idNodo)) {
            throw new BadRequestException("El salon no pertenece al nodo especificado");
        }
        return actualizarSalonInterno(salon, request);
    }

    @Override
    @Transactional
    public SalonDTO cambiarEstadoSalonDeNodo(Long idNodo, Long idSalon, CambiarEstadoDTO request) {
        validarNodoExiste(idNodo);
        Salon salon = salonRepository.findWithNodoByIdSalon(idSalon)
                .orElseThrow(() -> new ResourceNotFoundException("Salon no encontrado con id: " + idSalon));
        if (!Objects.equals(salon.getNodo().getIdNodo(), idNodo)) {
            throw new BadRequestException("El salon no pertenece al nodo especificado");
        }
        salon.setActivo(Boolean.TRUE.equals(request.getActivo()));
        return toSalonDTO(salonRepository.saveAndFlush(salon));
    }

    // ===== COORDINADOR (DIRECTIVO): Salones unicamente de su nodo =====

    @Override
    @Transactional(readOnly = true)
    public MiNodoSalonesDTO obtenerMiNodoConSalones(Long idUsuarioCoordinador) {
        Nodo miNodo = resolverNodoDeCoordinador(idUsuarioCoordinador);
        List<SalonDTO> salones = salonRepository.findByNodoIdNodoOrderByNombreAsc(miNodo.getIdNodo())
                .stream()
                .map(this::toSalonDTO)
                .toList();

        return MiNodoSalonesDTO.builder()
                .nodo(construirNodoDetalle(miNodo))
                .salones(salones)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalonDTO> listarSalonesMiNodo(Long idUsuarioCoordinador) {
        Nodo miNodo = resolverNodoDeCoordinador(idUsuarioCoordinador);
        return salonRepository.findByNodoIdNodoOrderByNombreAsc(miNodo.getIdNodo())
                .stream()
                .map(this::toSalonDTO)
                .toList();
    }

    @Override
    @Transactional
    public SalonDTO crearSalonEnMiNodo(Long idUsuarioCoordinador, SalonRequestDTO request) {
        Nodo miNodo = resolverNodoDeCoordinador(idUsuarioCoordinador);
        return guardarNuevoSalon(miNodo, request);
    }

    @Override
    @Transactional
    public SalonDTO actualizarSalonEnMiNodo(Long idUsuarioCoordinador, Long idSalon, SalonRequestDTO request) {
        Nodo miNodo = resolverNodoDeCoordinador(idUsuarioCoordinador);
        Salon salon = salonRepository.findWithNodoByIdSalon(idSalon)
                .orElseThrow(() -> new ResourceNotFoundException("Salon no encontrado con id: " + idSalon));

        if (!Objects.equals(salon.getNodo().getIdNodo(), miNodo.getIdNodo())) {
            throw new AccessDeniedException("Solo puedes gestionar los salones pertenecientes a tu nodo asignado");
        }
        return actualizarSalonInterno(salon, request);
    }

    @Override
    @Transactional
    public SalonDTO cambiarEstadoSalonEnMiNodo(Long idUsuarioCoordinador, Long idSalon, CambiarEstadoDTO request) {
        Nodo miNodo = resolverNodoDeCoordinador(idUsuarioCoordinador);
        Salon salon = salonRepository.findWithNodoByIdSalon(idSalon)
                .orElseThrow(() -> new ResourceNotFoundException("Salon no encontrado con id: " + idSalon));

        if (!Objects.equals(salon.getNodo().getIdNodo(), miNodo.getIdNodo())) {
            throw new AccessDeniedException("Solo puedes gestionar los salones pertenecientes a tu nodo asignado");
        }
        salon.setActivo(Boolean.TRUE.equals(request.getActivo()));
        return toSalonDTO(salonRepository.saveAndFlush(salon));
    }

    // ===== Helpers privados =====

    private void validarNodoExiste(Long idNodo) {
        if (!nodoRepository.existsById(idNodo)) {
            throw new ResourceNotFoundException("Nodo no encontrado con id: " + idNodo);
        }
    }

    private Nodo resolverNodoDeCoordinador(Long idUsuarioCoordinador) {
        Usuario usuario = usuarioRepository.findByIdWithRolAndNodo(idUsuarioCoordinador)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + idUsuarioCoordinador));

        if (usuario.getRol() == null || !ROL_DIRECTIVO.equalsIgnoreCase(usuario.getRol().getNombre())) {
            throw new AccessDeniedException("Solo un Coordinador (DIRECTIVO) puede gestionar los salones de su nodo");
        }
        if (usuario.getNodo() == null) {
            throw new AccessDeniedException("Tu cuenta de coordinador aún no tiene un nodo operativo asignado");
        }
        return usuario.getNodo();
    }

    private SalonDTO guardarNuevoSalon(Nodo nodo, SalonRequestDTO request) {
        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre o codigo del salon es obligatorio");
        if (salonRepository.existsByNodoIdNodoAndNombreIgnoreCase(nodo.getIdNodo(), nombre)) {
            throw new BadRequestException("Ya existe un salon llamado \"" + nombre + "\" en este nodo");
        }

        Salon nuevo = Salon.builder()
                .nodo(nodo)
                .nombre(nombre)
                .capacidad(request.getCapacidad())
                .activo(request.getActivo() == null || Boolean.TRUE.equals(request.getActivo()))
                .build();

        return toSalonDTO(salonRepository.saveAndFlush(nuevo));
    }

    private SalonDTO actualizarSalonInterno(Salon salon, SalonRequestDTO request) {
        String nombre = normalizarNombreObligatorio(request.getNombre(), "El nombre o codigo del salon es obligatorio");
        if (salonRepository.existsByNodoIdNodoAndNombreIgnoreCaseAndIdSalonNot(
                salon.getNodo().getIdNodo(), nombre, salon.getIdSalon())) {
            throw new BadRequestException("Ya existe otro salon llamado \"" + nombre + "\" en este nodo");
        }

        salon.setNombre(nombre);
        salon.setCapacidad(request.getCapacidad());
        if (request.getActivo() != null) {
            salon.setActivo(request.getActivo());
        }
        return toSalonDTO(salonRepository.saveAndFlush(salon));
    }

    private NodoGestionDTO construirNodoDetalle(Nodo nodo) {
        SalonConteoProjection conteo = salonRepository.countSalonesPorNodo().stream()
                .filter(c -> Objects.equals(c.getIdNodo(), nodo.getIdNodo()))
                .findFirst()
                .orElse(null);

        List<CoordinadorResumenDTO> coords = usuarioRepository.findCoordinadoresWithNodo().stream()
                .filter(u -> u.getNodo() != null && Objects.equals(u.getNodo().getIdNodo(), nodo.getIdNodo()))
                .map(this::toCoordinadorResumenDTO)
                .toList();

        return toNodoGestionDTO(nodo, conteo, coords);
    }

    private NodoGestionDTO toNodoGestionDTO(
            Nodo nodo,
            SalonConteoProjection conteo,
            List<CoordinadorResumenDTO> coordinadores
    ) {
        return NodoGestionDTO.builder()
                .idNodo(nodo.getIdNodo())
                .idLocalidad(nodo.getLocalidad() != null ? nodo.getLocalidad().getIdLocalidad() : null)
                .nombreLocalidad(nodo.getLocalidad() != null ? nodo.getLocalidad().getNombre() : null)
                .nombre(nodo.getNombre())
                .descripcion(nodo.getDescripcion())
                .activo(Boolean.TRUE.equals(nodo.getActivo()))
                .totalSalones(conteo != null && conteo.getTotalSalones() != null ? conteo.getTotalSalones() : 0L)
                .salonesActivos(conteo != null && conteo.getSalonesActivos() != null ? conteo.getSalonesActivos() : 0L)
                .coordinadores(coordinadores)
                .build();
    }

    private CoordinadorResumenDTO toCoordinadorResumenDTO(Usuario u) {
        return CoordinadorResumenDTO.builder()
                .idUsuario(u.getIdUsuario())
                .nombres(u.getNombres())
                .apellidos(u.getApellidos())
                .correo(u.getCorreo())
                .activo(u.getActivo())
                .idNodoActual(u.getNodo() != null ? u.getNodo().getIdNodo() : null)
                .nombreNodoActual(u.getNodo() != null ? u.getNodo().getNombre() : null)
                .build();
    }

    private SalonDTO toSalonDTO(Salon s) {
        return SalonDTO.builder()
                .idSalon(s.getIdSalon())
                .idNodo(s.getNodo().getIdNodo())
                .nombreNodo(s.getNodo().getNombre())
                .nombre(s.getNombre())
                .capacidad(s.getCapacidad())
                .activo(s.getActivo())
                .fechaCreacion(s.getFechaCreacion())
                .fechaActualizacion(s.getFechaActualizacion())
                .build();
    }

    private String normalizarNombreObligatorio(String valor, String mensajeError) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new BadRequestException(mensajeError);
        }
        return valor.trim();
    }

    private String normalizarTextoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

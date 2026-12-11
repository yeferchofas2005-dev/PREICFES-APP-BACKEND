package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.Localidad;
import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.Rol;
import com.edu.preicfesGratuito.entity.Salon;
import com.edu.preicfesGratuito.entity.Usuario;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NodoSalonServiceImplTest {

    @Mock private LocalidadRepository localidadRepository;
    @Mock private NodoRepository nodoRepository;
    @Mock private SalonRepository salonRepository;
    @Mock private UsuarioRepository usuarioRepository;

    @InjectMocks
    private NodoSalonServiceImpl service;

    private Localidad locKennedy;
    private Nodo nodoKennedy;
    private Nodo nodoSuba;
    private Rol rolDirectivo;
    private Rol rolProfesor;
    private Usuario coordKennedy;

    @BeforeEach
    void setUp() {
        locKennedy = Localidad.builder().idLocalidad(1L).nombre("KENNEDY").build();
        nodoKennedy = Nodo.builder().idNodo(1L).localidad(locKennedy).nombre("Kennedy Central").activo(true).build();
        nodoSuba = Nodo.builder().idNodo(2L).localidad(locKennedy).nombre("Nodo Suba").activo(true).build();
        rolDirectivo = Rol.builder().idRol(2L).nombre("DIRECTIVO").build();
        rolProfesor = Rol.builder().idRol(3L).nombre("PROFESOR").build();
        coordKennedy = Usuario.builder()
                .idUsuario(2L)
                .rol(rolDirectivo)
                .nodo(nodoKennedy)
                .nombres("Carlos")
                .apellidos("Directivo")
                .correo("directivo@preicfes.com")
                .activo(true)
                .build();
    }

    @Test
    void localidadesYNodos_validanUnicidadYCreanCorrectamente() {
        when(localidadRepository.existsByNombreIgnoreCase("CHAPINERO")).thenReturn(false);
        when(localidadRepository.saveAndFlush(any(Localidad.class))).thenAnswer(inv -> {
            Localidad l = inv.getArgument(0);
            l.setIdLocalidad(9L);
            return l;
        });

        LocalidadDTO locCreada = service.crearLocalidad(LocalidadRequestDTO.builder().nombre("Chapinero").build());
        assertThat(locCreada.getNombre()).isEqualTo("CHAPINERO");

        when(localidadRepository.existsByNombreIgnoreCase("KENNEDY")).thenReturn(true);
        assertThatThrownBy(() -> service.crearLocalidad(LocalidadRequestDTO.builder().nombre("KENNEDY").build()))
                .isInstanceOf(BadRequestException.class);

        when(localidadRepository.findById(1L)).thenReturn(Optional.of(locKennedy));
        when(nodoRepository.existsByNombreIgnoreCase("Sede Nueva")).thenReturn(false);
        when(nodoRepository.saveAndFlush(any(Nodo.class))).thenAnswer(inv -> {
            Nodo n = inv.getArgument(0);
            n.setIdNodo(10L);
            return n;
        });

        NodoGestionDTO nodoCreado = service.crearNodo(
                NodoRequestDTO.builder().idLocalidad(1L).nombre("Sede Nueva").descripcion("Prueba").build()
        );
        assertThat(nodoCreado.getIdNodo()).isEqualTo(10L);
        assertThat(nodoCreado.getNombreLocalidad()).isEqualTo("KENNEDY");
    }

    @Test
    void asignarCoordinadoresANodo_asignaSoloDirectivosYRechazaOtrosRoles() {
        Usuario coordLibre = Usuario.builder()
                .idUsuario(5L)
                .rol(rolDirectivo)
                .nodo(null)
                .nombres("Laura")
                .apellidos("Coord")
                .correo("laura@preicfes.com")
                .activo(true)
                .build();

        when(nodoRepository.findWithLocalidadByIdNodo(2L)).thenReturn(Optional.of(nodoSuba));
        when(usuarioRepository.findCoordinadoresWithNodo()).thenReturn(List.of(coordKennedy, coordLibre));
        when(usuarioRepository.saveAllAndFlush(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(salonRepository.countSalonesPorNodo()).thenReturn(List.of());

        NodoGestionDTO res = service.asignarCoordinadoresANodo(
                2L,
                NodoCoordinadoresRequestDTO.builder().idsCoordinadores(List.of(5L)).build()
        );

        assertThat(coordLibre.getNodo()).isEqualTo(nodoSuba);
        assertThat(res.getCoordinadores()).extracting(CoordinadorResumenDTO::getIdUsuario).containsExactly(5L);

        Usuario profesor = Usuario.builder().idUsuario(3L).rol(rolProfesor).build();
        when(usuarioRepository.findByIdUsuarioInWithRol(List.of(3L))).thenReturn(List.of(profesor));

        assertThatThrownBy(() -> service.asignarCoordinadoresANodo(
                2L,
                NodoCoordinadoresRequestDTO.builder().idsCoordinadores(List.of(3L)).build()
        )).isInstanceOf(BadRequestException.class);
    }

    @Test
    void coordinador_gestionaSalonesSoloDeSuNodo_yLanzaAccessDeniedParaOtroNodo() {
        when(usuarioRepository.findByIdWithRolAndNodo(2L)).thenReturn(Optional.of(coordKennedy));
        when(salonRepository.existsByNodoIdNodoAndNombreIgnoreCase(1L, "Aula 101")).thenReturn(false);
        when(salonRepository.saveAndFlush(any(Salon.class))).thenAnswer(inv -> {
            Salon s = inv.getArgument(0);
            s.setIdSalon(50L);
            return s;
        });

        SalonDTO creado = service.crearSalonEnMiNodo(2L, SalonRequestDTO.builder().nombre("Aula 101").capacidad(32).build());
        assertThat(creado.getIdSalon()).isEqualTo(50L);
        assertThat(creado.getIdNodo()).isEqualTo(1L);

        Salon salonDeSuba = Salon.builder().idSalon(99L).nodo(nodoSuba).nombre("Suba 1").capacidad(25).activo(true).build();
        when(salonRepository.findWithNodoByIdSalon(99L)).thenReturn(Optional.of(salonDeSuba));

        assertThatThrownBy(() -> service.actualizarSalonEnMiNodo(
                2L, 99L, SalonRequestDTO.builder().nombre("Intento").capacidad(20).build()
        )).isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(() -> service.cambiarEstadoSalonEnMiNodo(
                2L, 99L, new CambiarEstadoDTO(false)
        )).isInstanceOf(AccessDeniedException.class);
    }
}

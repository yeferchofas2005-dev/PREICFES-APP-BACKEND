package com.edu.preicfesGratuito.service.impl;

import com.edu.preicfesGratuito.dto.*;
import com.edu.preicfesGratuito.entity.*;
import com.edu.preicfesGratuito.enums.DiaClaseFinSemana;
import com.edu.preicfesGratuito.enums.RolNombre;
import com.edu.preicfesGratuito.enums.TipoAsignacionSalon;
import com.edu.preicfesGratuito.exception.BadRequestException;
import com.edu.preicfesGratuito.exception.ResourceNotFoundException;
import com.edu.preicfesGratuito.repository.*;
import com.edu.preicfesGratuito.service.AsignacionSalonService;
import com.edu.preicfesGratuito.service.ParametroGeneralService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementacion de la gestion de grupos, vinculacion de estudiantes y asignaciones
 * fijas o por fin de semana con aislamiento por nodo y periodo activo.
 */
@Service
@RequiredArgsConstructor
public class AsignacionSalonServiceImpl implements AsignacionSalonService {

    private final UsuarioRepository usuarioRepository;
    private final PeriodoAcademicoRepository periodoAcademicoRepository;
    private final SalonRepository salonRepository;
    private final GrupoRepository grupoRepository;
    private final GrupoEstudianteRepository grupoEstudianteRepository;
    private final AsignacionSalonRepository asignacionSalonRepository;
    private final ParametroGeneralService parametroGeneralService;

    @Override
    @Transactional(readOnly = true)
    public AsignacionCatalogosDTO obtenerCatalogos(Long idCoordinador) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        List<SalonDTO> salones = salonRepository.findByNodoIdNodoOrderByNombreAsc(nodo.getIdNodo()).stream()
                .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                .map(s -> SalonDTO.builder()
                        .idSalon(s.getIdSalon())
                        .idNodo(nodo.getIdNodo())
                        .nombreNodo(nodo.getNombre())
                        .nombre(s.getNombre())
                        .capacidad(s.getCapacidad())
                        .activo(s.getActivo())
                        .fechaCreacion(s.getFechaCreacion())
                        .fechaActualizacion(s.getFechaActualizacion())
                        .build())
                .toList();

        List<ProfesorResumenDTO> profesores = usuarioRepository
                .findActivosByNodoAndRol(nodo.getIdNodo(), RolNombre.PROFESOR.name())
                .stream()
                .map(p -> ProfesorResumenDTO.builder()
                        .idUsuario(p.getIdUsuario())
                        .nombres(p.getNombres())
                        .apellidos(p.getApellidos())
                        .documento(p.getDocumento())
                        .correo(p.getCorreo())
                        .build())
                .toList();

        boolean permitirCodocencia = parametroGeneralService.obtenerValorBooleano(
                ParametroGeneralServiceImpl.CLAVE_PERMITIR_CODOCENCIA_SALON,
                false
        );

        return AsignacionCatalogosDTO.builder()
                .idNodo(nodo.getIdNodo())
                .nombreNodo(nodo.getNombre())
                .idPeriodoActivo(periodo.getIdPeriodo())
                .nombrePeriodoActivo(periodo.getNombre())
                .fechaInicioPeriodo(periodo.getFechaInicio())
                .fechaFinPeriodo(periodo.getFechaFin())
                .permitirCodocenciaSalon(permitirCodocencia)
                .salones(salones)
                .profesores(profesores)
                .build();
    }

    // ===== Grupos y Estudiantes del Nodo =====

    @Override
    @Transactional(readOnly = true)
    public List<GrupoAsignacionDTO> listarGruposPeriodoActivo(Long idCoordinador) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        List<Grupo> grupos = grupoRepository.findWithDetallesByNodoAndPeriodo(nodo.getIdNodo(), periodo.getIdPeriodo());
        return mapearGruposDTO(grupos);
    }

    @Override
    @Transactional
    public GrupoAsignacionDTO crearGrupo(Long idCoordinador, GrupoRequestDTO request) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        String nombreNormalizado = normalizarNombre(request.getNombre(), "El nombre del grupo es obligatorio");

        if (grupoRepository.existsByNodoIdNodoAndPeriodoIdPeriodoAndNombreIgnoreCase(
                nodo.getIdNodo(), periodo.getIdPeriodo(), nombreNormalizado)) {
            throw new BadRequestException("Ya existe un grupo llamado '" + nombreNormalizado + "' en este nodo y periodo");
        }

        Usuario profesorBase = validarProfesorDelNodo(request.getIdProfesorBase(), nodo.getIdNodo());

        Grupo guardado = grupoRepository.save(Grupo.builder()
                .nodo(nodo)
                .periodo(periodo)
                .profesor(profesorBase)
                .nombre(nombreNormalizado)
                .activo(request.getActivo() != null ? request.getActivo() : true)
                .build());

        return mapearGrupoDTO(guardado, 0L);
    }

    @Override
    @Transactional
    public GrupoAsignacionDTO actualizarGrupo(Long idCoordinador, Long idGrupo, GrupoRequestDTO request) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        Grupo grupo = obtenerGrupoDelNodoYPeriodo(idGrupo, nodo.getIdNodo(), periodo.getIdPeriodo());

        String nombreNormalizado = normalizarNombre(request.getNombre(), "El nombre del grupo es obligatorio");
        if (grupoRepository.existsByNodoIdNodoAndPeriodoIdPeriodoAndNombreIgnoreCaseAndIdGrupoNot(
                nodo.getIdNodo(), periodo.getIdPeriodo(), nombreNormalizado, idGrupo)) {
            throw new BadRequestException("Ya existe otro grupo llamado '" + nombreNormalizado + "' en este nodo y periodo");
        }

        Usuario profesorBase = validarProfesorDelNodo(request.getIdProfesorBase(), nodo.getIdNodo());

        grupo.setNombre(nombreNormalizado);
        grupo.setProfesor(profesorBase);
        if (request.getActivo() != null) {
            grupo.setActivo(request.getActivo());
        }

        Grupo actualizado = grupoRepository.save(grupo);
        long total = contarEstudiantesDeGrupo(actualizado.getIdGrupo());
        return mapearGrupoDTO(actualizado, total);
    }

    @Override
    @Transactional
    public GrupoAsignacionDTO cambiarEstadoGrupo(Long idCoordinador, Long idGrupo, CambiarEstadoDTO request) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        Grupo grupo = obtenerGrupoDelNodoYPeriodo(idGrupo, nodo.getIdNodo(), periodo.getIdPeriodo());

        grupo.setActivo(Boolean.TRUE.equals(request.getActivo()));
        Grupo actualizado = grupoRepository.save(grupo);
        long total = contarEstudiantesDeGrupo(actualizado.getIdGrupo());
        return mapearGrupoDTO(actualizado, total);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponseDTO<EstudianteGrupoItemDTO> listarEstudiantesNodo(
            Long idCoordinador,
            String busqueda,
            Long idGrupo,
            boolean soloSinGrupo,
            int page,
            int size
    ) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        int paginaSegura = Math.max(0, page);
        int tamanoSeguro = Math.min(Math.max(1, size), 100);
        String pattern = (busqueda != null && !busqueda.isBlank())
                ? "%" + busqueda.trim().toLowerCase() + "%"
                : null;

        Page<EstudianteGrupoProjection> resultado = usuarioRepository.findEstudiantesNodoConGrupo(
                nodo.getIdNodo(),
                periodo.getIdPeriodo(),
                pattern,
                soloSinGrupo ? null : idGrupo,
                soloSinGrupo,
                PageRequest.of(paginaSegura, tamanoSeguro)
        );

        List<EstudianteGrupoItemDTO> contenido = resultado.getContent().stream()
                .map(p -> EstudianteGrupoItemDTO.builder()
                        .idUsuario(p.getIdUsuario())
                        .nombres(p.getNombres())
                        .apellidos(p.getApellidos())
                        .documento(p.getDocumento())
                        .correo(p.getCorreo())
                        .activo(Boolean.TRUE.equals(p.getActivo()))
                        .idGrupo(p.getIdGrupo())
                        .nombreGrupo(p.getNombreGrupo())
                        .build())
                .toList();

        return PaginaResponseDTO.<EstudianteGrupoItemDTO>builder()
                .contenido(contenido)
                .paginaActual(resultado.getNumber())
                .tamanoPagina(resultado.getSize())
                .totalElementos(resultado.getTotalElements())
                .totalPaginas(resultado.getTotalPages())
                .ultima(resultado.isLast())
                .build();
    }

    @Override
    @Transactional
    public GrupoAsignacionDTO vincularEstudiantesAGrupo(
            Long idCoordinador,
            Long idGrupo,
            VincularEstudiantesGrupoDTO request
    ) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        Grupo grupo = obtenerGrupoDelNodoYPeriodo(idGrupo, nodo.getIdNodo(), periodo.getIdPeriodo());

        if (!Boolean.TRUE.equals(grupo.getActivo())) {
            throw new BadRequestException("No puedes vincular estudiantes a un grupo inactivo");
        }

        List<Long> idsLimpios = limpiarIds(request.getIdsEstudiantes());
        List<Usuario> usuarios = usuarioRepository.findByIdUsuarioInWithRol(idsLimpios);
        if (usuarios.size() != idsLimpios.size()) {
            throw new ResourceNotFoundException("Uno o más estudiantes seleccionados no existen");
        }

        for (Usuario u : usuarios) {
            if (u.getNodo() == null || !u.getNodo().getIdNodo().equals(nodo.getIdNodo())) {
                throw new AccessDeniedException("No puedes asignar estudiantes que pertenecen a otro nodo");
            }
            if (!RolNombre.ESTUDIANTE.name().equals(u.getRol().getNombre())) {
                throw new BadRequestException("El usuario " + u.getNombres() + " " + u.getApellidos() + " no tiene rol ESTUDIANTE");
            }
            if (!Boolean.TRUE.equals(u.getActivo())) {
                throw new BadRequestException("El estudiante " + u.getNombres() + " " + u.getApellidos() + " está inactivo");
            }
        }

        Map<Long, GrupoEstudiante> existentes = grupoEstudianteRepository.findByIdEstudianteInWithGrupo(idsLimpios)
                .stream()
                .collect(Collectors.toMap(GrupoEstudiante::getIdEstudiante, ge -> ge));

        LocalDate hoy = LocalDate.now();
        List<GrupoEstudiante> lote = new ArrayList<>(idsLimpios.size());
        for (Long idEstudiante : idsLimpios) {
            GrupoEstudiante ge = existentes.get(idEstudiante);
            if (ge != null) {
                ge.setGrupo(grupo);
                ge.setFechaIngreso(hoy);
                lote.add(ge);
            } else {
                lote.add(GrupoEstudiante.builder()
                        .idEstudiante(idEstudiante)
                        .grupo(grupo)
                        .fechaIngreso(hoy)
                        .build());
            }
        }

        grupoEstudianteRepository.saveAllAndFlush(lote);
        long total = contarEstudiantesDeGrupo(grupo.getIdGrupo());
        return mapearGrupoDTO(grupo, total);
    }

    @Override
    @Transactional
    public GrupoAsignacionDTO removerEstudiantesDeGrupo(
            Long idCoordinador,
            Long idGrupo,
            VincularEstudiantesGrupoDTO request
    ) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        Grupo grupo = obtenerGrupoDelNodoYPeriodo(idGrupo, nodo.getIdNodo(), periodo.getIdPeriodo());

        List<Long> idsLimpios = limpiarIds(request.getIdsEstudiantes());
        grupoEstudianteRepository.deleteByGrupoIdAndEstudianteIds(grupo.getIdGrupo(), idsLimpios);

        long total = contarEstudiantesDeGrupo(grupo.getIdGrupo());
        return mapearGrupoDTO(grupo, total);
    }

    // ===== Asignaciones Fijas y Temporales =====

    @Override
    @Transactional(readOnly = true)
    public List<AsignacionSalonDTO> listarAsignacionesFijas(Long idCoordinador) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        List<AsignacionSalon> lista = asignacionSalonRepository.findByNodoAndPeriodoAndTipo(
                nodo.getIdNodo(),
                periodo.getIdPeriodo(),
                TipoAsignacionSalon.FIJA
        );
        return mapearAsignacionesDTO(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AsignacionSalonDTO> listarAsignacionesTemporales(Long idCoordinador) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        List<AsignacionSalon> lista = asignacionSalonRepository.findByNodoAndPeriodoAndTipo(
                nodo.getIdNodo(),
                periodo.getIdPeriodo(),
                TipoAsignacionSalon.TEMPORAL
        );
        return mapearAsignacionesDTO(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramacionFinSemanaDTO obtenerProgramacionPorFecha(Long idCoordinador, LocalDate fecha) {
        if (fecha == null) {
            throw new BadRequestException("La fecha de consulta es obligatoria");
        }
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        DiaClaseFinSemana diaSemana = DiaClaseFinSemana.fromDayOfWeek(fecha.getDayOfWeek());

        List<AsignacionSalon> candidatas = asignacionSalonRepository.findActivasParaEvaluarFecha(
                nodo.getIdNodo(),
                periodo.getIdPeriodo(),
                fecha,
                diaSemana
        );

        List<AsignacionSalon> resueltas = resolverEfectivasParaFecha(candidatas);
        List<AsignacionSalonDTO> dtos = mapearAsignacionesDTO(resueltas);

        int temporales = (int) dtos.stream().filter(AsignacionSalonDTO::isEsCambioTemporal).count();
        int fijas = dtos.size() - temporales;

        return ProgramacionFinSemanaDTO.builder()
                .fecha(fecha)
                .diaSemana(diaSemana)
                .totalAsignaciones(dtos.size())
                .totalTemporales(temporales)
                .totalFijasAplicadas(fijas)
                .asignaciones(dtos)
                .build();
    }

    @Override
    @Transactional
    public AsignacionSalonDTO crearAsignacion(Long idCoordinador, AsignacionSalonRequestDTO request) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();

        DatosValidadosAsignacion datos = validarYPrepararAsignacion(nodo, periodo, request, null);

        AsignacionSalon guardada = asignacionSalonRepository.save(AsignacionSalon.builder()
                .nodo(nodo)
                .periodo(periodo)
                .grupo(datos.grupo())
                .salon(datos.salon())
                .profesor(datos.profesor())
                .tipoAsignacion(request.getTipoAsignacion())
                .diaSemana(datos.diaSemana())
                .fechaEspecifica(datos.fechaEspecifica())
                .horaInicio(request.getHoraInicio())
                .horaFin(request.getHoraFin())
                .codocenciaAutorizada(datos.codocenciaAutorizada())
                .observaciones(normalizarObservaciones(request.getObservaciones()))
                .activo(true)
                .build());

        long totalEstudiantes = contarEstudiantesDeGrupo(datos.grupo().getIdGrupo());
        return mapearAsignacionDTO(guardada, totalEstudiantes);
    }

    @Override
    @Transactional
    public AsignacionSalonDTO actualizarAsignacion(
            Long idCoordinador,
            Long idAsignacion,
            AsignacionSalonRequestDTO request
    ) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        AsignacionSalon existente = obtenerAsignacionDelNodoYPeriodo(idAsignacion, nodo.getIdNodo(), periodo.getIdPeriodo());

        DatosValidadosAsignacion datos = validarYPrepararAsignacion(nodo, periodo, request, existente.getIdAsignacion());

        existente.setGrupo(datos.grupo());
        existente.setSalon(datos.salon());
        existente.setProfesor(datos.profesor());
        existente.setTipoAsignacion(request.getTipoAsignacion());
        existente.setDiaSemana(datos.diaSemana());
        existente.setFechaEspecifica(datos.fechaEspecifica());
        existente.setHoraInicio(request.getHoraInicio());
        existente.setHoraFin(request.getHoraFin());
        existente.setCodocenciaAutorizada(datos.codocenciaAutorizada());
        existente.setObservaciones(normalizarObservaciones(request.getObservaciones()));

        AsignacionSalon actualizada = asignacionSalonRepository.save(existente);
        long totalEstudiantes = contarEstudiantesDeGrupo(datos.grupo().getIdGrupo());
        return mapearAsignacionDTO(actualizada, totalEstudiantes);
    }

    @Override
    @Transactional
    public AsignacionSalonDTO cambiarEstadoAsignacion(
            Long idCoordinador,
            Long idAsignacion,
            CambiarEstadoDTO request
    ) {
        Nodo nodo = obtenerNodoCoordinador(idCoordinador);
        PeriodoAcademico periodo = obtenerPeriodoActivo();
        AsignacionSalon asignacion = obtenerAsignacionDelNodoYPeriodo(idAsignacion, nodo.getIdNodo(), periodo.getIdPeriodo());

        boolean nuevoEstado = Boolean.TRUE.equals(request.getActivo());
        if (nuevoEstado && !Boolean.TRUE.equals(asignacion.getActivo())) {
            AsignacionSalonRequestDTO validacion = AsignacionSalonRequestDTO.builder()
                    .idGrupo(asignacion.getGrupo().getIdGrupo())
                    .idSalon(asignacion.getSalon().getIdSalon())
                    .idProfesor(asignacion.getProfesor().getIdUsuario())
                    .tipoAsignacion(asignacion.getTipoAsignacion())
                    .diaSemana(asignacion.getDiaSemana())
                    .fechaEspecifica(asignacion.getFechaEspecifica())
                    .horaInicio(asignacion.getHoraInicio())
                    .horaFin(asignacion.getHoraFin())
                    .codocenciaAutorizada(asignacion.getCodocenciaAutorizada())
                    .observaciones(asignacion.getObservaciones())
                    .build();
            validarYPrepararAsignacion(nodo, periodo, validacion, asignacion.getIdAsignacion());
        }

        asignacion.setActivo(nuevoEstado);
        AsignacionSalon actualizada = asignacionSalonRepository.save(asignacion);
        long totalEstudiantes = contarEstudiantesDeGrupo(actualizada.getGrupo().getIdGrupo());
        return mapearAsignacionDTO(actualizada, totalEstudiantes);
    }

    // ===== Helpers privados =====

    private record DatosValidadosAsignacion(
            Grupo grupo,
            Salon salon,
            Usuario profesor,
            DiaClaseFinSemana diaSemana,
            LocalDate fechaEspecifica,
            boolean codocenciaAutorizada
    ) {}

    private DatosValidadosAsignacion validarYPrepararAsignacion(
            Nodo nodo,
            PeriodoAcademico periodo,
            AsignacionSalonRequestDTO request,
            Long idAsignacionExcluida
    ) {
        if (!request.getHoraInicio().isBefore(request.getHoraFin())) {
            throw new BadRequestException("La hora de inicio debe ser anterior a la hora de fin");
        }

        Grupo grupo = obtenerGrupoDelNodoYPeriodo(request.getIdGrupo(), nodo.getIdNodo(), periodo.getIdPeriodo());
        if (!Boolean.TRUE.equals(grupo.getActivo())) {
            throw new BadRequestException("El grupo seleccionado está inactivo");
        }

        Salon salon = salonRepository.findWithNodoByIdSalon(request.getIdSalon())
                .orElseThrow(() -> new ResourceNotFoundException("Salón no encontrado con id: " + request.getIdSalon()));
        if (!salon.getNodo().getIdNodo().equals(nodo.getIdNodo())) {
            throw new AccessDeniedException("No puedes asignar un salón que pertenece a otro nodo");
        }
        if (!Boolean.TRUE.equals(salon.getActivo())) {
            throw new BadRequestException("El salón seleccionado está inactivo");
        }

        Usuario profesor = validarProfesorDelNodo(request.getIdProfesor(), nodo.getIdNodo());

        DiaClaseFinSemana diaSemana;
        LocalDate fechaEspecifica = null;
        if (request.getTipoAsignacion() == TipoAsignacionSalon.FIJA) {
            if (request.getDiaSemana() == null) {
                throw new BadRequestException("Para una asignación fija debes indicar el día (SABADO o DOMINGO)");
            }
            diaSemana = request.getDiaSemana();
        } else {
            if (request.getFechaEspecifica() == null) {
                throw new BadRequestException("Para una asignación temporal debes indicar la fecha específica");
            }
            fechaEspecifica = request.getFechaEspecifica();
            if (fechaEspecifica.isBefore(periodo.getFechaInicio()) || fechaEspecifica.isAfter(periodo.getFechaFin())) {
                throw new BadRequestException(
                        "La fecha específica debe estar dentro del periodo académico activo ("
                                + periodo.getFechaInicio() + " a " + periodo.getFechaFin() + ")"
                );
            }
            diaSemana = DiaClaseFinSemana.fromDayOfWeek(fechaEspecifica.getDayOfWeek());
        }

        boolean permitirCodocencia = parametroGeneralService.obtenerValorBooleano(
                ParametroGeneralServiceImpl.CLAVE_PERMITIR_CODOCENCIA_SALON,
                false
        );
        boolean codocenciaSolicitada = Boolean.TRUE.equals(request.getCodocenciaAutorizada());
        if (codocenciaSolicitada && !permitirCodocencia) {
            throw new BadRequestException(
                    "La co-docencia en salones está deshabilitada por parámetro general (PERMITIR_CODOCENCIA_SALON)"
            );
        }

        List<AsignacionSalon> existentesActivas = obtenerAsignacionesActivasParaValidar(
                nodo.getIdNodo(),
                periodo.getIdPeriodo(),
                request.getTipoAsignacion(),
                diaSemana,
                fechaEspecifica,
                grupo.getIdGrupo(),
                idAsignacionExcluida
        );

        validarSolapamientos(
                existentesActivas,
                grupo.getIdGrupo(),
                salon.getIdSalon(),
                profesor.getIdUsuario(),
                request.getHoraInicio(),
                request.getHoraFin(),
                permitirCodocencia,
                codocenciaSolicitada
        );

        return new DatosValidadosAsignacion(grupo, salon, profesor, diaSemana, fechaEspecifica, codocenciaSolicitada);
    }

    private List<AsignacionSalon> obtenerAsignacionesActivasParaValidar(
            Long idNodo,
            Long idPeriodo,
            TipoAsignacionSalon tipo,
            DiaClaseFinSemana diaSemana,
            LocalDate fechaEspecifica,
            Long idGrupoObjetivo,
            Long idAsignacionExcluida
    ) {
        if (tipo == TipoAsignacionSalon.FIJA) {
            return asignacionSalonRepository.findActivasFijasByNodoAndPeriodoAndDia(idNodo, idPeriodo, diaSemana).stream()
                    .filter(a -> !a.getIdAsignacion().equals(idAsignacionExcluida))
                    .toList();
        }

        List<AsignacionSalon> delDia = asignacionSalonRepository.findActivasParaEvaluarFecha(
                        idNodo, idPeriodo, fechaEspecifica, diaSemana).stream()
                .filter(a -> !a.getIdAsignacion().equals(idAsignacionExcluida))
                .toList();

        // Si el grupo objetivo ya tiene excepcion temporal (la que estamos guardando), su fija de ese dia queda reemplazada.
        Set<Long> gruposConTemporal = delDia.stream()
                .filter(a -> a.getTipoAsignacion() == TipoAsignacionSalon.TEMPORAL)
                .map(a -> a.getGrupo().getIdGrupo())
                .collect(Collectors.toSet());
        gruposConTemporal.add(idGrupoObjetivo);

        return delDia.stream()
                .filter(a -> a.getTipoAsignacion() == TipoAsignacionSalon.TEMPORAL
                        || !gruposConTemporal.contains(a.getGrupo().getIdGrupo()))
                .toList();
    }

    private void validarSolapamientos(
            List<AsignacionSalon> candidatas,
            Long idGrupo,
            Long idSalon,
            Long idProfesor,
            LocalTime horaInicio,
            LocalTime horaFin,
            boolean permitirCodocencia,
            boolean codocenciaSolicitada
    ) {
        for (AsignacionSalon existente : candidatas) {
            boolean seSolapaHorario = horaInicio.isBefore(existente.getHoraFin())
                    && horaFin.isAfter(existente.getHoraInicio());
            if (!seSolapaHorario) {
                continue;
            }

            boolean mismoGrupo = existente.getGrupo().getIdGrupo().equals(idGrupo);
            boolean mismoSalon = existente.getSalon().getIdSalon().equals(idSalon);
            boolean mismoProfesor = existente.getProfesor().getIdUsuario().equals(idProfesor);

            if (mismoGrupo && mismoProfesor) {
                throw new IllegalStateException(
                        "El grupo '" + existente.getGrupo().getNombre()
                                + "' ya tiene asignado a este profesor en esa franja horaria"
                );
            }
            if (mismoGrupo && !mismoSalon) {
                throw new IllegalStateException(
                        "El grupo '" + existente.getGrupo().getNombre()
                                + "' ya está asignado al salón '" + existente.getSalon().getNombre()
                                + "' en esa franja horaria"
                );
            }
            if (!mismoSalon && mismoProfesor) {
                throw new IllegalStateException(
                        "El profesor ya tiene clase asignada en el salón '"
                                + existente.getSalon().getNombre() + "' en esa franja horaria"
                );
            }
            if (mismoSalon && !mismoProfesor) {
                String nombreDocente = existente.getProfesor().getNombres() + " " + existente.getProfesor().getApellidos();
                if (!permitirCodocencia) {
                    throw new IllegalStateException(
                            "El salón '" + existente.getSalon().getNombre() + "' ya está asignado a "
                                    + nombreDocente + " en esa franja horaria (co-docencia deshabilitada)"
                    );
                }
                if (!codocenciaSolicitada) {
                    throw new IllegalStateException(
                            "El salón '" + existente.getSalon().getNombre() + "' ya tiene asignado a "
                                    + nombreDocente + " en esa franja horaria. Marca la autorización explícita de co-docencia si deseas compartir el salón."
                    );
                }
            }
        }
    }

    private List<AsignacionSalon> resolverEfectivasParaFecha(List<AsignacionSalon> candidatas) {
        Set<Long> gruposConTemporal = candidatas.stream()
                .filter(a -> a.getTipoAsignacion() == TipoAsignacionSalon.TEMPORAL)
                .map(a -> a.getGrupo().getIdGrupo())
                .collect(Collectors.toSet());

        return candidatas.stream()
                .filter(a -> a.getTipoAsignacion() == TipoAsignacionSalon.TEMPORAL
                        || !gruposConTemporal.contains(a.getGrupo().getIdGrupo()))
                .toList();
    }

    private Nodo obtenerNodoCoordinador(Long idCoordinador) {
        Usuario coordinador = usuarioRepository.findByIdWithRolAndNodo(idCoordinador)
                .orElseThrow(() -> new ResourceNotFoundException("Coordinador no encontrado con id: " + idCoordinador));
        if (coordinador.getNodo() == null) {
            throw new BadRequestException("El coordinador no tiene un nodo asignado");
        }
        return coordinador.getNodo();
    }

    private PeriodoAcademico obtenerPeriodoActivo() {
        return periodoAcademicoRepository.findFirstByActivoTrue()
                .orElseThrow(() -> new BadRequestException(
                        "No hay un periodo académico activo para gestionar grupos o asignaciones"
                ));
    }

    private Usuario validarProfesorDelNodo(Long idProfesor, Long idNodo) {
        Usuario profesor = usuarioRepository.findByIdWithRolAndNodo(idProfesor)
                .orElseThrow(() -> new ResourceNotFoundException("Profesor no encontrado con id: " + idProfesor));
        if (profesor.getNodo() == null || !profesor.getNodo().getIdNodo().equals(idNodo)) {
            throw new AccessDeniedException("No puedes asignar un profesor que pertenece a otro nodo");
        }
        if (!RolNombre.PROFESOR.name().equals(profesor.getRol().getNombre())) {
            throw new BadRequestException("El usuario seleccionado no tiene el rol PROFESOR");
        }
        if (!Boolean.TRUE.equals(profesor.getActivo())) {
            throw new BadRequestException("El profesor seleccionado se encuentra inactivo");
        }
        return profesor;
    }

    private Grupo obtenerGrupoDelNodoYPeriodo(Long idGrupo, Long idNodo, Long idPeriodo) {
        Grupo grupo = grupoRepository.findWithDetallesByIdGrupo(idGrupo)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con id: " + idGrupo));
        if (!grupo.getNodo().getIdNodo().equals(idNodo)) {
            throw new AccessDeniedException("No puedes gestionar un grupo que pertenece a otro nodo");
        }
        if (!grupo.getPeriodo().getIdPeriodo().equals(idPeriodo)) {
            throw new BadRequestException("El grupo no pertenece al periodo académico activo");
        }
        return grupo;
    }

    private AsignacionSalon obtenerAsignacionDelNodoYPeriodo(Long idAsignacion, Long idNodo, Long idPeriodo) {
        AsignacionSalon asignacion = asignacionSalonRepository.findByIdWithDetalles(idAsignacion)
                .orElseThrow(() -> new ResourceNotFoundException("Asignación no encontrada con id: " + idAsignacion));
        if (!asignacion.getNodo().getIdNodo().equals(idNodo)) {
            throw new AccessDeniedException("No puedes modificar una asignación que pertenece a otro nodo");
        }
        if (!asignacion.getPeriodo().getIdPeriodo().equals(idPeriodo)) {
            throw new BadRequestException("La asignación no pertenece al periodo académico activo");
        }
        return asignacion;
    }

    private List<GrupoAsignacionDTO> mapearGruposDTO(List<Grupo> grupos) {
        if (grupos.isEmpty()) {
            return List.of();
        }
        List<Long> idsGrupo = grupos.stream().map(Grupo::getIdGrupo).toList();
        Map<Long, Long> conteos = obtenerMapaConteos(idsGrupo);
        return grupos.stream()
                .map(g -> mapearGrupoDTO(g, conteos.getOrDefault(g.getIdGrupo(), 0L)))
                .toList();
    }

    private List<AsignacionSalonDTO> mapearAsignacionesDTO(List<AsignacionSalon> asignaciones) {
        if (asignaciones.isEmpty()) {
            return List.of();
        }
        Set<Long> idsGrupo = asignaciones.stream()
                .map(a -> a.getGrupo().getIdGrupo())
                .collect(Collectors.toSet());
        Map<Long, Long> conteos = obtenerMapaConteos(idsGrupo);
        return asignaciones.stream()
                .map(a -> mapearAsignacionDTO(a, conteos.getOrDefault(a.getGrupo().getIdGrupo(), 0L)))
                .toList();
    }

    private Map<Long, Long> obtenerMapaConteos(Collection<Long> idsGrupo) {
        if (idsGrupo == null || idsGrupo.isEmpty()) {
            return Map.of();
        }
        return grupoEstudianteRepository.countEstudiantesPorGrupos(idsGrupo).stream()
                .collect(Collectors.toMap(GrupoConteoProjection::getIdGrupo, GrupoConteoProjection::getTotalEstudiantes));
    }

    private long contarEstudiantesDeGrupo(Long idGrupo) {
        return obtenerMapaConteos(List.of(idGrupo)).getOrDefault(idGrupo, 0L);
    }

    private GrupoAsignacionDTO mapearGrupoDTO(Grupo g, long totalEstudiantes) {
        return GrupoAsignacionDTO.builder()
                .idGrupo(g.getIdGrupo())
                .idNodo(g.getNodo().getIdNodo())
                .idPeriodo(g.getPeriodo().getIdPeriodo())
                .nombrePeriodo(g.getPeriodo().getNombre())
                .idProfesorBase(g.getProfesor().getIdUsuario())
                .nombreProfesorBase(g.getProfesor().getNombres() + " " + g.getProfesor().getApellidos())
                .nombre(g.getNombre())
                .activo(g.getActivo())
                .totalEstudiantes(totalEstudiantes)
                .build();
    }

    private AsignacionSalonDTO mapearAsignacionDTO(AsignacionSalon a, long totalEstudiantesGrupo) {
        Integer capacidad = a.getSalon().getCapacidad();
        boolean superaCapacidad = capacidad != null && totalEstudiantesGrupo > capacidad;
        return AsignacionSalonDTO.builder()
                .idAsignacion(a.getIdAsignacion())
                .idNodo(a.getNodo().getIdNodo())
                .idPeriodo(a.getPeriodo().getIdPeriodo())
                .idGrupo(a.getGrupo().getIdGrupo())
                .nombreGrupo(a.getGrupo().getNombre())
                .totalEstudiantesGrupo(totalEstudiantesGrupo)
                .idSalon(a.getSalon().getIdSalon())
                .nombreSalon(a.getSalon().getNombre())
                .capacidadSalon(capacidad)
                .superaCapacidad(superaCapacidad)
                .idProfesor(a.getProfesor().getIdUsuario())
                .nombreProfesor(a.getProfesor().getNombres() + " " + a.getProfesor().getApellidos())
                .tipoAsignacion(a.getTipoAsignacion())
                .diaSemana(a.getDiaSemana())
                .fechaEspecifica(a.getFechaEspecifica())
                .horaInicio(a.getHoraInicio())
                .horaFin(a.getHoraFin())
                .codocenciaAutorizada(a.getCodocenciaAutorizada())
                .observaciones(a.getObservaciones())
                .activo(a.getActivo())
                .esCambioTemporal(a.getTipoAsignacion() == TipoAsignacionSalon.TEMPORAL)
                .build();
    }

    private List<Long> limpiarIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BadRequestException("Debes seleccionar al menos un estudiante");
        }
        List<Long> unicos = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (unicos.isEmpty()) {
            throw new BadRequestException("Debes seleccionar al menos un estudiante válido");
        }
        return unicos;
    }

    private String normalizarNombre(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new BadRequestException(mensajeError);
        }
        return valor.trim();
    }

    private String normalizarObservaciones(String observaciones) {
        if (observaciones == null || observaciones.isBlank()) {
            return null;
        }
        return observaciones.trim();
    }
}

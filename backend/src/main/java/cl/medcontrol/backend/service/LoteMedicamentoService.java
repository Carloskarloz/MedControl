package cl.medcontrol.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.dto.LoteMedicamentoRequest;
import cl.medcontrol.backend.dto.LoteMedicamentoResponse;
import cl.medcontrol.backend.model.Institucion;
import cl.medcontrol.backend.model.LoteMedicamento;
import cl.medcontrol.backend.model.Medicamento;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.InstitucionRepository;
import cl.medcontrol.backend.repository.LoteMedicamentoRepository;
import cl.medcontrol.backend.repository.MedicamentoRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class LoteMedicamentoService {

    private final LoteMedicamentoRepository loteRepository;
    private final InstitucionRepository institucionRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final UsuarioRepository usuarioRepository;

    public LoteMedicamentoService(
            LoteMedicamentoRepository loteRepository,
            InstitucionRepository institucionRepository,
            MedicamentoRepository medicamentoRepository,
            UsuarioRepository usuarioRepository) {

        this.loteRepository = loteRepository;
        this.institucionRepository = institucionRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Listar los lotes según el rol del usuario.
    @Transactional(readOnly = true)
    public List<LoteMedicamentoResponse> listar(String email) {

        Usuario usuario = obtenerUsuario(email);

        List<LoteMedicamento> lotes;

        if ("ADMIN".equals(usuario.getRol())) {
            lotes = loteRepository.findAll();

        } else if ("FARMACIA".equals(usuario.getRol())) {

            Institucion institucion = obtenerInstitucionFarmacia(usuario);

            lotes = loteRepository.findByInstitucionId(
                    institucion.getId()
            );

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar el inventario"
            );
        }

        return lotes.stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    // Consultar un lote específico.
    @Transactional(readOnly = true)
    public LoteMedicamentoResponse buscarPorId(Long id, String email) {

        Usuario usuario = obtenerUsuario(email);

        LoteMedicamento lote;

        if ("ADMIN".equals(usuario.getRol())) {

            lote = loteRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "No se encontró el lote"
                    ));

        } else if ("FARMACIA".equals(usuario.getRol())) {

            Institucion institucion = obtenerInstitucionFarmacia(usuario);

            lote = loteRepository.findByIdAndInstitucionId(
                    id,
                    institucion.getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontró el lote en tu institución"
            ));

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar este lote"
            );
        }

        return convertirRespuesta(lote);
    }

    // Registrar un nuevo lote.
    public LoteMedicamentoResponse crear(
            LoteMedicamentoRequest datos,
            String email) {

        Usuario usuario = obtenerUsuario(email);

        Institucion institucion;

        if ("ADMIN".equals(usuario.getRol())) {

            if (datos.getInstitucionId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Debes indicar la institución"
                );
            }

            institucion = institucionRepository
                    .findById(datos.getInstitucionId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "No se encontró la institución"
                    ));

            if (!institucion.isActivo()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La institución está inactiva"
                );
            }

        } else if ("FARMACIA".equals(usuario.getRol())) {

            institucion = obtenerInstitucionFarmacia(usuario);

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para registrar lotes"
            );
        }

        Medicamento medicamento = obtenerMedicamento(
                datos.getMedicamentoId()
        );

        validarDatos(datos);

        LoteMedicamento lote = new LoteMedicamento(
                institucion,
                medicamento,
                datos.getCodigoLote().trim(),
                datos.getCantidadDisponible(),
                datos.getFechaIngreso(),
                datos.getFechaVencimiento(),
                normalizarEstado(datos.getEstado())
        );

        return convertirRespuesta(loteRepository.save(lote));
    }

    // Actualizar un lote sin permitir cambiar su institución.
    public LoteMedicamentoResponse actualizar(
            Long id,
            LoteMedicamentoRequest datos,
            String email) {

        Usuario usuario = obtenerUsuario(email);

        LoteMedicamento lote = obtenerLoteAutorizado(id, usuario);

        if (datos.getInstitucionId() != null
                && !datos.getInstitucionId().equals(
                        lote.getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede cambiar la institución del lote"
            );
        }

        validarDatos(datos);

        Medicamento medicamento = obtenerMedicamento(
                datos.getMedicamentoId()
        );

        lote.setMedicamento(medicamento);
        lote.setCodigoLote(datos.getCodigoLote().trim());
        lote.setCantidadDisponible(datos.getCantidadDisponible());
        lote.setFechaIngreso(datos.getFechaIngreso());
        lote.setFechaVencimiento(datos.getFechaVencimiento());
        lote.setEstado(normalizarEstado(datos.getEstado()));

        return convertirRespuesta(loteRepository.save(lote));
    }

    // Eliminar un lote.
    public void eliminar(Long id, String email) {

        Usuario usuario = obtenerUsuario(email);

        LoteMedicamento lote = obtenerLoteAutorizado(id, usuario);

        loteRepository.delete(lote);
    }

    private Usuario obtenerUsuario(String email) {

        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "No se encontró el usuario autenticado"
                ));
    }

    private Institucion obtenerInstitucionFarmacia(Usuario usuario) {

        if (usuario.getInstitucion() == null
                || usuario.getInstitucion().getId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La cuenta de farmacia no tiene una institución asociada"
            );
        }

        Institucion institucion = institucionRepository
                .findById(usuario.getInstitucion().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No se encontró la institución de la farmacia"
                ));

        if (!institucion.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La institución de la farmacia está inactiva"
            );
        }

        return institucion;
    }

    private Medicamento obtenerMedicamento(Long id) {

        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar un medicamento"
            );
        }

        Medicamento medicamento = medicamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el medicamento"
                ));

        if (!"ACTIVO".equalsIgnoreCase(medicamento.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden registrar lotes de un medicamento inactivo"
            );
        }

        return medicamento;
    }

    private LoteMedicamento obtenerLoteAutorizado(
            Long id,
            Usuario usuario) {

        if ("ADMIN".equals(usuario.getRol())) {

            return loteRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "No se encontró el lote"
                    ));
        }

        if ("FARMACIA".equals(usuario.getRol())) {

            Institucion institucion = obtenerInstitucionFarmacia(usuario);

            return loteRepository.findByIdAndInstitucionId(
                    id,
                    institucion.getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontró el lote en tu institución"
            ));
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No tienes permisos para modificar este lote"
        );
    }

    private void validarDatos(LoteMedicamentoRequest datos) {

        if (datos.getMedicamentoId() == null
                || datos.getCodigoLote() == null
                || datos.getCodigoLote().isBlank()
                || datos.getCantidadDisponible() == null
                || datos.getCantidadDisponible() < 0
                || datos.getFechaIngreso() == null
                || datos.getFechaVencimiento() == null
                || datos.getEstado() == null
                || datos.getEstado().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del lote están incompletos o son inválidos"
            );
        }

        if (datos.getFechaVencimiento().isBefore(
                datos.getFechaIngreso())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El vencimiento no puede ser anterior al ingreso"
            );
        }
    }

    private String normalizarEstado(String estado) {

        String estadoNormalizado = estado.trim().toUpperCase();

        List<String> estadosPermitidos = List.of(
                "DISPONIBLE",
                "AGOTADO",
                "VENCIDO",
                "INACTIVO"
        );

        if (!estadosPermitidos.contains(estadoNormalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El estado debe ser DISPONIBLE, AGOTADO, VENCIDO o INACTIVO"
            );
        }

        return estadoNormalizado;
    }

    private LoteMedicamentoResponse convertirRespuesta(
            LoteMedicamento lote) {

        return new LoteMedicamentoResponse(
                lote.getId(),
                lote.getInstitucion().getId(),
                lote.getInstitucion().getNombre(),
                lote.getMedicamento().getId(),
                lote.getMedicamento().getNombre(),
                lote.getCodigoLote(),
                lote.getCantidadDisponible(),
                lote.getFechaIngreso(),
                lote.getFechaVencimiento(),
                lote.getEstado()
        );
    }
}

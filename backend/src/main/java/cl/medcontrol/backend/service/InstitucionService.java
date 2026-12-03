package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.dto.InstitucionRequest;
import cl.medcontrol.backend.model.Institucion;
import cl.medcontrol.backend.repository.InstitucionRepository;

@Service
@Transactional
public class InstitucionService {

    private static final String TIPO_FARMACIA = "FARMACIA";

    private final InstitucionRepository institucionRepository;

    public InstitucionService(
            InstitucionRepository institucionRepository) {
        this.institucionRepository = institucionRepository;
    }

    @Transactional(readOnly = true)
    public List<Institucion> listarTodas() {
        return institucionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Institucion> listarActivas() {
        return institucionRepository.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public Optional<Institucion> buscarPorId(Long id) {
        return institucionRepository.findById(id);
    }

    public Institucion crear(InstitucionRequest datos) {

        validarDatos(datos);
        validarRut(datos.getRut(), null);

        Institucion institucion = new Institucion(
                datos.getNombre().trim(),
                TIPO_FARMACIA,
                limpiar(datos.getDireccion()),
                limpiar(datos.getTelefono()),
                limpiar(datos.getEmail()),
                true
        );

        institucion.setRut(limpiar(datos.getRut()));

        return institucionRepository.save(institucion);
    }

    public Optional<Institucion> actualizar(
            Long id,
            InstitucionRequest datos) {

        validarDatos(datos);

        return institucionRepository.findById(id).map(institucion -> {

            validarRut(datos.getRut(), id);

            institucion.setNombre(datos.getNombre().trim());
            institucion.setRut(limpiar(datos.getRut()));
            institucion.setDireccion(limpiar(datos.getDireccion()));
            institucion.setTelefono(limpiar(datos.getTelefono()));
            institucion.setEmail(limpiar(datos.getEmail()));

            return institucionRepository.save(institucion);
        });
    }

    public Optional<Institucion> cambiarEstado(
            Long id,
            boolean activo) {

        return institucionRepository.findById(id).map(institucion -> {
            institucion.setActivo(activo);
            return institucionRepository.save(institucion);
        });
    }

    private void validarDatos(InstitucionRequest datos) {

        if (datos == null
                || datos.getNombre() == null
                || datos.getNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la farmacia es obligatorio"
            );
        }
    }

    private void validarRut(String rut, Long idActual) {

        String rutLimpio = limpiar(rut);

        if (rutLimpio == null) {
            return;
        }

        boolean duplicado = institucionRepository.existsByRut(rutLimpio);

        if (duplicado) {
            boolean perteneceActual = idActual != null
                    && institucionRepository.findById(idActual)
                            .map(i -> rutLimpio.equals(i.getRut()))
                            .orElse(false);

            if (!perteneceActual) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya existe una institución con ese RUT"
                );
            }
        }
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank()
                ? null
                : valor.trim();
    }
}

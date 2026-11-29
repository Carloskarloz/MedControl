
package cl.medcontrol.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.Medicamento;
import cl.medcontrol.backend.model.Paciente;
import cl.medcontrol.backend.model.Tratamiento;
import cl.medcontrol.backend.model.TratamientoMedicamento;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.MedicamentoRepository;
import cl.medcontrol.backend.repository.PacienteRepository;
import cl.medcontrol.backend.repository.TratamientoMedicamentoRepository;
import cl.medcontrol.backend.repository.TratamientoRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class TratamientoMedicamentoService {

    private final TratamientoMedicamentoRepository tratamientoMedicamentoRepository;
    private final TratamientoRepository tratamientoRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;

    public TratamientoMedicamentoService(
            TratamientoMedicamentoRepository tratamientoMedicamentoRepository,
            TratamientoRepository tratamientoRepository,
            MedicamentoRepository medicamentoRepository,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository) {

        this.tratamientoMedicamentoRepository = tratamientoMedicamentoRepository;
        this.tratamientoRepository = tratamientoRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<TratamientoMedicamento> listarPorTratamiento(
            String email,
            Long tratamientoId) {

        obtenerTratamientoPropio(email, tratamientoId);

        return tratamientoMedicamentoRepository
                .findByTratamientoId(tratamientoId);
    }

    public TratamientoMedicamento agregar(
            String email,
            Long tratamientoId,
            TratamientoMedicamento datos) {

        Tratamiento tratamiento = obtenerTratamientoPropio(
                email,
                tratamientoId
        );

        validarDatos(datos);

        Medicamento medicamento = medicamentoRepository
                .findById(datos.getMedicamento().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el medicamento"
                ));

        validarMedicamento(medicamento);

        boolean existe = tratamientoMedicamentoRepository
                .existsByTratamientoIdAndMedicamentoId(
                        tratamientoId,
                        medicamento.getId()
                );

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El medicamento ya está asociado a este tratamiento"
            );
        }

        TratamientoMedicamento asociacion = new TratamientoMedicamento(
                tratamiento,
                medicamento,
                datos.getDosis(),
                datos.getUnidadDosis().trim(),
                datos.getFrecuencia().trim(),
                datos.getInstrucciones()
        );

        return tratamientoMedicamentoRepository.save(asociacion);
    }

    public Optional<TratamientoMedicamento> actualizar(
            String email,
            Long asociacionId,
            TratamientoMedicamento datos) {

        validarDatos(datos);

        TratamientoMedicamento asociacion = tratamientoMedicamentoRepository
                .findById(asociacionId)
                .orElse(null);

        if (asociacion == null) {
            return Optional.empty();
        }

        obtenerTratamientoPropio(
                email,
                asociacion.getTratamiento().getId()
        );

        asociacion.setDosis(datos.getDosis());
        asociacion.setUnidadDosis(datos.getUnidadDosis().trim());
        asociacion.setFrecuencia(datos.getFrecuencia().trim());
        asociacion.setInstrucciones(datos.getInstrucciones());

        return Optional.of(
                tratamientoMedicamentoRepository.save(asociacion)
        );
    }

    public boolean eliminar(String email, Long asociacionId) {

        TratamientoMedicamento asociacion = tratamientoMedicamentoRepository
                .findById(asociacionId)
                .orElse(null);

        if (asociacion == null) {
            return false;
        }

        obtenerTratamientoPropio(
                email,
                asociacion.getTratamiento().getId()
        );

        tratamientoMedicamentoRepository.delete(asociacion);

        return true;
    }

    private Tratamiento obtenerTratamientoPropio(
            String email,
            Long tratamientoId) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el usuario autenticado"
                ));

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta operación está disponible solamente para pacientes"
            );
        }

        Paciente paciente = pacienteRepository
                .findByUsuarioId(usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El usuario no tiene una ficha de paciente"
                ));

        Tratamiento tratamiento = tratamientoRepository
                .findById(tratamientoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el tratamiento"
                ));

        if (!tratamiento.getPaciente().getId().equals(paciente.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes acceder a un tratamiento de otro paciente"
            );
        }

        return tratamiento;
    }

    private void validarMedicamento(Medicamento medicamento) {

        if (!"ACTIVO".equals(medicamento.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden asociar medicamentos inactivos"
            );
        }

        if (medicamento.getFechaVencimiento().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden asociar medicamentos vencidos"
            );
        }
    }

    private void validarDatos(TratamientoMedicamento datos) {

        if (datos == null
                || datos.getMedicamento() == null
                || datos.getMedicamento().getId() == null
                || datos.getDosis() == null
                || datos.getDosis().compareTo(BigDecimal.ZERO) <= 0
                || datos.getUnidadDosis() == null
                || datos.getUnidadDosis().isBlank()
                || datos.getUnidadDosis().length() > 30
                || datos.getFrecuencia() == null
                || datos.getFrecuencia().isBlank()
                || datos.getFrecuencia().length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar un medicamento, una dosis válida, su unidad y frecuencia"
            );
        }
    }
}

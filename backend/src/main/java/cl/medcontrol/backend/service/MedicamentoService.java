package cl.medcontrol.backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import cl.medcontrol.backend.dto.MedicamentoDisponibleResponse;
import cl.medcontrol.backend.model.Medicamento;
import cl.medcontrol.backend.repository.MedicamentoRepository;

@Service
public class MedicamentoService {

    private static final int UMBRAL_STOCK_BAJO = 10;
    private static final int DIAS_PROXIMO_VENCIMIENTO = 30;

    private final MedicamentoRepository medicamentoRepository;

    public MedicamentoService(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    // Listar todos los medicamentos
    public List<Medicamento> listarTodos() {
        return medicamentoRepository.findAll();
    }

    // Buscar medicamento por ID
    public Optional<Medicamento> buscarPorId(Long id) {
        return medicamentoRepository.findById(id);
    }

    // Guardar un medicamento
    public Medicamento guardar(Medicamento medicamento) {
        return medicamentoRepository.save(medicamento);
    }

    // Actualizar un medicamento
    public Optional<Medicamento> actualizar(
            Long id,
            Medicamento medicamentoActualizado) {

        return medicamentoRepository.findById(id).map(medicamento -> {

            medicamento.setNombre(medicamentoActualizado.getNombre());
            medicamento.setPrincipioActivo(
                    medicamentoActualizado.getPrincipioActivo());
            medicamento.setPresentacion(
                    medicamentoActualizado.getPresentacion());
            medicamento.setConcentracion(
                    medicamentoActualizado.getConcentracion());
            medicamento.setStock(medicamentoActualizado.getStock());
            medicamento.setFechaVencimiento(
                    medicamentoActualizado.getFechaVencimiento());
            medicamento.setEstado(medicamentoActualizado.getEstado());

            return medicamentoRepository.save(medicamento);
        });
    }

    // Eliminar un medicamento
    public boolean eliminar(Long id) {

        if (!medicamentoRepository.existsById(id)) {
            return false;
        }

        medicamentoRepository.deleteById(id);
        return true;
    }

    // Listar medicamentos con stock bajo: 10 unidades o menos
    public List<Medicamento> listarStockBajo() {
        return medicamentoRepository.findByStockLessThanEqual(
                UMBRAL_STOCK_BAJO);
    }

    // Listar medicamentos que vencen dentro de los próximos 30 días
    public List<Medicamento> listarProximosAVencer() {
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(DIAS_PROXIMO_VENCIMIENTO);

        return medicamentoRepository.findByFechaVencimientoBetween(
                hoy, limite);
    }

    // Listar medicamentos cuya fecha de vencimiento ya pasó
    public List<Medicamento> listarVencidos() {
        return medicamentoRepository.findByFechaVencimientoBefore(
                LocalDate.now());
    }

    // Listar medicamentos activos y no vencidos para pacientes
    public List<MedicamentoDisponibleResponse> listarDisponiblesParaPaciente() {

        LocalDate hoy = LocalDate.now();

        return medicamentoRepository.findDisponiblesParaPaciente(hoy)
                .stream()
                .map(medicamento -> new MedicamentoDisponibleResponse(
                        medicamento.getId(),
                        medicamento.getNombre(),
                        medicamento.getPrincipioActivo(),
                        medicamento.getPresentacion(),
                        medicamento.getConcentracion()))
                .toList();
    }
}

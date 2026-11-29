package cl.medcontrol.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.Medicamento;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {

    // Buscar medicamentos con stock igual o inferior al indicado
    List<Medicamento> findByStockLessThanEqual(Integer stock);

    // Buscar medicamentos dentro de un rango de fechas de vencimiento
    List<Medicamento> findByFechaVencimientoBetween(
            LocalDate fechaInicio,
            LocalDate fechaFin);

    // Buscar medicamentos cuya fecha de vencimiento ya pasó
    List<Medicamento> findByFechaVencimientoBefore(LocalDate fecha);

}
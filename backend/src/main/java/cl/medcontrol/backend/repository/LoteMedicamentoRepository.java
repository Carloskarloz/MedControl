package cl.medcontrol.backend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.LoteMedicamento;

public interface LoteMedicamentoRepository
        extends JpaRepository<LoteMedicamento, Long> {

    // Listar todos los lotes de una institucion.
    List<LoteMedicamento> findByInstitucionId(Long institucionId);

    // Buscar un lote por ID y verificar su institucion.
    Optional<LoteMedicamento> findByIdAndInstitucionId(
            Long id,
            Long institucionId
    );

    // Buscar lotes de un medicamento especifico.
    List<LoteMedicamento> findByMedicamentoId(Long medicamentoId);

    // Buscar lotes por estado.
    List<LoteMedicamento> findByEstado(String estado);

    // Buscar lotes vencidos de una institucion.
    List<LoteMedicamento>
            findByInstitucionIdAndFechaVencimientoBefore(
                    Long institucionId,
                    LocalDate fecha
            );

    // Buscar lotes proximos a vencer de una institucion.
    List<LoteMedicamento>
            findByInstitucionIdAndFechaVencimientoBetween(
                    Long institucionId,
                    LocalDate fechaInicio,
                    LocalDate fechaFin
            );

    // Buscar lotes con stock bajo de una institucion.
    List<LoteMedicamento>
            findByInstitucionIdAndCantidadDisponibleLessThanEqual(
                    Long institucionId,
                    Integer cantidad
            );

    // Buscar lotes por institucion y estado.
    List<LoteMedicamento> findByInstitucionIdAndEstado(
            Long institucionId,
            String estado
    );

    // Buscar lotes con cantidad disponible mayor a un valor.
    List<LoteMedicamento> findByCantidadDisponibleGreaterThan(
            Integer cantidad
    );
}

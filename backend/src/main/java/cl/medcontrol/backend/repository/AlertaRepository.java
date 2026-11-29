package cl.medcontrol.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.Alerta;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    // Consultar alertas de un usuario.
    List<Alerta> findByUsuarioId(Long usuarioId);

    // Consultar alertas no leídas de un usuario.
    List<Alerta> findByUsuarioIdAndLeidaFalse(Long usuarioId);

    // Consultar alertas ordenadas desde la más reciente.
    List<Alerta> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);

    // Contar alertas no leídas de un usuario.
    long countByUsuarioIdAndLeidaFalse(Long usuarioId);

    // Evitar alertas duplicadas para una misma dosis.
    boolean existsByRegistroDosisIdAndTipo(
            Long registroDosisId,
            String tipo
    );

    // Evitar alertas duplicadas para un lote y usuario específicos.
    boolean existsByLoteMedicamentoIdAndTipoAndUsuarioId(
            Long loteMedicamentoId,
            String tipo,
            Long usuarioId
    );

    // Buscar una alerta perteneciente a un usuario específico.
    Optional<Alerta> findByIdAndUsuarioId(
            Long id,
            Long usuarioId
    );
}

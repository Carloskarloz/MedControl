package cl.medcontrol.backend.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.medcontrol.backend.model.HorarioDosis;
import cl.medcontrol.backend.model.RegistroDosis;
import cl.medcontrol.backend.model.Tratamiento;
import cl.medcontrol.backend.model.TratamientoMedicamento;
import cl.medcontrol.backend.repository.HorarioDosisRepository;
import cl.medcontrol.backend.repository.RegistroDosisRepository;

@Service
public class GeneradorDosisService {

    private static final ZoneId ZONA_CHILE =
            ZoneId.of("America/Santiago");

    private static final int DIAS_A_GENERAR = 30;

    private final HorarioDosisRepository horarioRepository;
    private final RegistroDosisRepository registroRepository;

    public GeneradorDosisService(
            HorarioDosisRepository horarioRepository,
            RegistroDosisRepository registroRepository) {

        this.horarioRepository = horarioRepository;
        this.registroRepository = registroRepository;
    }

    @Transactional
    public int generarProximos30Dias() {

        LocalDate hoy = LocalDate.now(ZONA_CHILE);

        int dosisGeneradas = 0;

        var horarios = horarioRepository.findByActivoTrue();

        for (HorarioDosis horario : horarios) {

            TratamientoMedicamento tratamientoMedicamento =
                    horario.getTratamientoMedicamento();

            Tratamiento tratamiento =
                    tratamientoMedicamento.getTratamiento();

            if (!"ACTIVO".equalsIgnoreCase(tratamiento.getEstado())) {
                continue;
            }

            Set<DayOfWeek> diasPermitidos =
                    obtenerDiasPermitidos(horario.getDiasSemana());

            if (diasPermitidos == null) {
                continue;
            }

            for (int i = 0; i < DIAS_A_GENERAR; i++) {

                LocalDate fecha = hoy.plusDays(i);

                if (fecha.isBefore(tratamiento.getFechaInicio())) {
                    continue;
                }

                if (tratamiento.getFechaFin() != null
                        && fecha.isAfter(tratamiento.getFechaFin())) {
                    continue;
                }

                if (!diasPermitidos.contains(fecha.getDayOfWeek())) {
                    continue;
                }

                LocalDateTime fechaHoraProgramada =
                        LocalDateTime.of(
                                fecha,
                                horario.getHoraProgramada()
                        );

                boolean existe = registroRepository
                        .existsByHorarioDosisIdAndFechaHoraProgramada(
                                horario.getId(),
                                fechaHoraProgramada
                        );

                if (existe) {
                    continue;
                }

                RegistroDosis registro = new RegistroDosis(
                        horario,
                        fechaHoraProgramada,
                        null,
                        "PENDIENTE"
                );

                registroRepository.save(registro);

                dosisGeneradas++;
            }
        }

        return dosisGeneradas;
    }

    private Set<DayOfWeek> obtenerDiasPermitidos(String diasSemana) {

        if (diasSemana == null || diasSemana.isBlank()) {
            return null;
        }

        String configuracion = diasSemana
                .trim()
                .toUpperCase(Locale.ROOT);

        if ("TODOS".equals(configuracion)) {
            return EnumSet.allOf(DayOfWeek.class);
        }

        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);

        String[] abreviaturas = configuracion.split(",");

        for (String abreviatura : abreviaturas) {

            switch (abreviatura.trim()) {
                case "LUN" -> dias.add(DayOfWeek.MONDAY);
                case "MAR" -> dias.add(DayOfWeek.TUESDAY);
                case "MIE" -> dias.add(DayOfWeek.WEDNESDAY);
                case "JUE" -> dias.add(DayOfWeek.THURSDAY);
                case "VIE" -> dias.add(DayOfWeek.FRIDAY);
                case "SAB" -> dias.add(DayOfWeek.SATURDAY);
                case "DOM" -> dias.add(DayOfWeek.SUNDAY);
                default -> {
                    return null;
                }
            }
        }

        return dias.isEmpty() ? null : dias;
    }
}

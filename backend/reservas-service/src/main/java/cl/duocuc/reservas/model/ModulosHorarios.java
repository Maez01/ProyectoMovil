package cl.duocuc.reservas.model;

import java.time.LocalTime;
import java.util.Map;

import static java.util.Map.entry;

public final class ModulosHorarios {

    private static final Map<Integer, LocalTime> INICIOS = Map.ofEntries(
            entry(1, LocalTime.of(8, 1)),    entry(2, LocalTime.of(8, 41)),
            entry(3, LocalTime.of(9, 31)),   entry(4, LocalTime.of(10, 11)),
            entry(5, LocalTime.of(11, 1)),   entry(6, LocalTime.of(11, 41)),
            entry(7, LocalTime.of(12, 31)),  entry(8, LocalTime.of(13, 11)),
            entry(9, LocalTime.of(14, 1)),   entry(10, LocalTime.of(14, 41)),
            entry(11, LocalTime.of(15, 31)), entry(12, LocalTime.of(16, 11)),
            entry(13, LocalTime.of(17, 1)),  entry(14, LocalTime.of(17, 41)),
            entry(15, LocalTime.of(18, 31)), entry(16, LocalTime.of(19, 11)),
            entry(17, LocalTime.of(20, 1)),  entry(18, LocalTime.of(20, 41)),
            entry(19, LocalTime.of(21, 31)), entry(20, LocalTime.of(22, 11))
    );

    private ModulosHorarios() {}

    public static LocalTime inicio(int modulo) {
        LocalTime hora = INICIOS.get(modulo);
        if (hora == null) {
            throw new IllegalArgumentException("Módulo inválido: " + modulo);
        }
        return hora;
    }
}
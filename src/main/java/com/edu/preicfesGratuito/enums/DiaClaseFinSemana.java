package com.edu.preicfesGratuito.enums;

import java.time.DayOfWeek;

/**
 * Dias base de fin de semana para asignaciones fijas de clase.
 */
public enum DiaClaseFinSemana {
    SABADO,
    DOMINGO;

    public static DiaClaseFinSemana fromDayOfWeek(DayOfWeek dayOfWeek) {
        if (dayOfWeek == DayOfWeek.SATURDAY) {
            return SABADO;
        }
        if (dayOfWeek == DayOfWeek.SUNDAY) {
            return DOMINGO;
        }
        return null;
    }
}

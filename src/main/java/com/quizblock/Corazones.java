package com.quizblock;

import java.util.Random;

/** Reglas de Heart Risk: rachas para recuperar corazones y espera entre preguntas. */
public final class Corazones {
    private Corazones() {}

    /** Ticks hasta la siguiente pregunta: al azar entre la espera minima y el maximo. */
    public static int intervalo(int minimo, int maximo, Random azar) {
        return minimo + azar.nextInt(Math.max(0, maximo - minimo) + 1);
    }

    /** Suma un acierto a la racha. Devuelve true si con el se recupera un corazon. */
    public static boolean acierto(DatosMundo.Jugador j, int meta) {
        if (j.perdidos <= 0) {
            j.racha = 0;
            return false;
        }
        if (++j.racha < meta) return false;
        j.racha = 0;
        j.perdidos--;
        return true;
    }

    public static void fallo(DatosMundo.Jugador j, int coste) {
        j.racha = 0;
        j.perdidos += coste;
    }
}

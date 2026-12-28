package com.quizblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/** Recuento de votos. Opcion 0 = Block Unlock; 1, 2 y 3 = Heart Risk facil, normal y dificil. */
public final class Votacion {
    public record Resultado(boolean corazon, int dificultad, int paraBloques, int paraCorazon, boolean empate) {}

    private Votacion() {}

    public static Resultado contar(Collection<Integer> votos, Random azar) {
        int bloques = 0;
        int[] corazon = new int[3];
        for (int v : votos) {
            if (v == 0) bloques++;
            else corazon[v - 1]++;
        }
        int total = corazon[0] + corazon[1] + corazon[2];
        boolean empate = bloques == total;
        boolean gana = empate ? azar.nextBoolean() : total > bloques;

        // La dificultad es la mas votada; si empatan, al azar entre las empatadas
        int maximo = Math.max(corazon[0], Math.max(corazon[1], corazon[2]));
        List<Integer> mejores = new ArrayList<>();
        for (int i = 0; i < 3; i++) if (corazon[i] == maximo) mejores.add(i);
        int dificultad = gana ? mejores.get(azar.nextInt(mejores.size())) : 0;
        return new Resultado(gana, dificultad, bloques, total, empate);
    }
}

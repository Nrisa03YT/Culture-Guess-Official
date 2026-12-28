package com.quizblock;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Banco de preguntas: fijas, de capitales y de simbolos quimicos. */
public class Preguntas {
    public record Mostrada(String texto, String[] opciones, int correcta) {}

    private record Entrada(String texto, String correcta, List<String> malas) {}

    private final Map<Dificultad, List<Entrada>> todas = new EnumMap<>(Dificultad.class);
    private final Map<Dificultad, List<Entrada>> mazo = new EnumMap<>(Dificultad.class);
    private final Random azar = new Random();

    private Preguntas() {
        for (Dificultad d : Dificultad.values()) {
            todas.put(d, new ArrayList<>());
            mazo.put(d, new ArrayList<>());
        }
    }

    public static Preguntas cargar(Path carpetaConfig) {
        Preguntas p = new Preguntas();
        List<String> lineas = new ArrayList<>();
        try (InputStream in = Preguntas.class.getResourceAsStream("/quizblock_preguntas.txt");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            r.lines().forEach(lineas::add);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el banco de preguntas", e);
        }
        Path extra = carpetaConfig.resolve("quizblock_preguntas.txt");
        if (Files.exists(extra)) {
            try {
                lineas.addAll(Files.readAllLines(extra, StandardCharsets.UTF_8));
            } catch (IOException e) {
                System.err.println("[QuizBlock] No se pudieron leer tus preguntas: " + e);
            }
        }
        p.procesar(lineas);
        return p;
    }

    private void procesar(List<String> lineas) {
        // Los distractores de capitales y simbolos salen de las demas respuestas de su mismo nivel.
        Map<String, List<String>> pozos = new java.util.HashMap<>();
        for (String linea : lineas) {
            String[] c = linea.replace("\uFEFF", "").trim().split("\\|");
            if (c.length < 4 || c[0].startsWith("#")) continue;
            int n;
            try {
                n = Integer.parseInt(c[1].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            if (n < 1 || n > 4) continue;
            Dificultad d = Dificultad.values()[n - 1];
            String tipo = c[0].trim();
            if (tipo.equals("P") && c.length == 7) {
                todas.get(d).add(new Entrada(c[2], c[3], List.of(c[4], c[5], c[6])));
            } else if ((tipo.equals("C") || tipo.equals("E")) && c.length == 4) {
                List<String> pozo = pozos.computeIfAbsent(tipo + n, k -> new ArrayList<>());
                pozo.add(c[3]);
                String texto = tipo.equals("C")
                        ? "\u00bfCu\u00e1l es la capital de " + c[2] + "?"
                        : "\u00bfCu\u00e1l es el s\u00edmbolo qu\u00edmico del elemento " + c[2] + "?";
                todas.get(d).add(new Entrada(texto, c[3], pozo));
            }
        }
    }

    public int cantidad(Dificultad d) {
        return todas.get(d).size();
    }

    /** Pregunta al azar, sin repetir hasta agotar las de ese nivel. */
    public Mostrada siguiente(Dificultad d) {
        List<Entrada> m = mazo.get(d);
        if (m.isEmpty()) {
            m.addAll(todas.get(d));
            Collections.shuffle(m, azar);
        }
        Entrada e = m.remove(m.size() - 1);
        List<String> malas = new ArrayList<>(e.malas());
        malas.remove(e.correcta());
        Collections.shuffle(malas, azar);
        List<String> opciones = new ArrayList<>(malas.subList(0, 3));
        opciones.add(e.correcta());
        Collections.shuffle(opciones, azar);
        return new Mostrada(e.texto(), opciones.toArray(new String[0]), opciones.indexOf(e.correcta()));
    }
}

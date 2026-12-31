package com.quizblock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Lo que cada mundo recuerda: modo de juego, bloques desbloqueados y corazones. */
public class DatosMundo {
    public static final String BLOQUES = "BLOCK_UNLOCK";
    public static final String CORAZON = "HEART_RISK";

    public static class Jugador {
        public int perdidos;
        public int ticks;
        public int racha;
    }

    public String modo;
    public int dificultadCorazon;
    public String dificultadFija;
    public Set<String> desbloqueados = new LinkedHashSet<>();
    public Map<String, Jugador> jugadores = new HashMap<>();
    private transient Path archivo;

    public Jugador jugador(String uuid) {
        return jugadores.computeIfAbsent(uuid, k -> new Jugador());
    }

    public static DatosMundo cargar(Path carpetaMundo) {
        Path archivo = carpetaMundo.resolve("quizblock_mundo.json");
        DatosMundo datos = null;
        if (Files.exists(archivo)) {
            try {
                datos = new Gson().fromJson(Files.readString(archivo, StandardCharsets.UTF_8), DatosMundo.class);
            } catch (IOException | RuntimeException e) {
                System.err.println("[QuizBlock] No se pudo leer quizblock_mundo.json: " + e);
            }
        }
        if (datos == null) datos = new DatosMundo();
        if (datos.desbloqueados == null) datos.desbloqueados = new LinkedHashSet<>();
        if (datos.jugadores == null) datos.jugadores = new HashMap<>();
        datos.archivo = archivo;
        return datos;
    }

    public void guardar() {
        if (archivo == null) return;
        try {
            Files.writeString(archivo, new GsonBuilder().setPrettyPrinting().create().toJson(this),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[QuizBlock] No se pudo guardar quizblock_mundo.json: " + e);
        }
    }
}

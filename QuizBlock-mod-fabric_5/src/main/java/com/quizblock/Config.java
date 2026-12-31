package com.quizblock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** config/quizblock.json */
public class Config {
    public int segundosFacil = 10;
    public int segundosIntermedio = 13;
    public int segundosDificil = 16;
    public int segundosMuyDificil = 20;
    /** Heart Risk: tras cada pregunta pasa como minimo la espera y como maximo estos minutos */
    public int minutosMaximos = 4;
    public int segundosDeEspera = 60;
    /** Aciertos seguidos para recuperar un corazon */
    public int rachaFacil = 5;
    public int rachaNormal = 4;
    public int rachaDificil = 3;
    public int corazonesPorFallo = 1;
    /** Nombre del jugador que puede pulsar "Jugar"; vacio = el primero que entre */
    public String anfitrion = "";
    public int segundosVotacion = 30;
    public boolean preguntarEnBloquesInstantaneos = true;
    public boolean preguntarEnCreativo = false;
    public Map<String, String> dificultadPorBloque = new HashMap<>();

    public int segundos(Dificultad d) {
        int s = switch (d) {
            case FACIL -> segundosFacil;
            case INTERMEDIO -> segundosIntermedio;
            case DIFICIL -> segundosDificil;
            case MUY_DIFICIL -> segundosMuyDificil;
        };
        return Math.max(3, s);
    }

    public int segundosVotacion() {
        return Math.max(5, segundosVotacion);
    }

    /** 0 = facil, 1 = normal, 2 = dificil */
    public int racha(int modo) {
        return Math.max(1, modo == 0 ? rachaFacil : modo == 1 ? rachaNormal : rachaDificil);
    }

    public int esperaTicks() {
        return Math.max(5, segundosDeEspera) * 20;
    }

    public int maximoTicks() {
        return Math.max(esperaTicks(), minutosMaximos * 60 * 20);
    }

    public static Config cargar(Path carpeta) {
        Path archivo = carpeta.resolve("quizblock.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(archivo)) {
                Config c = gson.fromJson(Files.readString(archivo, StandardCharsets.UTF_8), Config.class);
                if (c != null) {
                    if (c.anfitrion == null) c.anfitrion = "";
                    if (c.dificultadPorBloque == null) c.dificultadPorBloque = new HashMap<>();
                    // Reescribe el archivo para que aparezcan las opciones nuevas
                    Files.writeString(archivo, gson.toJson(c), StandardCharsets.UTF_8);
                    return c;
                }
            } else {
                Files.createDirectories(carpeta);
                Files.writeString(archivo, gson.toJson(new Config()), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[QuizBlock] No se pudo leer quizblock.json: " + e);
        }
        return new Config();
    }
}

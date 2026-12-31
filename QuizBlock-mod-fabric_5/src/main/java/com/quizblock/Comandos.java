package com.quizblock;

import java.util.Locale;
import java.util.Set;

/** Decide que comandos se permiten. Todo lo que no este en la lista se considera trampa. */
public final class Comandos {
    private static final Set<String> PERMITIDOS = Set.of(
            "quizblock", "msg", "tell", "w", "me", "say", "teammsg", "tm", "help", "list", "trigger",
            // Administracion de un servidor, no dan ventaja
            "kick", "ban", "ban-ip", "banlist", "pardon", "pardon-ip", "whitelist",
            "save-all", "save-on", "save-off", "stop");

    private Comandos() {}

    /** "/minecraft:give @s stone" -> "give" */
    public static String raiz(String linea) {
        String s = linea.strip();
        while (s.startsWith("/")) s = s.substring(1);
        int espacio = s.indexOf(' ');
        if (espacio >= 0) s = s.substring(0, espacio);
        s = s.toLowerCase(Locale.ROOT);
        return s.startsWith("minecraft:") ? s.substring("minecraft:".length()) : s;
    }

    public static boolean permitido(String raiz) {
        return raiz.isEmpty() || PERMITIDOS.contains(raiz);
    }

    /** Nombre de la accion para elegir la frase traducida. */
    public static String accion(String raiz) {
        return switch (raiz) {
            case "give", "item", "loot" -> "objetos";
            case "gamemode", "defaultgamemode" -> "modo";
            case "difficulty" -> "dificultad";
            case "tp", "teleport", "spreadplayers" -> "teletransporte";
            case "summon" -> "criaturas";
            case "kill" -> "matar";
            case "effect", "xp", "experience", "attribute", "enchant" -> "ventajas";
            case "time", "weather" -> "clima";
            case "gamerule" -> "reglas";
            case "setblock", "fill", "clone", "place", "fillbiome" -> "mundo";
            case "locate", "seed" -> "secretos";
            default -> "comando";
        };
    }
}

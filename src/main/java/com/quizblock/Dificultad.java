package com.quizblock;

import java.util.Map;
import java.util.Set;

public enum Dificultad {
    FACIL, INTERMEDIO, DIFICIL, MUY_DIFICIL;

    private static final Set<String> MUY = Set.of("ancient_debris", "netherite_block", "beacon");

    private static final Set<String> DIFICILES = Set.of(
            "diamond_ore", "deepslate_diamond_ore", "diamond_block",
            "emerald_ore", "deepslate_emerald_ore", "emerald_block",
            "obsidian", "crying_obsidian", "ender_chest", "enchanting_table",
            "respawn_anchor", "lodestone", "spawner", "trial_spawner", "vault");

    private static final Set<String> INTERMEDIOS = Set.of(
            "iron_block", "gold_block", "lapis_block", "redstone_block", "quartz_block",
            "raw_iron_block", "raw_gold_block", "raw_copper_block", "amethyst_block",
            "budding_amethyst", "anvil", "glowstone");

    /** id completo, por ejemplo "minecraft:iron_ore". La configuracion tiene prioridad. */
    public static Dificultad de(String id, Map<String, String> personalizadas) {
        String propia = personalizadas.get(id);
        if (propia != null) {
            for (Dificultad d : values()) {
                if (d.name().equalsIgnoreCase(propia.trim())) return d;
            }
        }
        String nombre = id.substring(id.indexOf(':') + 1);
        if (MUY.contains(nombre)) return MUY_DIFICIL;
        if (DIFICILES.contains(nombre)) return DIFICIL;
        if (INTERMEDIOS.contains(nombre) || nombre.endsWith("_ore")) return INTERMEDIO;
        return FACIL;
    }

    /** El mineral normal y su version de pizarra profunda se eliminan juntos. */
    public static String[] familia(String id) {
        int dosPuntos = id.indexOf(':');
        String espacio = id.substring(0, dosPuntos + 1);
        String nombre = id.substring(dosPuntos + 1);
        if (!nombre.endsWith("_ore") || nombre.startsWith("nether_")) return new String[] {id};
        if (nombre.startsWith("deepslate_")) {
            return new String[] {id, espacio + nombre.substring("deepslate_".length())};
        }
        return new String[] {id, espacio + "deepslate_" + nombre};
    }
}

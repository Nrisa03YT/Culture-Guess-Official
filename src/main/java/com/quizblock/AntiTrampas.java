package com.quizblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Bloquea comandos y mantiene la dificultad y el modo de juego. */
public final class AntiTrampas {
    private static volatile MinecraftServer servidor;
    private static final Set<UUID> vistosEnSupervivencia = new HashSet<>();

    private AntiTrampas() {}

    static void iniciar(MinecraftServer server) {
        servidor = server;
        vistosEnSupervivencia.clear();
    }

    static void detener() {
        servidor = null;
        vistosEnSupervivencia.clear();
    }

    /** Llamado desde el mixin. Devuelve true si el comando debe cancelarse. */
    public static boolean interceptar(ServerPlayer jugador, String linea) {
        String raiz = Comandos.raiz(linea);
        if (Comandos.permitido(raiz)) return false;
        MinecraftServer s = servidor;
        // El paquete llega en el hilo de red: el aviso se envia desde el del servidor
        if (s != null) s.execute(() -> anunciar(s, jugador, raiz));
        return true;
    }

    /** Cada jugador ve la frase en el idioma de su juego. */
    private static void anunciar(MinecraftServer server, ServerPlayer jugador, String raiz) {
        String accion = Comandos.accion(raiz);
        Component queHizo = Component.translatableWithFallback("quizblock.accion." + accion,
                accion.equals("comando") ? "use the /%s command" : "cheat with /%s", raiz);
        server.getPlayerList().broadcastSystemMessage(Component.translatableWithFallback(
                "quizblock.trampa", "%1$s tried to %2$s. What a cheater!", jugador.getName(), queHizo).withStyle(ChatFormatting.RED), false);
    }

    static void vigilar(MinecraftServer server, DatosMundo datos) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean espectadorExtremo = p.isSpectator() && server.isHardcore();
            if (p.isCreative() || (p.isSpectator() && !espectadorExtremo)) {
                p.setGameMode(GameType.SURVIVAL);
                if (vistosEnSupervivencia.contains(p.getUUID())) anunciar(server, p, "gamemode");
            } else {
                vistosEnSupervivencia.add(p.getUUID());
            }
        }

        // La dificultad queda fijada en la que tenia el mundo la primera vez
        Difficulty actual = server.overworld().getDifficulty();
        if (datos.dificultadFija == null) {
            datos.dificultadFija = actual.name();
            datos.guardar();
            server.setDifficultyLocked(true);
        } else if (!actual.name().equals(datos.dificultadFija)) {
            server.setDifficulty(Difficulty.valueOf(datos.dificultadFija), true);
            server.setDifficultyLocked(true);
        }
    }
}

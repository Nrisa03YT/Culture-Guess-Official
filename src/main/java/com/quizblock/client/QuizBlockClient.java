package com.quizblock.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.quizblock.QuizBlock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class QuizBlockClient implements ClientModInitializer {
    private PantallaQuiz actual;
    /** Ticks sin ninguna pantalla abierta: da tiempo a pulsar Esc otra vez para salir */
    private int sinPantalla = 100;
    private Object saludada;

    @Override
    public void onInitializeClient() {
        // Avisa al servidor, una vez por conexion, de que este jugador tiene el mod
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var pantalla = PantallaBase.actual();
            if (pantalla != null) CandadoCreacion.aplicar(pantalla);
            sinPantalla = pantalla != null ? 0 : Math.min(100, sinPantalla + 1);
            if (mc.player == null) {
                saludada = null;
                actual = null;
                sinPantalla = 100;
            } else if (mc.player.connection != saludada) {
                saludada = mc.player.connection;
                mc.player.connection.sendCommand("quizblock hola");
            }
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((mensaje, sobreBarra) -> {
            String s = mensaje.getString();
            if (!s.startsWith(QuizBlock.PREFIJO)) return true;
            procesar(JsonParser.parseString(s.substring(QuizBlock.PREFIJO.length())).getAsJsonObject());
            return false;
        });
    }

    private void procesar(JsonObject m) {
        switch (m.get("t").getAsString()) {
            case "e" -> {
                JsonArray j = m.getAsJsonArray("j");
                Sala.jugadores = new String[j.size()];
                for (int i = 0; i < j.size(); i++) Sala.jugadores[i] = j.get(i).getAsString();
                Sala.anfitrion = m.get("jefe").getAsString();
                Sala.puedeJugar = m.get("puede").getAsBoolean();
                var abierta = PantallaBase.actual();
                if (abierta instanceof PantallaEspera) return;
                // No tapa otras pantallas (pausa, chat...); el servidor insiste cada medio segundo
                if (abierta instanceof PantallaModo || (abierta == null && sinPantalla >= 40)) {
                    PantallaBase.mostrar(new PantallaEspera());
                }
            }
            case "m" -> {
                for (int i = 0; i < 3; i++) Sala.rachas[i] = m.getAsJsonArray("rachas").get(i).getAsInt();
                for (int i = 0; i < 4; i++) Sala.votos[i] = m.getAsJsonArray("v").get(i).getAsInt();
                Sala.segundos = m.get("s").getAsInt();
                Sala.duracion = m.get("dur").getAsInt();
                Sala.total = m.get("total").getAsInt();
                Sala.miVoto = m.get("yo").getAsInt();
                var abierta = PantallaBase.actual();
                if (abierta instanceof PantallaModo) return;
                if (abierta instanceof PantallaEspera || (abierta == null && sinPantalla >= 40)) {
                    PantallaBase.mostrar(new PantallaModo(false));
                }
            }
            case "mx" -> {
                var abierta = PantallaBase.actual();
                if (abierta instanceof PantallaModo || abierta instanceof PantallaEspera) PantallaBase.mostrar(null);
            }
            case "q" -> {
                JsonArray o = m.getAsJsonArray("o");
                String[] opciones = new String[o.size()];
                for (int i = 0; i < opciones.length; i++) opciones[i] = o.get(i).getAsString();
                String clave = m.get("bloque").getAsString();
                actual = new PantallaQuiz(
                        clave.isEmpty() ? "" : Component.translatable(clave).getString(),
                        m.get("md").getAsInt(), m.get("vidas").getAsInt(), m.get("dif").getAsInt(),
                        m.get("p").getAsString(), opciones, m.get("s").getAsInt());
                if (m.has("meta")) actual.racha(m.get("racha").getAsInt(), m.get("meta").getAsInt(), false);
                // Si tenias un cofre o el inventario abierto, se cierra bien antes de preguntar
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && PantallaBase.hayPantalla()) mc.player.closeContainer();
                PantallaBase.mostrar(actual);
            }
            case "rc" -> {
                if (actual != null) {
                    actual.racha(m.get("racha").getAsInt(), m.get("meta").getAsInt(), m.get("rec").getAsBoolean());
                }
            }
            case "r" -> {
                if (actual != null) {
                    actual.resultado(m.get("e").getAsInt(), m.get("c").getAsInt(), m.get("ok").getAsBoolean());
                }
            }
            default -> { }
        }
    }
}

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
    private PantallaModo selector;
    private Object saludada;

    @Override
    public void onInitializeClient() {
        // Avisa al servidor, una vez por conexion, de que este jugador tiene el mod
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var pantalla = PantallaBase.actual();
            if (pantalla != null) CandadoCreacion.aplicar(pantalla);
            if (mc.player == null) {
                saludada = null;
                actual = null;
                selector = null;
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
            case "m" -> {
                // No tapa otras pantallas; el servidor lo vuelve a pedir en unos segundos
                if (PantallaBase.hayPantalla()) return;
                JsonArray a = m.getAsJsonArray("min");
                selector = new PantallaModo(
                        new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()}, false);
                PantallaBase.mostrar(selector);
            }
            case "mx" -> {
                if (selector != null) selector.cerrarPorEleccion();
                selector = null;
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
                // Si tenias un cofre o el inventario abierto, se cierra bien antes de preguntar
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && PantallaBase.hayPantalla()) mc.player.closeContainer();
                PantallaBase.mostrar(actual);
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

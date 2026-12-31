package com.quizblock.client;

import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.List;

/** Piezas de dibujo con aspecto de Minecraft. */
final class Estilo {
    /** Corazon del modo Extremo: ver assets/minecraft/font/default.json */
    static final String CORAZON_EXTREMO = "\ue5a1";

    private Estilo() {}

    static int tono(int color, float factor) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * factor));
        int g = Math.min(255, (int) (((color >> 8) & 255) * factor));
        int b = Math.min(255, (int) ((color & 255) * factor));
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** Panel como el de las descripciones de objetos: fondo oscuro y borde morado. */
    static void panel(Pincel p, int x1, int y1, int x2, int y2) {
        p.rect(x1, y1 - 1, x2, y2 + 1, 0xF0100010);
        p.rect(x1 - 1, y1, x2 + 1, y2, 0xF0100010);
        p.rect(x1 + 1, y1 + 1, x2 - 1, y1 + 2, 0xFF5B2FC0);
        p.rect(x1 + 1, y2 - 2, x2 - 1, y2 - 1, 0xFF2D175F);
        p.rect(x1 + 1, y1 + 2, x1 + 2, y2 - 2, 0xFF44238F);
        p.rect(x2 - 2, y1 + 2, x2 - 1, y2 - 2, 0xFF44238F);
    }

    /** Boton de piedra con relieve. */
    static void boton(Pincel p, int x, int y, int ancho, int alto, int color, boolean encima) {
        p.rect(x - 1, y - 1, x + ancho + 1, y + alto + 1, encima ? 0xFFFFFFFF : 0xFF000000);
        p.rect(x, y, x + ancho, y + alto, color);
        for (int dx = 2; dx < ancho - 4; dx += 4) {
            for (int dy = 3; dy < alto - 4; dy += 3) {
                int mezcla = (dx * 73856093) ^ (dy * 19349663);
                if (Math.floorMod(mezcla >>> 3, 7) == 0) {
                    p.rect(x + dx, y + dy, x + dx + 3, y + dy + 1, tono(color, 0.86F));
                }
            }
        }
        p.rect(x, y, x + ancho, y + 1, tono(color, 1.5F));
        p.rect(x, y + 1, x + 1, y + alto - 2, tono(color, 1.35F));
        p.rect(x, y + alto - 2, x + ancho, y + alto, tono(color, 0.55F));
        p.rect(x + ancho - 1, y + 1, x + ancho, y + alto - 2, tono(color, 0.7F));
    }

    /** Barra de jefe con muescas, de verde (llena) a rojo (vacia). */
    static void barraJefe(Pincel p, int x, int y, int ancho, float parte) {
        float f = Math.max(0.0F, Math.min(1.0F, parte));
        int rojo = (int) (230 * Math.min(1.0F, 2.0F * (1.0F - f)));
        int verde = (int) (220 * Math.min(1.0F, 2.0F * f));
        int color = 0xFF000000 | (rojo << 16) | (verde << 8) | 30;
        int lleno = Math.round(ancho * f);

        p.rect(x - 1, y - 1, x + ancho + 1, y + 7, 0xFF000000);
        p.rect(x, y, x + ancho, y + 6, tono(color, 0.28F));
        p.rect(x, y, x + lleno, y + 6, color);
        p.rect(x, y, x + lleno, y + 2, tono(color, 1.35F));
        p.rect(x, y + 5, x + lleno, y + 6, tono(color, 0.65F));
        for (int i = 1; i < 10; i++) {
            int muesca = x + ancho * i / 10;
            p.rect(muesca, y, muesca + 1, y + 6, 0xA0000000);
        }
    }

    static List<String> partir(Font fuente, String texto, int ancho) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String prueba = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (actual.length() > 0 && fuente.width(prueba) > ancho) {
                lineas.add(actual.toString());
                actual = new StringBuilder(palabra);
            } else {
                actual = new StringBuilder(prueba);
            }
        }
        lineas.add(actual.toString());
        return lineas;
    }
}

package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Sala de espera: el anfitrion pulsa Jugar cuando ya han entrado todos. */
public class PantallaEspera extends PantallaBase {
    private static final int FILAS = 8;

    public PantallaEspera() {
        super(Component.literal("Sala de espera"));
    }

    private int arriba() {
        return this.height / 2 - 92;
    }

    // {x, y, ancho, alto}
    private int[] boton() {
        return new int[] {this.width / 2 - 60, arriba() + 158, 120, 22};
    }

    @Override
    protected void init() {
        int[] z = boton();
        this.addWidget(Button.builder(Component.literal("Jugar"), b -> jugar())
                .bounds(z[0], z[1], z[2], z[3])
                .build());
    }

    private void jugar() {
        Minecraft mc = Minecraft.getInstance();
        if (Sala.puedeJugar && mc.player != null) mc.player.connection.sendCommand("quizblock jugar");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void pintar(Pincel p, int ratonX, int ratonY) {
        int cx = this.width / 2;
        int y = arriba();
        p.texto("Sala de espera", cx, y, 0xFFFFFF55);
        p.texto("Jugadores conectados: " + Sala.jugadores.length, cx, y + 13, 0xFFFFFFFF);
        Estilo.panel(p, cx - 165, y + 27, cx + 165, y + 135);

        int huecos = FILAS * 3;
        int total = Sala.jugadores.length;
        for (int i = 0; i < Math.min(total, huecos); i++) {
            String nombre = Sala.jugadores[i];
            int color = nombre.equals(Sala.anfitrion) ? 0xFFFFAA00 : 0xFFE0E0E0;
            if (i == huecos - 1 && total > huecos) {
                nombre = "y " + (total - huecos + 1) + " m\u00e1s";
                color = 0xFFAAAAAA;
            }
            p.texto(nombre, cx - 108 + (i % 3) * 108, y + 34 + (i / 3) * 12, color);
        }
        p.texto("Anfitri\u00f3n: " + Sala.anfitrion, cx, y + 142, 0xFFFFAA00);

        if (Sala.puedeJugar) {
            int[] z = boton();
            boolean encima = ratonX >= z[0] && ratonX < z[0] + z[2] && ratonY >= z[1] && ratonY < z[1] + z[3];
            Estilo.boton(p, z[0], z[1], z[2], z[3], encima ? 0xFF5FBF5F : 0xFF4E9A4E, encima);
            p.texto("Jugar", cx, z[1] + 7, 0xFFFFFFFF);
            p.texto("P\u00falsalo cuando est\u00e9n todos", cx, y + 186, 0xFFAAAAAA);
        } else {
            p.texto("Esperando a que " + Sala.anfitrion + " pulse Jugar...", cx, y + 165, 0xFFAAAAAA);
        }
    }
}

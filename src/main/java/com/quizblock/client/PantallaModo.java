package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Votacion del modo de juego. Se cierra cuando el servidor anuncia el resultado. */
public class PantallaModo extends PantallaBase {
    private static final String[] MODOS = {"F\u00e1cil", "Normal", "Dif\u00edcil"};
    private static final int[] COLORES = {0xFF4E9A4E, 0xFFB08A2E, 0xFFA63A3A};

    private final boolean dificultades;

    public PantallaModo(boolean dificultades) {
        super(Component.literal("Vota el modo de juego"));
        this.dificultades = dificultades;
    }

    private int arriba() {
        return this.height / 2 - 86;
    }

    // Cada zona es {x, y, ancho, alto}
    private int[] zona(int i) {
        int cx = this.width / 2;
        if (!dificultades) return new int[] {cx - 146 + i * 152, arriba() + 38, 140, 84};
        if (i == 3) return new int[] {cx - 50, arriba() + 136, 100, 20};
        return new int[] {cx - 110, arriba() + 38 + i * 32, 220, 26};
    }

    @Override
    protected void init() {
        int total = dificultades ? 4 : 2;
        for (int i = 0; i < total; i++) {
            final int indice = i;
            int[] z = zona(i);
            this.addWidget(Button.builder(Component.literal(etiqueta(i)), boton -> pulsar(indice))
                    .bounds(z[0], z[1], z[2], z[3])
                    .build());
        }
    }

    private String etiqueta(int i) {
        if (!dificultades) return i == 0 ? "Block Unlock" : "Heart Risk";
        return i == 3 ? "Volver" : MODOS[i] + " - racha de " + Sala.rachas[i];
    }

    private void pulsar(int i) {
        if (!dificultades) {
            if (i == 0) votar("quizblock modo_bloques");
            else PantallaBase.mostrar(new PantallaModo(true));
            return;
        }
        if (i < 3) votar("quizblock modo_corazon" + i);
        PantallaBase.mostrar(new PantallaModo(false));
    }

    private void votar(String comando) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(comando);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String votos(int n) {
        return n + (n == 1 ? " voto" : " votos");
    }

    @Override
    protected void pintar(Pincel p, int ratonX, int ratonY) {
        int cx = this.width / 2;
        int y = arriba();
        int emitidos = Sala.votos[0] + Sala.votos[1] + Sala.votos[2] + Sala.votos[3];
        p.texto(dificultades ? "Heart Risk: elige la dificultad" : "Vota el modo de juego", cx, y, 0xFFFFFFFF);
        p.texto("Quedan " + Sala.segundos + " s - Han votado " + emitidos + " de " + Sala.total,
                cx, y + 12, 0xFFE0E0E0);
        Estilo.barraJefe(p, cx - 110, y + 24, 220, Sala.segundos / (float) Math.max(1, Sala.duracion));

        int total = dificultades ? 4 : 2;
        for (int i = 0; i < total; i++) {
            int[] z = zona(i);
            boolean encima = ratonX >= z[0] && ratonX < z[0] + z[2] && ratonY >= z[1] && ratonY < z[1] + z[3];
            boolean mio = dificultades ? i < 3 && Sala.miVoto == i + 1
                    : i == 0 ? Sala.miVoto == 0 : Sala.miVoto > 0;
            int color = dificultades && i < 3 ? COLORES[i] : 0xFF6E6E6E;
            if (encima) color = Estilo.tono(color, 1.2F);
            if (mio) p.rect(z[0] - 3, z[1] - 3, z[0] + z[2] + 3, z[1] + z[3] + 3, 0xFFFFFF55);
            Estilo.boton(p, z[0], z[1], z[2], z[3], color, encima);
            int centro = z[0] + z[2] / 2;
            if (dificultades) {
                String texto = i < 3 ? etiqueta(i) + " (" + votos(Sala.votos[i + 1]) + ")" : etiqueta(i);
                p.texto(texto, centro, z[1] + (z[3] - 8) / 2, 0xFFFFFFFF);
                continue;
            }
            if (i == 0) p.objeto(new ItemStack(Items.GRASS_BLOCK), centro - 8, z[1] + 14);
            else p.texto(Estilo.CORAZON_EXTREMO, centro, z[1] + 18, 0xFFFFFFFF);
            p.texto(etiqueta(i), centro, z[1] + 40, 0xFFFFFF55);
            p.texto(i == 0 ? "Tu respuesta define" : "Tu vida a cambio", centro, z[1] + 56, 0xFFE0E0E0);
            p.texto(i == 0 ? "tus recursos" : "de un error", centro, z[1] + 67, 0xFFE0E0E0);
            int suyos = i == 0 ? Sala.votos[0] : Sala.votos[1] + Sala.votos[2] + Sala.votos[3];
            p.texto(votos(suyos), centro, z[1] + 90, mio ? 0xFFFFFF55 : 0xFFFFFFFF);
        }
        p.texto(dificultades ? "Racha: aciertos seguidos para recuperar un coraz\u00f3n"
                        : "Gana la mayor\u00eda. Si hay empate, se elige al azar.",
                cx, y + (dificultades ? 166 : 146), 0xFFAAAAAA);
    }
}

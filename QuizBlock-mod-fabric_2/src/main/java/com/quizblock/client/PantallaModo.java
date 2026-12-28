package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Selector de modo de juego. Con Esc puedes salir al menu; volvera a aparecer hasta que elijas. */
public class PantallaModo extends PantallaBase {
    private static final String[] MODOS = {"F\u00e1cil", "Normal", "Dif\u00edcil"};
    private static final int[] COLORES = {0xFF4E9A4E, 0xFFB08A2E, 0xFFA63A3A};

    private final int[] minutos;
    private final boolean dificultades;
    private boolean elegido;

    public PantallaModo(int[] minutos, boolean dificultades) {
        super(Component.literal("Elige tu modo de juego"));
        this.minutos = minutos;
        this.dificultades = dificultades;
    }

    /** El servidor avisa de que ya se eligio (quizas otro jugador). */
    public void cerrarPorEleccion() {
        elegido = true;
    }

    private int arriba() {
        return this.height / 2 - 64;
    }

    // Cada zona es {x, y, ancho, alto}
    private int[] zona(int i) {
        int cx = this.width / 2;
        if (!dificultades) return new int[] {cx - 146 + i * 152, arriba() + 24, 140, 84};
        if (i == 3) return new int[] {cx - 50, arriba() + 126, 100, 20};
        return new int[] {cx - 110, arriba() + 22 + i * 32, 220, 26};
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
        return i == 3 ? "Volver" : MODOS[i] + " - cada " + minutos[i] + " minutos";
    }

    private void pulsar(int i) {
        if (!dificultades) {
            if (i == 0) enviar("quizblock modo_bloques");
            else PantallaBase.mostrar(new PantallaModo(minutos, true));
        } else if (i == 3) {
            PantallaBase.mostrar(new PantallaModo(minutos, false));
        } else {
            enviar("quizblock modo_corazon" + i);
        }
    }

    private void enviar(String comando) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(comando);
        PantallaBase.mostrar(null);
    }

    @Override
    public void tick() {
        if (elegido) PantallaBase.mostrar(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void pintar(Pincel p, int ratonX, int ratonY) {
        int cx = this.width / 2;
        int y = arriba();
        p.texto(dificultades ? "Heart Risk: elige la dificultad" : "Elige tu modo de juego", cx, y, 0xFFFFFFFF);

        int total = dificultades ? 4 : 2;
        for (int i = 0; i < total; i++) {
            int[] z = zona(i);
            boolean encima = ratonX >= z[0] && ratonX < z[0] + z[2] && ratonY >= z[1] && ratonY < z[1] + z[3];
            int color = dificultades && i < 3 ? COLORES[i] : 0xFF6E6E6E;
            if (encima) color = Estilo.tono(color, 1.2F);
            Estilo.boton(p, z[0], z[1], z[2], z[3], color, encima);
            int centro = z[0] + z[2] / 2;
            if (dificultades) {
                p.texto(etiqueta(i), centro, z[1] + (z[3] - 8) / 2, 0xFFFFFFFF);
                continue;
            }
            if (i == 0) p.objeto(new ItemStack(Items.GRASS_BLOCK), centro - 8, z[1] + 14);
            else p.texto(Estilo.CORAZON_EXTREMO, centro, z[1] + 18, 0xFFFFFFFF);
            p.texto(etiqueta(i), centro, z[1] + 40, 0xFFFFFF55);
            p.texto(i == 0 ? "Tu respuesta define" : "Tu vida a cambio", centro, z[1] + 56, 0xFFE0E0E0);
            p.texto(i == 0 ? "tus recursos" : "de un error", centro, z[1] + 67, 0xFFE0E0E0);
        }
        p.texto("Se elige una sola vez por mundo", cx, y + (dificultades ? 154 : 118), 0xFFAAAAAA);
    }
}

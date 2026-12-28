package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class PantallaQuiz extends PantallaBase {
    private static final String[] NOMBRES = {"F\u00c1CIL", "INTERMEDIA", "DIF\u00cdCIL", "MUY DIF\u00cdCIL"};
    private static final int[] COLORES = {0xFF66DD66, 0xFFFFDD55, 0xFFFF9933, 0xFFFF4444};
    private static final int ANCHO = 150;
    private static final int ALTO = 30;
    private static final int HUECO = 6;

    private final String bloque;
    private final int dificultad;
    private final String pregunta;
    private final String[] opciones;
    private final int segundos;
    private final long abierta = System.currentTimeMillis();

    private int elegida = -1;
    private int correcta = -1;
    private boolean terminado;
    private boolean acierto;
    private long cerrarEn;

    public PantallaQuiz(String bloque, int dificultad, String pregunta, String[] opciones, int segundos) {
        super(Component.literal(pregunta));
        this.bloque = bloque;
        this.dificultad = dificultad;
        this.pregunta = pregunta;
        this.opciones = opciones;
        this.segundos = segundos;
    }

    private int arriba() {
        return Math.max(6, this.height / 2 - 90);
    }

    private int botonX(int i) {
        return this.width / 2 - ANCHO - HUECO / 2 + (i % 2) * (ANCHO + HUECO);
    }

    private int botonY(int i) {
        return arriba() + 84 + (i / 2) * (ALTO + HUECO);
    }

    @Override
    protected void init() {
        // Botones invisibles: solo reciben el clic. El color lo pinta pintar().
        for (int i = 0; i < opciones.length; i++) {
            final int indice = i;
            this.addWidget(Button.builder(Component.literal(opciones[i]), boton -> elegir(indice))
                    .bounds(botonX(i), botonY(i), ANCHO, ALTO)
                    .build());
        }
    }

    private void elegir(int i) {
        // La breve espera evita responder sin querer mientras aun estabas haciendo clic para picar
        if (terminado || elegida >= 0 || System.currentTimeMillis() - abierta < 500) return;
        elegida = i;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand("quizblock r" + i);
    }

    public void resultado(int elegida, int correcta, boolean acierto) {
        this.elegida = elegida;
        this.correcta = correcta;
        this.acierto = acierto;
        this.terminado = true;
        this.cerrarEn = System.currentTimeMillis() + (acierto ? 1200 : 3500);
    }

    @Override
    public void tick() {
        long ahora = System.currentTimeMillis();
        boolean sinRespuesta = !terminado && ahora - abierta > (segundos + 10) * 1000L;
        if (sinRespuesta || (terminado && ahora >= cerrarEn)) PantallaBase.mostrar(null);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return terminado;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void pintar(Pincel p, int ratonX, int ratonY) {
        int cx = this.width / 2;
        int y = arriba();
        int izquierda = cx - ANCHO - HUECO / 2;
        int derecha = cx + ANCHO + HUECO / 2;

        p.rect(izquierda - 6, y - 5, derecha + 6, y + 172, 0xD0101018);
        p.texto(bloque + " - " + NOMBRES[dificultad], cx, y, COLORES[dificultad]);

        int linea = y + 16;
        for (String parte : partir(pregunta, derecha - izquierda)) {
            p.texto(parte, cx, linea, 0xFFFFFFFF);
            linea += 11;
        }

        if (!terminado) {
            long total = segundos * 1000L;
            long resta = Math.max(0, total - (System.currentTimeMillis() - abierta));
            float parte = (float) resta / total;
            int color = parte > 0.5F ? 0xFF44CC55 : parte > 0.25F ? 0xFFE0B020 : 0xFFD33A2C;
            p.rect(izquierda, y + 64, derecha, y + 76, 0xFF303030);
            p.rect(izquierda, y + 64, izquierda + Math.round((derecha - izquierda) * parte), y + 76, color);
            p.texto((resta + 999) / 1000 + " s", cx, y + 66, 0xFFFFFFFF);
        }

        for (int i = 0; i < opciones.length; i++) {
            int x = botonX(i);
            int by = botonY(i);
            boolean encima = !terminado && ratonX >= x && ratonX < x + ANCHO && ratonY >= by && ratonY < by + ALTO;
            int fondo = encima ? 0xFF5A5A6E : 0xFF3A3A48;
            if (!terminado && i == elegida) fondo = 0xFF77702A;
            if (terminado && i == correcta) fondo = 0xFF1F9D3A;
            if (terminado && i == elegida && i != correcta) fondo = 0xFFC02626;
            p.rect(x - 1, by - 1, x + ANCHO + 1, by + ALTO + 1, encima ? 0xFFFFFFFF : 0xFF000000);
            p.rect(x, by, x + ANCHO, by + ALTO, fondo);

            List<String> partes = partir(opciones[i], ANCHO - 8);
            int ty = by + (ALTO - partes.size() * 10) / 2 + 1;
            for (String parte : partes) {
                p.texto(parte, x + ANCHO / 2, ty, 0xFFFFFFFF);
                ty += 10;
            }
        }

        if (terminado) {
            String aviso = acierto ? "\u00a1Correcto! Bloque roto."
                    : elegida < 0 || elegida == correcta ? "\u00a1Se acab\u00f3 el tiempo! Adi\u00f3s, " + bloque
                    : "Incorrecto. Adi\u00f3s, " + bloque;
            p.texto(aviso, cx, y + 158, acierto ? 0xFF66EE77 : 0xFFFF6655);
        }
    }

    private List<String> partir(String texto, int ancho) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String prueba = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (actual.length() > 0 && this.font.width(prueba) > ancho) {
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

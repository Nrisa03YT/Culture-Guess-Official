package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Pregunta arriba, barra de tiempo en medio y las cuatro opciones abajo. */
public class PantallaQuiz extends PantallaBase {
    private static final String[] NOMBRES = {"F\u00c1CIL", "INTERMEDIA", "DIF\u00cdCIL", "MUY DIF\u00cdCIL"};
    private static final String[] MODOS = {"F\u00c1CIL", "NORMAL", "DIF\u00cdCIL"};
    private static final int[] COLORES = {0xFF66DD66, 0xFFFFDD55, 0xFFFF9933, 0xFFFF4444};
    private static final int ANCHO = 150;
    private static final int ALTO = 26;
    private static final int HUECO = 6;

    /** Nombre del bloque, o vacio si es una pregunta de Heart Risk. */
    private final String bloque;
    private final int modo;
    private final int vidas;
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
    private long respondida;
    /** Racha de Heart Risk; meta 0 = no hay corazones que recuperar */
    private int racha;
    private int meta;
    private boolean recupera;

    public PantallaQuiz(String bloque, int modo, int vidas, int dificultad, String pregunta,
                        String[] opciones, int segundos) {
        super(Component.literal(pregunta));
        this.bloque = bloque;
        this.modo = modo;
        this.vidas = vidas;
        this.dificultad = dificultad;
        this.pregunta = pregunta;
        this.opciones = opciones;
        this.segundos = segundos;
    }

    private int arriba() {
        return Math.max(4, this.height / 2 - 87);
    }

    private int botonX(int i) {
        return this.width / 2 - ANCHO - HUECO / 2 + (i % 2) * (ANCHO + HUECO);
    }

    private int botonY(int i) {
        return arriba() + 98 + (i / 2) * (ALTO + HUECO);
    }

    @Override
    protected void init() {
        // Botones invisibles: reciben el clic y suenan como los del juego. El color lo pone pintar().
        for (int i = 0; i < opciones.length; i++) {
            final int indice = i;
            this.addWidget(Button.builder(Component.literal(opciones[i]), boton -> elegir(indice))
                    .bounds(botonX(i), botonY(i), ANCHO, ALTO)
                    .build());
        }
    }

    private void elegir(int i) {
        // La breve espera evita responder sin querer mientras aun estabas haciendo clic
        if (terminado || elegida >= 0 || System.currentTimeMillis() - abierta < 600) return;
        elegida = i;
        respondida = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand("quizblock r" + i);
    }

    public void racha(int racha, int meta, boolean recupera) {
        this.racha = racha;
        this.meta = meta;
        this.recupera = recupera;
    }

    public void resultado(int elegida, int correcta, boolean acierto) {
        this.elegida = elegida;
        this.correcta = correcta;
        this.acierto = acierto;
        this.terminado = true;
        this.cerrarEn = System.currentTimeMillis() + (!acierto ? 3500 : meta > 0 || recupera ? 2200 : 1200);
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
        boolean corazon = bloque.isEmpty();

        // Arriba: la pregunta
        String cabecera = corazon ? "Heart Risk - " + MODOS[modo] : bloque + " - " + NOMBRES[dificultad];
        if (corazon && meta > 0 && !recupera) cabecera += " - Racha " + racha + "/" + meta;
        p.texto(cabecera, cx, y, corazon ? 0xFFFF5555 : COLORES[dificultad]);
        Estilo.panel(p, izquierda, y + 13, derecha, y + 64);
        List<String> lineas = Estilo.partir(this.font, pregunta, derecha - izquierda - 16);
        int linea = y + 39 - lineas.size() * 11 / 2 + 1;
        for (String parte : lineas) {
            p.texto(parte, cx, linea, 0xFFFFFFFF);
            linea += 11;
        }

        // En medio: el tiempo, como una barra de jefe
        long total = segundos * 1000L;
        long momento = respondida > 0 ? respondida : System.currentTimeMillis();
        long resta = Math.max(0, total - (momento - abierta));
        if (terminado && elegida < 0) resta = 0;
        p.texto("Tiempo: " + (resta + 999) / 1000 + " s", cx, y + 71, 0xFFFFFFFF);
        Estilo.barraJefe(p, cx - 110, y + 83, 220, (float) resta / total);

        // Abajo: las opciones
        for (int i = 0; i < opciones.length; i++) {
            int x = botonX(i);
            int by = botonY(i);
            boolean encima = !terminado && ratonX >= x && ratonX < x + ANCHO && ratonY >= by && ratonY < by + ALTO;
            int fondo = encima ? 0xFF6873B0 : 0xFF6E6E6E;
            if (!terminado && i == elegida) fondo = 0xFF8C7F2C;
            if (terminado && i == correcta) fondo = 0xFF2FA23C;
            if (terminado && i == elegida && i != correcta) fondo = 0xFFBE2C2C;
            Estilo.boton(p, x, by, ANCHO, ALTO, fondo, encima);

            List<String> partes = Estilo.partir(this.font, opciones[i], ANCHO - 8);
            int ty = by + (ALTO - partes.size() * 10) / 2 + 1;
            for (String parte : partes) {
                p.texto(parte, x + ANCHO / 2, ty, encima ? 0xFFFFFFA0 : 0xFFFFFFFF);
                ty += 10;
            }
        }

        if (terminado) {
            p.texto(aviso(corazon), cx, y + 164, acierto ? 0xFF66EE77 : 0xFFFF6655);
        }
    }

    private String aviso(boolean corazon) {
        if (acierto) {
            if (!corazon) return "\u00a1Correcto! Bloque desbloqueado.";
            if (recupera) return "\u00a1Correcto! Recuperas un coraz\u00f3n.";
            if (meta > 0) return "\u00a1Correcto! Racha " + racha + " de " + meta + ".";
            return "\u00a1Correcto! Conservas tus corazones.";
        }
        String inicio = elegida < 0 || elegida == correcta ? "\u00a1Se acab\u00f3 el tiempo! " : "Incorrecto. ";
        if (!corazon) return inicio + "Adi\u00f3s, " + bloque;
        return inicio + (vidas == 1 ? "Pierdes un coraz\u00f3n." : "Pierdes " + vidas + " corazones.");
    }
}

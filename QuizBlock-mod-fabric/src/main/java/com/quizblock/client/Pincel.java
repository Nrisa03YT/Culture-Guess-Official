package com.quizblock.client;

/** Lo unico que la pantalla necesita para dibujar; cada version lo implementa a su manera. */
public interface Pincel {
    void rect(int x1, int y1, int x2, int y2, int color);

    void texto(String texto, int centroX, int y, int color);
}

package com.quizblock.client;

/** Lo ultimo que dijo el servidor sobre la sala de espera y la votacion. */
final class Sala {
    static String[] jugadores = new String[0];
    static String anfitrion = "";
    static boolean puedeJugar;

    static final int[] minutos = {3, 5, 7};
    /** 0 = Block Unlock; 1, 2 y 3 = Heart Risk facil, normal y dificil */
    static final int[] votos = new int[4];
    static int segundos = 30;
    static int duracion = 30;
    static int total = 1;
    static int miVoto = -1;

    private Sala() {}
}

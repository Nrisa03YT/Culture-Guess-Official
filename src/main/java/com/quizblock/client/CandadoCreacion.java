package com.quizblock.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;

/** Deja en gris "Permitir trucos" y "Dificultad" y no permite crear mundos en creativo. */
final class CandadoCreacion {
    private static final String[] BLOQUEADOS = {
            "options.difficulty", "selectWorld.allowCommands", "selectWorld.allowCommands.new",
            "lanServer.allowCommands"};

    private CandadoCreacion() {}

    static void aplicar(Screen pantalla) {
        if (pantalla instanceof CreateWorldScreen creacion) {
            WorldCreationUiState estado = creacion.getUiState();
            WorldCreationUiState.SelectedGameMode modo = estado.getGameMode();
            if (modo != WorldCreationUiState.SelectedGameMode.SURVIVAL
                    && modo != WorldCreationUiState.SelectedGameMode.HARDCORE) {
                estado.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
            }
            if (!estado.isHardcore() && estado.getDifficulty() != Difficulty.NORMAL) {
                estado.setDifficulty(Difficulty.NORMAL);
            }
            if (estado.isAllowCommands()) estado.setAllowCommands(false);
        }
        apagar(pantalla);
    }

    // Tambien cubre el menu de pausa y "Abrir en LAN", que tienen las mismas opciones
    private static void apagar(ContainerEventHandler contenedor) {
        for (GuiEventListener hijo : contenedor.children()) {
            if (hijo instanceof AbstractWidget control) {
                String texto = control.getMessage().getString();
                for (String clave : BLOQUEADOS) {
                    if (texto.startsWith(Component.translatable(clave).getString())) control.active = false;
                }
            }
            if (hijo instanceof ContainerEventHandler interior) apagar(interior);
        }
    }
}

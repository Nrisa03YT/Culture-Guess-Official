package com.quizblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public abstract class PantallaBase extends Screen {
    protected PantallaBase(Component titulo) {
        super(titulo);
    }

    public static void mostrar(Screen pantalla) {
        Minecraft.getInstance().gui.setScreen(pantalla);
    }

    public static Screen actual() {
        return Minecraft.getInstance().gui.screen();
    }

    public static boolean hayPantalla() {
        return actual() != null;
    }

    protected abstract void pintar(Pincel pincel, int ratonX, int ratonY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int ratonX, int ratonY, float delta) {
        super.extractRenderState(g, ratonX, ratonY, delta);
        pintar(new Pincel() {
            @Override
            public void rect(int x1, int y1, int x2, int y2, int color) {
                g.fill(x1, y1, x2, y2, color);
            }

            @Override
            public void texto(String texto, int centroX, int y, int color) {
                g.centeredText(PantallaBase.this.font, texto, centroX, y, color);
            }

            @Override
            public void objeto(ItemStack objeto, int x, int y) {
                g.item(objeto, x, y);
            }
        }, ratonX, ratonY);
    }
}

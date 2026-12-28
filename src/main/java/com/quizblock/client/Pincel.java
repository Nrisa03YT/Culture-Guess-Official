package com.quizblock.client;

import net.minecraft.world.item.ItemStack;

/** Lo unico que las pantallas necesitan para dibujar; cada version lo implementa a su manera. */
public interface Pincel {
    void rect(int x1, int y1, int x2, int y2, int color);

    void texto(String texto, int centroX, int y, int color);

    void objeto(ItemStack objeto, int x, int y);
}

package com.quizblock.mixin;

import com.quizblock.AntiTrampas;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Todos los comandos que escribe un jugador pasan por aqui, tenga o no trucos activados. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ComandosMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleChatCommand", at = @At("HEAD"), cancellable = true)
    private void quizblock$antiTrampas(ServerboundChatCommandPacket paquete, CallbackInfo info) {
        if (AntiTrampas.interceptar(player, paquete.command())) info.cancel();
    }

    @Inject(method = "handleSignedChatCommand", at = @At("HEAD"), cancellable = true, require = 0)
    private void quizblock$antiTrampasFirmado(ServerboundChatCommandSignedPacket paquete, CallbackInfo info) {
        if (AntiTrampas.interceptar(player, paquete.command())) info.cancel();
    }
}

package com.quizblock;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Logica del servidor. Habla con el cliente solo con mensajes de sistema (ida)
 * y comandos (vuelta), que se mantienen iguales entre versiones.
 */
public class QuizBlock implements ModInitializer {
    public static final String PREFIJO = "QZB|";

    private record Pendiente(ServerLevel nivel, BlockPos pos, Block bloque, int correcta, long limite) {}

    private final Map<UUID, Pendiente> pendientes = new HashMap<>();
    private final Set<UUID> conMod = new HashSet<>();
    private final Eliminador eliminador = new Eliminador();
    private final Gson gson = new Gson();
    private Config config;
    private Preguntas preguntas;
    private UUID autorizado;

    @Override
    public void onInitialize() {
        Path carpeta = FabricLoader.getInstance().getConfigDir();
        config = Config.cargar(carpeta);
        preguntas = Preguntas.cargar(carpeta);

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
                antesDeRomper(world, player, pos, state));

        ServerLifecycleEvents.SERVER_STARTED.register(eliminador::cargar);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            // Salir del mundo con una pregunta abierta cuenta como fallo
            for (Pendiente q : new ArrayList<>(pendientes.values())) eliminar(server, q.bloque());
            pendientes.clear();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            pendientes.clear();
            conMod.clear();
            eliminador.reiniciar();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            server.execute(() -> {
                conMod.remove(id);
                Pendiente q = pendientes.remove(id);
                if (q != null) eliminar(server, q.bloque());
            });
        });

        // Sin dano mientras respondes: la pantalla no te deja defenderte
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entidad, fuente, cantidad) ->
                !pendientes.containsKey(entidad.getUUID()));

        ServerTickEvents.END_SERVER_TICK.register(this::tick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registros, entorno) -> {
            LiteralArgumentBuilder<CommandSourceStack> raiz = Commands.literal("quizblock");
            raiz.then(Commands.literal("hola").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayer();
                if (p != null) conMod.add(p.getUUID());
                return 1;
            }));
            for (int i = 0; i < 4; i++) {
                final int opcion = i;
                raiz.then(Commands.literal("r" + i).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) responder(ctx.getSource().getServer(), p, opcion);
                    return 1;
                }));
            }
            dispatcher.register(raiz);
        });
    }

    private boolean antesDeRomper(Level world, Player player, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerLevel nivel) || !(player instanceof ServerPlayer p)) return true;
        UUID id = p.getUUID();
        if (id.equals(autorizado)) return true;
        if (p.isCreative() && !config.preguntarEnCreativo) return true;
        if (!config.preguntarEnBloquesInstantaneos && state.getDestroySpeed(nivel, pos) == 0.0F) return true;

        Block bloque = state.getBlock();
        if (eliminador.estaEliminado(bloque)) return true;
        if (pendientes.containsKey(id)) return false;
        if (!conMod.contains(id)) {
            p.sendSystemMessage(Component.literal("\u00a7cNecesitas tener QuizBlock instalado para romper bloques."));
            return false;
        }

        String idBloque = String.valueOf(BuiltInRegistries.BLOCK.getKey(bloque));
        Dificultad dificultad = Dificultad.de(idBloque, config.dificultadPorBloque);
        Preguntas.Mostrada pregunta = preguntas.siguiente(dificultad);
        int segundos = config.segundos(dificultad);
        // Medio segundo de margen para la red
        long limite = System.nanoTime() + segundos * 1_000_000_000L + 500_000_000L;
        pendientes.put(id, new Pendiente(nivel, pos.immutable(), bloque, pregunta.correcta(), limite));

        JsonObject m = new JsonObject();
        m.addProperty("t", "q");
        m.addProperty("bloque", bloque.getDescriptionId());
        m.addProperty("dif", dificultad.ordinal());
        m.addProperty("p", pregunta.texto());
        m.add("o", gson.toJsonTree(pregunta.opciones()));
        m.addProperty("s", segundos);
        enviar(p, m);
        return false;
    }

    private void responder(MinecraftServer server, ServerPlayer p, int opcion) {
        Pendiente q = pendientes.remove(p.getUUID());
        if (q == null) return;
        boolean acierto = System.nanoTime() <= q.limite() && opcion == q.correcta();
        enviarResultado(p, opcion, q.correcta(), acierto);
        if (!acierto) {
            eliminar(server, q.bloque());
        } else if (p.level() == q.nivel() && q.nivel().getBlockState(q.pos()).getBlock() == q.bloque()) {
            autorizado = p.getUUID();
            try {
                p.gameMode.destroyBlock(q.pos());
            } finally {
                autorizado = null;
            }
        }
    }

    private void tick(MinecraftServer server) {
        long ahora = System.nanoTime();
        List<UUID> vencidas = new ArrayList<>();
        pendientes.forEach((id, q) -> {
            if (ahora > q.limite()) vencidas.add(id);
        });
        for (UUID id : vencidas) {
            Pendiente q = pendientes.remove(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) enviarResultado(p, -1, q.correcta(), false);
            eliminar(server, q.bloque());
        }
        eliminador.tick(server);
    }

    private void eliminar(MinecraftServer server, Block bloque) {
        if (eliminador.estaEliminado(bloque)) return;
        eliminador.eliminar(String.valueOf(BuiltInRegistries.BLOCK.getKey(bloque)));
        server.getPlayerList().broadcastSystemMessage(Component.literal("\u00a7c\u2716 ")
                .append(bloque.getName())
                .append(Component.literal("\u00a7c ha sido eliminado del mundo para siempre.")), false);
    }

    private void enviarResultado(ServerPlayer p, int elegida, int correcta, boolean acierto) {
        JsonObject m = new JsonObject();
        m.addProperty("t", "r");
        m.addProperty("e", elegida);
        m.addProperty("c", correcta);
        m.addProperty("ok", acierto);
        enviar(p, m);
    }

    private void enviar(ServerPlayer p, JsonObject m) {
        // Se envia el paquete directamente para que llegue aunque el jugador tenga el chat oculto
        p.connection.send(new ClientboundSystemChatPacket(Component.literal(PREFIJO + gson.toJson(m)), false));
    }
}

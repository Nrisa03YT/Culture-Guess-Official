package com.quizblock;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Logica del servidor. Habla con el cliente solo con mensajes de sistema (ida)
 * y comandos (vuelta), que se mantienen iguales entre versiones.
 */
public class QuizBlock implements ModInitializer {
    public static final String PREFIJO = "QZB|";
    private static final int CORAZONES = 10;

    /** bloque es null en las preguntas de Heart Risk */
    private record Pendiente(ServerLevel nivel, BlockPos pos, Block bloque, Set<String> familia,
                             int correcta, long limite) {}

    private final Map<UUID, Pendiente> pendientes = new HashMap<>();
    // El orden de llegada decide quien es el anfitrion de la sala
    private final Set<UUID> conMod = new LinkedHashSet<>();
    private final Map<UUID, Integer> votos = new HashMap<>();
    private boolean votando;
    private int ticksVoto;
    private final Eliminador eliminador = new Eliminador();
    private final Gson gson = new Gson();
    private final Random azar = new Random();
    private Config config;
    private Preguntas preguntas;
    private DatosMundo datos;
    private UUID autorizado;
    private int contador;

    @Override
    public void onInitialize() {
        Path carpeta = FabricLoader.getInstance().getConfigDir();
        config = Config.cargar(carpeta);
        preguntas = Preguntas.cargar(carpeta);

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
                antesDeRomper(world, player, pos, state));

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            eliminador.cargar(server);
            datos = DatosMundo.cargar(server.getWorldPath(LevelResource.ROOT));
            AntiTrampas.iniciar(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            // Salir del mundo con una pregunta abierta cuenta como fallo
            pendientes.forEach((id, q) -> fallar(server, id, q));
            pendientes.clear();
            if (datos != null) datos.guardar();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            pendientes.clear();
            conMod.clear();
            votos.clear();
            votando = false;
            eliminador.reiniciar();
            datos = null;
            AntiTrampas.detener();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            server.execute(() -> {
                conMod.remove(id);
                votos.remove(id);
                Pendiente q = pendientes.remove(id);
                if (q != null) fallar(server, id, q);
                if (datos != null) datos.guardar();
            });
        });

        // Sin dano mientras respondes o eliges modo de juego
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entidad, fuente, cantidad) -> {
            UUID id = entidad.getUUID();
            if (pendientes.containsKey(id)) return false;
            return datos == null || datos.modo != null || !conMod.contains(id);
        });

        ServerTickEvents.END_SERVER_TICK.register(this::tick);

        // Mientras alguien responde, nadie mas puede usar ni golpear ese tipo de bloque
        UseBlockCallback.EVENT.register((player, world, hand, golpe) ->
                reservado(world, player, golpe.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, lado) ->
                reservado(world, player, pos) ? InteractionResult.FAIL : InteractionResult.PASS);

        CommandRegistrationCallback.EVENT.register((dispatcher, registros, entorno) -> {
            LiteralArgumentBuilder<CommandSourceStack> raiz = Commands.literal("quizblock");
            raiz.then(Commands.literal("hola").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayer();
                if (p != null) {
                    conMod.add(p.getUUID());
                    if (datos != null && datos.modo == null) enviarSala(ctx.getSource().getServer(), p);
                }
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
            raiz.then(Commands.literal("jugar").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayer();
                if (p != null) empezarVotacion(ctx.getSource().getServer(), p);
                return 1;
            }));
            raiz.then(Commands.literal("modo_bloques").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayer();
                if (p != null) votar(ctx.getSource().getServer(), p, 0);
                return 1;
            }));
            for (int i = 0; i < 3; i++) {
                final int opcion = i + 1;
                raiz.then(Commands.literal("modo_corazon" + i).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayer();
                    if (p != null) votar(ctx.getSource().getServer(), p, opcion);
                    return 1;
                }));
            }
            dispatcher.register(raiz);
        });
    }

    /** El anfitrion es el de config/quizblock.json si esta conectado; si no, el primero que entro. */
    private UUID anfitrion(MinecraftServer server) {
        UUID primero = null;
        for (UUID id : conMod) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (p.getName().getString().equalsIgnoreCase(config.anfitrion.strip())) return id;
            if (primero == null) primero = id;
        }
        return primero;
    }

    /** Manda a un jugador la sala de espera o la votacion, segun la fase. */
    private void enviarSala(MinecraftServer server, ServerPlayer p) {
        JsonObject m = new JsonObject();
        if (votando) {
            int[] cuenta = new int[4];
            votos.values().forEach(v -> cuenta[v]++);
            m.addProperty("t", "m");
            m.add("rachas", gson.toJsonTree(new int[] {config.racha(0), config.racha(1), config.racha(2)}));
            m.addProperty("s", (ticksVoto + 19) / 20);
            m.addProperty("dur", config.segundosVotacion());
            m.addProperty("total", conMod.size());
            m.add("v", gson.toJsonTree(cuenta));
            m.addProperty("yo", votos.getOrDefault(p.getUUID(), -1));
        } else {
            UUID jefe = anfitrion(server);
            List<String> nombres = new ArrayList<>();
            String nombreJefe = "";
            for (UUID id : conMod) {
                ServerPlayer otro = server.getPlayerList().getPlayer(id);
                if (otro == null) continue;
                nombres.add(otro.getName().getString());
                if (id.equals(jefe)) nombreJefe = otro.getName().getString();
            }
            m.addProperty("t", "e");
            m.add("j", gson.toJsonTree(nombres));
            m.addProperty("jefe", nombreJefe);
            m.addProperty("puede", p.getUUID().equals(jefe));
        }
        enviar(p, m);
    }

    private void actualizarSala(MinecraftServer server) {
        for (UUID id : conMod) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) enviarSala(server, p);
        }
    }

    private void empezarVotacion(MinecraftServer server, ServerPlayer p) {
        if (datos == null || datos.modo != null || votando || !p.getUUID().equals(anfitrion(server))) return;
        votando = true;
        votos.clear();
        ticksVoto = config.segundosVotacion() * 20;
        anunciar(server, "\u00a7e\u00a1Comienza la votaci\u00f3n del modo de juego!");
        actualizarSala(server);
    }

    private void votar(MinecraftServer server, ServerPlayer p, int opcion) {
        if (datos == null || datos.modo != null || !votando || !conMod.contains(p.getUUID())) return;
        votos.put(p.getUUID(), opcion);
        if (votos.keySet().containsAll(conMod)) cerrarVotacion(server);
        else actualizarSala(server);
    }

    /** El modo se decide una sola vez por mundo. */
    private void cerrarVotacion(MinecraftServer server) {
        Votacion.Resultado r = Votacion.contar(votos.values(), azar);
        votando = false;
        votos.clear();
        datos.modo = r.corazon() ? DatosMundo.CORAZON : DatosMundo.BLOQUES;
        datos.dificultadCorazon = r.dificultad();
        datos.guardar();

        String nombre = r.corazon()
                ? "Heart Risk (" + new String[] {"F\u00e1cil", "Normal", "Dif\u00edcil"}[r.dificultad()] + ")"
                : "Block Unlock";
        anunciar(server, "\u00a7eVotos: \u00a7fBlock Unlock " + r.paraBloques() + " - Heart Risk " + r.paraCorazon());
        anunciar(server, "\u00a7eModo de juego: \u00a7f" + nombre
                + (r.empate() ? " \u00a77(empate, elegido al azar)" : ""));
        JsonObject m = new JsonObject();
        m.addProperty("t", "mx");
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (conMod.contains(p.getUUID())) enviar(p, m);
        }
    }

    private void tickSala(MinecraftServer server) {
        if (conMod.isEmpty()) {
            votando = false;
            votos.clear();
            return;
        }
        if (votando) {
            ticksVoto--;
            if (ticksVoto <= 0 || votos.keySet().containsAll(conMod)) {
                cerrarVotacion(server);
                return;
            }
        }
        if (contador % 10 == 0) actualizarSala(server);
    }

    private static String idDe(Block bloque) {
        return String.valueOf(BuiltInRegistries.BLOCK.getKey(bloque));
    }

    /** Otro jugador esta respondiendo por este tipo de bloque. */
    private boolean enDisputa(String idBloque, UUID yo) {
        for (Map.Entry<UUID, Pendiente> e : pendientes.entrySet()) {
            if (!e.getKey().equals(yo) && e.getValue().familia().contains(idBloque)) return true;
        }
        return false;
    }

    private boolean reservado(Level world, Player player, BlockPos pos) {
        if (!(world instanceof ServerLevel nivel) || !(player instanceof ServerPlayer p) || p.isSpectator()) return false;
        if (pendientes.isEmpty() || !enDisputa(idDe(nivel.getBlockState(pos).getBlock()), p.getUUID())) return false;
        avisarDisputas(nivel.getServer(), p);
        return true;
    }

    /** Aviso sobre la barra de objetos: quien quiere desbloquear que. */
    private void avisarDisputas(MinecraftServer server, ServerPlayer destino) {
        MutableComponent aviso = null;
        for (Map.Entry<UUID, Pendiente> e : pendientes.entrySet()) {
            Block bloque = e.getValue().bloque();
            if (bloque == null || e.getKey().equals(destino.getUUID())) continue;
            ServerPlayer quien = server.getPlayerList().getPlayer(e.getKey());
            if (quien == null) continue;
            MutableComponent parte = Component.literal("")
                    .append(quien.getName())
                    .append(Component.literal("\u00a7e quiere desbloquear "))
                    .append(bloque.getName());
            aviso = aviso == null ? parte : aviso.append(Component.literal("\u00a77  |  ")).append(parte);
        }
        if (aviso != null) destino.connection.send(new ClientboundSystemChatPacket(aviso, true));
    }

    private void avisarATodos(MinecraftServer server) {
        for (UUID id : conMod) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) avisarDisputas(server, p);
        }
    }

    private boolean antesDeRomper(Level world, Player player, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerLevel nivel) || !(player instanceof ServerPlayer p)) return true;
        if (datos == null || DatosMundo.CORAZON.equals(datos.modo)) return true;
        UUID id = p.getUUID();
        if (id.equals(autorizado)) return true;
        if (p.isCreative() && !config.preguntarEnCreativo) return true;
        if (pendientes.containsKey(id)) return false;
        if (!conMod.contains(id)) {
            p.sendSystemMessage(Component.literal("\u00a7cNecesitas tener QuizBlock instalado para romper bloques."));
            return false;
        }
        if (datos.modo == null) return false;

        Block bloque = state.getBlock();
        String idBloque = idDe(bloque);
        if (enDisputa(idBloque, id)) {
            avisarDisputas(nivel.getServer(), p);
            return false;
        }
        if (datos.desbloqueados.contains(idBloque) || eliminador.estaEliminado(bloque)) return true;
        if (!config.preguntarEnBloquesInstantaneos && state.getDestroySpeed(nivel, pos) == 0.0F) return true;

        Dificultad dificultad = Dificultad.de(idBloque, config.dificultadPorBloque);
        preguntar(p, dificultad, nivel, pos.immutable(), bloque);
        return false;
    }

    private void preguntar(ServerPlayer p, Dificultad dificultad, ServerLevel nivel, BlockPos pos, Block bloque) {
        Preguntas.Mostrada pregunta = preguntas.siguiente(dificultad);
        int segundos = config.segundos(dificultad);
        // Medio segundo de margen para la red
        long limite = System.nanoTime() + segundos * 1_000_000_000L + 500_000_000L;
        Set<String> familia = bloque == null ? Set.of() : Eliminador.relacionados(idDe(bloque));
        pendientes.put(p.getUUID(), new Pendiente(nivel, pos, bloque, familia, pregunta.correcta(), limite));

        JsonObject m = new JsonObject();
        m.addProperty("t", "q");
        m.addProperty("bloque", bloque == null ? "" : bloque.getDescriptionId());
        m.addProperty("md", datos.dificultadCorazon);
        m.addProperty("vidas", Math.max(1, config.corazonesPorFallo));
        m.addProperty("dif", dificultad.ordinal());
        m.addProperty("p", pregunta.texto());
        m.add("o", gson.toJsonTree(pregunta.opciones()));
        m.addProperty("s", segundos);
        if (bloque == null) {
            DatosMundo.Jugador j = datos.jugador(p.getUUID().toString());
            // Sin corazones perdidos no hay nada que recuperar, asi que no se muestra la racha
            m.addProperty("racha", j.racha);
            m.addProperty("meta", j.perdidos > 0 ? config.racha(datos.dificultadCorazon) : 0);
        }
        enviar(p, m);
        if (bloque != null) avisarATodos(nivel.getServer());
    }

    private void acertarCorazon(MinecraftServer server, ServerPlayer p) {
        DatosMundo.Jugador j = datos.jugador(p.getUUID().toString());
        int meta = config.racha(datos.dificultadCorazon);
        boolean faltaban = j.perdidos > 0;
        boolean recupera = Corazones.acierto(j, meta);
        datos.guardar();

        JsonObject m = new JsonObject();
        m.addProperty("t", "rc");
        m.addProperty("racha", j.racha);
        m.addProperty("meta", faltaban ? meta : 0);
        m.addProperty("rec", recupera);
        enviar(p, m);
        if (recupera) {
            aplicarCorazones(server, p, j);
            p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 2.0F));
            server.getPlayerList().broadcastSystemMessage(Component.literal("\u00a7a\u2764 ")
                    .append(p.getName())
                    .append(Component.literal("\u00a7a recuper\u00f3 un coraz\u00f3n con " + meta + " aciertos seguidos.")),
                    false);
        }
    }

    private void responder(MinecraftServer server, ServerPlayer p, int opcion) {
        Pendiente q = pendientes.remove(p.getUUID());
        if (q == null) return;
        boolean acierto = System.nanoTime() <= q.limite() && opcion == q.correcta();
        // Va antes del resultado para que la pantalla ya sepa la racha
        if (acierto && q.bloque() == null) acertarCorazon(server, p);
        enviarResultado(p, opcion, q.correcta(), acierto);
        if (!acierto) {
            fallar(server, p.getUUID(), q);
        } else if (q.bloque() != null) {
            desbloquear(server, q.bloque());
            if (p.level() == q.nivel() && q.nivel().getBlockState(q.pos()).getBlock() == q.bloque()) {
                autorizado = p.getUUID();
                try {
                    p.gameMode.destroyBlock(q.pos());
                } finally {
                    autorizado = null;
                }
            }
        }
    }

    private void desbloquear(MinecraftServer server, Block bloque) {
        if (eliminador.estaEliminado(bloque)) return;
        String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(bloque));
        datos.desbloqueados.addAll(Eliminador.relacionados(id));
        datos.guardar();
        server.getPlayerList().broadcastSystemMessage(Component.literal("\u00a7a\u2714 ")
                .append(bloque.getName())
                .append(Component.literal("\u00a7a desbloqueado para siempre.")), false);
    }

    private void fallar(MinecraftServer server, UUID id, Pendiente q) {
        if (datos == null) return;
        if (q.bloque() != null) {
            String idBloque = String.valueOf(BuiltInRegistries.BLOCK.getKey(q.bloque()));
            // Si otro jugador ya lo desbloqueo, no se elimina
            if (!datos.desbloqueados.contains(idBloque)) eliminar(server, q.bloque());
        } else {
            Corazones.fallo(datos.jugador(id.toString()), Math.max(1, config.corazonesPorFallo));
            datos.guardar();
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
            fallar(server, id, q);
        }
        eliminador.tick(server);
        if (datos == null) return;

        contador++;
        // La barra de accion se borra sola: se repite mientras dure la pregunta
        if (contador % 20 == 0 && !pendientes.isEmpty()) avisarATodos(server);
        if (contador % 5 == 0) AntiTrampas.vigilar(server, datos);
        if (datos.modo == null) {
            tickSala(server);
            return;
        }
        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
            if (conMod.contains(p.getUUID()) && DatosMundo.CORAZON.equals(datos.modo)) tickCorazon(server, p);
        }
        if (contador % 600 == 0 && DatosMundo.CORAZON.equals(datos.modo)) datos.guardar();
    }

    private void tickCorazon(MinecraftServer server, ServerPlayer p) {
        if (!p.isAlive()) return;
        DatosMundo.Jugador j = datos.jugador(p.getUUID().toString());
        aplicarCorazones(server, p, j);
        if (!p.isAlive() || p.isSpectator() || p.isSleeping() || (p.isCreative() && !config.preguntarEnCreativo)) return;
        if (pendientes.containsKey(p.getUUID())) return;

        // El tiempo solo corre mientras juegas y se guarda al salir
        if (j.ticks <= 0 || j.ticks > config.maximoTicks()) j.ticks = siguienteEspera();
        j.ticks--;
        if (j.ticks <= 0) {
            // Se sortea ya la siguiente; empieza a contar cuando respondas esta
            j.ticks = siguienteEspera();
            Dificultad d = switch (datos.dificultadCorazon) {
                case 0 -> Dificultad.FACIL;
                case 1 -> Dificultad.INTERMEDIO;
                default -> azar.nextBoolean() ? Dificultad.DIFICIL : Dificultad.MUY_DIFICIL;
            };
            preguntar(p, d, (ServerLevel) p.level(), BlockPos.ZERO, null);
        }
    }

    private int siguienteEspera() {
        return Corazones.intervalo(config.esperaTicks(), config.maximoTicks(), azar);
    }

    /** Ajusta la vida maxima. Al perder el ultimo corazon mueres y vuelves a tener los diez. */
    private void aplicarCorazones(MinecraftServer server, ServerPlayer p, DatosMundo.Jugador j) {
        boolean sinCorazones = j.perdidos >= CORAZONES;
        if (sinCorazones) j.perdidos = 0;
        double maximo = 2.0 * (CORAZONES - j.perdidos);
        AttributeInstance vida = p.getAttribute(Attributes.MAX_HEALTH);
        if (vida != null && vida.getBaseValue() != maximo) vida.setBaseValue(maximo);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (sinCorazones) {
            datos.guardar();
            server.getPlayerList().broadcastSystemMessage(Component.literal("\u00a7c\u2764 ")
                    .append(p.getName())
                    .append(Component.literal("\u00a7c se qued\u00f3 sin corazones en Heart Risk.")), false);
            p.setHealth(0.0F);
            p.die(p.damageSources().genericKill());
        }
    }

    private void eliminar(MinecraftServer server, Block bloque) {
        if (eliminador.estaEliminado(bloque)) return;
        eliminador.eliminar(String.valueOf(BuiltInRegistries.BLOCK.getKey(bloque)));
        server.getPlayerList().broadcastSystemMessage(Component.literal("\u00a7c\u2716 ")
                .append(bloque.getName())
                .append(Component.literal("\u00a7c ha sido eliminado del mundo para siempre.")), false);
    }

    private void anunciar(MinecraftServer server, String texto) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(texto), false);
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

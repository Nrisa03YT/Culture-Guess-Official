package com.quizblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hace que los bloques eliminados no existan: ni colocados, ni en inventarios, ni tirados.
 * El trabajo se reparte entre ticks para no congelar el juego.
 */
public class Eliminador {
    private static final int BLOQUES_POR_TICK = 3000;
    private static final int SECCIONES_POR_TICK = 48;
    private static final int CHUNKS_POR_JUGADOR = 24;

    private final Set<String> ids = new LinkedHashSet<>();
    private final Set<Block> bloques = new HashSet<>();
    private final Set<Item> items = new HashSet<>();
    private final Map<UUID, Integer> cursores = new HashMap<>();
    private final List<int[]> espiral = new ArrayList<>();
    private Path archivo;
    private int radio = -1;
    private int ticks;
    private int presupuesto;
    private int secciones;

    public void cargar(MinecraftServer server) {
        reiniciar();
        archivo = server.getWorldPath(LevelResource.ROOT).resolve("quizblock_eliminados.txt");
        if (!Files.exists(archivo)) return;
        try {
            for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
                if (!linea.isBlank()) registrar(linea.trim());
            }
        } catch (IOException e) {
            System.err.println("[QuizBlock] No se pudo leer la lista de eliminados: " + e);
        }
    }

    public void reiniciar() {
        ids.clear();
        bloques.clear();
        items.clear();
        cursores.clear();
        archivo = null;
    }

    public boolean estaEliminado(Block b) {
        return bloques.contains(b);
    }

    public void eliminar(String id) {
        for (String parte : Dificultad.familia(id)) registrar(parte);
        cursores.clear();
        if (archivo == null) return;
        try {
            Files.write(archivo, ids, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[QuizBlock] No se pudo guardar la lista de eliminados: " + e);
        }
    }

    private void registrar(String id) {
        Block b = buscar(id);
        if (b == null) return;
        ids.add(id);
        bloques.addAll(mismoObjeto(b));
        Item item = b.asItem();
        if (item != Items.AIR) items.add(item);
    }

    private static Block buscar(String id) {
        for (Block b : BuiltInRegistries.BLOCK) {
            if (String.valueOf(BuiltInRegistries.BLOCK.getKey(b)).equals(id)) return b;
        }
        return null;
    }

    /** El bloque y sus variantes que comparten objeto: antorcha de pared, cartel de pared, etc. */
    private static Set<Block> mismoObjeto(Block bloque) {
        Set<Block> grupo = new HashSet<>();
        grupo.add(bloque);
        Item item = bloque.asItem();
        if (item != Items.AIR) {
            for (Block otro : BuiltInRegistries.BLOCK) {
                if (otro.asItem() == item) grupo.add(otro);
            }
        }
        return grupo;
    }

    /** Ids de todo lo que se elimina o desbloquea junto con un bloque. */
    public static Set<String> relacionados(String id) {
        Set<String> resultado = new LinkedHashSet<>();
        for (String parte : Dificultad.familia(id)) {
            Block b = buscar(parte);
            if (b == null) continue;
            for (Block otro : mismoObjeto(b)) resultado.add(String.valueOf(BuiltInRegistries.BLOCK.getKey(otro)));
        }
        return resultado;
    }

    public void tick(MinecraftServer server) {
        if (bloques.isEmpty()) return;
        ticks++;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) limpiarInventarios(p);
        if (ticks % 5 == 0) limpiarTirados(server);

        prepararEspiral(server.getPlayerList().getViewDistance() + 1);
        presupuesto = BLOQUES_POR_TICK;
        secciones = SECCIONES_POR_TICK;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel nivel = (ServerLevel) p.level();
            int cursor = cursores.getOrDefault(p.getUUID(), 0);
            for (int n = 0; n < CHUNKS_POR_JUGADOR && presupuesto > 0 && secciones > 0; n++) {
                int[] d = espiral.get(cursor % espiral.size());
                int cx = (p.getBlockX() >> 4) + d[0];
                int cz = (p.getBlockZ() >> 4) + d[1];
                LevelChunk chunk = nivel.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null && !limpiarChunk(nivel, chunk, cx, cz)) break;
                cursor = (cursor + 1) % espiral.size();
            }
            cursores.put(p.getUUID(), cursor);
        }
    }

    private void prepararEspiral(int nuevo) {
        if (nuevo == radio) return;
        radio = nuevo;
        espiral.clear();
        for (int x = -radio; x <= radio; x++) {
            for (int z = -radio; z <= radio; z++) espiral.add(new int[] {x, z});
        }
        espiral.sort(Comparator.comparingInt((int[] d) -> d[0] * d[0] + d[1] * d[1]));
    }

    /** Devuelve false si se acabo el presupuesto y hay que seguir en el siguiente tick. */
    private boolean limpiarChunk(ServerLevel nivel, LevelChunk chunk, int cx, int cz) {
        LevelChunkSection[] lista = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < lista.length; i++) {
            LevelChunkSection s = lista[i];
            if (s.hasOnlyAir() || !s.getStates().maybeHas(e -> bloques.contains(e.getBlock()))) continue;
            secciones--;
            int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState estado = s.getBlockState(x, y, z);
                        if (!bloques.contains(estado.getBlock())) continue;
                        if (presupuesto <= 0) return false;
                        pos.set((cx << 4) + x, y0 + y, (cz << 4) + z);
                        // 2 = avisar al cliente, 16 = no provocar reacciones en cadena
                        nivel.setBlock(pos, estado.getFluidState().createLegacyBlock(), 2 | 16);
                        presupuesto--;
                    }
                }
            }
        }
        return true;
    }

    private boolean prohibido(ItemStack stack) {
        return !stack.isEmpty() && items.contains(stack.getItem());
    }

    private void limpiarInventarios(ServerPlayer p) {
        var inventario = p.getInventory();
        for (int i = 0; i < inventario.getContainerSize(); i++) {
            if (prohibido(inventario.getItem(i))) inventario.setItem(i, ItemStack.EMPTY);
        }
        var ender = p.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) {
            if (prohibido(ender.getItem(i))) ender.setItem(i, ItemStack.EMPTY);
        }
        // Cofres abiertos, resultado de crafteo, aldeanos y lo que lleve en el cursor
        for (Slot slot : p.containerMenu.slots) {
            if (prohibido(slot.getItem())) slot.set(ItemStack.EMPTY);
        }
        if (prohibido(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
    }

    private void limpiarTirados(MinecraftServer server) {
        for (ServerLevel nivel : server.getAllLevels()) {
            List<Entity> fuera = new ArrayList<>();
            for (Entity e : nivel.getAllEntities()) {
                if (e instanceof ItemEntity item && prohibido(item.getItem())) fuera.add(e);
            }
            fuera.forEach(Entity::discard);
        }
    }
}

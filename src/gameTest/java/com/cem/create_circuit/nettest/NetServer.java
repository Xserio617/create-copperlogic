package com.cem.create_circuit.nettest;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.TableBlock;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.IOException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The server's side of the multiplayer check. The clients ask it with "/nettest number words"; the answer is what the
 * server really has, for comparing. Only there when the server was started for this.
 */
@EventBusSubscriber(modid = CreateCircuit.MOD_ID)
public final class NetServer {

    static final BlockPos TABLE = new BlockPos(100, -60, 103), BOARD = new BlockPos(102, -59, 103),
            KEYS = new BlockPos(98, -60, 103), COMPUTER = new BlockPos(97, -60, 103), GUARDED = new BlockPos(3, -60, 3);
    static final int FREE_COST = 77; // not the default, so that a client that has it got it from the server
    private static final TreeSet<String> MARKS = new TreeSet<>();

    private NetServer() {
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        if (!"server".equals(System.getProperty("create_circuit.net"))) {
            return;
        }
        Config.FREE_COST.set(FREE_COST);
        Config.SPEC.save(); // clients get the file
        event.getServer().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, event.getServer());
        // spawn protection only works once there is an operator
        event.getServer().getPlayerList().op(new GameProfile(UUID.nameUUIDFromBytes(new byte[]{1}), "Owner"));
        CreateCircuit.LOGGER.info("NET server ready, a {} for {} players", event.getServer().getClass().getSimpleName(), event.getServer().getMaxPlayers());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        if ("server".equals(System.getProperty("create_circuit.net"))) {
            event.getDispatcher().register(Commands.literal("nettest").then(Commands.argument("words", StringArgumentType.greedyString()).executes(c -> {
                String[] w = StringArgumentType.getString(c, "words").split(" ");
                ServerPlayer player = c.getSource().getPlayerOrException();
                String answer = answer(player, w);
                CreateCircuit.LOGGER.info("NET server {} {} -> {}", player.getScoreboardName(), String.join(" ", w), answer);
                player.sendSystemMessage(Component.literal("NET#" + w[0] + " " + answer));
                return 1;
            })));
        }
    }

    private static String answer(ServerPlayer player, String[] w) {
        ServerLevel level = player.serverLevel();
        switch (w[1]) {
            case "setup" -> {
                for (BlockPos p : BlockPos.betweenClosed(94, -60, 96, 108, -50, 108)) {
                    level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(TABLE, Reg.TABLE.get().defaultBlockState());
                level.setBlockAndUpdate(BOARD.south(), Blocks.STONE.defaultBlockState());
                return "ok";
            }
            case "stand" -> {
                player.teleportTo(level, 100.5 + Integer.parseInt(w[2]), -60, 100.5, 0, 20);
                player.setGameMode(GameType.byName(w[3]));
                return "ok";
            }
            case "tp" -> {
                player.teleportTo(level, Double.parseDouble(w[2]), -60, Double.parseDouble(w[3]), 0, 20);
                return "ok";
            }
            case "ids" -> {
                return ids();
            }
            case "config" -> {
                return "" + Config.FREE_COST.get();
            }
            case "give" -> {
                Item item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(w[2]));
                player.getInventory().setItem(player.getInventory().selected, new ItemStack(item));
                return "ok";
            }
            case "finish" -> { // skips the workshop: the design in hand becomes a board
                CircuitRef ref = player.getInventory().items.stream().filter(s -> s.is(Reg.PCB_DESIGN.get())).findFirst().orElseThrow().get(Reg.CIRCUIT.get());
                player.getInventory().clearContent();
                player.getInventory().setItem(player.getInventory().selected, Reg.finished(ref));
                return ref.id();
            }
            case "computer" -> {
                level.setBlockAndUpdate(KEYS, Reg.KEYBOARD.get().defaultBlockState());
                level.setBlockAndUpdate(COMPUTER, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.UP));
                CircuitHostEntity host = (CircuitHostEntity) level.getBlockEntity(COMPUTER);
                host.setCard(0, Reg.example(w[2]));
                host.energy().receiveEnergy(Integer.MAX_VALUE, false);
                return "ok";
            }
            case "board" -> {
                return board(level, "computer".equals(w[2]) ? COMPUTER : BOARD);
            }
            case "ports" -> {
                CircuitHostEntity host = (CircuitHostEntity) level.getBlockEntity(BOARD);
                return HexFormat.of().formatHex(host.runner(0).ports());
            }
            case "signal" -> {
                return "" + level.getBestNeighborSignal(BOARD.north());
            }
            case "drafts" -> {
                return drafts(level, "guarded".equals(w[2]) ? GUARDED : TABLE);
            }
            case "known" -> {
                return "" + (DesignLibrary.get(player.server).bytes(w[2]) != null);
            }
            case "guarded" -> {
                level.setBlockAndUpdate(GUARDED, Reg.TABLE.get().defaultBlockState());
                return "protected=" + !level.mayInteract(player, GUARDED);
            }
            case "items" -> {
                return items(level);
            }
            case "clear" -> {
                player.server.getPlayerList().getPlayers().forEach(p -> p.getInventory().clearContent());
                level.getAllEntities().forEach(e -> {
                    if (e instanceof ItemEntity) {
                        e.discard();
                    }
                });
                return "ok";
            }
            case "hands" -> {
                player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY);
                return "ok";
            }
            case "mark" -> {
                MARKS.add(w[2]);
                return "ok";
            }
            case "marked" -> {
                return "" + MARKS.contains(w[2]);
            }
            case "stop" -> {
                player.server.halt(false);
                return "ok";
            }
            default -> {
                return "unknown";
            }
        }
    }

    /** Raw numbers of everything the mod registers; they differ when the registries of the two sides do. */
    static String ids() {
        int hash = 1, count = 0;
        for (var registry : java.util.List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK_ENTITY_TYPE, BuiltInRegistries.DATA_COMPONENT_TYPE,
                BuiltInRegistries.SOUND_EVENT, BuiltInRegistries.FLUID)) {
            Map<String, Integer> numbers = new TreeMap<>();
            number(registry, numbers);
            count += numbers.size();
            hash = 31 * hash + numbers.hashCode();
        }
        return count + ":" + hash;
    }

    private static <T> void number(net.minecraft.core.Registry<T> registry, Map<String, Integer> out) {
        for (T t : registry) {
            if (registry.getKey(t).getNamespace().equals(CreateCircuit.MOD_ID)) {
                out.put(registry.getKey(t).toString(), registry.getId(t));
            }
        }
    }

    private static String board(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CircuitHostEntity host)) {
            return "none";
        }
        BoardRunner r = host.runner(0);
        String text = "";
        for (Sim.Cell c : r.running() ? r.screens() : java.util.List.<Sim.Cell>of()) {
            text += HexFormat.of().formatHex(c.memory());
        }
        return r.ref().id() + " " + r.status() + " " + HexFormat.of().formatHex(r.panel()) + (text.isEmpty() ? "" : " " + Integer.toHexString(text.hashCode()));
    }

    private static String drafts(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TableBlock.Entity table)) {
            return "none";
        }
        StringBuilder out = new StringBuilder();
        table.drafts().forEach((name, data) -> {
            try {
                out.append(out.isEmpty() ? "" : ";").append(name).append('=').append(Design.fromBytes(data).hash());
            } catch (IOException e) {
                out.append(name).append("=unreadable");
            }
        });
        return out.isEmpty() ? "empty" : out.toString();
    }

    /** Boards and tables of the mod lying around or carried, by all players. */
    private static String items(ServerLevel level) {
        int boards = 0, tables = 0, drawings = 0;
        java.util.List<ItemStack> all = new java.util.ArrayList<>();
        level.getAllEntities().forEach(e -> {
            if (e instanceof ItemEntity i) {
                all.add(i.getItem());
            }
        });
        level.getServer().getPlayerList().getPlayers().forEach(p -> all.addAll(p.getInventory().items));
        for (ItemStack s : all) {
            boards += s.is(Reg.DRILLED_PCB.get()) ? s.getCount() : 0;
            tables += s.is(Reg.TABLE_ITEM.get()) ? s.getCount() : 0;
            drawings += s.getOrDefault(Reg.DRAWINGS.get(), java.util.List.of()).size();
        }
        return "boards=" + boards + " tables=" + tables + " drawings=" + drawings;
    }
}

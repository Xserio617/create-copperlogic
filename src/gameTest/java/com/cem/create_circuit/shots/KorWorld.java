package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.*;
import com.cem.create_circuit.world.*;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerItem;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerServerHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A hall with a big Tone Screen, six speakers and a remote for the game of build/doom/doom.txt; see tools/world.sh. */
final class KorWorld {
    static final String NAME = "16-bit FPS";
    private static final int F = -60;
    private static final Direction OUT = Direction.SOUTH;
    private static final BlockPos RACK = new BlockPos(4, F + 2, 0), CHEST = new BlockPos(3, F + 1, 6);
    /** W, S, A, D, space and shift of the Linked Controller: forward, back, left, right, fire, use. */
    private static final List<String> DYES = List.of("lime", "green", "yellow", "orange", "red", "blue");
    /** Instrument and bus channel of each speaker: melody, fifth, bass; kick, snare, noises of the game. */
    private static final int[][] SPEAKERS = {{13, 2}, {13, 3}, {12, 4}, {1, 5}, {2, 6}, {SpeakerBlock.BY_CHANNEL, 0}};

    private KorWorld() {
    }

    private static void fill(ServerLevel l, int x, int y, int z, int x2, int y2, int z2, Block b) {
        for (BlockPos p : BlockPos.betweenClosed(x, F + y, z, x2, F + y2, z2)) {
            l.setBlockAndUpdate(p, b.defaultBlockState());
        }
    }

    private static BlockPos speaker(int i) {
        return new BlockPos(i < 3 ? 4 : -5, F + 4 + i % 3, 0);
    }

    private static ItemStack remote() {
        ItemStack s = AllItems.LINKED_CONTROLLER.asStack();
        List<ItemStack> slots = new ArrayList<>();
        for (String dye : DYES) {
            for (int i = 0; i < 2; i++) {
                slots.add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(dye + "_dye"))));
            }
        }
        s.set(AllDataComponents.LINKED_CONTROLLER_ITEMS, ItemContainerContents.fromItems(slots));
        return s;
    }

    private static void build(ServerLevel l) {
        l.setDayTime(18000);
        fill(l, -10, -1, -3, 9, 9, 15, Blocks.BLACK_CONCRETE);
        fill(l, -9, 0, -2, 8, 0, 14, Blocks.DEEPSLATE_TILES);
        fill(l, -9, 1, -2, 8, 8, 14, Blocks.AIR);
        fill(l, -9, 1, -2, 8, 8, -1, Blocks.DEEPSLATE_TILES);
        // copper walls with lamps, embers under the glass on both sides of the way
        for (int z : new int[]{2, 6, 10, 14}) {
            fill(l, -9, 1, z, -9, 8, z, Blocks.POLISHED_BASALT);
            fill(l, 8, 1, z, 8, 8, z, Blocks.POLISHED_BASALT);
        }
        for (int z : new int[]{4, 8, 12}) {
            for (int x : new int[]{-10, 9}) {
                fill(l, x, 1, z - 1, x, 7, z + 1, Blocks.WAXED_EXPOSED_CUT_COPPER);
                fill(l, x, 3, z, x, 5, z, Blocks.SHROOMLIGHT);
            }
        }
        for (int x : new int[]{-6, 5}) {
            fill(l, x, -1, 2, x, -1, 13, Blocks.MAGMA_BLOCK);
            fill(l, x, 0, 2, x, 0, 13, Blocks.ORANGE_STAINED_GLASS);
        }
        fill(l, -3, 0, 7, 2, 0, 13, Blocks.WAXED_CUT_COPPER);
        for (int x = -7; x <= 6; x += 3) {
            for (int z = 2; z <= 14; z += 3) {
                l.setBlockAndUpdate(new BlockPos(x, F + 7, z), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
            }
        }

        // the picture, the computer at its right edge, speakers on both sides
        fill(l, -5, 1, 0, 5, 1, 0, Blocks.POLISHED_BLACKSTONE);
        fill(l, -5, 2, 0, -5, 3, 0, Blocks.POLISHED_BLACKSTONE);
        fill(l, 4, 3, 0, 4, 3, 0, Blocks.POLISHED_BLACKSTONE);
        for (BlockPos p : BlockPos.betweenClosed(-4, F + 2, 0, 3, F + 6, 0)) {
            l.setBlockAndUpdate(p, Reg.TONE_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, OUT));
        }
        l.setBlockAndUpdate(RACK, Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, OUT));
        l.setBlockAndUpdate(RACK.east(), Reg.CREATIVE_BATTERY.get().defaultBlockState());
        for (int i = 0; i < 6; i++) {
            l.setBlockAndUpdate(speaker(i), Reg.SPEAKER.get().defaultBlockState().setValue(SpeakerBlock.FACING, OUT));
            ((SpeakerBlock.Entity) l.getBlockEntity(speaker(i))).configure(SPEAKERS[i][0], SPEAKERS[i][1], 2);
        }
        // the cable runs inside the wall: up behind the right speakers, over the picture, down behind the left ones
        List<BlockPos> cable = new ArrayList<>();
        for (int y = 2; y <= 7; y++) {
            cable.add(new BlockPos(4, F + y, -1));
        }
        for (int x = 3; x >= -5; x--) {
            cable.add(new BlockPos(x, F + 7, -1));
        }
        for (int y = 6; y >= 4; y--) {
            cable.add(new BlockPos(-5, F + y, -1));
        }
        for (int round = 0; round < 2; round++) {
            cable.forEach(p -> WorldShots.placeCable(l, p));
        }
        for (int i = 0; i < 6; i++) {
            for (int post = 0; post < 2; post++) {
                PowerGrids.connect(l.getBlockEntity(i == 0 ? RACK.east() : speaker(i == 3 ? 2 : i == 4 ? 3 : i - 1)), post, l.getBlockEntity(speaker(i)), post, WireKind.CORD);
            }
        }

        CircuitHostEntity rack = (CircuitHostEntity) l.getBlockEntity(RACK);
        try {
            Design d = Design.fromText(Files.readString(Path.of("../build/doom/doom.txt")));
            DesignLibrary lib = DesignLibrary.get(l.getServer());
            rack.setCard(0, Reg.finished(CircuitRef.of(lib.add(d), d, lib)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        rack.energy().receiveEnergy(200_000, false);

        l.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, OUT));
        ((ChestBlockEntity) l.getBlockEntity(CHEST)).setItem(13, remote());
        l.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, l.getServer());
        l.setDefaultSpawnPos(new BlockPos(-1, F + 1, 8), 180);
    }

    private static void stand(ServerPlayer p, double z) {
        WorldShots.look(p, p.serverLevel(), new Vec3(0, F + 1, z), new Vec3(0, F + 4.5, 0));
    }

    private static void press(ServerPlayer p, boolean down, int... keys) {
        for (int k : keys) {
            LinkedControllerServerHandler.receivePressed(p.serverLevel(), p.blockPosition(), p.getUUID(),
                    List.of(LinkedControllerItem.toFrequency(p.getInventory().getItem(0), k)), down);
        }
    }

    private static void report(ServerPlayer p, String when) {
        for (int i = 0; i < 6; i++) {
            var e = (SpeakerBlock.Entity) p.serverLevel().getBlockEntity(speaker(i));
            CreateCircuit.LOGGER.info("KOR {} speaker {} channel {} on {} played {}", when, i, SPEAKERS[i][1], e.powered(), e.played());
        }
        var r = ((CircuitHostEntity) p.serverLevel().getBlockEntity(RACK)).runner(0);
        CreateCircuit.LOGGER.info("KOR {} card {} needs {} FE, {} us", when, r.status(), r.demand(), Budget.usedMicros());
    }

    /** The packed world as a player finds it: nothing is built, the remote of the inventory starts the game. */
    static void check(List<Shots.Shot> all) {
        java.util.function.Consumer<net.minecraft.client.Minecraft> none = mc -> {
        };
        all.add(new Shots.Shot("kor_open_title", p -> CreateCircuit.LOGGER.info("KOR opened at {} with {}", p.position(), p.getInventory().getItem(0)), none, 60));
        all.add(new Shots.Shot("kor_open_play", p -> press(p, true, 4), none, 30));
        all.add(new Shots.Shot("kor_open_walk", p -> {
            press(p, false, 4);
            press(p, true, 0);
            report(p, "opened");
        }, none, 40));
    }

    static void add(List<Shots.Shot> all) {
        java.util.function.Consumer<net.minecraft.client.Minecraft> none = mc -> {
        };
        all.add(new Shots.Shot("kor_hall", p -> {
            build(p.serverLevel());
            p.getInventory().setItem(0, remote());
            p.getInventory().selected = 0;
            stand(p, 12);
        }, none, 80));
        all.add(new Shots.Shot("kor_start", p -> {
            press(p, true, 4);
            stand(p, 7);
        }, none, 5));
        all.add(new Shots.Shot("kor_room", p -> press(p, false, 4), none, 30));
        all.add(new Shots.Shot("kor_walk", p -> press(p, true, 0), none, 50));
        all.add(new Shots.Shot("kor_fire", p -> press(p, true, 4), none, 1));
        all.add(new Shots.Shot("kor_turn", p -> {
            press(p, false, 0, 4);
            press(p, true, 2);
            report(p, "played");
        }, none, 10));
        all.add(new Shots.Shot("kor_side", p -> {
            press(p, false, 2);
            WorldShots.look(p, p.serverLevel(), new Vec3(-6.5, F + 1, 10), new Vec3(1, F + 3.5, 0));
        }, none, 30));
        all.add(new Shots.Shot("kor_zz_start", p -> {
            // a new game for the player
            CircuitHostEntity rack = (CircuitHostEntity) p.serverLevel().getBlockEntity(RACK);
            ItemStack card = rack.card(0).copy();
            rack.setCard(0, ItemStack.EMPTY);
            rack.setCard(0, card);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            stand(p, 8);
        }, none, 60));
    }
}

package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.item.RefillableItem;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Readout;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.logic.wrench.Wrench;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.RackBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.Side;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Checks the blocks in a real server world, with Create installed. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldTests {

    static final String ROOM = "empty";

    // helpers

    static CircuitHostEntity board(GameTestHelper t, BlockPos pos, Direction facing, Design d) {
        t.setBlock(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, facing));
        CircuitHostEntity be = t.getBlockEntity(pos);
        be.setCard(0, item(t, d));
        return be;
    }

    static ItemStack item(GameTestHelper t, Design d) {
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        return Reg.finished(CircuitRef.of(lib.add(d), d, lib));
    }

    static Draft draft(String name) {
        return new Draft(name, 0, Examples.SOURCE);
    }

    /** One part wired to another; the smallest useful design. */
    static Design link(Part from, String out, Part to, String in) {
        Draft d = draft(from.type + " to " + to.type);
        Part a = d.add(from.type, 3, 6);
        a.param(from.param).text(from.text);
        Part b = d.add(to.type, 20, 6);
        b.param(to.param).text(to.text);
        d.wire(a, out, b, in);
        return d.design;
    }

    static Part part(String type) {
        return part(type, 0);
    }

    static Part part(String type, int param) {
        return new Part(type, 0, 0).param(param);
    }

    static void check(GameTestHelper t, boolean ok, String message) {
        if (!ok) {
            t.fail(message);
        }
    }

    static void eq(GameTestHelper t, Object expected, Object actual, String what) {
        check(t, expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    static int signalFrom(GameTestHelper t, BlockPos pos, Direction towards) {
        return t.getLevel().getSignal(t.absolutePos(pos), towards.getOpposite());
    }

    // redstone

    /** Every side number must reach the matching world direction on all six mountings. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void redstoneSides(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 3, 4);
        int[] delay = {1};
        for (Direction front : Direction.values()) {
            for (int s = 1; s <= 6; s++) {
                int side = s;
                t.runAtTickTime(delay[0], () -> {
                    t.setBlock(pos, Blocks.AIR);
                    board(t, pos, front, link(part("const1", 1), "Y", part("rs_out", side), "A"));
                });
                t.runAtTickTime(delay[0] + 3, () -> {
                    CircuitHostEntity be = t.getBlockEntity(pos);
                    Direction want = Side.of(side).resolve(be.front(), be.up());
                    for (Direction d : Direction.values()) {
                        eq(t, d == want ? 15 : 0, signalFrom(t, pos, d), front + " side " + Side.of(side) + " towards " + d);
                    }
                });
                delay[0] += 4;
            }
        }
        t.runAtTickTime(delay[0] + 1, t::succeed);
    }

    /** Two transistors on a card switch real redstone, and the live view gets their voltages. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void transistorsSwitchRedstone(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 3, 4);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, Examples.get("transistor_nand"));
        t.runAtTickTime(5, () -> {
            check(t, strongest(t, pos) == 15, "output on while both switches are off");
            Design d = be.runner(0).design();
            int ports = d.parts.stream().mapToInt(p -> Parts.get(p.type).ports().size()).sum();
            check(t, be.runner(0).ports().length > ports, "voltages are sent along");
            be.runner(0).use(0, 1);
        });
        t.runAtTickTime(10, () -> {
            check(t, strongest(t, pos) == 15, "output on with one switch");
            be.runner(0).use(1, 1);
        });
        t.runAtTickTime(15, () -> {
            check(t, strongest(t, pos) == 0, "output off with both switches");
            t.succeed();
        });
    }

    private static int strongest(GameTestHelper t, BlockPos pos) {
        return Arrays.stream(Direction.values()).mapToInt(d -> signalFrom(t, pos, d)).max().orElse(0);
    }

    @GameTest(template = ROOM)
    public static void sideNames(GameTestHelper t) {
        // looking at a wall board that faces north, east is on the viewer's left
        eq(t, Direction.WEST, Side.RIGHT.resolve(Direction.NORTH, Direction.UP), "right");
        eq(t, Direction.EAST, Side.LEFT.resolve(Direction.NORTH, Direction.UP), "left");
        eq(t, Direction.EAST, Side.RIGHT.resolve(Direction.UP, Direction.NORTH), "right on the floor");
        t.succeed();
    }

    /** Redstone block on the left goes through an inverter to a lamp behind the wall. */
    @GameTest(template = ROOM)
    public static void redstoneInAndOut(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos.south(), Blocks.STONE);
        t.setBlock(pos.south(2), Blocks.REDSTONE_LAMP);
        Draft d = draft("inverter");
        Part in = d.add("rs_in", 3, 6).param(2);
        Part not = d.add("not", 11, 6);
        Part out = d.add("rs_out", 20, 6).param(1);
        d.wire(in, "Y", not, "A").wire(not, "Y", out, "A");
        board(t, pos, Direction.NORTH, d.design);
        t.runAtTickTime(6, () -> {
            check(t, t.getBlockState(pos.south(2)).getValue(RedstoneLampBlock.LIT),
                    "lamp behind the wall must be lit");
            t.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
        });
        t.runAtTickTime(20, () -> {
            check(t, !t.getBlockState(pos.south(2)).getValue(RedstoneLampBlock.LIT),
                    "lamp must be off");
            t.succeed();
        });
    }

    // bus, rack, module

    @GameTest(template = ROOM)
    public static void busThroughCable(GameTestHelper t) {
        BlockPos a = new BlockPos(1, 2, 4);
        board(t, a, Direction.NORTH, link(part("const8", 173), "Y", part("bus_out", 5), "A"));
        for (int x = 2; x < 6; x++) {
            t.setBlock(new BlockPos(x, 2, 4), Reg.CABLE.get());
        }
        BlockPos b = new BlockPos(6, 2, 4);
        CircuitHostEntity reader = board(t, b, Direction.NORTH, link(part("bus_in", 5), "Y", part("hex"), "A"));
        t.runAtTickTime(8, () -> {
            eq(t, 173, reader.runner(0).sim().cell(1).in(0), "bus value");
            t.setBlock(new BlockPos(3, 2, 4), Blocks.AIR);
        });
        t.runAtTickTime(14, () -> {
            eq(t, 0, reader.runner(0).sim().cell(1).in(0), "bus value after cutting the cable");
            t.succeed();
        });
    }

    /** Three boards on one cable: messages reach both others in order, and a program changes what the third one does. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void boardsTalkAndPassPrograms(GameTestHelper t) {
        BlockPos a = new BlockPos(1, 2, 4), b = new BlockPos(6, 2, 4), far = new BlockPos(6, 2, 6);
        Draft send = draft("sender");
        Part mcu = Examples.wrench(send.add("mcu", 2, 2), "wait 5 ticks\nsend 3, 11\nsend 3, 22\noutput 0 = 99\n");
        Part button = send.add("button", 2, 14).param(5), out = send.add("code_out", 10, 14).param(7);
        send.wire(button, "Y", out, "SEND");
        CircuitHostEntity from = board(t, a, Direction.NORTH, send.design);
        for (int x = 2; x < 6; x++) {
            t.setBlock(new BlockPos(x, 2, 4), Reg.CABLE.get());
        }
        Draft take = draft("receiver");
        Examples.wrench(take.add("mcu", 2, 2), "forever\n  if waiting(3) > 1\n    output 0 = receive(3)\n    output 1 = receive(3)\n  end\n  wait\nend\n");
        take.add("code_in", 2, 14).param(7);
        CircuitHostEntity to = board(t, b, Direction.NORTH, take.design);
        CircuitHostEntity alone = board(t, far, Direction.NORTH, take.design);
        for (CircuitHostEntity e : List.of(from, to, alone)) {
            e.energy().receiveEnergy(20_000, false);
        }
        t.runAtTickTime(30, () -> {
            eq(t, 11, to.runner(0).sim().cell(0).out(0), "first message");
            eq(t, 22, to.runner(0).sim().cell(0).out(1), "second message");
            eq(t, 0, alone.runner(0).sim().cell(0).out(0), "message without a cable");
            from.runner(0).use(1, 1);
        });
        t.runAtTickTime(60, () -> {
            eq(t, 99, to.runner(0).sim().cell(0).out(0), "output of the new program");
            check(t, to.runner(0).sim().reprogrammed() && !alone.runner(0).sim().reprogrammed(), "Only the board on the cable gets the program");
            net.minecraft.nbt.CompoundTag tag = to.saveWithoutMetadata(t.getLevel().registryAccess());
            to.loadWithComponents(tag, t.getLevel().registryAccess());
        });
        t.runAtTickTime(80, () -> {
            eq(t, 99, to.runner(0).sim().cell(0).out(0), "output after loading");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void rackCardsShareBus(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos, Reg.RACK.get());
        CircuitHostEntity rack = t.getBlockEntity(pos);
        rack.setCard(0, item(t, link(part("const8", 9), "Y", part("bus_out", 1), "A")));
        rack.setCard(7, item(t, link(part("bus_in", 1), "Y", part("hex"), "A")));
        t.runAtTickTime(6, () -> {
            eq(t, 9, rack.runner(7).sim().cell(1).in(0), "value on the last card");
            t.destroyBlock(pos);
        });
        t.runAtTickTime(10, () -> {
            t.assertItemEntityCountIs(Reg.DRILLED_PCB.get(), pos, 2, 2);
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void moduleReadsChestAndDrivesLamp(GameTestHelper t) {
        BlockPos in = new BlockPos(2, 2, 4);
        t.setBlock(in.west(), Blocks.CHEST);
        ChestBlockEntity chest = t.getBlockEntity(in.west());
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 12));
        t.setBlock(in, Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.WEST));
        ((ModuleBlock.Entity) t.getBlockEntity(in)).configure(7, 3);
        for (int x = 3; x < 6; x++) {
            t.setBlock(new BlockPos(x, 2, 4), Reg.CABLE.get());
        }
        BlockPos out = new BlockPos(6, 2, 4);
        t.setBlock(out, Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.EAST));
        ((ModuleBlock.Entity) t.getBlockEntity(out)).configure(ModuleBlock.REDSTONE_OUT, 3);
        t.setBlock(out.east(), Blocks.REDSTONE_LAMP);
        t.succeedWhen(() -> {
            eq(t, 12, ((ModuleBlock.Entity) t.getBlockEntity(out)).value(), "item count at the far module");
            check(t, t.getBlockState(out.east()).getValue(RedstoneLampBlock.LIT), "lamp is off");
        });
    }

    // Create

    @GameTest(template = ROOM)
    public static void createRedstoneLink(GameTestHelper t) {
        String key = "minecraft:diamond|minecraft:stick";
        board(t, new BlockPos(1, 2, 1), Direction.NORTH, link(part("const1", 1), "Y",
                part("link_out").text(key), "A"));
        CircuitHostEntity b = board(t, new BlockPos(7, 2, 7), Direction.NORTH, link(part("link_in").text(key), "Y", part("led"), "A"));
        CircuitHostEntity other = board(t, new BlockPos(7, 4, 7), Direction.NORTH,
                link(part("link_in").text("minecraft:diamond|"), "Y", part("led"), "A"));
        t.runAtTickTime(8, () -> {
            eq(t, 1, b.runner(0).sim().cell(1).in(0), "same frequency");
            eq(t, 0, other.runner(0).sim().cell(1).in(0), "other frequency");
            t.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        });
        t.runAtTickTime(14, () -> {
            eq(t, 0, b.runner(0).sim().cell(1).in(0), "after the sender is gone");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void createSpeedController(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos, AllBlocks.ROTATION_SPEED_CONTROLLER.get());
        Draft d = draft("speed");
        Part v = d.add("const8", 3, 4).param(96);
        Part rev = d.add("const1", 3, 10).param(1);
        Part out = d.add("speed_out", 20, 6).param(1);
        d.wire(v, "Y", out, "RPM").wire(rev, "Y", out, "REV");
        board(t, pos.north(), Direction.NORTH, d.design);
        t.succeedWhen(() -> eq(t, -96, ((SpeedControllerBlockEntity) t.getBlockEntity(pos)).targetSpeed.getValue(), "target speed"));
    }

    /** Creative motor, dynamo and a processor board: runs with rotation, stops without. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void dynamoPowersComputer(GameTestHelper t) {
        BlockPos dynamo = new BlockPos(4, 2, 4);
        t.setBlock(dynamo, Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        BlockPos pos = dynamo.above();
        t.setBlock(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.UP));
        CircuitHostEntity be = t.getBlockEntity(pos);
        be.setCard(0, Reg.example("computer"));
        t.runAtTickTime(5, () -> {
            eq(t, BoardRunner.Status.NO_POWER, be.runner(0).status(), "status without energy");
            t.setBlock(dynamo.south(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        });
        t.runAtTickTime(10, () -> {
            CreativeMotorBlockEntity motor = t.getBlockEntity(dynamo.south());
            motor.getAllBehaviours().stream()
                    .filter(b -> b instanceof com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour)
                    .forEach(b -> ((com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour) b).setValue(256));
        });
        t.runAtTickTime(80, () -> {
            check(t, be.runner(0).running(), "computer must run, status " + be.runner(0).status()
                    + ", stored " + be.energy().getEnergyStored());
            t.setBlock(dynamo, Blocks.AIR);
        });
        int[] stored = new int[1];
        t.runAtTickTime(85, () -> stored[0] = be.energy().getEnergyStored());
        t.runAtTickTime(95, () -> {
            check(t, be.energy().getEnergyStored() < stored[0] || !be.runner(0).running(), "energy must be used");
            t.succeed();
        });
    }

    // screen and keyboard

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void screensJoinAndShowText(GameTestHelper t) {
        for (int x = 2; x < 5; x++) {
            for (int y = 2; y < 4; y++) {
                t.setBlock(new BlockPos(x, y, 4), Reg.SCREEN.get());
            }
        }
        CircuitHostEntity be = hostAt(t, new BlockPos(5, 2, 4));
        be.setCard(0, Reg.example("hello"));
        be.energy().receiveEnergy(20_000, false);
        t.runAtTickTime(5, () -> press(be));
        t.succeedWhen(() -> {
            // facing north, the upper left corner as seen by a player is the largest x
            ScreenBlock.Entity s = t.getBlockEntity(new BlockPos(4, 3, 4));
            check(t, s.isController() && s.columns() == 3 && s.rows() == 2, "screens must join, got " + s.columns() + "x" + s.rows());
            ScreenBlock.Entity other = t.getBlockEntity(new BlockPos(2, 2, 4));
            check(t, other.controller() == s, "all screens share one controller");
            String text = s.content().length == 0 ? "" : String.join("|", Sim.lines(s.content()));
            check(t, text.toLowerCase(Locale.ROOT).contains("hello"), "text was: " + text);
        });
    }

    /** Frames only around the joined screen, right after building and right after one block is gone. */
    @GameTest(template = ROOM)
    public static void screenFramesFollowTheRectangle(GameTestHelper t) {
        BlockState screen = Reg.SCREEN.get().defaultBlockState();
        for (int x = 2; x < 5; x++) {
            for (int y = 2; y < 4; y++) {
                t.setBlock(new BlockPos(x, y, 4), screen);
            }
        }
        t.runAtTickTime(3, () -> {
            eq(t, screen.setValue(ScreenBlock.RIGHT, true).setValue(ScreenBlock.DOWN, true), t.getBlockState(new BlockPos(4, 3, 4)), "upper left");
            eq(t, screen.setValue(ScreenBlock.LEFT, true).setValue(ScreenBlock.RIGHT, true).setValue(ScreenBlock.UP, true),
                    t.getBlockState(new BlockPos(3, 2, 4)), "lower middle");
            t.setBlock(new BlockPos(2, 2, 4), Blocks.AIR);
        });
        t.runAtTickTime(6, () -> {
            eq(t, screen, t.getBlockState(new BlockPos(4, 3, 4)), "no rectangle any more");
            t.setBlock(new BlockPos(2, 3, 4), Blocks.AIR);
        });
        t.runAtTickTime(9, () -> {
            eq(t, 2, ((ScreenBlock.Entity) t.getBlockEntity(new BlockPos(4, 3, 4))).columns(), "the rest joins");
            t.succeed();
        });
    }

    /** What a board draws is on the screen one tick later. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void screenShowsChangesAtOnce(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos, Reg.SCREEN.get());
        CircuitHostEntity be = hostAt(t, pos.east());
        be.setCard(0, Reg.example("hello"));
        be.energy().receiveEnergy(20_000, false);
        t.runAtTickTime(5, () -> press(be));
        for (int i = 0; i < 6; i++) {
            byte letter = (byte) ('A' + i);
            t.runAtTickTime(60 + 2 * i, () -> be.runner(0).screens().getFirst().memory()[300] = letter);
            t.runAtTickTime(61 + 2 * i, () -> eq(t, letter, ((ScreenBlock.Entity) t.getBlockEntity(pos)).content()[300], "letter on the screen"));
        }
        t.runAtTickTime(75, t::succeed);
    }

    /** A Wrench program reads a tank, drives redstone, and is still there after the world was saved. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void wrenchProgramRunsAndIsSaved(GameTestHelper t) {
        BlockPos pos = new BlockPos(3, 2, 3);
        CircuitHostEntity be = hostAt(t, pos);
        t.setBlock(pos.south(), AllBlocks.FLUID_TANK.get());
        be.setCard(0, Reg.example("tank_program"));
        be.energy().receiveEnergy(20_000, false);
        t.runAtTickTime(45, () -> {
            eq(t, 1, be.runner(0).sim().cell(4).in(0), "pump over an empty tank");
            var tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    t.absolutePos(pos.south()), Direction.UP);
            tank.fill(new FluidStack(Fluids.WATER, 1_000_000),
                    IFluidHandler.FluidAction.EXECUTE);
        });
        t.runAtTickTime(100, () -> {
            eq(t, 0, be.runner(0).sim().cell(4).in(0), "pump over a full tank");
            CompoundTag tag = be.saveWithFullMetadata(t.getLevel().registryAccess());
            var state = t.getBlockState(pos);
            t.setBlock(pos, Blocks.AIR);
            t.setBlock(pos, state);
            t.getBlockEntity(pos).loadWithComponents(tag, t.getLevel().registryAccess());
        });
        t.runAtTickTime(110, () -> {
            CircuitHostEntity now = t.getBlockEntity(pos);
            String text = now.runner(0).design().parts.get(0).text;
            check(t, text.equals(Wrench.HEADER + Examples.TANK_PROGRAM),
                    "program after loading: " + text);
            t.succeed();
        });
    }

    private static CircuitHostEntity hostAt(GameTestHelper t, BlockPos pos) {
        t.setBlock(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
        return t.getBlockEntity(pos);
    }

    /** Pushes every switch and button once. */
    private static void press(CircuitHostEntity be) {
        Design d = be.runner(0).design();
        for (int i = 0; i < d.parts.size(); i++) {
            be.runner(0).use(i, 1);
        }
    }

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void keyboardTypes(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity be = hostAt(t, pos);
        be.setCard(0, Reg.example("typewriter"));
        be.energy().receiveEnergy(20_000, false);
        t.setBlock(pos.west(), Reg.KEYBOARD.get());
        t.runAtTickTime(5, () -> {
            for (char c : "HI".toCharArray()) {
                KeyboardBlock.type(t.getLevel(), t.absolutePos(pos.west()), c);
            }
        });
        t.succeedWhen(() -> check(t, String.join("|", be.text(0)).contains("HI"), "screen: " + be.text(0)));
    }

    /** The keyboard finds the joined screen in front of the player, but not from behind or through a wall. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void keyboardFindsScreen(GameTestHelper t) {
        BlockPos keys = new BlockPos(3, 2, 4);
        t.setBlock(keys, Reg.KEYBOARD.get());
        for (int x = 3; x <= 4; x++) {
            for (int y = 2; y <= 3; y++) {
                t.setBlock(new BlockPos(x, y, 5), Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
            }
        }
        var player = t.makeMockPlayer(GameType.SURVIVAL);
        t.runAtTickTime(5, () -> {
            player.setPos(t.absoluteVec(new Vec3(4, 2, 2)));
            BlockPos found = KeyboardBlock.screenFor(player, t.absolutePos(keys));
            check(t, found != null && t.getLevel().getBlockEntity(found) instanceof ScreenBlock.Entity e
                    && e.isController() && e.columns() == 2 && e.rows() == 2
                    && e.middle().distanceTo(t.absoluteVec(new Vec3(4, 3, 5))) < 0.01, "joined screen: " + found);
            for (int x = 3; x <= 4; x++) {
                t.setBlock(new BlockPos(x, 3, 3), Blocks.STONE);
            }
            check(t, KeyboardBlock.screenFor(player, t.absolutePos(keys)) == null, "a wall is in the way");
            player.setPos(t.absoluteVec(new Vec3(4, 2, 7)));
            check(t, KeyboardBlock.screenFor(player, t.absolutePos(keys)) == null, "seen from behind");
            t.succeed();
        });
    }

    /** The rack powers the wall block behind it, which opens the door next to that block. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void passwordOpensDoor(GameTestHelper t) {
        BlockPos rack = new BlockPos(4, 2, 3);
        BlockPos door = rack.offset(1, 0, 1);
        for (int x = 1; x <= 6; x++) {
            for (int y = 2; y <= 4; y++) {
                if (x != door.getX() || y == 4) {
                    t.setBlock(new BlockPos(x, y, door.getZ()), Blocks.POLISHED_ANDESITE);
                }
            }
        }
        t.setBlock(door.below(), Blocks.POLISHED_ANDESITE);
        BlockState leaf = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        t.setBlock(door, leaf);
        t.setBlock(door.above(), leaf.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        t.setBlock(rack, Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
        t.setBlock(rack.west(), Reg.CABLE.get());
        BlockPos screen = rack.west(2);
        t.setBlock(screen, Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
        t.setBlock(rack.north(), Reg.KEYBOARD.get());
        CircuitHostEntity be = t.getBlockEntity(rack);
        be.setCard(0, Reg.example("password_door"));
        t.runAtTickTime(5, () -> {
            eq(t, BoardRunner.Status.NO_POWER, be.runner(0).status(), "status without energy");
            t.setBlock(rack.above(), Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
            t.setBlock(rack.above().west(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                    .setValue(CreativeMotorBlock.FACING, Direction.EAST));
        });
        for (int i = 0; i < 5; i++) {
            char c = "BRASS".charAt(i);
            t.runAtTickTime(40 + 4 * i, () -> KeyboardBlock.type(t.getLevel(), t.absolutePos(rack.north()), c));
        }
        t.runAtTickTime(39, () -> check(t, !t.getBlockState(door).getValue(DoorBlock.OPEN), "door open before the word"));
        t.runAtTickTime(80, () -> {
            check(t, t.getBlockState(door).getValue(DoorBlock.OPEN), "door closed, screen: " + be.text(0));
            check(t, BusNetwork.at(t.getLevel(), t.absolutePos(screen)).runners(t.getLevel()).contains(be.runner(0)),
                    "screen is not linked to the rack");
        });
        t.runAtTickTime(150, () -> {
            check(t, !t.getBlockState(door).getValue(DoorBlock.OPEN), "door still open");
            t.succeed();
        });
    }

    // storage

    /** Unloading and loading must not disturb a running circuit. */
    @GameTest(template = ROOM)
    public static void stateSurvivesReload(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, link(part("dial"), "Y", part("hex"), "A"));
        t.runAtTickTime(3, () -> be.runner(0).use(0, 77));
        t.runAtTickTime(6, () -> {
            CompoundTag tag = be.saveWithFullMetadata(t.getLevel().registryAccess());
            BlockState state = t.getBlockState(pos);
            t.setBlock(pos, Blocks.AIR);
            t.setBlock(pos, state);
            t.getBlockEntity(pos).loadWithComponents(tag, t.getLevel().registryAccess());
        });
        t.runAtTickTime(10, () -> {
            CircuitHostEntity now = t.getBlockEntity(pos);
            eq(t, 77, now.runner(0).sim().cell(1).in(0), "dial after loading");
            t.succeed();
        });
    }

    /** A board from version 2 of the mod loads, keeps its copper and does not crash. */
    @GameTest(template = ROOM)
    public static void oldBoardLoads(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos, Reg.BOARD.get());
        CompoundTag design = new CompoundTag();
        byte[] cells = new byte[24 * 12];
        cells[30] = cells[31] = cells[32] = 1;
        design.putInt("version", 2);
        design.putInt("w", 24);
        design.putInt("h", 12);
        design.putByteArray("cells", cells);
        design.putByteArray("cellsBottom", new byte[24 * 12]);
        CompoundTag tag = new CompoundTag();
        tag.put("Design", design);
        tag.putBoolean("Soldered", true);
        t.getBlockEntity(pos).loadWithComponents(tag, t.getLevel().registryAccess());
        t.runAtTickTime(4, () -> {
            CircuitHostEntity be = t.getBlockEntity(pos);
            CircuitRef ref = be.circuit(0);
            check(t, ref != null, "the old drawing must be converted");
            Design d = DesignLibrary.get(t.getLevel().getServer()).design(ref.id());
            check(t, d != null && IntStream.range(0, d.copper[0].length).filter(i -> d.copper[0][i] != 0).count() == 3,
                    "the copper must be kept");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void brokenBoardDropsItself(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        board(t, pos, Direction.NORTH, link(part("switch"), "Y", part("led"), "A"));
        t.runAtTickTime(3, () -> t.destroyBlock(pos));
        t.runAtTickTime(5, () -> {
            t.assertItemEntityCountIs(Reg.DRILLED_PCB.get(), pos, 2, 1);
            t.succeed();
        });
    }

    // rules

    /** Cards of 2.1 to 2.3 come back from a save as finished boards with their circuit. */
    @GameTest(template = ROOM)
    public static void oldStarterCardsStayBoards(GameTestHelper t) {
        var access = t.getLevel().registryAccess();
        CompoundTag tag = (CompoundTag) Reg.example("lamp").save(access);
        tag.putString("id", "create_circuit:starter_card");
        ItemStack card = ItemStack.parse(access, tag).orElseThrow();
        eq(t, Reg.DRILLED_PCB.get(), card.getItem(), "item of an old card");
        BlockPos pos = new BlockPos(4, 2, 4);
        hostAt(t, pos).setCard(0, card);
        t.runAtTickTime(4, () -> {
            CircuitHostEntity be = t.getBlockEntity(pos);
            eq(t, BoardRunner.Status.OK, be.runner(0).status(), "old card in the world");
            t.succeed();
        });
    }

    /** "Below 20 % until 90 %" reads a real barrel and switches a real lamp. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void ruleWatchesABarrel(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        BlockPos lamp = pos.above();
        t.setBlock(pos.south(), Blocks.BARREL);
        t.setBlock(lamp, Blocks.REDSTONE_LAMP);
        BarrelBlockEntity barrel = t.getBlockEntity(pos.south());
        CircuitHostEntity be = hostAt(t, pos);
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        Rules.Plan plan = Rules.plan("Store keeper", List.of(Rules.fresh()));
        be.setCard(0, Reg.finished(CircuitRef.of(lib.add(plan.design()), plan.design(), lib)));
        eq(t, 1, Rules.of(lib.design(be.circuit(0).id())).size(), "rules are kept in the library");
        int[] stacks = {0, 15, 25, 6, 5};
        boolean[] lit = {true, true, false, false, true};
        for (int i = 0; i < stacks.length; i++) {
            int step = i;
            t.runAtTickTime(2 + i * 20, () -> {
                for (int s = 0; s < 27; s++) {
                    barrel.setItem(s, s < stacks[step] ? new ItemStack(Items.COBBLESTONE, 64) : ItemStack.EMPTY);
                }
            });
            t.runAtTickTime(18 + i * 20, () -> eq(t, lit[step],
                    t.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), stacks[step] + " of 27 stacks"));
        }
        t.runAtTickTime(2 + stacks.length * 20, t::succeed);
    }

    /** The goggles get the measured values and notice that there is nothing to read. */
    @GameTest(template = ROOM)
    public static void cardsExplainThemselves(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity store = card(t, pos, Rules.fresh());
        CircuitHostEntity light = card(t, new BlockPos(1, 2, 1), new Rules.Rule(false, List.of(Rules.fresh(Rules.When.LIGHT)),
                new Rules.Result(Rules.Then.SPEED, 0, 64, ""), 0));
        t.setBlock(new BlockPos(1, 3, 1), Blocks.GLOWSTONE);
        t.runAtTickTime(25, () -> {
            eq(t, 0, (int) store.why(0)[0], "no store");
            byte[] why = light.why(0);
            check(t, (why[1] & 255) >= 14, "light at the card: " + why[1]);
            eq(t, 0, (int) why[why.length - 2], "no speed controller");
            t.setBlock(pos.south(), Blocks.BARREL);
            ((BarrelBlockEntity) t.getBlockEntity(pos.south())).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
            t.setBlock(new BlockPos(1, 2, 2), AllBlocks.ROTATION_SPEED_CONTROLLER.get());
        });
        t.runAtTickTime(50, () -> {
            eq(t, 1, (int) store.why(0)[0], "store found");
            eq(t, 3, (int) store.why(0)[1], "one of 27 stacks in percent");
            Rules.Plan plan = Rules.plan("test", List.of(Rules.fresh()));
            Readout readout = Readout.of(store.runner(0).design().hash(), store.runner(0).design());
            eq(t, 1, (int) store.why(0)[2 * readout.index(plan.truths()[0][0]) + 1], "3 % is below the limit");
            eq(t, 1, (int) store.why(0)[2 * readout.index(plan.active()[0]) + 1], "so the rule is active");
            byte[] why = light.why(0);
            eq(t, 1, (int) why[why.length - 2], "speed controller found");
            t.succeed();
        });
    }

    static CircuitHostEntity card(GameTestHelper t, BlockPos pos, Rules.Rule... rules) {
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        Design d = Rules.plan("test", List.of(rules)).design();
        CircuitHostEntity be = hostAt(t, pos);
        be.setCard(0, Reg.finished(CircuitRef.of(lib.add(d), d, lib)));
        return be;
    }

    // production

    @GameTest(template = ROOM)
    public static void productionChain(GameTestHelper t) {
        CircuitRef ref = Reg.example("blinker").get(Reg.CIRCUIT.get());
        ItemStack piece = new ItemStack(Reg.BLANK_PCB.get());
        piece.set(Reg.CIRCUIT.get(), ref);
        ItemStack[] tools = {new ItemStack(Reg.HAND_DRILL.get()),
                new ItemStack(Fabrication.kit(ref)), new ItemStack(Reg.SOLDERING_IRON.get())};
        for (ItemStack tool : tools) {
            Fabrication.Step s = Fabrication.find(piece, tool);
            check(t, s != null, "no step for " + piece + " with " + tool);
            eq(t, 1, s.result().getCount(), "one piece at a time");
            piece = s.result();
        }
        check(t, ItemStack.isSameItemSameComponents(piece, Reg.example("blinker")), "result equals the finished board");
        ItemStack empty = new ItemStack(Reg.SOLDERING_IRON.get());
        empty.setDamageValue(empty.getMaxDamage() - 1);
        check(t, !RefillableItem.usable(empty), "an empty iron must not work");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void examplesRunInTheWorld(GameTestHelper t) {
        int i = 0;
        for (String id : Examples.ids()) {
            BlockPos pos = new BlockPos(i % 5 * 2, 1 + i / 5 * 2, 4);
            CircuitHostEntity be = hostAt(t, pos);
            be.setCard(0, Reg.example(id));
            be.energy().receiveEnergy(20_000, false);
            i++;
            t.runAtTickTime(20, () -> eq(t, BoardRunner.Status.OK, be.runner(0).status(), "example " + id));
        }
        t.runAtTickTime(21, t::succeed);
    }

    /** The network must stay correct for the largest rack and cable groups. */
    @GameTest(template = ROOM)
    public static void networkSize(GameTestHelper t) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                t.setBlock(new BlockPos(x, 2, z), Reg.CABLE.get());
            }
        }
        eq(t, 25, BusNetwork.at(t.getLevel(), t.absolutePos(new BlockPos(0, 2, 0))).size(), "members");
        t.setBlock(new BlockPos(5, 2, 0), Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
        eq(t, 26, BusNetwork.at(t.getLevel(), t.absolutePos(new BlockPos(4, 2, 4))).size(), "members with a rack");
        t.succeed();
    }

    private WorldTests() {
    }
}

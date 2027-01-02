package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Lessons;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlock;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.redstone.nixieTube.DoubleFaceAttachedBlock;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The wall opposite the workshop of the sample world: one practice board for every part, on both faces. A
 * visitor follows it to the left, goes round the end and comes back along the other face.
 */
final class LessonWall {

    /** The wall stands at this z; the workshop is south of it. */
    private static final int Z = -18, FLOOR = 9, BAY = 4, HEIGHT = 7;
    private static final List<PartSpec> PARTS = List.copyOf(Parts.all());
    /** Bays of one face; one in the middle is a way through. */
    private static final int BAYS = (PARTS.size() + 1) / 2 + 1, GAP = BAYS / 2;
    private static final int EAST = 6, WEST = EAST - BAYS * BAY + 1;

    private LessonWall() {
    }

    /** Place of one lesson; {@code right} and {@code out} are seen by a visitor who faces the wall. */
    private record Bay(ServerLevel level, PartSpec part, int x, Direction out) {

        BlockPos at(int right, int up, int away) {
            return new BlockPos(x, DemoWorld.Y + up, Z).relative(out.getCounterClockWise(), right).relative(out, away);
        }

        Direction right() {
            return out.getCounterClockWise();
        }

        void set(int right, int up, int away, BlockState state) {
            level.setBlockAndUpdate(at(right, up, away), state);
        }

        CircuitHostEntity host() {
            return (CircuitHostEntity) level.getBlockEntity(at(0, 1, 1));
        }

        void board() {
            set(0, 1, 1, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, out));
            host().setCard(0, Reg.example(Lessons.PREFIX + part.id()));
        }

        void motor(int right, int up, Direction facing, int rpm) {
            set(right, up, 1, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
            ((SmartBlockEntity) level.getBlockEntity(at(right, up, 1))).getBehaviour(ScrollValueBehaviour.TYPE).setValue(rpm);
        }

        void barrel(int right) {
            set(right, 1, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, out));
            fill(5);
        }

        /** Puts stacks into the barrel of this bay, wherever it stands. */
        void fill(int stacks) {
            for (int right = 1; right <= 2; right++) {
                if (level.getBlockEntity(at(right, 1, 1)) instanceof Container barrel) {
                    for (int i = 0; i < barrel.getContainerSize(); i++) {
                        barrel.setItem(i, i < stacks ? new ItemStack(Items.COBBLESTONE, 64) : ItemStack.EMPTY);
                    }
                }
            }
        }

        /** Shows the strength of the redstone beside it. */
        void nixie(int right) {
            set(right, 1, 1, AllBlocks.ORANGE_NIXIE_TUBE.getDefaultState().setValue(NixieTubeBlock.FACING, right())
                    .setValue(DoubleFaceAttachedBlock.FACE, DoubleFaceAttachedBlock.DoubleAttachFace.FLOOR));
        }
    }

    private static List<Bay> bays(ServerLevel level) {
        List<Bay> bays = new ArrayList<>();
        for (int i = 0; i < PARTS.size(); i++) {
            boolean south = i < BAYS - 1;
            int place = south ? i : i - (BAYS - 1);
            if (place >= GAP) {
                place++; // leaves the way through open
            }
            // both faces are followed to the left: westwards in front, eastwards on the back
            bays.add(south ? new Bay(level, PARTS.get(i), EAST - BAY * place - 2, Direction.SOUTH)
                    : new Bay(level, PARTS.get(i), WEST + BAY * place + 2, Direction.NORTH));
        }
        return bays;
    }

    static List<BoundingBox> areas() {
        List<BoundingBox> boxes = new ArrayList<>();
        for (int x = EAST + DemoWorld.MARGIN; x > WEST - DemoWorld.MARGIN; x -= 12) {
            boxes.add(new BoundingBox(Math.max(x - 11, WEST - DemoWorld.MARGIN), DemoWorld.LOW, Z - 12, x, DemoWorld.HIGH, DemoWorld.FRONT - 1));
        }
        return boxes;
    }

    /** The wall is too long to be ticking as a whole while a player stands at one end. */
    static void keepLoaded(ServerLevel level, boolean on) {
        DemoWorld.command(level, String.format("forceload %s %d %d %d %d", on ? "add" : "remove", WEST - 4, Z - FLOOR, EAST + 4, Z + FLOOR));
    }

    static void build(ServerLevel level) {
        keepLoaded(level, true);
        for (int x = WEST - 4; x <= EAST + 4; x++) {
            boolean end = x < WEST || x > EAST;
            boolean open = !end && (EAST - x) / BAY == GAP;
            for (int out = -FLOOR; out <= FLOOR; out++) {
                boolean edge = Math.abs(out) == FLOOR || Math.abs(out) == 5;
                level.setBlockAndUpdate(new BlockPos(x, DemoWorld.Y - 1, Z + out), (edge ? Blocks.POLISHED_DEEPSLATE
                        : Math.abs(out) > 5 || end || open ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE).defaultBlockState());
            }
            if (end) {
                continue;
            }
            for (int up = open ? 4 : 0; up < HEIGHT; up++) {
                boolean post = (EAST - x) % BAY == 0;
                level.setBlockAndUpdate(new BlockPos(x, DemoWorld.Y + up, Z), (up == 0 ? Blocks.POLISHED_ANDESITE
                        : post ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.BIRCH_PLANKS).defaultBlockState());
            }
            level.setBlockAndUpdate(new BlockPos(x, DemoWorld.Y + HEIGHT, Z), Blocks.DARK_OAK_SLAB.defaultBlockState());
            if ((EAST - x) % (3 * BAY) == 0) {
                for (int side : new int[]{-5, 5}) {
                    level.setBlockAndUpdate(new BlockPos(x, DemoWorld.Y, Z + side), Blocks.POLISHED_ANDESITE.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(x, DemoWorld.Y + 1, Z + side), Blocks.LANTERN.defaultBlockState());
                }
            }
        }
        for (Bay bay : bays(level)) {
            bay.board();
            equip(bay);
            texts(bay);
        }
    }

    private static void texts(Bay bay) {
        String part = bay.part.id();
        Component kind = Component.translatable("editor.create_circuit.cat." + bay.part.category().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY);
        Component name = Component.empty().append(kind).append("\n").append(Component.translatable("part.create_circuit." + part));
        Component use = Component.translatable("catalog.create_circuit.part." + part + ".use");
        MutableComponent tryIt = Component.translatable("guide.create_circuit.cat.try", Component.translatable("catalog.create_circuit.part." + part + ".try"));
        BlockPos at = bay.at(0, 0, 0);
        double x = at.getX() + 0.5 + bay.right().getStepX() * 0.5, z = Z + 0.5 + bay.out.getStepZ() * 0.53;
        DemoWorld.label(bay.level, x, DemoWorld.Y + 5.5, z, bay.out, name, 1.0, 150, "gold");
        DemoWorld.label(bay.level, x, DemoWorld.Y + 3.3, z, bay.out, Component.empty().append(use).append("\n").append(tryIt.withStyle(ChatFormatting.YELLOW)), 0.8, 184, "white");
    }

    /** What stands beside the board so that the part has something to work with. */
    private static void equip(Bay bay) {
        Direction right = bay.right();
        BlockState casing = AllBlocks.ANDESITE_CASING.getDefaultState();
        if (Reg.example(Lessons.PREFIX + bay.part.id()).get(Reg.CIRCUIT.get()).cost() > 64) {
            bay.set(0, 0, 1, Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, right.getOpposite()));
            bay.motor(-1, 0, right, 256);
            bay.host().energy().receiveEnergy(20_000, false);
        }
        switch (bay.part.id()) {
            case "rs_in" -> bay.set(1, 1, 1, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                    .setValue(LeverBlock.FACING, bay.out));
            case "rs_out" -> bay.set(1, 1, 1, Blocks.REDSTONE_LAMP.defaultBlockState());
            case "rs_ain" -> {
                bay.set(1, 0, 1, casing);
                bay.set(1, 1, 1, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, right));
                bay.barrel(2); // last, because a comparator only looks when something changes
            }
            case "rs_aout" -> {
                bay.set(1, 0, 1, casing);
                bay.nixie(1);
            }
            case "link_aout" -> {
                bay.set(1, 1, 1, AllBlocks.REDSTONE_LINK.getDefaultState().setValue(RedstoneLinkBlock.FACING, bay.out)
                        .setValue(RedstoneLinkBlock.RECEIVER, true));
                // a Redstone Link gets its frequency slots when it is loaded, not when it is placed
                SmartBlockEntity link = (SmartBlockEntity) bay.level.getBlockEntity(bay.at(1, 1, 1));
                link.loadWithComponents(link.saveWithoutMetadata(bay.level.registryAccess()), bay.level.registryAccess());
                link.getBehaviour(LinkBehaviour.TYPE).setFrequency(true, new ItemStack(Items.REDSTONE));
                link.getBehaviour(LinkBehaviour.TYPE).setFrequency(false, new ItemStack(Items.PAPER));
                bay.set(2, 0, 1, casing);
                bay.nixie(2);
            }
            case "sensor" -> bay.barrel(1);
            case "speed_out" -> {
                bay.set(1, 1, 1, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState().setValue(SpeedControllerBlock.HORIZONTAL_AXIS, right.getAxis()));
                bay.motor(2, 1, right.getOpposite(), 128);
                bay.set(1, 2, 1, AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, bay.out.getAxis()));
            }
            // the sending board hangs in the next bay to the left
            case "bus_in" -> {
                for (int i = 0; i >= -BAY; i--) {
                    WorldShots.placeCable(bay.level, bay.at(i, 0, 1));
                }
            }
            case "terminal", "pixels" -> {
                for (int i = 0; i < 4; i++) {
                    bay.set(1 + i % 2, 1 + i / 2, 1, Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, bay.out));
                }
            }
            case "picture16" -> {
                for (int i = 0; i < 2; i++) {
                    bay.set(1 + i, 1, 1, Reg.TONE_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, bay.out));
                }
            }
            case "keyboard" -> {
                bay.set(0, 0, 2, Reg.KEYBOARD.get().defaultBlockState().setValue(KeyboardBlock.FACING, bay.out));
                WorldShots.placeCable(bay.level, bay.at(0, 0, 1));
            }
            default -> {
            }
        }
    }

    // trying it out

    private static Bay bay(ServerLevel level, String part) {
        return bays(level).stream().filter(b -> b.part.id().equals(part)).findFirst().orElseThrow();
    }

    private static void use(ServerLevel level, String part, String label, int amount) {
        BoardRunner runner = bay(level, part).host().runner(0);
        List<Part> parts = runner.design().parts;
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i).label.equals(label) && runner.use(i, amount)) {
                return;
            }
        }
        throw new IllegalStateException(part + " has no control " + label);
    }

    private static int shown(ServerLevel level, String part, String label) {
        for (Sim.Cell c : bay(level, part).host().runner(0).sim().cells()) {
            if (c.top() >= 0 && c.part().label.equals(label) && (c.type().equals("led") || c.type().startsWith("probe"))) {
                return c.in(0);
            }
        }
        throw new IllegalStateException(part + " shows no " + label);
    }

    /** Works the lessons that need the world around them; the others are covered by LessonsTest. */
    static void work(ServerLevel level) {
        Bay lever = bay(level, "rs_in");
        BlockPos at = lever.at(1, 1, 1);
        ((LeverBlock) Blocks.LEVER).pull(level.getBlockState(at), level, at, null);
        use(level, "rs_out", "A", 1);
        use(level, "rs_aout", "A x16", 16 * 7);
        use(level, "link_out", "A", 1);
        use(level, "link_aout", "A x16", 16 * 9);
        use(level, "speed_out", "RPM", 64);
        use(level, "bus_out", "A", 48);
        use(level, "terminal", "WR", 1);
        use(level, "pixels", "ON", 1);
        KeyboardBlock.type(level, bay(level, "keyboard").at(0, 0, 2), 'Z');
    }

    /** Draws the dot one tick after its switch was turned on. */
    static void write(ServerLevel level) {
        use(level, "pixels", "WR", 1);
    }

    static void report(ServerLevel level) {
        List<String> bad = new ArrayList<>();
        for (Bay bay : bays(level)) {
            BoardRunner runner = bay.host() == null ? null : bay.host().runner(0);
            if (runner == null || runner.status() != BoardRunner.Status.OK) {
                bad.add(bay.part.id() + "=" + (runner == null ? "no board" : runner.status()));
            }
        }
        BlockPos lamp = bay(level, "rs_out").at(1, 1, 1), wheel = bay(level, "speed_out").at(1, 2, 1);
        CreateCircuit.LOGGER.info("DEMO lessons: {} boards, not running: {}", PARTS.size(), bad);
        CreateCircuit.LOGGER.info(String.format(Locale.ROOT, "DEMO lessons: rs_in %d, rs_out lamp %s, rs_ain %d, rs_aout beside %d, link %d, analog link %d, "
                        + "sensor %d, wheel %.0f RPM, bus %d, key %d, processor %d, screens \"%s\" %d dots",
                shown(level, "rs_in", "Y"), level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), shown(level, "rs_ain", "Y"),
                level.getBestNeighborSignal(bay(level, "rs_aout").at(1, 1, 1)), shown(level, "link_in", "Y"),
                level.getBestNeighborSignal(bay(level, "link_aout").at(2, 1, 1)), shown(level, "sensor", "Y"),
                ((KineticBlockEntity) level.getBlockEntity(wheel)).getSpeed(), shown(level, "bus_in", "Y"), shown(level, "keyboard", "K"),
                shown(level, "mcu", "OUT0"), Sim.lines(screen(level, "terminal")).getFirst(), dots(screen(level, "pixels"))));
    }

    private static byte[] screen(ServerLevel level, String part) {
        return bay(level, part).host().runner(0).screens().getFirst().memory();
    }

    private static int dots(byte[] memory) {
        int n = 0;
        for (byte b : memory) {
            n += Integer.bitCount(b & 255);
        }
        return n;
    }

    /** Leaves every lesson as a visitor should find it. */
    static void tidy(ServerLevel level) {
        for (Bay bay : bays(level)) {
            bay.board();
        }
        BlockPos at = bay(level, "rs_in").at(1, 1, 1);
        if (level.getBlockState(at).getValue(LeverBlock.POWERED)) {
            ((LeverBlock) Blocks.LEVER).pull(level.getBlockState(at), level, at, null);
        }
        for (Bay bay : bays(level)) {
            if (Reg.example(Lessons.PREFIX + bay.part.id()).get(Reg.CIRCUIT.get()).cost() > 64) {
                bay.host().energy().receiveEnergy(20_000, false);
            }
        }
    }

    static void wreck(ServerLevel level, boolean everything) {
        for (Bay bay : bays(level)) {
            for (BlockPos p : BlockPos.betweenClosed(bay.at(-1, everything ? -1 : 0, 0), bay.at(2, HEIGHT, everything ? 6 : 2))) {
                if (everything || (p.getX() + p.getY() + p.getZ() & 1) == 0) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** Where to stand to see six bays, and where to look. */
    static double[] view(int picture) {
        boolean south = picture < 7;
        double x = EAST - 11.5 - (south ? picture : 13 - picture) * 24;
        return new double[]{x, Z + 0.5 + (south ? 8.2 : -8.2), x, Z + 0.5};
    }
}

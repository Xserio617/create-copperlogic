package com.cem.create_circuit.gametest;

import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.Vessels;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Autopilots;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.Side;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.function.Function;

/**
 * A hot air ship of Create: Aeronautics with a board as its pilot. Put Aeronautics and Sable into run/mods, then
 * {@code sh tools/gametest.sh airship}. Not part of the other tests, some of them cannot run beside those mods.
 */
@GameTestHolder("airship")
@PrefixGameTestTemplate(false)
public final class AirshipTests {
    private AirshipTests() {
    }

    private static BlockState block(String id) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return block.defaultBlockState();
    }

    private static void motor(ServerLevel level, BlockPos at) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).getAllBehaviours().stream().filter(b -> b instanceof ScrollValueBehaviour)
                .forEach(b -> ((ScrollValueBehaviour) b).setValue(-128));
        level.setBlockAndUpdate(at.east(), AllBlocks.CLUTCH.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(at.east(2), block("aeronautics:andesite_propeller").setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    /** The ship as blocks, 11 long and 10 high, with a pilot who knows the way to the goal. */
    public static void build(ServerLevel level, BlockPos base, BlockPos goal, Function<Design, ItemStack> card) {
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState(), cloth = block("aeronautics:white_envelope");
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-5, 0, -4), base.offset(5, 0, 4))) {
            level.setBlockAndUpdate(p, planks);
        }
        for (int y = 1; y < 4; y++) {
            level.setBlockAndUpdate(base.offset(-5, y, 0), planks);
            level.setBlockAndUpdate(base.offset(5, y, 0), planks);
        }
        // a box without a floor
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-5, 4, -4), base.offset(5, 9, 4))) {
            BlockPos d = p.subtract(base);
            if (Math.abs(d.getX()) == 5 || Math.abs(d.getZ()) == 4 || d.getY() == 9) {
                level.setBlockAndUpdate(p, cloth);
            }
        }
        level.setBlockAndUpdate(base.above(), block("aeronautics:adjustable_burner"));
        motor(level, base.offset(1, 1, -3));
        motor(level, base.offset(1, 1, 3));
        level.setBlockAndUpdate(base.offset(3, 1, 0), planks);
        BlockPos at = base.offset(2, 1, 0);
        level.setBlockAndUpdate(at.below(), Reg.CREATIVE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(at, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.WEST));
        for (int[] wire : new int[][]{{1, 0}, {2, 1}, {2, 2}, {2, -1}, {2, -2}}) {
            level.setBlockAndUpdate(base.offset(wire[0], 1, wire[1]), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        Draft d = WorldTests.draft("pilot");
        Part mcu = Examples.wrench(d.add("mcu", 2, 2), Autopilots.to(Autopilots.AIRSHIP, goal.getX(), goal.getY(), goal.getZ()));
        for (int i = 0; i < 2; i++) {
            Part bit = d.add("threshold", 20, 1 + 6 * i).param(1);
            d.wire(mcu, "OUT" + i, bit, "A");
            d.wire(bit, ">=", d.add("rs_out", 27, 1 + 6 * i).param((i == 0 ? Side.LEFT : Side.RIGHT).ordinal()), "A");
        }
        Part low = d.add("nibbles", 20, 13);
        d.wire(mcu, "OUT2", low, "D");
        d.wire(low, "LO", d.add("rs_aout", 27, 13).param(Side.FRONT.ordinal()), "A");
        ((CircuitHostEntity) level.getBlockEntity(at)).setCard(0, card.apply(d.design));
        level.setBlockAndUpdate(base.offset(-3, 1, 0), block("simulated:physics_assembler").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        level.addFreshEntity(new SuperGlueEntity(level, new AABB(base.offset(-5, 0, -4)).minmax(new AABB(base.offset(5, 9, 4)))));
    }

    /** Pulls the lever that makes a ship of the blocks. */
    public static void lift(ServerLevel level, BlockPos base) {
        BlockEntity lever = level.getBlockEntity(base.offset(-3, 1, 0));
        try {
            lever.getClass().getMethod("assembleOrDisassemble").invoke(lever);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 3600)
    public static void boardFliesAnAirship(GameTestHelper t) {
        WorldTests.check(t, ModList.get().isLoaded("aeronautics"), "Aeronautics is not in run/mods");
        ServerLevel level = t.getLevel();
        // like the train: near enough for programs to count, and a new place for each run
        BlockPos base = new BlockPos(6000, -59, 2004 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        BlockPos goal = base.offset(60, 25, 40);
        for (int x = -32; x <= 112; x += 16) {
            for (int z = -48; z <= 96; z += 16) {
                level.setChunkForced(base.getX() + x >> 4, base.getZ() + z >> 4, true);
                level.getChunk(base.getX() + x >> 4, base.getZ() + z >> 4);
            }
        }
        CircuitHostEntity[] pilot = new CircuitHostEntity[1];
        Vec3[] best = {Vec3.ZERO};
        // since when it is there, and how well it looked ahead on the way
        long[] there = {0};
        double[] bow = {0, 0}, highest = {0};
        t.runAtTickTime(60, () -> build(level, base, goal, design -> WorldTests.item(t, design)));
        t.runAtTickTime(80, () -> lift(level, base));
        t.onEachTick(() -> {
            if (t.getTick() > 82 && t.getTick() % 20 == 0) {
                pilot[0] = pilot[0] == null ? find(level, base) : pilot[0];
                if (pilot[0] != null) {
                    best[0] = pilot[0].place();
                    Vec3 way = Vec3.atCenterOf(goal).subtract(best[0]);
                    if (way.horizontalDistance() > 15 && t.getTick() > 400) {
                        bow[0] += pilot[0].ahead().multiply(1, 0, 1).normalize().dot(way.multiply(1, 0, 1).normalize());
                        bow[1]++;
                    }
                    highest[0] = Math.max(highest[0], -way.y);
                    there[0] = way.horizontalDistance() < 12 && Math.abs(way.y) < 6 ? there[0] == 0 ? t.getTick() : there[0] : 0;
                    if (t.getTick() % 200 == 0) {
                        LogUtils.getLogger().info("SHIP {} left {} ahead {} status {} out {} {} {}", t.getTick(), Vec3.atCenterOf(goal).subtract(best[0]), pilot[0].ahead(),
                                pilot[0].runner(0).status(), out(pilot[0], 0), out(pilot[0], 1), out(pilot[0], 2));
                    }
                }
            }
        });
        t.succeedWhen(() -> {
            WorldTests.check(t, pilot[0] != null, "The ship was not assembled");
            WorldTests.check(t, there[0] > 0 && t.getTick() - there[0] > 400, "Not there or not staying: " + Vec3.atCenterOf(goal).subtract(best[0]) + " left, there since " + there[0]);
            WorldTests.check(t, highest[0] < 8, "It climbed " + highest[0] + " blocks too high");
            WorldTests.check(t, bow[0] / bow[1] > 0.8, "It should fly with the bow ahead: " + bow[0] / bow[1]);
        });
    }

    /** The rotor of three blocks goes along with a ship: it is whole there, and nothing of it falls to the ground. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void rotorGoesAlongInOnePiece(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos base = new BlockPos(9000, -59, 9000 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        for (int i = 0; i < 9; i++) {
            level.setChunkForced((base.getX() >> 4) + i % 3 - 1, (base.getZ() >> 4) + i / 3 - 1, true);
            level.getChunk((base.getX() >> 4) + i % 3 - 1, (base.getZ() >> 4) + i / 3 - 1);
        }
        AABB around = new AABB(base).inflate(12);
        t.runAtTickTime(40, () -> {
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-4, 0, -2), base.offset(4, 0, 2))) {
                level.setBlockAndUpdate(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(3, 1, 0), Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.UP));
            level.setBlockAndUpdate(base.offset(1, 2, 0), Reg.UTILITY_GENERATOR.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            level.setBlockAndUpdate(base.offset(-3, 1, 0), block("simulated:physics_assembler").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
            level.addFreshEntity(new SuperGlueEntity(level, new AABB(base.offset(-4, 0, -2)).minmax(new AABB(base.offset(4, 3, 2)))));
            WorldTests.eq(t, 8, parts(level, base.offset(1, 2, 0)), "parts on the ground");
        });
        t.runAtTickTime(60, () -> lift(level, base));
        t.runAtTickTime(100, () -> {
            CircuitHostEntity board = find(level, base);
            WorldTests.check(t, board != null, "The ship was not assembled");
            BlockPos middle = board.getBlockPos().offset(-2, 1, 0);
            WorldTests.check(t, level.getBlockState(middle).is(Reg.UTILITY_GENERATOR.get()), "No rotor on the ship but " + level.getBlockState(middle));
            WorldTests.eq(t, 8, parts(level, middle), "parts on the ship");
            WorldTests.eq(t, 0, parts(level, base.offset(1, 2, 0)), "parts left on the ground");
            WorldTests.eq(t, 0, level.getEntitiesOfClass(ItemEntity.class, around).size() + level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12)).size(), "dropped items");
            t.succeed();
        });
    }

    private static int parts(ServerLevel level, BlockPos middle) {
        return (int) BlockPos.betweenClosedStream(middle.offset(-1, -1, 0), middle.offset(1, 1, 0)).filter(p -> level.getBlockState(p).is(Reg.ROTOR_PART.get())).count();
    }

    /** A board gets the number of each sensor, not only its redstone. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void boardsReadTheSensors(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos base = new BlockPos(t.absolutePos(BlockPos.ZERO).getX(), 100, t.absolutePos(BlockPos.ZERO).getZ());
        String[] ids = {"altitude_sensor", "velocity_sensor", "gimbal_sensor", "optical_sensor", "laser_sensor", "navigation_table"};
        for (int i = 0; i < ids.length; i++) {
            level.setBlockAndUpdate(base.offset(0, 0, 2 * i).below(), Blocks.STONE.defaultBlockState());
            BlockState state = block("simulated:" + ids[i]);
            level.setBlockAndUpdate(base.offset(0, 0, 2 * i), state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST) : state);
        }
        level.setBlockAndUpdate(base.offset(5, 0, 6), Blocks.STONE.defaultBlockState());
        BlockEntityBehaviour.get(level, base.offset(0, 0, 6), ScrollValueBehaviour.TYPE).setValue(8);
        t.runAtTickTime(60, () -> {
            LogUtils.getLogger().info("SENSORS {} {}", level.getBlockState(base.offset(0, 0, 6)), level.getBlockState(base.offset(0, 0, 8)));
            int[] seen = new int[ids.length];
            for (int i = 0; i < ids.length; i++) {
                seen[i] = Sensors.read(level, base.offset(0, 0, 2 * i), Direction.UP, Sensors.Mode.VEHICLE.ordinal());
            }
            LogUtils.getLogger().info("SENSORS {}", seen);
            for (int i = 0; i < ids.length; i++) {
                WorldTests.check(t, seen[i] >= 0, ids[i] + " cannot be read");
            }
            WorldTests.check(t, seen[0] == 100 || seen[0] == 101, "Altitude " + seen[0]);
            WorldTests.eq(t, 0, seen[1], "speed on the ground");
            WorldTests.eq(t, 0, seen[2], "tilt on the ground");
            WorldTests.check(t, seen[3] == 4 || seen[3] == 5, "Distance to the stone " + seen[3]);
            WorldTests.eq(t, -1, Sensors.read(level, base.offset(5, 0, 6), Direction.UP, Sensors.Mode.VEHICLE.ordinal()), "a stone is no sensor");
            t.succeed();
        });
    }

    private static int out(CircuitHostEntity board, int port) {
        return board.runner(0).sim().cell(0).out(port);
    }

    /** The board whose real place is near the start; its block is somewhere else once the ship is a ship. */
    public static CircuitHostEntity find(ServerLevel level, BlockPos base) {
        try {
            Class<?> container = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
            // getMethod would load the client classes in the other signatures
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object all = lookup.findStatic(container, "getContainer", MethodType.methodType(container, Level.class)).invoke(level);
            for (Object ship : (List<?>) lookup.findVirtual(container, "getAllSubLevels", MethodType.methodType(List.class)).invoke(all)) {
                Object plot = ship.getClass().getMethod("getPlot").invoke(ship);
                BlockPos middle = (BlockPos) plot.getClass().getMethod("getCenterBlock").invoke(plot);
                if (Vessels.place(level, middle.getCenter()).subtract(base.getCenter()).horizontalDistance() > 30) {
                    continue;
                }
                for (BlockPos p : BlockPos.betweenClosed(middle.offset(-16, -16, -16), middle.offset(16, 16, 16))) {
                    if (level.getBlockEntity(p) instanceof CircuitHostEntity board) {
                        return board;
                    }
                }
            }
            return null;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}

package com.cem.create_circuit.gametest;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.Vessels;
import com.cem.create_circuit.logic.Design;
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
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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
        level.setBlockAndUpdate(at, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.WEST));
        for (int[] wire : new int[][]{{1, 0}, {2, 1}, {2, 2}, {2, -1}, {2, -2}}) {
            level.setBlockAndUpdate(base.offset(wire[0], 1, wire[1]), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        Draft d = WorldTests.draft("pilot");
        Part mcu = Examples.wrench(d.add("mcu", 2, 2), "go " + goal.getX() + ", " + goal.getY() + ", " + goal.getZ() + """

                forever
                  lift = 2
                  if above > 2
                    lift = 4
                  end
                  if above > 12
                    lift = 5
                  end
                  if below > 2
                    lift = 1
                  end
                  if below > 12
                    lift = 0
                  end
                  output 2 = lift
                  port = 0
                  star = 0
                  if left > 8
                    port = 1
                  end
                  if right > 8
                    star = 1
                  end
                  if distance < 6
                    port = 1
                    star = 1
                  end
                  output 0 = port
                  output 1 = star
                  wait
                end
                """);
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
        double[] bow = {0, 0};
        t.runAtTickTime(60, () -> build(level, base, goal, design -> WorldTests.item(t, design)));
        t.runAtTickTime(80, () -> lift(level, base));
        t.onEachTick(() -> {
            if (t.getTick() > 82 && t.getTick() % 20 == 0) {
                pilot[0] = pilot[0] == null ? find(level, base) : pilot[0];
                if (pilot[0] != null) {
                    pilot[0].energy().receiveEnergy(20_000, false);
                    best[0] = pilot[0].place();
                    Vec3 way = Vec3.atCenterOf(goal).subtract(best[0]);
                    if (way.horizontalDistance() > 15 && t.getTick() > 400) {
                        bow[0] += pilot[0].ahead().multiply(1, 0, 1).normalize().dot(way.multiply(1, 0, 1).normalize());
                        bow[1]++;
                    }
                    there[0] = way.horizontalDistance() < 12 && Math.abs(way.y) < 8 ? there[0] == 0 ? t.getTick() : there[0] : 0;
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
            WorldTests.check(t, bow[0] / bow[1] > 0.8, "It should fly with the bow ahead: " + bow[0] / bow[1]);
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
                if (Vessels.place(level, middle.getCenter()).distanceTo(base.getCenter()) > 30) {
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

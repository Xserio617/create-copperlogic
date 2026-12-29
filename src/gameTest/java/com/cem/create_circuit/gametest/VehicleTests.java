package com.cem.create_circuit.gametest;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Autopilots;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.Side;
import com.cem.create_circuit.world.WireKind;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** A car and a plane of Create: Aeronautics with a board at the wheel; they run together with {@link AirshipTests}. */
@GameTestHolder("airship")
@PrefixGameTestTemplate(false)
public final class VehicleTests {
    private VehicleTests() {
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing, int rpm) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).getAllBehaviours().stream().filter(b -> b instanceof ScrollValueBehaviour)
                .forEach(b -> ((ScrollValueBehaviour) b).setValue(rpm));
    }

    private static void clutch(ServerLevel level, BlockPos at, Direction.Axis axis) {
        level.setBlockAndUpdate(at, AllBlocks.CLUTCH.getDefaultState().setValue(BlockStateProperties.AXIS, axis));
    }

    /** The board stands at the plank east of it and looks east, with a battery below it; output 0 goes to its left, 1 to its right, 2 to its top. */
    private static void pilot(ServerLevel level, BlockPos at, String program, Function<Design, ItemStack> card) {
        level.setBlockAndUpdate(at.east(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(at.below(), Reg.CREATIVE_BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(at, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.WEST));
        Draft d = WorldTests.draft("pilot");
        Part mcu = Examples.wrench(d.add("mcu", 2, 2), program);
        Side[] sides = {Side.LEFT, Side.RIGHT, Side.TOP};
        for (int i = 0; i < 3; i++) {
            Part bit = d.add("threshold", 20, 1 + 6 * i).param(1);
            d.wire(mcu, "OUT" + i, bit, "A");
            d.wire(bit, ">=", d.add("rs_out", 27, 1 + 6 * i).param(sides[i].ordinal()), "A");
        }
        ((CircuitHostEntity) level.getBlockEntity(at)).setCard(0, card.apply(d.design));
    }

    private static void assembler(ServerLevel level, BlockPos base, AABB glue) {
        level.setBlockAndUpdate(base.offset(-3, 1, 0), block("simulated:physics_assembler").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        level.addFreshEntity(new SuperGlueEntity(level, glue));
    }

    private static void load(ServerLevel level, BlockPos base, int far) {
        for (int x = -96; x <= far; x += 16) {
            for (int z = -160; z <= 208; z += 16) {
                level.setChunkForced(base.getX() + x >> 4, base.getZ() + z >> 4, true);
                level.getChunk(base.getX() + x >> 4, base.getZ() + z >> 4);
            }
        }
    }

    /** The program of the handbook, which also tells its speed. */
    private static String program(String text, BlockPos goal) {
        return Autopilots.to(text, goal.getX(), goal.getY(), goal.getZ()).replace("  wait\n", "  output 2 = speed\n  wait\n");
    }

    /** What the program reads, so that the words can be held against the real movement. */
    private static int out(CircuitHostEntity board, int port) {
        return board.runner(0).sim().cell(0).out(port);
    }

    // ---- car

    /** Four driven wheels; the clutch of a side lets it stand, so the car turns there like a digger. */
    public static void buildCar(ServerLevel level, BlockPos base, BlockPos goal, Function<Design, ItemStack> card) {
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-3, 0, -3), base.offset(3, 0, 3))) {
            level.setBlockAndUpdate(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for (int side = -1; side <= 1; side += 2) {
            Direction out = side < 0 ? Direction.NORTH : Direction.SOUTH;
            for (int x = -1; x <= 1; x += 2) {
                motor(level, base.offset(2 * x, 0, side), out, -64 * side);
                clutch(level, base.offset(2 * x, 0, 2 * side), Direction.Axis.Z);
                BlockPos at = base.offset(2 * x, 0, 3 * side);
                level.setBlockAndUpdate(at, block("offroad:wheel_mount").setValue(BlockStateProperties.HORIZONTAL_FACING, out));
                try {
                    Object wheel = level.getBlockEntity(at);
                    ((Container) wheel.getClass().getMethod("getInventory").invoke(wheel)).setItem(0,
                            new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("offroad:tire"))));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        pilot(level, base.offset(0, 1, 0), program(Autopilots.CAR, goal), card);
        // the wire lies on the planks between the two clutches of a side and wakes both
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 1; z <= 2; z++) {
                level.setBlockAndUpdate(base.offset(0, 1, z * side), Blocks.REDSTONE_WIRE.defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(-1, 1, 2 * side), Blocks.REDSTONE_WIRE.defaultBlockState());
            level.setBlockAndUpdate(base.offset(1, 1, 2 * side), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        assembler(level, base, new AABB(base.offset(-3, 0, -3)).minmax(new AABB(base.offset(3, 1, 3))));
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void boardDrivesACar(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos base = new BlockPos(7000, -57, 2004 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        BlockPos goal = base.offset(50, 0, 30);
        load(level, base, 96);
        drive(t, level, base, goal, "CAR", 100, () -> buildCar(level, base, goal, d -> WorldTests.item(t, d)), 12, 6);
    }

    // ---- plane

    /** Wide wings and a small tail; one propeller on each side, which steer by standing still. */
    public static void buildPlane(ServerLevel level, BlockPos base, BlockPos goal, Function<Design, ItemStack> card) {
        BlockState body = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wing = AllBlocks.SAIL.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP);
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-9, 0, 0), base.offset(4, 0, 0))) {
            level.setBlockAndUpdate(p, body);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 1; z <= 9; z++) {
                for (int x = -2; x <= 0; x++) {
                    level.setBlockAndUpdate(base.offset(x, 0, z * side), wing);
                }
                if (z <= 2) {
                    level.setBlockAndUpdate(base.offset(1, 0, z * side), body);
                }
            }
            for (int z = 1; z <= 4; z++) {
                level.setBlockAndUpdate(base.offset(-9, 0, z * side), block("simulated:white_symmetric_sail").setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            }
            level.setBlockAndUpdate(base.offset(2, 0, 2 * side), body);
            motor(level, base.offset(1, 0, 3 * side), Direction.EAST, -256);
            clutch(level, base.offset(2, 0, 3 * side), Direction.Axis.X);
            level.setBlockAndUpdate(base.offset(3, 0, 3 * side), block("aeronautics:andesite_propeller").setValue(BlockStateProperties.FACING, Direction.EAST));
        }
        for (int y = 1; y <= 2; y++) {
            level.setBlockAndUpdate(base.offset(-9, y, 0), block("simulated:white_symmetric_sail").setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        }
        pilot(level, base.offset(1, 1, 0), program(Autopilots.PLANE, goal), card);
        for (int z = -2; z <= 2; z++) {
            if (z != 0) {
                level.setBlockAndUpdate(base.offset(1, 1, z), Blocks.REDSTONE_WIRE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(base.offset(2, 1, -2), Blocks.REDSTONE_WIRE.defaultBlockState());
        level.setBlockAndUpdate(base.offset(2, 1, 2), Blocks.REDSTONE_WIRE.defaultBlockState());
        assembler(level, base, new AABB(base.offset(-9, 0, -9)).minmax(new AABB(base.offset(4, 2, 9))));
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void boardTurnsAPlaneToTheRight(GameTestHelper t) {
        fly(t, 8000, 70);
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void boardTurnsAPlaneToTheLeft(GameTestHelper t) {
        fly(t, 9000, -70);
    }

    /** It is in the air already; the board only has to turn it there and hold it upright, not to take off, to land or to come back. */
    private static void fly(GameTestHelper t, int x, int aside) {
        ServerLevel level = t.getLevel();
        BlockPos base = new BlockPos(x, 60, 2004 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        BlockPos goal = base.offset(120, 0, aside);
        load(level, base, 192);
        drive(t, level, base, goal, "PLANE" + aside, 0, () -> buildPlane(level, base, goal, d -> WorldTests.item(t, d)), 20, 30);
    }

    // ---- wires

    /** Wires, a battery, a motor and a bulb on a raft: all of it goes aboard, nothing falls off or is doubled, and it still runs there. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void wiresComeAboard(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos base = new BlockPos(10000, -58, 2004 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        load(level, base, 32);
        t.runAtTickTime(60, () -> {
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-3, 0, -3), base.offset(3, 0, 3))) {
                level.setBlockAndUpdate(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(0, 1, 3), Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.WEST));
            level.setBlockAndUpdate(base.offset(-1, 1, -3), Reg.CREATIVE_BATTERY.get().defaultBlockState());
            level.setBlockAndUpdate(base.offset(3, 1, -3), Reg.ELECTRIC_BULB.get().defaultBlockState());
            level.setBlockAndUpdate(base.offset(2, 1, 1), Reg.MOTOR.get().defaultBlockState());
            BlockEntity battery = level.getBlockEntity(base.offset(-1, 1, -3));
            PowerGrids.connect(battery, 0, level.getBlockEntity(base.offset(3, 1, -3)), 0, WireKind.COPPER);
            PowerGrids.connect(battery, 1, level.getBlockEntity(base.offset(3, 1, -3)), 1, WireKind.COPPER);
            PowerGrids.connect(battery, 0, level.getBlockEntity(base.offset(2, 1, 1)), 0, WireKind.CORD);
            // one battery of four blocks, and a bulb on the ground whose wire has to come off
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-3, 1, 1), base.offset(-2, 1, 2))) {
                level.setBlockAndUpdate(p, Reg.INDUSTRIAL_BATTERY.get().defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(6, -1, 0), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(base.offset(6, 0, 0), Reg.ELECTRIC_BULB.get().defaultBlockState());
            PowerGrids.connect(level.getBlockEntity(base.offset(2, 1, 1)), 0, level.getBlockEntity(base.offset(6, 0, 0)), 0, WireKind.HIGH_VOLTAGE);
            assembler(level, base, new AABB(base.offset(-3, 0, -3)).minmax(new AABB(base.offset(3, 2, 3))));
        });
        t.runAtTickTime(90, () -> {
            WorldTests.check(t, level.getBlockState(base.offset(3, 1, -3)).getValue(ElectricBulbBlock.LIT), "It should shine on the ground already");
            ((BatteryBankBlock.Entity) level.getBlockEntity(base.offset(-3, 1, 1))).setEnergy(150_000);
            WorldTests.eq(t, 4, ((BatteryBankBlock.Entity) level.getBlockEntity(base.offset(-3, 1, 1))).blocks(), "blocks of the battery on the ground");
            AirshipTests.lift(level, base);
        });
        t.runAtTickTime(200, () -> {
            CircuitHostEntity board = AirshipTests.find(level, base);
            WorldTests.check(t, board != null && board.aboard(), "It was not assembled");
            BlockPos deck = board.getBlockPos().offset(0, -1, -3);
            BlockEntity battery = level.getBlockEntity(deck.offset(-1, 1, -3)), bulb = level.getBlockEntity(deck.offset(3, 1, -3)), motor = level.getBlockEntity(deck.offset(2, 1, 1));
            WorldTests.check(t, battery instanceof Electric && bulb instanceof Electric && motor instanceof Electric, "Lost: " + battery + ", " + bulb + ", " + motor);
            WorldTests.eq(t, 4, ((Electric) battery).ports().links().size(), "wires on the battery");
            WorldTests.eq(t, 2, ((Electric) bulb).ports().links().size(), "wires on the bulb");
            WorldTests.check(t, bulb.getBlockState().getValue(ElectricBulbBlock.LIT), "The bulb went out, has " + ((Electric) bulb).ports().volts() + " V");
            WorldTests.check(t, Math.abs(((KineticBlockEntity) motor).getSpeed()) > 8, "The motor stands still with " + ((Electric) motor).ports().volts() + " V");
            WorldTests.eq(t, 2, ((Electric) motor).ports().links().size(), "wires on the motor");
            BatteryBankBlock.Entity bank = (BatteryBankBlock.Entity) level.getBlockEntity(deck.offset(-3, 1, 1));
            WorldTests.eq(t, 4, bank.blocks(), "blocks of the battery");
            WorldTests.eq(t, 150_000, bank.energy().getEnergyStored(), "FE in the battery");
            WorldTests.check(t, ((Electric) level.getBlockEntity(base.offset(6, 0, 0))).ports().links().isEmpty(), "The bulb on the ground still has its wire");
            // Sable finds what lies near the raft from both places, so each piece only counts once
            Set<ItemEntity> pieces = new HashSet<>();
            for (Vec3 place : new Vec3[]{Vec3.atCenterOf(base), Vec3.atCenterOf(deck)}) {
                pieces.addAll(level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(place, 24, 24, 24)));
            }
            List<ItemStack> lost = pieces.stream().map(ItemEntity::getItem).toList();
            WorldTests.check(t, lost.size() == 1 && lost.getFirst().is(WireKind.HIGH_VOLTAGE.item()) && lost.getFirst().getCount() == 1,
                    "Only the wire to the ground should fall off: " + lost);
            t.succeed();
        });
    }

    // ---- shared

    private static void drive(GameTestHelper t, ServerLevel level, BlockPos base, BlockPos goal, String name, int stay, Runnable build, double near, double high) {
        CircuitHostEntity[] pilot = new CircuitHostEntity[1];
        Vec3[] now = {Vec3.ZERO};
        long[] there = {0};
        boolean[] underWay = {false};
        double[] lean = {1};
        double[] bow = {0, 0}, real = {0}, worst = {0, 0};
        t.runAtTickTime(60, build);
        t.runAtTickTime(80, () -> AirshipTests.lift(level, base));
        t.onEachTick(() -> {
            if (t.getTick() <= 82 || t.getTick() % 10 != 0) {
                return;
            }
            pilot[0] = pilot[0] == null ? AirshipTests.find(level, base) : pilot[0];
            if (pilot[0] == null) {
                return;
            }
            Vec3 before = now[0];
            now[0] = pilot[0].place();
            underWay[0] |= pilot[0].aboard() && pilot[0].runner(0).sim().course().underWay();
            Vec3 way = Vec3.atCenterOf(goal).subtract(now[0]);
            lean[0] = Math.min(lean[0], pilot[0].roof().y);
            // the word speed against the way really made; both a little smoothed
            real[0] += (Math.min(before.distanceTo(now[0]) * 2, 60) - real[0]) * 0.7;
            if (t.getTick() > 120) {
                worst[0] += Math.abs(real[0] - out(pilot[0], 2));
                worst[1]++;
                if (there[0] == 0 && way.horizontalDistance() > 20) {
                    bow[0] += pilot[0].ahead().multiply(1, 0, 1).normalize().dot(way.multiply(1, 0, 1).normalize());
                    bow[1]++;
                }
            }
            there[0] = way.horizontalDistance() < near && Math.abs(way.y) < high ? there[0] == 0 ? t.getTick() : there[0] : 0;
            if (t.getTick() % 20 == 0) {
                LogUtils.getLogger().info("{} {} left {} ahead {} roof {} speed {} out {} {} {}", name, t.getTick(), way, pilot[0].ahead(), pilot[0].roof(),
                        before.distanceTo(now[0]) * 2, out(pilot[0], 0), out(pilot[0], 1), out(pilot[0], 2));
            }
        });
        t.succeedWhen(() -> {
            WorldTests.check(t, pilot[0] != null, "It was not assembled");
            WorldTests.check(t, there[0] > 0 && t.getTick() - there[0] >= stay, "Not there or not staying: " + Vec3.atCenterOf(goal).subtract(now[0]) + " left");
            WorldTests.check(t, underWay[0], "No advancement for the autopilot");
            WorldTests.check(t, lean[0] > 0.3, "It was thrown about: " + lean[0]);
            WorldTests.check(t, bow[0] / bow[1] > 0.8, "It should go with the bow ahead: " + bow[0] / bow[1]);
            WorldTests.check(t, worst[0] / worst[1] < 2, "The word speed is wrong by " + worst[0] / worst[1]);
        });
    }
}

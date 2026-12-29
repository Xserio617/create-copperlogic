package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectromagnetBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.Side;
import com.cem.create_circuit.world.TableBlock;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

import static com.cem.create_circuit.gametest.WorldTests.ROOM;
import static com.cem.create_circuit.gametest.WorldTests.board;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;
import static com.cem.create_circuit.gametest.WorldTests.link;
import static com.cem.create_circuit.gametest.WorldTests.part;
import static com.cem.create_circuit.gametest.WorldTests.signalFrom;

/** One test for each bug that was found by reading or playing. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RegressionTests {

    private RegressionTests() {
    }

    private static int lying(GameTestHelper t, Item item) {
        return t.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static CompoundTag tag(GameTestHelper t, BlockEntity be) {
        return be.saveWithFullMetadata(t.getLevel().registryAccess());
    }

    private static CircuitHostEntity reload(GameTestHelper t, BlockPos pos, CompoundTag tag) {
        BlockState state = t.getBlockState(pos);
        t.setBlock(pos, Blocks.AIR);
        t.setBlock(pos, state);
        CircuitHostEntity be = t.getBlockEntity(pos);
        be.loadWithComponents(tag, t.getLevel().registryAccess());
        return be;
    }

    /** A log that is pushed against a wall sideways has to lie on its side. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void deployerClicksTheRightFace(GameTestHelper t) {
        BlockPos pos = new BlockPos(1, 3, 3);
        t.setBlock(new BlockPos(4, 3, 3), Blocks.STONE);
        MachineTests.machine(t, 1, 3, 3, Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.EAST), 256);
        t.runAtTickTime(10, () -> {
            IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(pos), null);
            check(t, items != null && ItemHandlerHelper.insertItem(items, new ItemStack(Items.OAK_LOG), false).isEmpty(), "The Deployer takes a log");
        });
        t.succeedWhen(() -> {
            BlockPos log = new BlockPos(3, 3, 3);
            t.assertBlockPresent(Blocks.OAK_LOG, log);
            eq(t, Direction.Axis.X, t.getBlockState(log).getValue(RotatedPillarBlock.AXIS), "axis of the log");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void motorTurnsToTheShaft(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        for (Direction side : Direction.values()) {
            BlockPos shaft = t.absolutePos(pos.relative(side));
            t.getLevel().setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, side.getAxis()));
            BlockHitResult hit = new BlockHitResult(t.absolutePos(pos).getCenter(), Direction.UP, t.absolutePos(pos), false);
            BlockState motor = Reg.MOTOR.get().getStateForPlacement(new BlockPlaceContext(t.getLevel(), null, InteractionHand.MAIN_HAND,
                    new ItemStack(Reg.MOTOR_ITEM.get()), hit));
            eq(t, side, motor.getValue(DirectionalKineticBlock.FACING), "shaft of a motor beside one to the " + side);
            t.getLevel().setBlockAndUpdate(shaft, Blocks.AIR.defaultBlockState());
        }
        t.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void armReachesElectricMachines(GameTestHelper t) {
        BlockPos deployer = new BlockPos(1, 3, 1), saw = new BlockPos(5, 2, 1);
        MachineTests.machine(t, 5, 2, 1, Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP), 128);
        t.setBlock(deployer, Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        t.runAtTickTime(30, () -> {
            ServerLevel level = t.getLevel();
            for (BlockPos p : List.of(deployer, saw)) {
                check(t, ArmInteractionPoint.create(level, t.absolutePos(p), t.getBlockState(p)) != null, "No arm target at " + t.getBlockState(p));
            }
            t.succeed();
        });
    }

    /**
     * Two joined connectors leave on a contraption that turns around, two others stay behind.
     * Create takes the block entity away first, so the blocks cannot drop anything themselves.
     */
    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void wiresOnContraptions(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos a = new BlockPos(4, 2, 3), b = new BlockPos(4, 2, 5), west = new BlockPos(1, 2, 3), east = new BlockPos(7, 2, 3);
        for (BlockPos p : List.of(a, b, west, east)) {
            t.setBlock(p, Reg.CONNECTOR.get());
        }
        for (BlockPos p : List.of(b, west, east)) {
            PowerGrids.connect(t.getBlockEntity(a), 0, t.getBlockEntity(p), 0, WireKind.COPPER);
        }
        List<BlockPos> moving = List.of(a, b);
        CompoundTag[] tags = new CompoundTag[2];
        BlockState[] states = new BlockState[2];
        t.runAtTickTime(5, () -> {
            for (int i = 0; i < 2; i++) {
                BlockPos p = t.absolutePos(moving.get(i));
                tags[i] = tag(t, level.getBlockEntity(p));
                states[i] = level.getBlockState(p);
                level.removeBlockEntity(p);
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS);
            }
        });
        t.runAtTickTime(10, () -> {
            eq(t, 2, lying(t, Reg.COPPER_WIRE.get()), "pieces of the two torn wires");
            StructureTransform turn = new StructureTransform(t.absolutePos(new BlockPos(4, 5, 5)), Direction.Axis.Y, Rotation.CLOCKWISE_180, Mirror.NONE);
            for (int i = 0; i < 2; i++) {
                BlockPos p = turn.apply(moving.get(i).subtract(a));
                level.setBlock(p, turn.apply(states[i]), Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL);
                BlockEntity be = level.getBlockEntity(p);
                be.loadWithComponents(tags[i], level.registryAccess());
                turn.apply(be);
            }
        });
        t.runAtTickTime(15, () -> {
            for (BlockPos p : List.of(new BlockPos(4, 5, 5), new BlockPos(4, 5, 3))) {
                eq(t, 1, ((Electric) t.getBlockEntity(p)).ports().links().size(), "wires left at " + p);
            }
            eq(t, 2, lying(t, Reg.COPPER_WIRE.get()), "pieces after landing");
            t.succeed();
        });
    }

    /** The outputs belong to the sides of the board, so they go around with it. */
    @GameTest(template = ROOM)
    public static void turnedBoardTurnsItsSignal(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, link(part("const1", 1), "Y", part("rs_out", Side.LEFT.ordinal()), "A"));
        Direction[] on = new Direction[1];
        t.runAtTickTime(8, () -> {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                on[0] = signalFrom(t, pos, d) > 0 ? d : on[0];
            }
            check(t, on[0] != null, "The board should give a signal");
            for (Direction d : Direction.Plane.HORIZONTAL) {
                t.setBlock(pos.relative(d), Blocks.REDSTONE_LAMP);
            }
            t.getLevel().setBlockAndUpdate(t.absolutePos(pos), t.getBlockState(pos).rotate(t.getLevel(), t.absolutePos(pos), Rotation.CLOCKWISE_90));
        });
        t.runAtTickTime(20, () -> {
            check(t, be.front() == Direction.EAST, "It looks to " + be.front());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                boolean wanted = d == on[0].getClockWise();
                eq(t, wanted, signalFrom(t, pos, d) > 0, "signal to " + d);
                eq(t, wanted, t.getBlockState(pos.relative(d)).getValue(BlockStateProperties.LIT), "lamp " + d);
            }
            t.succeed();
        });
    }

    /**
     * A magnet without wires is fed by the machine it points to, also when it is turned there later.
     * It runs alone: any electric block that another test places would refresh the grids of the whole world.
     */
    @GameTest(template = ROOM, timeoutTicks = 400, batch = "turned")
    public static void turnedMagnetFindsItsGenerator(GameTestHelper t) {
        BlockPos at = new BlockPos(3, 2, 3), up = at.above(), motor = at.south();
        t.setBlock(motor, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        t.setBlock(at, Reg.ALTERNATOR.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        BlockState away = Reg.COPPER_COIL.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        t.setBlock(up, away);
        t.runAtTickTime(3, () -> ((CreativeMotorBlockEntity) t.getBlockEntity(motor)).getAllBehaviours().stream()
                .filter(b -> b instanceof ScrollValueBehaviour).forEach(b -> ((ScrollValueBehaviour) b).setValue(128)));
        t.runAtTickTime(60, () -> {
            check(t, field(t, up) < 0.05, "It looks away but has a field of " + field(t, up));
            t.setBlock(up, away.setValue(BlockStateProperties.FACING, Direction.DOWN));
        });
        t.runAtTickTime(180, () -> {
            check(t, field(t, up) > 0.5, "Turned to the generator it has a field of " + field(t, up));
            t.setBlock(up, away);
        });
        t.runAtTickTime(300, () -> {
            check(t, field(t, up) < 0.05, "Turned away it still has a field of " + field(t, up));
            t.succeed();
        });
    }

    private static double field(GameTestHelper t, BlockPos magnet) {
        return ((ElectromagnetBlock.Entity) t.getBlockEntity(magnet)).field();
    }

    /** A chunk can be saved before its boards ran once, and a design may be missing for a while. */
    @GameTest(template = ROOM)
    public static void stateSurvivesSavingTwice(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, link(part("dial"), "Y", part("hex"), "A"));
        t.runAtTickTime(3, () -> be.runner(0).use(0, 77));
        t.runAtTickTime(6, () -> {
            CircuitHostEntity once = reload(t, pos, tag(t, be));
            once.runner(0);
            reload(t, pos, tag(t, once));
        });
        t.runAtTickTime(10, () -> {
            CircuitHostEntity now = t.getBlockEntity(pos);
            eq(t, 77, now.runner(0).sim().cell(1).in(0), "dial after saving twice");
            t.succeed();
        });
    }

    /** The input went away while the board was not loaded. */
    @GameTest(template = ROOM)
    public static void oldSignalGoesOut(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4), source = pos.relative(Direction.EAST);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, link(part("rs_in", Side.ANY.ordinal()), "Y", part("rs_out", Side.ANY.ordinal()), "A"));
        t.setBlock(source, Blocks.REDSTONE_BLOCK);
        t.runAtTickTime(8, () -> {
            check(t, signalFrom(t, pos, Direction.WEST) > 0, "The board should give a signal");
            CompoundTag tag = tag(t, be);
            t.setBlock(source, Blocks.AIR);
            reload(t, pos, tag);
        });
        t.runAtTickTime(16, () -> {
            eq(t, 0, signalFrom(t, pos, Direction.WEST), "signal without input");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void tableKeepsDrawings(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4), next = new BlockPos(2, 2, 2);
        t.setBlock(pos, Reg.TABLE.get());
        t.setBlock(next.below(), Blocks.STONE);
        Draft d = WorldTests.draft("Half done");
        d.add("and", 3, 3);
        check(t, ((TableBlock.Entity) t.getBlockEntity(pos)).save("Half done", d.design), "The table takes the drawing");
        t.getLevel().destroyBlock(t.absolutePos(pos), true);
        t.runAtTickTime(3, () -> {
            ItemStack stack = t.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(Reg.TABLE_ITEM.get())).findFirst().orElse(ItemStack.EMPTY).copy();
            check(t, !stack.isEmpty(), "The table drops itself");
            Player player = t.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockPos floor = t.absolutePos(next.below());
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(floor.getCenter().add(0, 0.5, 0), Direction.UP, floor, false)));
            TableBlock.Entity table = t.getBlockEntity(next);
            check(t, table.drafts().containsKey("Half done"), "The drawing is lost, table has " + table.drafts().keySet());
            t.succeed();
        });
    }

    /** A name may have 64 letters; the number of a copy must not make it longer. */
    @GameTest(template = ROOM)
    public static void copiesKeepShortNames(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos, Reg.TABLE.get());
        TableBlock.Entity table = t.getBlockEntity(pos);
        String name = "n".repeat(64);
        Draft d = WorldTests.draft(name);
        for (int i = 0; i < 12; i++) {
            String free = table.freeName(name);
            check(t, free.length() <= 64 && !table.drafts().containsKey(free), "Not a free short name: " + free);
            check(t, table.save(free, d.design), "The table takes the drawing");
        }
        t.succeed();
    }

    /** {@code /tick freeze} stops the current as well. */
    @GameTest(template = ROOM)
    public static void frozenGameUsesNoPower(GameTestHelper t) {
        BlockPos pos = new BlockPos(3, 2, 3), lamp = new BlockPos(5, 2, 3);
        t.setBlock(pos, Reg.BATTERY_BANK.get());
        t.setBlock(lamp, Reg.ELECTRIC_BULB.get());
        BatteryBankBlock.Entity bank = t.getBlockEntity(pos);
        bank.setEnergy(100_000);
        PowerGrids.connect(bank, 0, t.getBlockEntity(lamp), 0, WireKind.CORD);
        t.runAtTickTime(5, () -> {
            var rate = t.getLevel().getServer().tickRateManager();
            int before = bank.energy().getEnergyStored();
            rate.setFrozen(true);
            rate.tick(); // the server does this at the start of each tick; only then it counts as frozen
            try {
                for (int i = 0; i < 40; i++) {
                    PowerGrids.tick(t.getLevel());
                }
            } finally {
                rate.setFrozen(false);
                rate.tick();
            }
            check(t, bank.energy().getEnergyStored() == before, "The battery lost " + (before - bank.energy().getEnergyStored()));
            t.succeed();
        });
    }
}

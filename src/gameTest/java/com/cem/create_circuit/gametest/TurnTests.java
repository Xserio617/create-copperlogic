package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.Aim;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.Turnable;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.stream.Collectors;

/** Placing blocks on all sides, with and without Ctrl, and turning them with Create's Wrench. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TurnTests {

    private static final String ROOM = "empty";
    private static final BlockPos MID = new BlockPos(4, 3, 4);

    private TurnTests() {
    }

    private static void check(GameTestHelper t, boolean ok, String text) {
        if (!ok) {
            t.fail(text);
        }
    }

    /** All machines; what is only there to build with has nothing to turn. */
    private static List<Block> blocks() {
        return BuiltInRegistries.BLOCK.stream().filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(CreateCircuit.MOD_ID)
                && !(b instanceof LiquidBlock) && Reg.DOORS.stream().noneMatch(d -> d.get() == b) && Reg.BUILDING.stream().noneMatch(d -> d.get() == b)).collect(Collectors.toList());
    }

    /** A whole right click: the event that keeps windows shut, then the item. */
    private static void wrench(GameTestHelper t, Player player, BlockPos at, Direction side) {
        ItemStack stack = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = t.absolutePos(at);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false);
        var event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit);
        check(t, event.getUseBlock() == TriState.FALSE, "The Wrench opens the window of " + t.getBlockState(at));
        stack.useOn(new UseOnContext(t.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
    }

    private static BlockState place(GameTestHelper t, Block block, Player player, Direction side, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
        BlockPos pos = t.absolutePos(MID);
        ItemStack stack = new ItemStack(block);
        return block.getStateForPlacement(new BlockPlaceContext(t.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), side, pos.relative(side.getOpposite()), false)));
    }

    /** Four turns around any side are none, and every block that has a direction reacts to at least one side. */
    @GameTest(template = ROOM, timeoutTicks = 40)
    public static void wrenchTurnsEveryBlock(GameTestHelper t) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        List<Block> fixed = List.of(Reg.UTILITY_GENERATOR.get(), Reg.ROTOR_PART.get());
        for (Block block : blocks()) {
            check(t, block instanceof IWrenchable, block + " does not know the Wrench");
            BlockState before = block.defaultBlockState();
            boolean turned = false;
            for (Direction side : Direction.values()) {
                t.setBlock(MID, before);
                for (int i = 0; i < 4; i++) {
                    wrench(t, player, MID, side);
                    turned |= t.getBlockState(MID) != before;
                }
                check(t, t.getBlockState(MID) == before || block instanceof DirectionalAxisKineticBlock && t.getBlockState(MID).is(block),
                        "Four turns around " + side + " gave " + t.getBlockState(MID));
            }
            check(t, turned != fixed.contains(block), block + (turned ? " must not turn" : " does not turn"));
            t.destroyBlock(MID);
        }
        t.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 40)
    public static void sneakingWithTheWrenchPicksUp(GameTestHelper t) {
        for (Block block : blocks()) {
            if (block == Reg.ROTOR_PART.get()) {
                continue;
            }
            Player player = t.makeMockPlayer(GameType.SURVIVAL);
            player.setShiftKeyDown(true);
            t.setBlock(MID, block.defaultBlockState());
            wrench(t, player, MID, Direction.UP);
            check(t, t.getBlockState(MID).isAir(), block + " stays");
            check(t, block == Reg.BOARD.get() || player.getInventory().contains(new ItemStack(block)), block + " is not in the inventory");
        }
        t.succeed();
    }

    /** The table of the 24 poses agrees with the block states of older worlds and with turning a structure. */
    @GameTest(template = ROOM)
    public static void posesAgree(GameTestHelper t) {
        Vec3 p = new Vec3(0.1, 0.2, 0.7);
        for (Block block : blocks()) {
            if (!(block instanceof Turnable turnable)) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                BlockState same = turnable.stand(state, turnable.top(state), turnable.front(state));
                check(t, turnable.point(state, p).distanceTo(turnable.point(same, p)) < 1e-6, state + " is not " + same);
                Vec3 at = turnable.point(state, p), turned = turnable.point(state.rotate(Rotation.CLOCKWISE_90), p);
                check(t, turned.distanceTo(new Vec3(1 - at.z, at.y, at.x)) < 1e-6, state + " turns to " + turned);
            }
        }
        for (Direction side : Direction.values()) {
            BlockState state = Reg.ELECTRIC_BULB.get().defaultBlockState().setValue(BlockStateProperties.FACING, side);
            check(t, ((Turnable) Reg.ELECTRIC_BULB.get()).point(state, p).distanceTo(Electric.turn(p, side)) < 1e-6, "Old terminals move: " + side);
        }
        t.succeed();
    }

    /** Bulbs on the floor, a wall and the ceiling light up, and go on after a turn with the Wrench. */
    @GameTest(template = ROOM, timeoutTicks = 80)
    public static void bulbsOnWallAndCeiling(GameTestHelper t) {
        BlockPos source = new BlockPos(1, 2, 1);
        t.setBlock(source, Reg.BATTERY_BANK.get());
        BatteryBankBlock.Entity battery = t.getBlockEntity(source);
        battery.setEnergy(200_000);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        List<BlockPos> places = List.of(new BlockPos(3, 2, 1), new BlockPos(3, 2, 3), new BlockPos(3, 2, 5));
        List<Direction> sides = List.of(Direction.UP, Direction.EAST, Direction.DOWN);
        for (int i = 0; i < 3; i++) {
            BlockState state = place(t, Reg.ELECTRIC_BULB.get(), player, sides.get(i), 0, 0);
            check(t, state.getValue(BlockStateProperties.FACING) == sides.get(i), "Placed as " + state);
            t.setBlock(places.get(i), state);
            PowerGrids.connect(battery, 0, t.getBlockEntity(places.get(i)), 0, WireKind.CORD);
        }
        Runnable lit = () -> places.forEach(p -> {
            check(t, t.getBlockState(p).getValue(ElectricBulbBlock.LIT), "Dark: " + t.getBlockState(p));
            BlockEntity bulb = t.getBlockEntity(p);
            check(t, ((Electric) bulb).ports().links().size() == 2, "Wires lost");
        });
        t.runAtTickTime(20, () -> {
            lit.run();
            for (BlockPos p : places) {
                Vec3 before = Ports.end(t.getBlockEntity(p), 0);
                wrench(t, player, p, Direction.NORTH);
                check(t, Ports.end(t.getBlockEntity(p), 0).distanceTo(before) > 0.1, "The wire stays where it was");
            }
        });
        t.runAtTickTime(40, () -> {
            lit.run();
            t.succeed();
        });
    }

    /** Yaw 0 looks south, 90 west; pitch 80 looks down. */
    @GameTest(template = ROOM)
    public static void ctrlPlacesWhereThePlayerLooks(GameTestHelper t) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        Block bulb = Reg.ELECTRIC_BULB.get(), motor = Reg.MOTOR.get(), rack = Reg.RACK.get(), resistor = Reg.RESISTOR.get(), press = Reg.HYDRAULIC_PRESS.get();
        var facing = BlockStateProperties.FACING;
        var around = BlockStateProperties.HORIZONTAL_FACING;
        check(t, place(t, bulb, player, Direction.UP, 90, 10).getValue(facing) == Direction.UP, "Without Ctrl the clicked side counts");
        check(t, place(t, rack, player, Direction.UP, 90, 10).getValue(around) == Direction.EAST, "Without Ctrl the front looks at the player");
        BlockState wall = place(t, resistor, player, Direction.EAST, 90, 10);
        check(t, wall.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.WALL && wall.getValue(around) == Direction.EAST, "Resistor on a wall: " + wall);
        Aim.hold(player, Aim.LOOK);
        check(t, place(t, bulb, player, Direction.UP, 90, 10).getValue(facing) == Direction.WEST, "Bulb with Ctrl");
        check(t, place(t, bulb, player, Direction.EAST, 90, 80).getValue(facing) == Direction.DOWN, "Bulb with Ctrl, looking down");
        check(t, place(t, rack, player, Direction.UP, 90, 80).getValue(around) == Direction.WEST, "Rack with Ctrl");
        check(t, place(t, motor, player, Direction.UP, 0, 10).getValue(DirectionalKineticBlock.FACING) == Direction.SOUTH, "Motor with Ctrl");
        BlockState ahead = place(t, press, player, Direction.UP, 0, 10);
        // sneaking may be on Ctrl itself: that must not turn it back again
        player.setShiftKeyDown(true);
        check(t, place(t, motor, player, Direction.UP, 0, 10).getValue(DirectionalKineticBlock.FACING) == Direction.SOUTH, "Motor with sneaking on Ctrl");
        check(t, place(t, bulb, player, Direction.UP, 90, 10).getValue(facing) == Direction.WEST, "Bulb with sneaking on Ctrl");
        Aim.hold(player, Aim.BACK);
        check(t, place(t, bulb, player, Direction.UP, 90, 10).getValue(facing) == Direction.EAST, "Bulb with Ctrl and Shift");
        check(t, place(t, press, player, Direction.UP, 0, 10).getValue(HorizontalKineticBlock.HORIZONTAL_FACING)
                == ahead.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite(), "Press with Ctrl and Shift");
        Aim.hold(player, Aim.OFF);
        check(t, place(t, motor, player, Direction.UP, 0, 10).getValue(DirectionalKineticBlock.FACING) == Direction.SOUTH, "Motor while sneaking, as in Create");
        player.setShiftKeyDown(false);
        check(t, place(t, motor, player, Direction.UP, 0, 10).getValue(DirectionalKineticBlock.FACING) == Direction.NORTH, "Motor looks at the player, as in Create");
        check(t, place(t, bulb, player, Direction.UP, 90, 10).getValue(facing) == Direction.UP, "Ctrl let go");
        t.succeed();
    }
}

package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.cem.create_circuit.gametest.WorldTests.ROOM;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;

/** Right expectations that the mod does not meet yet. Make a test required when its bug is fixed. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KnownBugTests {

    private KnownBugTests() {
    }

    /** Optional: BoardRunner.stop() clears redstone, bus and links, but the Speed Controller keeps the last speed. */
    @GameTest(template = ROOM)
    public static void speedOutStopsWithoutPower(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        t.setBlock(pos.south(), AllBlocks.ROTATION_SPEED_CONTROLLER.get());
        Draft d = GapTests.thirsty();
        Part rpm = d.add("const8", 14, 16).param(64), out = d.add("speed_out", 24, 16).param(1);
        d.wire(rpm, "Y", out, "RPM");
        CircuitHostEntity be = WorldTests.board(t, pos, Direction.NORTH, d.design);
        be.energy().receiveEnergy(4 * 15, false);
        t.runAtTickTime(8, () -> eq(t, 64, speed(t, pos), "speed with power"));
        t.runAtTickTime(40, () -> {
            check(t, be.runner(0).status() == BoardRunner.Status.NO_POWER, "The power should be gone");
            eq(t, 0, speed(t, pos), "speed without power");
            t.succeed();
        });
    }

    /**
     * Optional: PowerGrids goes on with a battery whose chunk should unload, and BatteryBankBlock.serve() reads the
     * blocks around it each tick. Every read is a new ticket for the chunk, so it is never unloaded.
     */
    @GameTest(template = ROOM, timeoutTicks = 600, batch = "chunks")
    public static void batteryLetsItsChunkUnload(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ChunkPos battery = new ChunkPos(t.absolutePos(BlockPos.ZERO).offset(0, 0, -960)), empty = new ChunkPos(battery.x, battery.z - 20);
        GapTests.force(level, battery, 1, true);
        GapTests.force(level, empty, 1, true);
        BlockPos full = battery.getBlockAt(8, 100, 8), other = empty.getBlockAt(8, 100, 8);
        for (BlockPos p : new BlockPos[]{full, other}) {
            level.setBlockAndUpdate(p, Reg.BATTERY_BANK.get().defaultBlockState());
        }
        ((BatteryBankBlock.Entity) level.getBlockEntity(full)).setEnergy(200_000);
        t.startSequence()
                .thenWaitUntil(() -> check(t, GapTests.ticks(level, full) && GapTests.ticks(level, other), "The chunks do not tick yet"))
                .thenIdle(20)
                .thenExecute(() -> {
                    GapTests.force(level, battery, 1, false);
                    GapTests.force(level, empty, 1, false);
                })
                .thenWaitUntil(() -> check(t, !level.isLoaded(other), "Even the chunk with an empty battery stays"))
                .thenIdle(200)
                .thenExecute(() -> {
                    boolean stays = level.isLoaded(full);
                    level.removeBlock(full, false);
                    check(t, !stays, "The chunk with a charged battery is still loaded after 200 ticks");
                })
                .thenSucceed();
    }

    private static int speed(GameTestHelper t, BlockPos board) {
        return ((SpeedControllerBlockEntity) t.getBlockEntity(board.south())).targetSpeed.getValue();
    }
}

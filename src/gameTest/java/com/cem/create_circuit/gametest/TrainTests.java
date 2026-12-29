package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.condition.RedstoneLinkCondition;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** A real train of Create with a board aboard, far from the other tests. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrainTests {
    private static final int LENGTH = 60, FROM = 8, TO = 50;
    private static final String GO = "minecraft:emerald|minecraft:gold_ingot", NEAR = "minecraft:diamond|minecraft:gold_ingot";

    private TrainTests() {
    }

    private static StationBlockEntity station(ServerLevel level, BlockPos track, boolean east) {
        BlockPos at = track.offset(0, 0, 3);
        level.setBlockAndUpdate(at, AllBlocks.TRACK_STATION.getDefaultState());
        StationBlockEntity station = (StationBlockEntity) level.getBlockEntity(at);
        CompoundTag tag = station.saveWithoutMetadata(level.registryAccess());
        tag.put("TargetTrack", NbtUtils.writeBlockPos(track.subtract(at)));
        tag.putBoolean("TargetDirection", east);
        tag.putBoolean("Ortho", true);
        tag.putUUID("Id", UUID.randomUUID());
        station.loadWithComponents(tag, level.registryAccess());
        return station;
    }

    private static Train train(BlockPos start) {
        return Create.RAILWAYS.trains.values().stream().filter(x -> x.carriages.getFirst().anyAvailableEntity() != null
                && x.carriages.getFirst().anyAvailableEntity().position().distanceTo(start.getCenter()) < 100).findFirst().orElse(null);
    }

    /** Which doors aboard are open; both halves have to agree. */
    private static Map<String, Boolean> doors(GameTestHelper t, Train train) {
        Map<String, Boolean> open = new TreeMap<>();
        for (var info : train.carriages.getFirst().anyAvailableEntity().getContraption().getBlocks().values()) {
            if (info.state().getBlock() instanceof SlidingDoorBlock door) {
                boolean now = info.state().getValue(DoorBlock.OPEN);
                Boolean half = open.put(door.getDescriptionId(), now);
                WorldTests.check(t, half == null || half == now, "Only one half of " + door + " is open");
            }
        }
        return open;
    }

    private static double x(Train train) {
        return train.carriages.getFirst().anyAvailableEntity().getX();
    }

    /**
     * A board at the station lets the train go. The board aboard knows the way to the second station, drives at half speed near it
     * and tells the board there by a Redstone Link that it comes. Taken apart, the board aboard goes on where it was.
     * The doors of the mod open at the stations and stay shut on the way, like the one of Create beside them.
     */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void boardDrivesATrain(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        // tests lie millions of blocks out, further than programs can count; the world stays, so each run takes a new line
        BlockPos base = new BlockPos(2000, 0, 2004 + 208 * Math.floorMod(t.absolutePos(BlockPos.ZERO).getX(), 120));
        for (int x = -16; x <= LENGTH + 16; x += 8) {
            level.setChunkForced(base.getX() + x >> 4, base.getZ() >> 4, true);
            level.setChunkForced(base.getX() + x >> 4, base.getZ() + 4 >> 4, true);
            level.getChunk(base.getX() + x >> 4, base.getZ() >> 4);
            level.getChunk(base.getX() + x >> 4, base.getZ() + 4 >> 4);
        }
        for (int x = 0; x < LENGTH; x++) {
            level.setBlockAndUpdate(base.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(base.offset(x, 0, 0), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO));
        }
        BlockPos start = base.offset(FROM, 0, 0), end = base.offset(TO, 0, 0);
        StationBlockEntity[] stations = new StationBlockEntity[2];
        CircuitHostEntity[] near = new CircuitHostEntity[1];
        double[] seen = {0, 0};
        // a player without a client, whose packets go nowhere; the fake players of NeoForge get no advancements
        ServerPlayer watcher = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "watcher"), ClientInformation.createDefault());
        watcher.connection = FakePlayerFactory.getMinecraft(level).connection;
        level.addNewPlayer(watcher);
        AdvancementHolder autopilot = level.getServer().getAdvancements().get(ResourceLocation.parse("create_circuit:autopilot"));
        t.runAtTickTime(60, () -> {
            stations[0] = station(level, start, true);
            stations[1] = station(level, end, false);
        });
        t.runAtTickTime(140, () -> {
            WorldTests.check(t, stations[0].getStation() != null && stations[1].getStation() != null, "The stations did not find their track, ticking: " + level.isPositionEntityTicking(start) + ", " + level.getBlockState(start) + ", " + stations[0].edgePoint.hasValidTrack());
            stations[0].getStation().name = "A";
            stations[1].getStation().name = "B";
            WorldTests.check(t, stations[0].enterAssemblyMode(null), "No assembly mode");
            Direction way = stations[0].getAssemblyDirection();
            BlockPos bogey = start.relative(way).above();
            level.setBlockAndUpdate(bogey, AllBlocks.SMALL_BOGEY.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            BlockPos floor = bogey.above();
            for (int i = -1; i <= 1; i++) {
                level.setBlockAndUpdate(floor.offset(i, 0, 0), AllBlocks.RAILWAY_CASING.getDefaultState());
            }
            // controls and a blaze on each side of the middle, so that it can go both ways
            level.setBlockAndUpdate(floor.above(), AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
            for (Direction d : List.of(Direction.EAST, Direction.WEST)) {
                level.setBlockAndUpdate(floor.above().relative(d), AllBlocks.TRAIN_CONTROLS.getDefaultState().setValue(ControlsBlock.FACING, d.getOpposite()));
            }
            List<Block> doors = List.of(Reg.STEEL_FOLDING_DOOR.get(), AllBlocks.BRASS_DOOR.get(), Reg.WORKSHOP_SLIDING_DOOR.get());
            for (int i = 0; i < 3; i++) {
                BlockPos low = floor.offset(i - 1, 1, -1);
                BlockState door = doors.get(i).defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
                level.setBlockAndUpdate(low.below(), AllBlocks.RAILWAY_CASING.getDefaultState());
                level.setBlock(low, door, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(low.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            BlockPos at = floor.offset(0, 0, 1);
            level.setBlockAndUpdate(at, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.SOUTH));
            Draft d = WorldTests.draft("driver");
            Part mcu = Examples.wrench(d.add("mcu", 2, 2), "go " + end.getX() + ", " + end.getY() + ", " + end.getZ()
                    + "\nforever\n  if distance < 20\n    output 0 = 100\n    output 1 = 1\n  else\n    output 0 = 255\n    output 1 = 0\n  end\n  output 2 = distance\n  wait\nend\n");
            d.wire(mcu, "OUT0", d.add("speed_out", 20, 2), "RPM");
            Part bit = d.add("threshold", 20, 12).param(1);
            d.wire(mcu, "OUT1", bit, "A");
            d.wire(bit, ">=", d.add("link_out", 27, 12).text(NEAR), "A");
            ((CircuitHostEntity) level.getBlockEntity(at)).setCard(0, WorldTests.item(t, d.design));
            level.addFreshEntity(new SuperGlueEntity(level, new AABB(bogey.offset(-1, 0, -1)).minmax(new AABB(bogey.offset(1, 3, 1)))));
        });
        t.runAtTickTime(145, () -> stations[0].assemble(UUID.randomUUID()));
        t.runAtTickTime(160, () -> {
            Train train = train(start);
            WorldTests.check(t, train != null, "Not assembled: " + stations[0].saveWithoutMetadata(level.registryAccess()).get("LastException") + ", trains: " + Create.RAILWAYS.trains.size());
            stations[0].exitAssemblyMode();
            RedstoneLinkCondition wait = new RedstoneLinkCondition();
            wait.freq = CreateBridge.frequency(GO);
            Schedule plan = new Schedule();
            plan.cyclic = false;
            for (String name : List.of("A", "B")) {
                DestinationInstruction to = new DestinationInstruction();
                to.getData().putString("Text", name);
                ScheduleEntry entry = new ScheduleEntry();
                entry.instruction = to;
                entry.conditions.add(new ArrayList<>(List.of(wait)));
                plan.entries.add(entry);
            }
            train.runtime.setSchedule(plan, false);
            BlockPos hears = end.offset(0, 0, 5);
            level.setBlockAndUpdate(hears, Reg.BOARD.get().defaultBlockState());
            near[0] = (CircuitHostEntity) level.getBlockEntity(hears);
            near[0].setCard(0, WorldTests.item(t, WorldTests.link(WorldTests.part("link_in").text(NEAR), "Y", WorldTests.part("led"), "A")));
        });
        t.runAtTickTime(260, () -> {
            Train train = train(start);
            WorldTests.check(t, Math.abs(x(train) - start.getX()) < 2, "It should wait for the link, is " + (x(train) - start.getX()) + " blocks away");
            WorldTests.eq(t, 0, near[0].runner(0).sim().cell(0).out(0), "link while the train is far");
            WorldTests.eq(t, 3, doors(t, train).size(), "doors aboard");
            WorldTests.check(t, !doors(t, train).containsValue(false), "Open at the first station: " + doors(t, train));
            BlockPos lets = start.offset(0, 0, 5);
            level.setBlockAndUpdate(lets, Reg.BOARD.get().defaultBlockState());
            ((CircuitHostEntity) level.getBlockEntity(lets)).setCard(0,
                    WorldTests.item(t, WorldTests.link(WorldTests.part("const1", 1), "Y", WorldTests.part("link_out").text(GO), "A")));
        });
        t.onEachTick(() -> {
            Train train = t.getTick() > 260 ? train(start) : null;
            if (train != null) {
                watcher.setPos(x(train), 20, start.getZ());
                double left = end.getX() - x(train);
                if (left < TO - FROM - 10 && left > 10) {
                    WorldTests.check(t, !doors(t, train).containsValue(true), "Open on the way: " + doors(t, train));
                }
                seen[left > 22 ? 0 : 1] = Math.max(seen[left > 22 ? 0 : 1], Math.abs(train.throttle));
            }
        });
        t.succeedWhen(() -> {
            WorldTests.check(t, t.getTick() > 300, "Too early");
            Train train = train(start);
            WorldTests.check(t, Math.abs(x(train) - end.getX()) < 2 && train.speed == 0, "On its way: " + (end.getX() - x(train)) + " left, speed " + train.speed
                    + ", throttle " + train.throttle + ", " + train.runtime.state + " " + train.runtime.currentEntry + (train.runtime.paused ? " paused" : "")
                    + ", drivers " + train.hasForwardConductor() + "/" + train.hasBackwardConductor() + ", at " + (train.getCurrentStation() == null ? "none" : train.getCurrentStation().name)
                    + ", to " + (train.navigation.destination == null ? "none" : train.navigation.destination.name)
                    + ", signal " + Create.REDSTONE_LINK_NETWORK_HANDLER.hasAnyLoadedPower(CreateBridge.frequency(GO)) + (train.derailed ? ", derailed" : ""));
            WorldTests.check(t, watcher.getAdvancements().getOrStartProgress(autopilot).isDone(), "No advancement for the autopilot");
            WorldTests.check(t, seen[0] == 1, "Full speed at first, was " + seen[0]);
            WorldTests.check(t, train.throttle < 0.4, "Slow near the end, was " + train.throttle);
            WorldTests.eq(t, 1, near[0].runner(0).sim().cell(0).out(0), "link when the train is there");
            WorldTests.check(t, !doors(t, train).containsValue(false), "Open at the second station: " + doors(t, train));
            WorldTests.check(t, train.disassemble(stations[1].getAssemblyDirection(), end.above()), "Cannot be taken apart");
            BlockEntity board = null;
            int halves = 0;
            for (BlockPos p : BlockPos.betweenClosed(end.offset(-3, 0, -3), end.offset(3, 5, 3))) {
                board = level.getBlockEntity(p) instanceof CircuitHostEntity ? level.getBlockEntity(p) : board;
                halves += level.getBlockState(p).getBlock() instanceof SlidingDoorBlock ? 1 : 0;
            }
            WorldTests.check(t, board != null, "The board is lost");
            WorldTests.eq(t, 6, halves, "halves of doors after taking it apart");
            int left = ((CircuitHostEntity) board).runner(0).sim().cell(0).out(2);
            WorldTests.check(t, left < 4, "It should still know that it is there, says " + left);
            level.removePlayerImmediately(watcher, Entity.RemovalReason.DISCARDED);
        });
    }
}

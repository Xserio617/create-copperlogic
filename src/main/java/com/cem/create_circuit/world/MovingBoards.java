package com.cem.create_circuit.world;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Boards and Racks go on working on trains, elevators and everything else that Create moves. */
public final class MovingBoards implements MovementBehaviour {

    /** The boards of one contraption and the cables between them. */
    private static final class Vehicle {
        final Map<BlockPos, CircuitHostEntity> boards = new HashMap<>();
        final Map<BlockPos, BusNetwork> cables = new HashMap<>();
    }

    private static final Map<Contraption, Vehicle> VEHICLES = new WeakHashMap<>();
    private static final int SAVE_INTERVAL = 20;

    record Ride(MovementContext context, Vehicle vehicle, CircuitHostEntity board) {

        BusNetwork bus() {
            return BusNetwork.aboard(p -> {
                var block = context.contraption.getBlocks().get(p);
                return block == null ? Blocks.AIR.defaultBlockState() : block.state();
            }, context.localPos, vehicle.cables, vehicle.boards);
        }

        Direction turned(Direction side) {
            Vec3 now = context.rotation.apply(Vec3.atLowerCornerOf(side.getNormal()));
            return Direction.getNearest(now.x, now.y, now.z);
        }

        /** 255 is full speed for a train, 0 stops it. */
        boolean drive(int rpm) {
            if (context.contraption.entity instanceof CarriageContraptionEntity e && e.getCarriage() != null) {
                e.getCarriage().train.throttle = Math.min(Math.abs(rpm), 255) / 255.0;
                return true;
            }
            return false;
        }
    }

    private static Ride ride(MovementContext context) {
        if (context.temporaryData instanceof Ride r) {
            return r;
        }
        if (context.blockEntityData == null || context.position == null) {
            return null;
        }
        HolderLookup.Provider registries = context.world.registryAccess();
        BlockState state = context.state;
        if (!(BlockEntity.loadStatic(context.localPos, state, context.blockEntityData, registries) instanceof CircuitHostEntity board)) {
            return null;
        }
        Vehicle vehicle = VEHICLES.computeIfAbsent(context.contraption, c -> new Vehicle());
        Ride ride = new Ride(context, vehicle, board);
        board.board(ride);
        vehicle.boards.put(context.localPos, board);
        context.temporaryData = ride;
        return ride;
    }

    @Override
    public void tick(MovementContext context) {
        if (context.world.isClientSide) {
            return;
        }
        Ride ride = ride(context);
        if (ride != null) {
            ride.board.rideTick();
            if (context.world.getGameTime() % SAVE_INTERVAL == 0) {
                save(ride);
            }
        }
    }

    /** Back into the block that the contraption carries, which is what it saves and puts down again. */
    private static void save(Ride ride) {
        CompoundTag tag = ride.context.blockEntityData;
        tag.getAllKeys().removeIf(k -> k.startsWith("State"));
        tag.merge(ride.board.saveCustomOnly(ride.context.world.registryAccess()));
    }

    @Override
    public void writeExtraData(MovementContext context) {
        if (context.temporaryData instanceof Ride r) {
            save(r);
        }
    }

    @Override
    public void stopMoving(MovementContext context) {
        if (context.temporaryData instanceof Ride r) {
            save(r);
            r.board.setRemoved();
            r.vehicle.boards.remove(context.localPos);
            context.temporaryData = null;
        }
    }
}

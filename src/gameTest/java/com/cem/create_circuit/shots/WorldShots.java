package com.cem.create_circuit.shots;

import java.util.ArrayList;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import net.neoforged.fml.ModList;
import com.cem.create_circuit.gametest.AirshipTests;
import com.cem.create_circuit.world.ElectricGrinderBlock;
import com.cem.create_circuit.world.ElectricHeaterBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.cem.create_circuit.world.MeterBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.HangingWires;
import com.cem.create_circuit.world.Ports;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.item.MultimeterItem;
import com.cem.create_circuit.item.WireItem;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Aim;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.CableBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.ContactorBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.DynamoBlock;
import com.cem.create_circuit.world.ElectricBlock;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.SpeakerBlock;
import com.cem.create_circuit.world.Pose;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.WireKind;
import com.cem.create_circuit.world.PowerNode;
import com.cem.create_circuit.world.RackBlock;
import com.cem.create_circuit.world.RheostatBlock;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.TableBlock;
import com.cem.create_circuit.world.Turnable;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Pictures of the blocks, renderers, and items in the world. */
final class WorldShots {

    private WorldShots() {
    }

    /** A rotor with a creative motor behind it and the first {@code housings} of its ring; gives back the one on top. */
    private static BlockEntity generator(ServerLevel level, BlockPos middle, RingGeneratorBlock block, int housings) {
        level.setBlockAndUpdate(middle.south(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        ((CreativeMotorBlockEntity) level.getBlockEntity(middle.south()))
                .getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(32);
        level.setBlockAndUpdate(middle, block.defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, Direction.NORTH));
        List<BlockPos> ring = RingGeneratorBlock.ring(middle, Direction.Axis.Z, block.size.radius());
        ring.subList(ring.size() - housings, ring.size()).forEach(p -> level.setBlockAndUpdate(p, Reg.HOUSING.get().defaultBlockState()));
        return housings < ring.size() ? level.getBlockEntity(middle) : level.getBlockEntity(ring.get(block.size.radius()));
    }

    private static BlockEntity power(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
        return level.getBlockEntity(pos);
    }

    /** Puts the player somewhere, looking at a point. */
    static void look(ServerPlayer player, ServerLevel level, Vec3 feet, Vec3 at) {
        Vec3 d = at.subtract(feet.add(0, player.getEyeHeight(), 0));
        player.teleportTo(level, feet.x, feet.y, feet.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                (float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    }

    static void add(List<Shots.Shot> all) {
        // single circuit board on a workshop wall (close-up of baked PCB & live LEDs)
        all.add(new Shots.Shot("world_wall", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(0, -59, 0);
            backdrop(level, base, 4, 4);
            BlockPos pos = base.offset(0, 1, -1);
            level.setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            if (level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
                host.setCard(0, Reg.example("running_light"));
                host.energy().receiveEnergy(20_000, false);
            }
            player.teleportTo(level, 0.5, -58.5, -2.8, 0, 4);
        }, mc -> {
        }, 25));

        // the room of the unit tests on a wall of Tone Screens, next to the block without a picture
        all.add(new Shots.Shot("world_tones", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(0, -59, 0);
            for (int x = -4; x < 4; x++) {
                for (int y = 0; y < 5; y++) {
                    level.setBlockAndUpdate(base.offset(x, y, 0), Reg.TONE_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
                }
            }
            level.setBlockAndUpdate(base.offset(6, 0, 0), Reg.TONE_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
            BlockPos rack = base.offset(0, 0, 1);
            level.setBlockAndUpdate(rack, Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.SOUTH));
            if (level.getBlockEntity(rack) instanceof CircuitHostEntity host) {
                try {
                    // written by SpeedTest
                    Design d = Design.fromText(java.nio.file.Files.readString(java.nio.file.Path.of("../build/doom/doom-room.txt")));
                    DesignLibrary lib = DesignLibrary.get(level.getServer());
                    host.setCard(0, Reg.finished(CircuitRef.of(lib.add(d), d, lib)));
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
                host.energy().receiveEnergy(20_000, false);
            }
            look(player, level, new Vec3(1, -58.5, -6), new Vec3(1, -56.8, 0));
        }, mc -> {
        }, 40));

        // the game of the folder doom, written by DoomTest: title, first room, walking and shooting. Keys are real Redstone Links
        java.nio.file.Path doom = java.nio.file.Path.of("../build/doom/doom.txt");
        if (java.nio.file.Files.exists(doom)) {
            String[][] held = {{}, {"red"}, {}, {"lime"}, {"lime"}, {"lime", "red"}};
            int[] ticks = {60, 8, 30, 30, 60, 30};
            for (int v = 0; v < held.length; v++) {
                int view = v;
                all.add(new Shots.Shot("world_doom_" + (v + 1), player -> {
                    ServerLevel level = player.serverLevel();
                    level.setDayTime(6000);
                    BlockPos base = new BlockPos(3400, -59, 0);
                    if (view == 0) {
                        for (int x = -4; x < 4; x++) {
                            for (int y = 0; y < 5; y++) {
                                level.setBlockAndUpdate(base.offset(x, y, 0), Reg.TONE_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
                            }
                        }
                        BlockPos rack = base.offset(0, 0, 1);
                        level.setBlockAndUpdate(rack, Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.SOUTH));
                        if (level.getBlockEntity(rack) instanceof CircuitHostEntity host) {
                            try {
                                Design d = Design.fromText(java.nio.file.Files.readString(doom));
                                DesignLibrary lib = DesignLibrary.get(level.getServer());
                                host.setCard(0, Reg.finished(CircuitRef.of(lib.add(d), d, lib)));
                            } catch (java.io.IOException e) {
                                throw new java.io.UncheckedIOException(e);
                            }
                            host.energy().receiveEnergy(20_000, false);
                        }
                    }
                    for (int i = 0; i < 2; i++) {
                        String key = i == 0 ? "red" : "lime";
                        BlockPos at = base.offset(6 + 2 * i, 0, 3);
                        boolean down = List.of(held[view]).contains(key);
                        if (!down) {
                            level.removeBlock(at.above(), false);
                            level.removeBlock(at, false);
                            continue;
                        }
                        level.setBlockAndUpdate(at, Blocks.REDSTONE_BLOCK.defaultBlockState());
                        level.setBlockAndUpdate(at.above(), com.simibubi.create.AllBlocks.REDSTONE_LINK.getDefaultState()
                                .setValue(com.simibubi.create.content.redstone.link.RedstoneLinkBlock.FACING, Direction.UP));
                        if (level.getBlockEntity(at.above()) instanceof com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity link) {
                            ItemStack dye = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(key + "_dye")));
                            // it gets its frequency slots when it is loaded, not when it is placed
                            link.loadWithComponents(link.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
                            var behaviour = link.getBehaviour(com.simibubi.create.content.redstone.link.LinkBehaviour.TYPE);
                            behaviour.setFrequency(true, dye);
                            behaviour.setFrequency(false, dye);
                        }
                        level.updateNeighborsAt(at, Blocks.REDSTONE_BLOCK);
                    }
                    look(player, level, new Vec3(3400, -58.0, -4.6), new Vec3(3400, -56.5, 0));
                }, mc -> {
                }, ticks[v]));
            }
        }

        // chips from the front, the left, the right and below
        for (int v = 0; v < 6; v++) {
            int view = v;
            all.add(new Shots.Shot("world_chips_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(2900 + 20 * view, -59, 0);
                backdrop(level, base, 4, 4);
                BlockPos pos = base.offset(0, 1, -1);
                level.setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                if (level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
                    host.setCard(0, Reg.example(view < 4 ? "running_light" : view == 4 ? "blinker" : "computer"));
                    host.energy().receiveEnergy(20_000, false);
                }
                Vec3 middle = pos.getCenter().add(view == 2 ? -0.2 : view == 4 ? 0 : 0.14, view == 4 ? 0 : 0.12, 0.35);
                Vec3 eye = switch (view) {
                    case 1 -> new Vec3(0.75, 0.1, -0.5);
                    case 2 -> new Vec3(-0.75, 0.1, -0.5);
                    case 3 -> new Vec3(0.1, -0.7, -0.5);
                    default -> new Vec3(0.35, 0.25, -0.75);
                };
                look(player, level, middle.add(eye).add(0, -player.getEyeHeight(), 0), middle);
            }, mc -> mc.options.fov().set(30), 25));
        }

        all.add(new Shots.Shot("world_chips_end", player -> {
        }, mc -> mc.options.fov().set(70), 5));

        // all 24 poses of a block; the cords show whether the terminals are where the model has them
        List<DeferredBlock<? extends Block>> turning = List.of(Reg.ELECTRIC_BULB, Reg.RESISTOR, Reg.TRANSFORMER, Reg.MOTOR, Reg.COPPER_COIL, Reg.FUSE_BOX);
        for (int v = 0; v < turning.size(); v++) {
            int view = v;
            all.add(new Shots.Shot("world_turns_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(3900 + 40 * view, -58, 0);
                Block block = turning.get(view).get();
                for (Direction top : Direction.values()) {
                    int turn = 0;
                    BlockEntity last = null;
                    for (Direction front : Direction.values()) {
                        if (front.getAxis() == top.getAxis()) {
                            continue;
                        }
                        BlockPos pos = base.offset(2 * turn++ - 3, 0, 0).above(2 * top.ordinal());
                        BlockEntity be = power(level, pos, ((Turnable) block).stand(block.defaultBlockState(), top, front));
                        if (last != null) {
                            PowerGrids.connect(last, 0, be, 0, WireKind.CORD);
                        }
                        last = be;
                    }
                }
                look(player, level, new Vec3(base.getX() + 3, base.getY() + 6, -9), Vec3.atCenterOf(base).add(0, 5, 0));
            }, mc -> {
            }, 25));
        }

        // a small room: bulbs, a resistor, a keyboard, a battery and a switch on floor, walls and ceiling
        all.add(new Shots.Shot("world_turned_room", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(4200, -59, 0);
            for (int x = -3; x <= 3; x++) {
                for (int y = 0; y <= 4; y++) {
                    for (int z = 0; z <= 4; z++) {
                        if (y == 4 || z == 4 || Math.abs(x) == 3) {
                            level.setBlockAndUpdate(base.offset(x, y, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                        }
                    }
                }
            }
            var turnable = (Turnable) Reg.ELECTRIC_BULB.get();
            BlockState bulb = Reg.ELECTRIC_BULB.get().defaultBlockState();
            BatteryBankBlock.Entity battery = (BatteryBankBlock.Entity) power(level, base.offset(-1, 0, 2), Reg.BATTERY_BANK.get().defaultBlockState());
            battery.setEnergy(200_000);
            BlockEntity wall = power(level, base.offset(1, 2, 3), turnable.stand(bulb, Direction.NORTH, Direction.DOWN));
            BlockEntity side = power(level, base.offset(-2, 2, 1), turnable.stand(bulb, Direction.EAST, Direction.DOWN));
            BlockEntity ceiling = power(level, base.offset(0, 3, 1), turnable.stand(bulb, Direction.DOWN, Direction.NORTH));
            for (BlockEntity be : List.of(wall, side, ceiling)) {
                PowerGrids.connect(battery, 0, be, 0, WireKind.CORD);
            }
            power(level, base.offset(-1, 2, 3), Reg.RESISTOR.get().stand(Reg.RESISTOR.get().defaultBlockState(), Direction.NORTH, Direction.DOWN));
            power(level, base.offset(2, 1, 1), Reg.KEYBOARD.get().stand(Reg.KEYBOARD.get().defaultBlockState(), Direction.WEST, Direction.DOWN));
            power(level, base.offset(1, 0, 2), Reg.KEYBOARD.get().defaultBlockState());
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 0.3, -3.2), Vec3.atCenterOf(base).add(0, 1.4, 2));
        }, mc -> {
        }, 40));

        // batteries and mixers with their terminals to each side
        all.add(new Shots.Shot("world_turned_posts", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(4240, -59, 0);
            BlockEntity[] last = new BlockEntity[2];
            for (Direction way : Direction.Plane.HORIZONTAL) {
                int i = 2 * way.get2DDataValue() - 3;
                BlockState battery = Reg.BATTERY_BANK.get().defaultBlockState();
                for (int n = 0; n < way.get2DDataValue(); n++) {
                    battery = battery.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
                }
                BlockEntity[] now = {power(level, base.offset(i, 0, 0), battery),
                        power(level, base.offset(i, 2, 2), Reg.ELECTRIC_MIXER.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, way))};
                for (int n = 0; n < 2; n++) {
                    if (last[n] != null) {
                        PowerGrids.connect(last[n], 0, now[n], 0, WireKind.CORD);
                    }
                    last[n] = now[n];
                }
            }
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 3.2, -4.5), Vec3.atCenterOf(base).add(0, 0.8, 1));
        }, mc -> {
        }, 40));

        // the client says that Ctrl is held and places a bulb: it has to lie down, away from the player
        all.add(new Shots.Shot("world_turned_ctrl", player -> {
            ServerLevel level = player.serverLevel();
            BlockPos base = new BlockPos(4280, -60, 0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reg.ELECTRIC_BULB.get()));
            look(player, level, new Vec3(base.getX() + 0.5, -59, -2.5), new Vec3(base.getX() + 0.5, -58.6, 0.5));
        }, mc -> {
            BlockPos on = new BlockPos(4280, -61, 0);
            for (int i = 0; i < 2; i++) {
                Aim.here = i == 0 ? Aim.LOOK : Aim.OFF;
                Net.aim(Aim.here);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                        on.getCenter().add(i, 0.5, 0), Direction.UP, on.offset(i, 0, 0), false));
            }
        }, 40));

        // the Interface Module and the Multimeter from all sides
        for (int v = 0; v < 6; v++) {
            int view = v;
            all.add(new Shots.Shot("world_held_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(3100 + 20 * view, -59, 0);
                floor(level, base.offset(0, 0, 4), 7, 10);
                ItemStack meter = new ItemStack(Reg.MULTIMETER.get());
                if (view < 3) {
                    level.setBlockAndUpdate(base, AllBlocks.ITEM_VAULT.getDefaultState());
                    level.setBlockAndUpdate(base.offset(view == 2 ? 0 : 1, view == 2 ? 1 : 0, 0), Reg.MODULE.get().defaultBlockState()
                            .setValue(ModuleBlock.FACING, view == 2 ? Direction.DOWN : Direction.WEST));
                    level.setBlockAndUpdate(base.offset(0, 0, -1), Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.SOUTH));
                    placeCable(level, base.offset(0, 0, -2));
                    placeCable(level, base.offset(1, 0, -2));
                    placeCable(level, base.offset(1, 0, -1));
                    look(player, level, base.getCenter().add(view == 0 ? 2.4 : 1.6, -0.6, view == 0 ? 0.6 : -3.4), base.getCenter().add(0.6, 0.1, -0.6));
                } else {
                    BlockEntity battery = power(level, base, Reg.BATTERY_BANK.get().defaultBlockState());
                    meter.set(Reg.METER_MODE.get(), MultimeterItem.Mode.of(view - 2));
                    if (view == 3) {
                        meter.set(Reg.METER_SCREEN.get(), "100 V");
                        meter.set(Reg.METER_NEEDLE.get(), 0.48f);
                    } else if (view == 4) {
                        meter.set(Reg.WIRE_START.get(), new WireItem.Start(battery.getBlockPos(), 0));
                        meter.set(Reg.METER_SCREEN.get(), "...");
                    }
                    look(player, level, base.getCenter().add(0.4, -0.5, -2.6), base.getCenter());
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, view < 3 ? ItemStack.EMPTY : meter);
            }, mc -> mc.options.setCameraType(view == 5 ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON), 30));
        }
        all.add(new Shots.Shot("world_held_end", player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY),
                mc -> mc.options.setCameraType(CameraType.FIRST_PERSON), 5));

        // the workshop tools in the hand, from the outside, and in item frames
        List<ItemStack> tools = new ArrayList<>(List.of(new ItemStack(Reg.HAND_DRILL.get()), new ItemStack(Reg.SOLDERING_IRON.get()), new ItemStack(Reg.IRON_TOOL.get())));
        ItemStack empty = new ItemStack(Reg.SOLDERING_IRON.get());
        empty.setDamageValue(empty.getMaxDamage() - 1);
        tools.add(empty);
        for (int i = 0; i < 9; i++) {
            int view = i;
            all.add(new Shots.Shot("world_tools_" + i, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(300, -59, 40);
                backdrop(level, base, 4, 4);
                floor(level, base, 4, 6);
                if (view == 0) {
                    for (int n = 0; n < tools.size(); n++) {
                        BlockPos at = base.offset(n - 2, 1, -1);
                        ItemFrame frame = new ItemFrame(level, at, Direction.NORTH);
                        frame.setItem(tools.get(n).copy());
                        level.addFreshEntity(frame);
                        ItemEntity dropped = new ItemEntity(level, at.getX() + 0.5, at.getY() - 0.9, at.getZ() + 0.3, tools.get(n).copy(), 0, 0, 0);
                        dropped.setNeverPickUp();
                        level.addFreshEntity(dropped);
                    }
                }
                look(player, level, base.getCenter().add(-0.5, 0, -3), base.getCenter().add(-0.5, 0.4, 0));
                player.setItemInHand(InteractionHand.MAIN_HAND, view == 0 ? ItemStack.EMPTY : tools.get((view - 1) % 4).copy());
            }, mc -> mc.options.setCameraType(view > 4 ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON), 30));
        }
        all.add(new Shots.Shot("world_tools_end", player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY),
                mc -> mc.options.setCameraType(CameraType.FIRST_PERSON), 5));

        // the doors shut, on their way and open, each beside the one of Create that moves the same way
        for (int v = 0; v < 4; v++) {
            boolean opens = v > 0;
            BlockPos base = new BlockPos(5300, -59, 0);
            var kinds = List.of(Reg.STEEL_FOLDING_DOOR.get(), com.simibubi.create.AllBlocks.ANDESITE_DOOR.get(), Reg.WORKSHOP_SLIDING_DOOR.get(), com.simibubi.create.AllBlocks.BRASS_DOOR.get());
            all.add(new Shots.Shot("world_door_" + v, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                floor(level, base, 7, 6);
                for (int i = 0; i < 4; i++) {
                    BlockPos p = base.offset(4 - 3 * i, 0, 1);
                    for (int n = 0; n < 3; n++) {
                        level.setBlockAndUpdate(p.offset(1, n, 0), Reg.BRASS_PLATING.get().defaultBlockState());
                        level.setBlockAndUpdate(p.offset(-1, n, 0), Reg.BRASS_PLATING.get().defaultBlockState());
                    }
                    BlockState door = kinds.get(i).defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
                    level.setBlock(p, door, 2);
                    level.setBlock(p.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                }
                look(player, level, new Vec3(base.getX() + 1.5, base.getY() + 2.4, -6), Vec3.atCenterOf(base).add(0, 0.5, 1));
            }, mc -> {
                if (opens) {
                    mc.getSingleplayerServer().execute(() -> {
                        ServerLevel level = mc.getSingleplayerServer().overworld();
                        for (int i = 0; i < 4; i++) {
                            BlockPos p = base.offset(4 - 3 * i, 0, 1);
                            kinds.get(i).setOpen(null, level, level.getBlockState(p), p, true);
                        }
                    });
                }
            }, new int[]{100, 4, 6, 30}[v]));
        }

        // framed blocks grow together: a floor with a notch, a wall behind it, and one block alone
        for (int v = 0; v < 2; v++) {
            int half = v * 8;
            BlockPos base = new BlockPos(5500, -59, 200 * v);
            all.add(new Shots.Shot("world_joined_" + v, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                floor(level, base, 12, 12);
                var joined = Reg.BUILDING.stream().filter(d -> d.getId().getPath().matches(".*workshop_panel|(steel|dark|brass)_plating|concrete_panel|vent_panel")).toList();
                for (int i = 0; i < 8; i++) {
                    BlockState state = joined.get(half + i).get().defaultBlockState();
                    BlockPos p = base.offset(8 - 5 * (i % 4), 0, 1 + 5 * (i / 4));
                    for (int x = 0; x < 3; x++) {
                        for (int z = 0; z < 3; z++) {
                            for (int y = 0; y < (z == 2 ? 3 : 1); y++) {
                                if (!(x == 0 && z == 0) && !(x == 2 && y == 2)) {
                                    level.setBlockAndUpdate(p.offset(-x, y, z), state);
                                }
                            }
                        }
                    }
                    level.setBlockAndUpdate(p.offset(1, 0, -1), state);
                }
                look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 9, -5 + base.getZ()), Vec3.atCenterOf(base).add(0, 0, 4.5));
            }, mc -> { }, 60));
        }

        // blocks to build with, and the creative battery alone and as one of eight blocks
        for (int v = 0; v < 2; v++) {
            int view = v;
            all.add(new Shots.Shot("world_new_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(5200 + 30 * view, -59, 0);
                floor(level, base, 7, 6);
                if (view == 0) {
                    var full = Reg.BUILDING.stream().filter(b -> !Reg.TIMBER.contains(b) && !Reg.STAIRS.contains(b) && !Reg.SLABS.contains(b)).toList();
                    for (int i = 0; i < full.size(); i++) {
                        BlockState state = full.get(i).get().defaultBlockState();
                        for (int n = 0; n < 6; n++) {
                            level.setBlockAndUpdate(base.offset(i % 8 * 2 - 7 + n % 2, i / 8 * 3 + n / 2, 2), state);
                        }
                    }
                } else {
                    BlockEntity one = power(level, base.offset(-3, 0, 0), Reg.CREATIVE_BATTERY.get().defaultBlockState());
                    power(level, base.offset(-3, 0, 2), Reg.BATTERY_BANK.get().defaultBlockState());
                    BlockEntity bulb = power(level, base.offset(-1, 0, 0), ((Turnable) Reg.ELECTRIC_BULB.get()).stand(Reg.ELECTRIC_BULB.get().defaultBlockState(), Direction.UP, Direction.NORTH));
                    PowerGrids.connect(one, 0, bulb, 0, WireKind.CORD);
                    PowerGrids.connect(one, 1, bulb, 1, WireKind.CORD);
                    for (BlockPos p : BlockPos.betweenClosed(base.offset(1, 0, 0), base.offset(2, 1, 1))) {
                        level.setBlockAndUpdate(p, Reg.CREATIVE_BATTERY.get().defaultBlockState());
                    }
                }
                look(player, level, new Vec3(base.getX() + 0.5, base.getY() + (view == 0 ? 4 : 2.4), view == 0 ? -9 : -6), Vec3.atCenterOf(base).add(0, view == 0 ? 3.6 : 0.6, 1));
            }, mc -> {
            }, 40));
        }
        // stairs and slabs: each kind as a step up, with a slab beside it
        all.add(new Shots.Shot("world_new_3", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5260, -59, 0);
            floor(level, base, 7, 6);
            for (int i = 0; i < Reg.SHAPED.size(); i++) {
                BlockPos p = base.offset(i % 6 * 2 - 5, i / 6 * 2, i / 6 * 3);
                BlockState full = Reg.SHAPED.get(i).get().defaultBlockState();
                level.setBlockAndUpdate(p, Reg.STAIRS.get(i).get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
                level.setBlockAndUpdate(p.south(), full);
                level.setBlockAndUpdate(p.south().above(), Reg.SLABS.get(i).get().defaultBlockState());
                level.setBlockAndUpdate(p.east(), Reg.SLABS.get(i).get().defaultBlockState());
                level.setBlockAndUpdate(p.east().south(), full);
            }
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 4, -6), Vec3.atCenterOf(base).add(0, 1, 2));
        }, mc -> {
        }, 100));
        // blocks with a top of their own, alone and two by two, seen from above
        all.add(new Shots.Shot("world_new_5", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5330, -59, 0);
            floor(level, base, 9, 6);
            var kinds = List.of(Reg.BANDED_PLATING, Reg.PIPE_PANEL, Reg.CABLE_PANEL, Reg.INDICATOR_PANEL, Reg.WORKSHOP_TILES, Reg.WORKSHOP_PLASTER);
            for (int i = 0; i < kinds.size(); i++) {
                BlockState state = kinds.get(i).get().defaultBlockState();
                BlockPos p = base.offset(3 * i - 8, 0, 0);
                level.setBlockAndUpdate(p, state);
                for (BlockPos q : BlockPos.betweenClosed(p.offset(0, 0, 2), p.offset(1, 1, 3))) {
                    level.setBlockAndUpdate(q, state);
                }
            }
            look(player, level, new Vec3(base.getX() - 3, base.getY() + 5, -6), Vec3.atCenterOf(base).add(-0.3, 0.3, 1));
        }, mc -> {
        }, 100));
        // the printer from both sides, and its pictures on a wall
        all.add(new Shots.Shot("world_printer", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(6400, -59, 0);
            floor(level, base, 8, 5);
            for (int x = -7; x <= 7; x++) {
                for (int y = 0; y < 5; y++) {
                    level.setBlockAndUpdate(base.offset(x, y, 3), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(base.offset(-1, 0, 0), Reg.PRINTER.get().defaultBlockState());
            level.setBlockAndUpdate(base.offset(-3, 0, 0), Reg.PRINTER.get().defaultBlockState().setValue(com.cem.create_circuit.world.PrinterBlock.FACING, Direction.SOUTH));
            BlockPos battery = base.offset(-5, 0, 0);
            level.setBlockAndUpdate(battery, Reg.BATTERY_BANK.get().defaultBlockState());
            PowerGrids.connect(level.getBlockEntity(battery), 0, level.getBlockEntity(base.offset(-3, 0, 0)), 0, WireKind.CORD);
            String id = com.cem.create_circuit.world.PictureTestAccess.add(level.getServer(), com.cem.create_circuit.gametest.PanelTests.stripes(600, 300));
            int[][] hung = {{5, 1, 2, 1}, {0, 2, 4, 2}, {-5, 2, 2, 1}};
            for (int[] h : hung) {
                var e = com.cem.create_circuit.world.PrintEntity.hang(level, base.offset(h[0], h[1], 2), Direction.NORTH,
                        new com.cem.create_circuit.world.Print(id, h[2], h[3]));
                if (e != null) {
                    level.addFreshEntity(e);
                }
            }
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 2.2, -6), Vec3.atCenterOf(base).add(0, 0.8, 2));
        }, mc -> {
        }, 100));
        // gauges on a tank, on the floor and beside voltmeters; speakers; the remote
        all.add(new Shots.Shot("world_panel", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5380, -59, 0);
            floor(level, base, 5, 4);
            BlockState gauge = Reg.DASHBOARD_GAUGE.get().defaultBlockState();
            level.setBlockAndUpdate(base, com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
            var tank = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, base, Direction.NORTH);
            tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, tank.getTankCapacity(0) * 3 / 4),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            level.setBlockAndUpdate(base.north(), gauge.setValue(DashboardGaugeBlock.FACING, Direction.NORTH));
            ((DashboardGaugeBlock.Entity) level.getBlockEntity(base.north())).configure(1, 0, 100);
            level.setBlockAndUpdate(base.offset(-2, 0, -1), gauge.setValue(DashboardGaugeBlock.TURNED, true));
            level.setBlockAndUpdate(base.offset(2, 0, -1), Reg.SPEAKER.get().defaultBlockState());
            // one from behind, with its cable and wires
            BlockPos back = base.offset(3, 0, 1), battery = base.offset(4, 0, -1);
            level.setBlockAndUpdate(back, Reg.SPEAKER.get().defaultBlockState().setValue(SpeakerBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(back.north(), Reg.CABLE.get().defaultBlockState().setValue(CableBlock.NORTH, true).setValue(CableBlock.SOUTH, true));
            level.setBlockAndUpdate(battery, Reg.BATTERY_BANK.get().defaultBlockState());
            PowerGrids.connect(level.getBlockEntity(battery), 0, level.getBlockEntity(back), 0, WireKind.CORD);
            level.setBlockAndUpdate(base.offset(-3, 0, 0), Reg.CABLE.get().defaultBlockState());
            ItemStack remote = new ItemStack(Reg.REMOTE.get());
            remote.set(Reg.FREQUENCY.get(), "minecraft:gold_ingot|minecraft:red_wool");
            player.setItemInHand(InteractionHand.MAIN_HAND, remote);
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 2.6, -4.2), Vec3.atCenterOf(base).add(0, 0, -1));
        }, mc -> {
        }, 100));
        all.add(new Shots.Shot("world_tools_machines", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5600, -59, 0);
            floor(level, base, 9, 5);
            List<BlockState> row = List.of(Reg.ELECTRIC_MIXER.get().defaultBlockState(),
                    Reg.HYDRAULIC_PRESS.get().defaultBlockState(),
                    Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN),
                    Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP),
                    Reg.ELECTRIC_GRINDER.get().defaultBlockState(), Reg.ELECTRIC_HEATER.get().defaultBlockState());
            for (int i = 0; i < row.size(); i++) {
                player.getInventory().setItem(i, new ItemStack(row.get(i).getBlock()));
                level.setBlockAndUpdate(base.offset(i % 3 * 2 - 2, i < 3 ? 3 : 0, 0), row.get(i));
            }
            Vec3 middle = Vec3.atCenterOf(base).add(0, 1.4, 0);
            look(player, level, middle.add(1.6, 0.6, -5), middle);
        }, mc -> {
        }, 40));
        all.add(new Shots.Shot("world_held_panel", player -> {
            Vec3 back = new Vec3(5383.5, -58.5, 1);
            look(player, player.serverLevel(), back.add(-0.9, 0.9, -2.2), back);
        }, mc -> {
        }, 40));
        all.add(new Shots.Shot("world_held_panel_front", player -> {
            Vec3 front = new Vec3(5383.5, -58.5, 2);
            look(player, player.serverLevel(), front.add(1.1, 0.6, 1.3), front);
        }, mc -> {
        }, 40));
        all.add(new Shots.Shot("world_held_panel_down", player -> {
            Vec3 eye = new Vec3(5383.5, -56, -4);
            look(player, player.serverLevel(), eye, eye.add(0, 0.1, -5));
        }, mc -> mc.options.keyUse.setDown(true), 30));
        all.add(new Shots.Shot("world_held_panel_up", player -> {
        }, mc -> mc.options.keyUse.setDown(false), 30));
        // Create's controller for comparison, then the settings of the remote as a click opens them
        all.add(new Shots.Shot("world_held_panel_create", player -> player.setItemInHand(InteractionHand.MAIN_HAND, com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack()),
                mc -> { }, 30));
        all.add(new Shots.Shot("world_held_panel_window", player -> {
            ItemStack remote = new ItemStack(Reg.REMOTE.get());
            remote.set(Reg.FREQUENCY.get(), "minecraft:gold_ingot|minecraft:red_wool");
            player.setItemInHand(InteractionHand.MAIN_HAND, remote);
        }, mc -> { }, 10));
        all.add(new Shots.Shot("world_held_panel_window_open", player -> {
            player.setShiftKeyDown(true);
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
        }, mc -> { }, 20));
        // the search for an item, then a remote that has been switched on
        all.add(new Shots.Shot("world_held_panel_window_search", player -> { }, mc -> {
            var window = mc.getWindow();
            com.cem.create_circuit.client.editor.Screens.openRemote(InteractionHand.MAIN_HAND);
            EditorShots.drawn(mc, mc.screen);
            mc.screen.mouseClicked(window.getGuiScaledWidth() / 2.0, window.getGuiScaledHeight() / 2.0 - 59, 0);
            for (char c : "al".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        }, 10));
        all.add(new Shots.Shot("world_held_panel_latched", player -> {
            com.cem.create_circuit.item.RemoteItem.configure(player, player.getMainHandItem(), "minecraft:gold_ingot|", true);
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        }, mc -> mc.setScreen(null), 40));
        // screens: text on 3x2, a drawing on 2x2, one alone and one without a picture, from the front and from behind
        for (int v = 0; v < 2; v++) {
            int view = v;
            all.add(new Shots.Shot("world_screens_" + v, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(6200, -59, 0);
                if (view == 0) {
                    floor(level, base, 8, 6);
                    BlockState screen = Reg.SCREEN.get().defaultBlockState();
                    for (int i = 0; i < 6; i++) {
                        level.setBlockAndUpdate(base.offset(1 + i % 3, i / 3, 0), screen);
                    }
                    for (int i = 0; i < 4; i++) {
                        level.setBlockAndUpdate(base.offset(-2 + i % 2, i / 2, 0), screen);
                    }
                    level.setBlockAndUpdate(base.offset(5, 0, 0), screen);
                    level.setBlockAndUpdate(base.offset(-4, 0, 0), screen);
                    if (level.getBlockEntity(base.offset(3, 1, 0)) instanceof ScreenBlock.Entity text) {
                        text.print(0, "COPPERLOGIC TERMINAL");
                        text.print(2, "> tank 1 ........ 75%");
                        text.print(3, "> tank 2 ........ 12%");
                        text.print(5, "0123456789 ABCDEFGHIJKLMNOPQRSTU");
                        text.print(11, "last line");
                    }
                    level.setBlockAndUpdate(base.offset(-3, 0, 0), Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
                    setupBoard(level, base.offset(-3, 0, 0), "pong");
                }
                Vec3 middle = Vec3.atCenterOf(base).add(0.5, 0.4, 0);
                look(player, level, middle.add(view == 0 ? 1.5 : -2.5, 0.9, view == 0 ? -5.5 : 5), middle);
            }, mc -> {
            }, v == 0 ? 120 : 30));
        }
        // gauge panels on a wall, a tank and the floor, and screens with cables from behind
        for (int v = 0; v < 2; v++) {
            int view = v;
            all.add(new Shots.Shot("world_gauges_" + v, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(6400, -59, 0);
                BlockState cable = Reg.CABLE.get().defaultBlockState();
                java.util.function.BiConsumer<BlockPos, Direction> lay = (at, side) -> level.setBlockAndUpdate(at,
                        Block.updateFromNeighbourShapes(cable.setValue(CableBlock.SIDE, side), level, at));
                if (view == 0) {
                    floor(level, base, 6, 6);
                    backdrop(level, base.offset(0, 0, 2), 6, 4);
                    BlockState panel = Reg.GAUGE_PANEL.get().defaultBlockState();
                    BlockPos tank = base.offset(0, 0, 1);
                    level.setBlockAndUpdate(tank, com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
                    var fluid = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, tank, Direction.NORTH);
                    fluid.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, fluid.getTankCapacity(0) * 3 / 4),
                            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                    BlockState floor = panel.setValue(GaugePanelBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                            .setValue(GaugePanelBlock.FACING, Direction.SOUTH);
                    level.setBlockAndUpdate(tank.above(), floor);
                    level.setBlockAndUpdate(tank.north(), panel);
                    level.setBlockAndUpdate(base.offset(2, 1, 1), panel);
                    level.setBlockAndUpdate(base.offset(-2, 0, 0), floor);
                    level.setBlockAndUpdate(base.offset(-2, 2, 1), panel);
                    lay.accept(base.offset(2, 0, 1), Direction.SOUTH);
                    lay.accept(base.offset(-2, 0, -1), Direction.DOWN);
                    for (BlockPos p : List.of(tank.above(), tank.north())) {
                        ((GaugePanelBlock.Entity) level.getBlockEntity(p)).configure(1, 1, 0, 100);
                        ((GaugePanelBlock.Entity) level.getBlockEntity(p)).configure(2, 1, 0, 255);
                        ((GaugePanelBlock.Entity) level.getBlockEntity(p)).configure(3, 1, 0, 150);
                    }
                } else {
                    BlockPos back = base.offset(0, 0, 20);
                    floor(level, back, 6, 6);
                    for (int i = 0; i < 6; i++) {
                        level.setBlockAndUpdate(back.offset(i % 3 - 1, i / 3, 0), Reg.SCREEN.get().defaultBlockState());
                    }
                    level.setBlockAndUpdate(back.offset(3, 0, 0), Reg.SCREEN.get().defaultBlockState());
                    level.setBlockAndUpdate(back.offset(4, 0, 1), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                    lay.accept(back.offset(0, 0, 2), Direction.DOWN);
                    lay.accept(back.offset(0, 0, 1), Direction.DOWN);
                    lay.accept(back.offset(3, 0, 1), Direction.EAST);
                    base = back;
                }
                Vec3 middle = Vec3.atCenterOf(base).add(view == 0 ? 0 : 1, 0.6, 0);
                look(player, level, middle.add(view == 0 ? 0.8 : -0.8, 1.6, view == 0 ? -4 : 4), middle);
            }, mc -> {
            }, 100));
        }
        // the redrawn workshop: rack, table, typewriter, plaster, steel and the ribbon cable on its ways
        for (int v = 0; v < 5; v++) {
            int view = v;
            all.add(new Shots.Shot((v < 3 ? "world_redraw_" : "world_held_redraw_") + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(5500 + 40 * view, -59, 0);
                floor(level, base.offset(0, 0, 1), 6, 7);
                backdrop(level, base.offset(0, 0, 2), 6, 5);
                BlockState cable = Reg.CABLE.get().defaultBlockState();
                java.util.function.BiConsumer<BlockPos, Direction> lay = (at, side) -> level.setBlockAndUpdate(at,
                        Block.updateFromNeighbourShapes(cable.setValue(CableBlock.SIDE, side), level, at));
                if (view == 0) {
                    level.setBlockAndUpdate(base.offset(2, 0, 0), Reg.TABLE.get().defaultBlockState());
                    level.setBlockAndUpdate(base, Reg.RACK.get().defaultBlockState());
                    level.setBlockAndUpdate(base.offset(-2, 0, 0), Reg.KEYBOARD.get().defaultBlockState());
                } else if (view == 1) {
                    level.setBlockAndUpdate(base.offset(2, 0, 0), Reg.KEYBOARD.get().defaultBlockState());
                    level.setBlockAndUpdate(base.offset(-2, 1, 1), Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                    setupBoard(level, base.offset(-2, 1, 1), "running_light");
                    level.setBlockAndUpdate(base.offset(-3, 0, 0), Reg.RACK.get().defaultBlockState());
                    level.setBlockAndUpdate(base.offset(1, 2, 1), Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                    setupBoard(level, base.offset(1, 2, 1), "running_light");
                    for (int x = 1; x >= -2; x--) {
                        lay.accept(base.offset(x, 0, 0), Direction.DOWN);
                    }
                    lay.accept(base.offset(-2, 0, 1), Direction.DOWN);
                    lay.accept(base.offset(0, 0, 1), Direction.DOWN);
                    lay.accept(base.offset(0, 1, 1), Direction.SOUTH);
                    lay.accept(base.offset(0, 2, 1), Direction.SOUTH);
                    for (int x = -2; x <= 1; x++) {
                        lay.accept(base.offset(x, 0, 0), Direction.DOWN);
                    }
                } else if (view == 2) {
                    for (int i = 0; i < 12; i++) {
                        level.setBlockAndUpdate(base.offset(i % 4 - 2, i / 4, 1), (i % 4 < 2 ? Reg.STEEL_PLATING.get() : i / 4 == 1 ? Reg.WORKSHOP_PLASTER.get() : Reg.TIMBERED_PLASTER.get()).defaultBlockState());
                    }
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, view == 3 ? new ItemStack(Reg.MULTIMETER.get()) : view == 4 ? new ItemStack(Reg.SOLDERING_IRON.get()) : ItemStack.EMPTY);
                look(player, level, new Vec3(base.getX() + 0.5, base.getY() + (view == 1 ? 1 : 1.2), view == 1 ? -2 : -3.2), Vec3.atCenterOf(base).add(0, 0.2, 0));
            }, mc -> {
            }, 60));
        }
        // an airship with a pilot, from outside and at the board; needs Aeronautics in run/mods
        for (int view = 0; view < 2 && ModList.get().isLoaded("aeronautics"); view++) {
            boolean near = view == 1;
            BlockPos base = new BlockPos(6400, -59, 300 * view);
            all.add(new Shots.Shot("world_airship_" + (view + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                AirshipTests.build(level, base, base.offset(60, 25, 40), d -> {
                    DesignLibrary lib = DesignLibrary.get(level.getServer());
                    return Reg.finished(CircuitRef.of(lib.add(d), d, lib));
                });
                look(player, level, near ? base.getCenter().add(-1.5, 1.2, 1) : base.getCenter().add(-9, 7, 17), base.getCenter().add(near ? 2 : 1, near ? 0.8 : 5, 0));
            }, mc -> mc.getSingleplayerServer().execute(() -> AirshipTests.lift(mc.getSingleplayerServer().overworld(), base)), near ? 30 : 90));
        }
        // the raw materials in frames, the heater in its three steps and the grinder from two sides
        all.add(new Shots.Shot("world_materials", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5740, -59, 0);
            floor(level, base.offset(0, 0, 1), 6, 7);
            backdrop(level, base.offset(0, 0, 2), 6, 6);
            var heat = List.of(HeatLevel.NONE, HeatLevel.KINDLED, HeatLevel.SEETHING);
            for (int i = 0; i < 3; i++) {
                BlockPos at = base.offset(3 - i, 0, 0);
                BlockEntity battery = power(level, at.offset(0, 0, 4), Reg.CREATIVE_BATTERY.get().defaultBlockState());
                BlockEntity heater = power(level, at, Reg.ELECTRIC_HEATER.get().defaultBlockState()
                        .setValue(ElectricHeaterBlock.FACING, i == 0 ? Direction.NORTH : Direction.SOUTH).setValue(ElectricHeaterBlock.HEAT, heat.get(i)));
                ((ElectricHeaterBlock.Entity) heater).setStep(ElectricHeaterBlock.Step.values()[i]);
                PowerGrids.connect(battery, 0, heater, 0, WireKind.HIGH_VOLTAGE);
                PowerGrids.connect(battery, 1, heater, 1, WireKind.HIGH_VOLTAGE);
            }
            level.setBlockAndUpdate(base.offset(-1, 0, 0), Reg.ELECTRIC_GRINDER.get().defaultBlockState());
            level.setBlockAndUpdate(base.offset(-3, 0, 0), Reg.ELECTRIC_GRINDER.get().defaultBlockState().setValue(ElectricGrinderBlock.FACING, Direction.WEST));
            for (int i = 0; i < 12; i++) {
                var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, base.offset(3 - i % 6, 3 - i / 6, 1), Direction.NORTH);
                frame.setItem(new ItemStack(i < 11 ? Reg.MATERIALS.get(i).get() : Reg.INCOMPLETE_MICROCHIP.get()), false);
                frame.setInvisible(true);
                level.addFreshEntity(frame);
            }
            look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 0.9, -2.2), Vec3.atCenterOf(base).add(0, 0.1, 0));
        }, mc -> {
        }, 160));
        // the three bulbs, off and lit, by day and by night
        for (int v = 0; v < 2; v++) {
            boolean night = v == 1;
            all.add(new Shots.Shot("world_bulbs_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(night ? 18000 : 6000);
                BlockPos base = new BlockPos(5370 + 40 * (night ? 1 : 0), -55, 0);
                floor(level, base, night ? 14 : 5, 6);
                var bulbs = List.of(Reg.ROUND_BULB, Reg.ELECTRIC_BULB, Reg.TWISTER_BULB);
                for (int i = 0; i < 3; i++) {
                    BlockState state = bulbs.get(i).get().stand(bulbs.get(i).get().defaultBlockState(), Direction.UP, Direction.NORTH);
                    BlockPos at = base.offset((1 - i) * (night ? 9 : 2), 0, 0);
                    BlockEntity battery = power(level, at.below(4), Reg.CREATIVE_BATTERY.get().defaultBlockState()), bulb = power(level, at, state);
                    PowerGrids.connect(battery, 0, bulb, 0, WireKind.COPPER);
                    PowerGrids.connect(battery, 1, bulb, 1, WireKind.COPPER);
                    if (!night) {
                        level.setBlock(base.offset((1 - i) * 2, 0, 2), state, Block.UPDATE_ALL);
                    }
                }
                look(player, level, new Vec3(base.getX() + 0.5, base.getY() + (night ? 7 : 1.3), night ? -13 : -1.9), Vec3.atCenterOf(base).add(0, 0, night ? 1 : 0.6));
            }, mc -> {
            }, 100));
        }
        // the wood of every tree, a column each: beam, planks, parquet, framed, and a step with a slab in front
        all.add(new Shots.Shot("world_new_4", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(5290, -59, 0);
            floor(level, base, 12, 6);
            for (int i = 0; i < 11; i++) {
                var six = i == 0 ? Reg.BUILDING.subList(0, 6) : Reg.TIMBER.subList(6 * i - 6, 6 * i);
                BlockPos p = base.offset(2 * i - 10, 0, 2);
                int[] up = {5, 0, 0, 3, 4};
                for (int n = 0; n < 8; n++) {
                    level.setBlockAndUpdate(p.offset(n % 2, n / 2, 0), six.get(up[1 + n / 2]).get().defaultBlockState());
                }
                level.setBlockAndUpdate(p, six.get(5).get().defaultBlockState());
                level.setBlockAndUpdate(p.east(), six.get(5).get().defaultBlockState());
                level.setBlockAndUpdate(p.north(), six.get(1).get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
                level.setBlockAndUpdate(p.north().east(), six.get(2).get().defaultBlockState());
            }
            look(player, level, new Vec3(base.getX() + 1, base.getY() + 3.5, -8), Vec3.atCenterOf(base).add(0.5, 1.2, 2));
        }, mc -> {
        }, 100));
        // scissors that snip at the air
        for (int v = 0; v < 8; v++) {
            int ticks = v;
            all.add(new Shots.Shot("world_tools_snip_" + v, player -> {
                look(player, player.serverLevel(), new Vec3(0.5, -50, 0.5), new Vec3(0.5, -45, 10));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reg.CABLE_SCISSORS.get()));
            }, mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND), ticks));
        }

        // boards with resistors, capacitors and LEDs, up close
        for (String id : List.of("first_led", "transistor_blinker")) {
            all.add(new Shots.Shot("world_volts_" + id, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos pos = new BlockPos(id.length() * 40, -58, 0);
                level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                ((CircuitHostEntity) level.getBlockEntity(pos)).setCard(0, Reg.example(id));
                player.teleportTo(level, pos.getX() + 0.5, -59.1, -0.55, 0, 0);
            }, mc -> {
            }, 45));
        }

        // what the goggles say about a rule card, one without a store, and a hand-drawn one
        for (int k = 0; k < 4; k++) {
            int kind = k;
            all.add(new Shots.Shot("world_goggles_" + (k + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(200 + 12 * kind, -59, 0);
                floor(level, base, 5, 5);
                BlockPos pos = base.offset(0, 1, -1);
                if (kind != 1) {
                    level.setBlockAndUpdate(pos.south(), Blocks.BARREL.defaultBlockState());
                    ((BarrelBlockEntity) level.getBlockEntity(pos.south()))
                            .setItem(0, new ItemStack(Items.COBBLESTONE, 64));
                } else {
                    level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
                }
                level.setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                List<Rules.Rule> rules = kind == 2 ? EditorShots.MANY.subList(1, 3) : Rules.TEMPLATES.getFirst().rules();
                Design d = Rules.plan(kind == 2 ? "Factory" : "Store keeper", rules).design();
                DesignLibrary lib = DesignLibrary.get(level.getServer());
                ((CircuitHostEntity) level.getBlockEntity(pos)).setCard(0, kind == 3 ? Reg.example("stock_alarm")
                        : Reg.finished(CircuitRef.of(lib.add(d), d, lib)));
                player.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
                player.teleportTo(level, base.getX() + 0.5, -59, -2.2, 0, 0);
            }, mc -> {
            }, 45));
        }

        // printing and etching with Create machines, and both liquids poured out
        all.add(new Shots.Shot("world_basin", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(160, -59, 0);
            backdrop(level, base, 6, 5);
            floor(level, base, 6, 5);
            for (int i = 0; i < 3; i++) {
                BlockPos pos = base.offset(1 - i, 0, -2);
                level.setBlockAndUpdate(pos, AllBlocks.BASIN.getDefaultState());
                level.setBlockAndUpdate(pos.above(2), i == 0 ? AllBlocks.MECHANICAL_PRESS.getDefaultState()
                        : AllBlocks.MECHANICAL_MIXER.getDefaultState());
                BasinBlockEntity basin = (BasinBlockEntity) level.getBlockEntity(pos);
                ItemStack in = new ItemStack(i == 0 ? Reg.PCB_DESIGN.get() : Reg.PATTERNED_PLATE.get());
                in.set(Reg.CIRCUIT.get(), Reg.example("blinker").get(Reg.CIRCUIT.get()));
                basin.getInputInventory().setStackInSlot(0, in);
                if (i == 0) {
                    basin.getInputInventory().setStackInSlot(1, new ItemStack(Reg.COPPER_CLAD_PLATE.get(), 4));
                } else {
                    level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null).fill(new FluidStack(
                            (i == 1 ? Reg.ETCHING_ACID : Reg.SPENT_ACID).still.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
                }
            }
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-6, -1, -4), base.offset(6, -1, -1))) {
                level.setBlockAndUpdate(p, (p.getX() + p.getZ() & 1) == 0 ? Blocks.STONE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
            }
            level.setBlockAndUpdate(base.offset(3, 0, -1), Reg.ETCHING_ACID.block.get().defaultBlockState());
            level.setBlockAndUpdate(base.offset(-3, 0, -1), Reg.SPENT_ACID.block.get().defaultBlockState());
            player.teleportTo(level, 160.5, -57.2, -4.6, 0, 32);
        }, mc -> {
        }, 240));

        // all 8 blocks together in a brass workshop scene
        all.add(new Shots.Shot("world_workshop", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(32, -59, 0);
            backdrop(level, base, 6, 5);
            floor(level, base, 6, 5);

            // Engineer's Table (left)
            level.setBlockAndUpdate(base.offset(-3, 0, -1),
                    Reg.TABLE.get().defaultBlockState().setValue(TableBlock.FACING, Direction.NORTH));

            // Circuit Board on wall above table
            BlockPos wallBoard = base.offset(-3, 2, -1);
            level.setBlockAndUpdate(wallBoard,
                    Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            if (level.getBlockEntity(wallBoard) instanceof CircuitHostEntity host) {
                host.setCard(0, Reg.example("blinker"));
                host.energy().receiveEnergy(20_000, false);
            }

            // 2x2 Circuit Screen (center)
            BlockState screenState = Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH);
            level.setBlockAndUpdate(base.offset(0, 1, -1), screenState);
            level.setBlockAndUpdate(base.offset(-1, 1, -1), screenState);
            level.setBlockAndUpdate(base.offset(0, 2, -1), screenState);
            level.setBlockAndUpdate(base.offset(-1, 2, -1), screenState);

            // Keyboard in front of screen
            level.setBlockAndUpdate(base.offset(0, 0, -2),
                    Reg.KEYBOARD.get().defaultBlockState().setValue(KeyboardBlock.FACING, Direction.NORTH));

            // Circuit Rack beside screen with 4 cards inserted
            BlockPos rackPos = base.offset(1, 0, -1);
            level.setBlockAndUpdate(rackPos,
                    Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
            if (level.getBlockEntity(rackPos) instanceof CircuitHostEntity rack) {
                rack.setCard(0, Reg.example("hello"));
                rack.setCard(2, Reg.example("running_light"));
                rack.setCard(4, Reg.example("adder4"));
                rack.setCard(6, Reg.example("blinker"));
                rack.energy().receiveEnergy(200_000, false);
            }

            // Interface Module pointing at a barrel
            level.setBlockAndUpdate(base.offset(3, 0, -1), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(base.offset(2, 0, -1),
                    Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.EAST));

            // Ribbon cable linking rack, screen, and module
            placeCable(level, base.offset(1, 1, -1));
            placeCable(level, base.offset(2, 1, -1));

            // Circuit Dynamo beside the rack
            level.setBlockAndUpdate(base.offset(1, 0, -2),
                    Reg.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, Direction.EAST));

            player.teleportTo(level, base.getX() + 0.2, base.getY() + 1.8, base.getZ() - 5.8, -4, 14);
        }, mc -> {
        }, 30));

        // power: generator with magnets, a line over connectors to a battery, bulb and motor; then through goggles and with wire in hand
        for (String view : new String[]{"world_power", "world_power_wiring", "world_goggles_power", "world_goggles_magnet"}) {
            int x0 = 272 + 16 * List.of("world_power", "world_power_wiring", "world_goggles_power", "world_goggles_magnet").indexOf(view);
            all.add(new Shots.Shot(view, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(x0, -59, 0);
                backdrop(level, base, 6, 5);
                floor(level, base, 6, 5);
                Direction west = Direction.WEST;
                level.setBlockAndUpdate(base.offset(4, 0, -1), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                        .setValue(CreativeMotorBlock.FACING, west));
                ((CreativeMotorBlockEntity) level.getBlockEntity(base.offset(4, 0, -1)))
                        .getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(128);
                BlockEntity generator = power(level, base.offset(3, 0, -1), Reg.ALTERNATOR.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, west));
                power(level, base.offset(3, 1, -1), Reg.COPPER_COIL.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, Direction.DOWN));
                power(level, base.offset(3, 0, -2), Reg.COPPER_COIL.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, Direction.SOUTH));
                BlockEntity pole = power(level, base.offset(1, 2, -1), Reg.CONNECTOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, Direction.NORTH));
                BlockEntity battery = power(level, base.offset(0, 0, -2), Reg.BATTERY_BANK.get().defaultBlockState());
                ((BatteryBankBlock.Entity) battery).setEnergy(150_000);
                BlockEntity contactor = power(level, base.offset(-1, 0, -3), Reg.CONTACTOR.get().defaultBlockState());
                BlockEntity bulb = power(level, base.offset(-3, 1, -1), Reg.ELECTRIC_BULB.get().defaultBlockState());
                level.setBlockAndUpdate(base.offset(-3, 0, -1), AllBlocks.ANDESITE_CASING.getDefaultState());
                BlockEntity motor = power(level, base.offset(-2, 0, -2), Reg.MOTOR.get().defaultBlockState()
                        .setValue(DirectionalKineticBlock.FACING, west));
                level.setBlockAndUpdate(base.offset(-3, 0, -2), AllBlocks.SHAFT.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                level.setBlockAndUpdate(base.offset(-4, 0, -2), AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                level.setBlockAndUpdate(base.offset(1, 0, -3), Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
                BlockEntity socket = power(level, base.offset(1, 1, -3), Reg.SOCKET.get().defaultBlockState());
                PowerGrids.connect(generator, 0, pole, 0, WireKind.CORD);
                BlockEntity rectifier = power(level, base.offset(1, 0, -2), Reg.RECTIFIER.get().defaultBlockState());
                PowerGrids.connect(pole, 0, rectifier, 0, WireKind.CORD);
                PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
                PowerGrids.connect(battery, 0, contactor, 0, WireKind.COPPER);
                PowerGrids.connect(battery, 1, contactor, 1, WireKind.COPPER);
                PowerGrids.connect(contactor, 2, motor, 0, WireKind.COPPER);
                PowerGrids.connect(contactor, 3, motor, 1, WireKind.COPPER);
                PowerGrids.connect(battery, 0, bulb, 0, WireKind.CORD);
                PowerGrids.connect(battery, 0, socket, 0, WireKind.CORD);
                ((PowerNode) contactor).setRemoteControl(true);
                player.setItemSlot(EquipmentSlot.HEAD, view.contains("goggles") ? AllItems.GOGGLES.asStack() : ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                switch (view) {
                    case "world_power" -> player.teleportTo(level, base.getX() + 0.5, base.getY() + 1.6, base.getZ() - 6.6, 0, 20);
                    case "world_power_wiring" -> {
                        ItemStack cord = new ItemStack(Reg.POWER_CORD.get(), 16);
                        cord.set(Reg.WIRE_START.get(), new WireItem.Start(battery.getBlockPos(), 0));
                        player.setItemInHand(InteractionHand.MAIN_HAND, cord);
                        look(player, level, new Vec3(base.getX() + 1.5, base.getY() + 1.6, base.getZ() - 4.6), base.offset(3, 0, -1).getCenter().add(0, 0.42, -0.2));
                    }
                    case "world_goggles_power" -> look(player, level, new Vec3(base.getX() + 0.4, base.getY() + 0.2, base.getZ() - 4.6), base.offset(-2, 0, -2).getCenter());
                    default -> look(player, level, new Vec3(base.getX() + 2.6, base.getY() + 0.2, base.getZ() - 4.6), base.offset(3, 0, -2).getCenter());
                }
            }, mc -> {
            }, 100));
        }

        // the two large generators: complete, without housing, seen along the shaft and through goggles
        for (int v = 0; v < 3; v++) {
            int view = v;
            all.add(new Shots.Shot(view == 2 ? "world_goggles_generator" : "world_generators_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(600 + 32 * view, -59, 0);
                floor(level, base, 9, 7);
                BlockPos industrial = base.offset(4, 1, 0), utility = base.offset(-2, 2, 0);
                BlockEntity first = generator(level, industrial, Reg.INDUSTRIAL_GENERATOR.get(), view == 1 ? 5 : 8);
                BlockEntity second = generator(level, utility, Reg.UTILITY_GENERATOR.get(), view == 1 ? 9 : 16);
                BlockEntity transformer = power(level, base.offset(6, 0, -3), Reg.TRANSFORMER.get().defaultBlockState());
                BlockEntity rectifier = power(level, base.offset(4, 0, -3), Reg.RECTIFIER.get().defaultBlockState());
                BlockEntity battery = power(level, base.offset(2, 0, -3), Reg.BATTERY_BANK.get().defaultBlockState());
                BlockEntity bulb = power(level, base.offset(0, 0, -3), Reg.ELECTRIC_BULB.get().defaultBlockState());
                power(level, base.offset(3, 0, -4), Reg.HOUSING.get().defaultBlockState());
                if (view != 1) {
                    PowerGrids.connect(first, 0, transformer, 0, WireKind.HIGH_VOLTAGE);
                    PowerGrids.connect(transformer, 2, rectifier, 0, WireKind.CORD);
                    PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
                    PowerGrids.connect(battery, 0, bulb, 0, WireKind.CORD);
                }
                player.setItemSlot(EquipmentSlot.HEAD, view == 2 ? AllItems.GOGGLES.asStack() : ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Vec3 eye = view == 2 ? new Vec3(base.getX() - 1.5, base.getY() + 1.2, base.getZ() - 3) : new Vec3(base.getX() + 2, base.getY() + 1.6, base.getZ() - 8.5);
                look(player, level, eye, view == 2 ? second.getBlockPos().getCenter() : base.getCenter().add(0.4, 1.4, 0));
            }, mc -> {
            }, 100));
        }

        // bare and wrapped wires, from the side and with Dried Kelp in the hand
        for (int v = 0; v < 3; v++) {
            int view = v;
            all.add(new Shots.Shot("world_cover_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(1100 + 32 * view, -59, 0);
                floor(level, base, 9, 7);
                DyeColor[] colors = {null, null, DyeColor.RED, DyeColor.YELLOW, DyeColor.LIGHT_BLUE, DyeColor.WHITE};
                for (int i = 0; i < colors.length; i++) {
                    WireKind kind = i % 2 == 0 ? WireKind.HIGH_VOLTAGE : WireKind.COPPER;
                    BlockState post = (kind == WireKind.COPPER ? Reg.CONNECTOR : Reg.INSULATOR).get().defaultBlockState();
                    BlockEntity a = power(level, base.offset(-3, 0, i - 4), post), b = power(level, base.offset(3, 0, i - 4), post);
                    PowerGrids.connect(a, 0, b, 0, kind);
                    if (i > 1) {
                        Ports.cover(a, ((Electric) a).ports().links().getFirst(), i == 3 ? null : colors[i]);
                    }
                }
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, view != 1 ? ItemStack.EMPTY : new ItemStack(Items.DRIED_KELP));
                if (view == 0) {
                    look(player, level, base.getCenter().add(4.6, 2.2, -7), base.getCenter().add(1.6, 0, -2));
                } else {
                    BlockEntity a = level.getBlockEntity(base.offset(-3, 0, -4));
                    Vec3 at = HangingWires.path(a, ((Electric) a).ports().links().getFirst())[6];
                    look(player, level, view == 1 ? at.add(0.4, -1, -2.2) : a.getBlockPos().getCenter().add(-1, -1.2, -1.2), view == 1 ? at : a.getBlockPos().getCenter());
                }
            }, mc -> {
            }, 60));
        }

        // diodes, capacitor and rheostat: from the front, from behind, on the wall, and through goggles
        List<String> parts = List.of("world_parts_front", "world_parts_back", "world_parts_wall", "world_goggles_rheostat", "world_goggles_capacitor");
        for (String view : parts) {
            all.add(new Shots.Shot(view, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(1200 + 32 * parts.indexOf(view), -59, 0);
                floor(level, base, 9, 7);
                boolean wall = view.endsWith("wall");
                List<DeferredBlock<? extends Block>> row = List.of(Reg.RHEOSTAT, Reg.CAPACITOR, Reg.ZENER_DIODE, Reg.DIODE, Reg.RESISTOR);
                BlockEntity[] placed = new BlockEntity[row.size()];
                for (int i = 0; i < placed.length; i++) {
                    BlockState state = row.get(i).get().defaultBlockState().setValue(ResistorBlock.FACING, Direction.NORTH);
                    BlockPos pos = base.offset(2 * i - 4, wall ? 1 : 0, 0);
                    if (wall) {
                        level.setBlockAndUpdate(pos.south(), AllBlocks.ANDESITE_CASING.getDefaultState());
                        state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(Pose.TURN, i % 4);
                    }
                    placed[i] = power(level, pos, state);
                    if (i > 0) {
                        PowerGrids.connect(placed[i], 1, placed[i - 1], 0, WireKind.COPPER);
                    }
                }
                BatteryBankBlock.Entity battery = (BatteryBankBlock.Entity) power(level, base.offset(0, 0, 4), Reg.BATTERY_BANK.get().defaultBlockState());
                battery.setEnergy(200_000);
                PowerGrids.connect(battery, 0, placed[2], 0, WireKind.COPPER);
                PowerGrids.connect(battery, 1, placed[0], 1, WireKind.COPPER);
                PowerGrids.connect(battery, 0, placed[0], 0, WireKind.COPPER);
                ((RheostatBlock.Entity) placed[0]).setDial(200, 1);
                BlockPos module = base.offset(-4, 0, 1);
                level.setBlockAndUpdate(module, Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.NORTH));
                player.setItemSlot(EquipmentSlot.HEAD, view.contains("goggles") ? AllItems.GOGGLES.asStack() : ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Vec3 at = base.getCenter();
                switch (view) {
                    case "world_parts_front" -> look(player, level, at.add(0, 0.9, -5), at.add(0, 0, 0));
                    case "world_parts_back" -> look(player, level, at.add(1.5, 0.9, 3), at.add(1.5, 0, 0));
                    case "world_parts_wall" -> look(player, level, at.add(0, 0.9, -5), at.add(0, 1, 0));
                    case "world_goggles_rheostat" -> look(player, level, at.add(-4, 0.4, -2), placed[0].getBlockPos().getCenter());
                    default -> look(player, level, at.add(-2, 0.4, -2), placed[1].getBlockPos().getCenter());
                }
            }, mc -> {
            }, 60));
        }
        for (String part : List.of("rheostat", "zener_diode", "capacitor")) {
            all.add(new Shots.Shot("world_dial_" + part, player -> {
                ServerLevel level = player.serverLevel();
                BlockPos at = new BlockPos(1400, -59, 0);
                level.setBlockAndUpdate(at, (part.equals("rheostat") ? Reg.RHEOSTAT : part.equals("capacitor") ? Reg.CAPACITOR : Reg.ZENER_DIODE).get().defaultBlockState());
                look(player, level, at.getCenter().add(0, 1, -3), at.getCenter());
            }, mc -> Screens.openDial(new BlockPos(1400, -59, 0)), 60));
        }

        // switch, fuse box, resistors, transformer and line: an overview, from close by, and through goggles
        List<String> measuring = List.of("world_measure_all", "world_measure_near", "world_goggles_resistor", "world_goggles_fuse_box", "world_goggles_transformer", "world_goggles_meter", "world_goggles_rectifier");
        for (String view : measuring) {
            all.add(new Shots.Shot(view, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(800 + 32 * measuring.indexOf(view), -59, 0);
                floor(level, base, 9, 7);
                Direction north = Direction.NORTH;
                BatteryBankBlock.Entity battery = (BatteryBankBlock.Entity) power(level, base.offset(5, 0, -2), Reg.BATTERY_BANK.get().defaultBlockState());
                battery.setEnergy(250_000);
                BlockEntity fuses = power(level, base.offset(3, 0, -4), Reg.FUSE_BOX.get().defaultBlockState());
                BlockEntity lever = power(level, base.offset(1, 0, -4), Reg.SWITCH.get().defaultBlockState().setValue(SwitchBlock.CLOSED, true));
                ResistorBlock.Entity resistor = (ResistorBlock.Entity) power(level, base.offset(-1, 0, -4), Reg.RESISTOR.get().defaultBlockState().setValue(ResistorBlock.FACING, north));
                ((ResistorBlock.Entity) power(level, base.offset(-2, 0, -4), Reg.RESISTOR.get().defaultBlockState().setValue(ResistorBlock.FACING, north))).setCode(new ColorCode(6, 8, 4));
                BlockEntity bulb = power(level, base.offset(-4, 0, -4), Reg.ELECTRIC_BULB.get().defaultBlockState());
                BlockEntity transformer = power(level, base.offset(3, 0, -1), Reg.TRANSFORMER.get().defaultBlockState());
                for (int y = 0; y < 3; y++) {
                    level.setBlockAndUpdate(base.offset(2, y, 1), AllBlocks.ANDESITE_CASING.getDefaultState());
                    level.setBlockAndUpdate(base.offset(-6, y, 1), AllBlocks.ANDESITE_CASING.getDefaultState());
                }
                BlockEntity first = power(level, base.offset(2, 3, 1), Reg.INSULATOR.get().defaultBlockState());
                BlockEntity second = power(level, base.offset(-6, 3, 1), Reg.INSULATOR.get().defaultBlockState());
                resistor.setCode(new ColorCode(1, 0, 1));
                PowerGrids.connect(battery, 0, fuses, 0, WireKind.CORD);
                BlockPos turned = base.offset(6, 0, 0);
                level.setBlockAndUpdate(turned, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, Direction.WEST));
                ((CreativeMotorBlockEntity) level.getBlockEntity(turned))
                        .getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(192);
                BlockEntity generator = power(level, base.offset(5, 0, 0), Reg.ALTERNATOR.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, Direction.WEST));
                PowerGrids.connect(generator, 0, transformer, 2, WireKind.CORD);
                PowerGrids.connect(fuses, 2, lever, 0, WireKind.CORD);
                PowerGrids.connect(lever, 2, resistor, 0, WireKind.COPPER);
                PowerGrids.connect(resistor, 1, bulb, 0, WireKind.COPPER);
                PowerGrids.connect(lever, 3, bulb, 1, WireKind.COPPER);
                PowerGrids.connect(transformer, 0, first, 0, WireKind.HIGH_VOLTAGE);
                PowerGrids.connect(first, 0, second, 0, WireKind.HIGH_VOLTAGE);
                ResistorBlock.Entity load = (ResistorBlock.Entity) power(level, base.offset(-6, 0, -1), Reg.RESISTOR.get().defaultBlockState().setValue(ResistorBlock.FACING, north));
                load.setCode(new ColorCode(1, 0, 2));
                PowerGrids.connect(second, 0, load, 0, WireKind.HIGH_VOLTAGE);
                BlockEntity rectifier = power(level, base.offset(0, 0, -2), Reg.RECTIFIER.get().defaultBlockState());
                ResistorBlock.Entity behind = (ResistorBlock.Entity) power(level, base.offset(-2, 0, -2), Reg.RESISTOR.get().defaultBlockState().setValue(ResistorBlock.FACING, north));
                behind.setCode(new ColorCode(1, 0, 1));
                PowerGrids.connect(generator, 0, rectifier, 0, WireKind.CORD);
                PowerGrids.connect(rectifier, 2, behind, 0, WireKind.CORD);
                ((FuseBoxBlock.Entity) fuses).setLimits(view.equals("world_goggles_fuse_box") ? 40 : 300, 16);
                player.setItemSlot(EquipmentSlot.HEAD, view.contains("goggles") ? AllItems.GOGGLES.asStack() : ItemStack.EMPTY);
                ItemStack hand = ItemStack.EMPTY;
                if (view.endsWith("meter")) {
                    hand = new ItemStack(Reg.MULTIMETER.get());
                    hand.set(Reg.WIRE_START.get(), new WireItem.Start(battery.getBlockPos(), 0));
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, hand);
                Vec3 at = base.getCenter();
                switch (view) {
                    case "world_measure_all" -> look(player, level, at.add(0, 0.8, -10), at.add(-0.5, 1, 0));
                    case "world_measure_near" -> look(player, level, at.add(0.5, -0.2, -6.6), at.add(0.5, -0.1, -4));
                    case "world_goggles_resistor" -> look(player, level, at.add(-1, 0.5, -6), resistor.getBlockPos().getCenter());
                    case "world_goggles_fuse_box" -> look(player, level, at.add(3, -0.4, -6.4), fuses.getBlockPos().getCenter().add(0, -0.25, 0));
                    case "world_goggles_transformer" -> look(player, level, at.add(1.6, -0.2, -3.2), transformer.getBlockPos().getCenter());
                    case "world_goggles_rectifier" -> look(player, level, at.add(0.6, 0.6, -5), rectifier.getBlockPos().getCenter());
                    default -> look(player, level, at.add(4.4, -0.2, -4.6), battery.getBlockPos().getCenter().add(0, 0.4, 0));
                }
            }, mc -> {
            }, 60));
        }

        for (int v = 0; v < 4; v++) {
            int view = v;
            all.add(new Shots.Shot("world_line_" + (v + 1), player -> {
                Vec3 at = new Vec3(800.5, -58.5, 0.5);
                Vec3[][] looks = {{new Vec3(3.6, 0.9, -2.2), new Vec3(3, 0.5, -1)}, {new Vec3(1, 3.6, -1), new Vec3(2, 3.3, 1)},
                        {new Vec3(4.6, 0.7, -0.4), new Vec3(2.8, 0.8, -0.8)}, {new Vec3(-2, 1, -5), new Vec3(-2, 2.6, 1)}};
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                look(player, player.serverLevel(), at.add(looks[view][0]), at.add(looks[view][1]));
            }, mc -> {
            }, 20));
        }

        // the window of the transformer in the scene before, then the wheel up to 20 turns on the left and a pull down to 3 on the right
        BlockPos transformer = new BlockPos(800 + 32 * 4 + 3, -59, -1);
        all.add(new Shots.Shot("world_goggles_transformer_before", player ->
                look(player, player.serverLevel(), transformer.getCenter().add(0, 0.8, -3), transformer.getCenter()), mc -> {
        }, 20));
        all.add(new Shots.Shot("world_goggles_transformer_menu", player -> {
        }, mc -> Screens.openTransformer(transformer), 10));
        all.add(new Shots.Shot("world_goggles_transformer_menu_set", player -> {
        }, mc -> {
            Screens.openTransformer(transformer);
            CompletableFuture.runAsync(() -> {
                        double x = mc.screen.width / 2.0, y = mc.screen.height / 2.0;
                        for (int i = 0; i < 6; i++) {
                            mc.screen.mouseScrolled(x - 100, y - 30, 0, 1);
                        }
                        mc.screen.mouseClicked(x + 49, y - 30, 0);
                        mc.screen.mouseDragged(x + 49, y + 3, 0, 0, 28);
                        mc.screen.mouseReleased(x + 49, y + 3, 0);
                    }, CompletableFuture.delayedExecutor(500, TimeUnit.MILLISECONDS, mc));
        }, 40));

        // every machine from close by: front, back, and hung on a wall
        for (int v = 0; v < 4; v++) {
            int view = v;
            all.add(new Shots.Shot("world_models_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(400 + 16 * view, -59, 0);
                floor(level, base.offset(0, 0, 2), 5, 8);
                Direction side = view == 1 ? Direction.SOUTH : Direction.NORTH;
                Direction up = Direction.UP;
                if (view == 2) {
                    backdrop(level, base.offset(0, 0, 1), 5, 4);
                    up = Direction.NORTH;
                }
                List<BlockState> row = view < 3 ? List.of(
                        Reg.ALTERNATOR.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, side),
                        Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, view == 0 ? Direction.WEST : up),
                        Reg.COPPER_COIL.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, up),
                        Reg.BATTERY_BANK.get().defaultBlockState(),
                        Reg.ELECTRIC_BULB.get().defaultBlockState().setValue(ElectricBulbBlock.LIT, view == 1),
                        Reg.CONTACTOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, up).setValue(ContactorBlock.CLOSED, view == 1),
                        Reg.CONNECTOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, up),
                        Reg.SOCKET.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, up)) : List.of(
                        Reg.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, Direction.NORTH),
                        Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.NORTH),
                        Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.SOUTH),
                        Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH),
                        Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH),
                        Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.SOUTH),
                        Reg.TABLE.get().defaultBlockState().setValue(TableBlock.FACING, Direction.NORTH),
                        Reg.RECTIFIER.get().defaultBlockState());
                for (int i = 0; i < row.size(); i++) {
                    level.setBlock(base.offset(3 - i % 4 * 2, view == 2 ? 2 - i / 4 * 2 : 0, view == 2 ? 0 : i / 4 * -2), row.get(i), Block.UPDATE_CLIENTS);
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                look(player, level, new Vec3(base.getX() + 0.5, base.getY() + (view == 2 ? 0.6 : view == 3 ? 3 : 1.4), base.getZ() - (view == 2 ? 4.2 : 5.6)),
                        base.getCenter().add(0, view == 2 ? 1 : 0, view == 2 ? 0 : -1));
            }, mc -> {
            }, 25));
        }

        // batteries of all sizes
        for (int v = 0; v < 2; v++) {
            int view = v;
            all.add(new Shots.Shot("world_batteries_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(2000 + 40 * view, -59, 0);
                floor(level, base.offset(0, 0, 4), 7, 10);
                BatteryBankBlock block = view == 0 ? Reg.BATTERY_BANK.get() : Reg.INDUSTRIAL_BATTERY.get();
                int[][] sizes = view == 0 ? new int[][]{{4, 1, 1}, {1, 2, 1}, {-3, 2, 2}} : new int[][]{{5, 1, 1}, {2, 2, 2}, {-3, 3, 4}};
                for (int[] s : sizes) {
                    BlockPos.betweenClosed(base.offset(s[0], 0, 0), base.offset(s[0] + s[1] - 1, s[2] - 1, s[1] - 1)).forEach(p -> level.setBlockAndUpdate(p, block.defaultBlockState()));
                }
                look(player, level, new Vec3(base.getX() + 1, base.getY() + (view == 0 ? 1.4 : 2.4), base.getZ() - (view == 0 ? 4 : 6)), base.getCenter().add(0.8, view == 0 ? 0.2 : 1, 0));
            }, mc -> {
            }, 30));
        }

        // the same models from as close as a player stands
        List<List<BlockState>> close = List.of(
                List.of(Reg.ELECTRIC_MIXER.get().defaultBlockState(), Reg.HYDRAULIC_PRESS.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH)),
                List.of(Reg.HYDRAULIC_PRESS.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.SOUTH), Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN)),
                List.of(Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP), Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH)),
                List.of(Reg.VOLTMETER.get().defaultBlockState().setValue(MeterBlock.TURNED, true), Reg.AMMETER.get().defaultBlockState().setValue(MeterBlock.TURNED, true)),
                List.of(), List.of());
        for (int v = 0; v < close.size(); v++) {
            int view = v;
            all.add(new Shots.Shot("world_close_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(2600 + 40 * view, -59, 0);
                floor(level, base.offset(0, 0, 4), 7, 10);
                List<BlockState> row = close.get(view);
                for (int i = 0; i < row.size(); i++) {
                    level.setBlockAndUpdate(base.offset(1 - i * 2, view < 2 ? 1 : 0, 0), row.get(i));
                }
                if (row.isEmpty()) {
                    BlockState battery = (view == 4 ? Reg.BATTERY_BANK : Reg.INDUSTRIAL_BATTERY).get().defaultBlockState();
                    int size = view == 4 ? 2 : 3;
                    BlockPos.betweenClosed(base.offset(-1, 0, 0), base.offset(size - 2, size - 1, size - 1)).forEach(p -> level.setBlockAndUpdate(p, battery));
                }
                double away = row.isEmpty() ? view - 1.2 : 2.2;
                look(player, level, new Vec3(base.getX() - 0.8, base.getY() + (row.isEmpty() ? 1.2 : 0.6), base.getZ() - away), base.getCenter().add(0, row.isEmpty() ? 0.4 : view < 2 ? 1 : 0, 0));
            }, mc -> {
            }, 30));
        }

        // electric machines with wires: front, back, all directions of the saw and the Deployer, meters
        for (int v = 0; v < 6; v++) {
            int view = v;
            all.add(new Shots.Shot(view == 5 ? "world_goggles_mixer" : "world_machines_" + (v + 1), player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                BlockPos base = new BlockPos(2200 + 40 * view, -59, 0);
                floor(level, base.offset(0, 0, 4), 7, 10);
                List<BlockPos> made = new ArrayList<>();
                if (view < 2 || view == 5) {
                    Direction side = view == 1 ? Direction.SOUTH : Direction.NORTH;
                    List<BlockState> row = List.of(Reg.ELECTRIC_MIXER.get().defaultBlockState(),
                            Reg.HYDRAULIC_PRESS.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, side),
                            Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN),
                            Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP));
                    for (int i = 0; i < 4; i++) {
                        BlockPos p = base.offset(4 - i * 2, i == 3 ? 0 : 2, 0);
                        level.setBlockAndUpdate(p.below(2), i < 2 ? AllBlocks.BASIN.getDefaultState() : i == 2 ? AllBlocks.DEPOT.getDefaultState() : level.getBlockState(p.below(2)));
                        if (i == 1 && view == 1) { // something to press, so that it strikes
                            level.setBlockAndUpdate(p.below(2), Blocks.SMOOTH_STONE.defaultBlockState());
                            Vec3 at = Vec3.atBottomCenterOf(p.below());
                            ItemEntity ingots = new ItemEntity(level, at.x, at.y + 0.1, at.z, new ItemStack(Items.IRON_INGOT, 64));
                            ingots.setDeltaMovement(Vec3.ZERO);
                            level.addFreshEntity(ingots);
                        }
                        level.setBlockAndUpdate(p, row.get(i));
                        made.add(p);
                    }
                } else if (view < 4) {
                    Block block = view == 2 ? Reg.ELECTRIC_SAW.get() : Reg.ELECTRIC_DEPLOYER.get();
                    int i = 0;
                    for (Direction d : Direction.values()) {
                        for (boolean along : new boolean[]{false, true}) {
                            BlockPos p = base.offset(5 - i % 6 * 2, i / 6 * 2, 0);
                            level.setBlockAndUpdate(p, block.defaultBlockState().setValue(DirectionalKineticBlock.FACING, d).setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, along));
                            made.add(p);
                            i++;
                        }
                    }
                } else {
                    backdrop(level, base.offset(0, 0, 1), 7, 4);
                    int i = 0;
                    for (Direction d : List.of(Direction.UP, Direction.DOWN, Direction.NORTH)) {
                        for (boolean turned : new boolean[]{false, true}) {
                            BlockPos p = base.offset(5 - i * 2, 1, 0);
                            level.setBlockAndUpdate(p, (i % 4 < 2 ? Reg.VOLTMETER : Reg.AMMETER).get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, d).setValue(MeterBlock.TURNED, turned));
                            made.add(p);
                            i++;
                        }
                    }
                }
                BlockPos supply = base.offset(-6, 0, -1);
                BatteryBankBlock.Entity battery = (BatteryBankBlock.Entity) power(level, supply, Reg.BATTERY_BANK.get().defaultBlockState());
                battery.setEnergy(250_000);
                for (BlockPos p : made) {
                    if (view != 4 || !level.getBlockState(p).is(Reg.AMMETER)) {
                        PowerGrids.connect(battery, 0, level.getBlockEntity(p), 0, WireKind.COPPER);
                        PowerGrids.connect(battery, 1, level.getBlockEntity(p), 1, WireKind.COPPER);
                    }
                }
                if (view == 5) {
                    player.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
                    look(player, level, new Vec3(base.getX() + 4.5, base.getY() + 0.8, base.getZ() - 2.5), made.getFirst().getCenter().add(0, 0.15, 0));
                } else {
                    look(player, level, new Vec3(base.getX() + 0.5, base.getY() + 1.8, base.getZ() - (view < 2 ? 5 : 6)), base.getCenter().add(0, 1, 0));
                }
            }, mc -> {
            }, 60));
        }

        // boards mounted on wall, floor, and ceiling
        all.add(new Shots.Shot("world_orientations", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(64, -59, 0);
            backdrop(level, base, 5, 5);
            floor(level, base, 5, 4);
            // Ceiling overhang
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 0; z++) {
                    level.setBlockAndUpdate(base.offset(x, 4, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }

            // Wall board
            BlockPos wall = base.offset(0, 2, -1);
            level.setBlockAndUpdate(wall,
                    Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            setupBoard(level, wall, "running_light");

            // Floor board
            BlockPos flr = base.offset(-1, 0, -2);
            level.setBlockAndUpdate(flr, Reg.BOARD.get().defaultBlockState()
                    .setValue(BoardBlock.FACING, Direction.UP)
                    .setValue(BoardBlock.TURN, Direction.NORTH));
            setupBoard(level, flr, "adder4");

            // Ceiling board
            BlockPos ceil = base.offset(1, 3, -2);
            level.setBlockAndUpdate(ceil, Reg.BOARD.get().defaultBlockState()
                    .setValue(BoardBlock.FACING, Direction.DOWN)
                    .setValue(BoardBlock.TURN, Direction.NORTH));
            setupBoard(level, ceil, "blinker");

            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1.4, base.getZ() - 5.2, 0, 4);
        }, mc -> {
        }, 25));

        // running 2x2 screen + rack + dynamo + ribbon cable
        all.add(new Shots.Shot("world_computer", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(96, -59, 0);
            backdrop(level, base, 5, 5);
            floor(level, base, 5, 4);

            BlockState screen = Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH);
            level.setBlockAndUpdate(base.offset(0, 1, -1), screen);
            level.setBlockAndUpdate(base.offset(-1, 1, -1), screen);
            level.setBlockAndUpdate(base.offset(0, 2, -1), screen);
            level.setBlockAndUpdate(base.offset(-1, 2, -1), screen);

            BlockPos rackPos = base.offset(1, 1, -1);
            level.setBlockAndUpdate(rackPos,
                    Reg.RACK.get().defaultBlockState().setValue(RackBlock.FACING, Direction.NORTH));
            if (level.getBlockEntity(rackPos) instanceof CircuitHostEntity rack) {
                rack.setCard(0, Reg.example("hello"));
                rack.setCard(1, Reg.example("bouncing_dot"));
                rack.setCard(3, Reg.example("running_light"));
                rack.setCard(5, Reg.example("blinker"));
                rack.energy().receiveEnergy(200_000, false);
            }

            level.setBlockAndUpdate(base.offset(1, 0, -1),
                    Reg.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.HORIZONTAL_FACING, Direction.EAST));
            placeCable(level, base.offset(0, 0, -1));
            level.setBlockAndUpdate(base.offset(-1, 0, -2),
                    Reg.KEYBOARD.get().defaultBlockState().setValue(KeyboardBlock.FACING, Direction.NORTH));

            player.teleportTo(level, base.getX() + 0.2, base.getY() + 1.4, base.getZ() - 4.4, 2, 6);
        }, mc -> {
        }, 30));

        // all mod item icons displayed on item frames
        all.add(new Shots.Shot("world_items", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            BlockPos base = new BlockPos(128, -59, 0);
            backdrop(level, base, 6, 5);
            floor(level, base, 6, 4);

            List<ItemStack> items = List.of(
                    new ItemStack(Reg.GUIDE_BOOK.get()),
                    new ItemStack(Reg.TABLE_ITEM.get()),
                    new ItemStack(Reg.RACK_ITEM.get()),
                    new ItemStack(Reg.CABLE_ITEM.get()),
                    new ItemStack(Reg.SCREEN_ITEM.get()),
                    new ItemStack(Reg.KEYBOARD_ITEM.get()),
                    new ItemStack(Reg.MODULE_ITEM.get()),
                    new ItemStack(Reg.DYNAMO_ITEM.get()),
                    new ItemStack(Reg.TRANSFER_PAPER.get()),
                    new ItemStack(Reg.PCB_DESIGN.get()),
                    new ItemStack(Reg.COPPER_CLAD_PLATE.get()),
                    new ItemStack(Reg.PATTERNED_PLATE.get()),
                    new ItemStack(Reg.ETCHING_ACID.bucket.get()),
                    new ItemStack(Reg.SPENT_ACID.bucket.get()),
                    new ItemStack(Reg.BLANK_PCB.get()),
                    new ItemStack(Reg.DRILL_BIT.get()),
                    new ItemStack(Reg.HAND_DRILL.get()),
                    new ItemStack(Reg.DRILLED_PCB.get()),
                    new ItemStack(Reg.PARTS_BASIC.get()),
                    new ItemStack(Reg.PARTS_LOGIC.get()),
                    new ItemStack(Reg.PARTS_ADVANCED.get()),
                    new ItemStack(Reg.SOLDER.get()),
                    new ItemStack(Reg.SOLDERING_IRON.get()),
                    new ItemStack(Reg.IRON_TOOL.get()),
                    new ItemStack(Reg.CABLE_SCISSORS.get()),
                    new ItemStack(Reg.ROSIN_FLUX.get()),
                    new ItemStack(Reg.SALT_CRYSTAL.get()),
                    new ItemStack(Reg.NEUTRALIZER.get()),
                    new ItemStack(Reg.MULTIMETER.get()),
                    new ItemStack(Reg.SWITCH_ITEM.get()),
                    new ItemStack(Reg.CONTACTOR_ITEM.get()),
                    new ItemStack(Reg.RESISTOR_ITEM.get()),
                    new ItemStack(Reg.TRANSFORMER_ITEM.get()),
                    new ItemStack(Reg.HIGH_VOLTAGE_LINE.get()),
                    new ItemStack(Reg.INSULATOR_ITEM.get()),
                    new ItemStack(Reg.POWER_CORD.get()),
                    new ItemStack(Reg.BATTERY_ITEM.get()),
                    new ItemStack(Reg.INDUSTRIAL_BATTERY_ITEM.get()),
                    new ItemStack(Reg.VOLTMETER_ITEM.get()),
                    new ItemStack(Reg.AMMETER_ITEM.get()),
                    new ItemStack(Reg.ELECTRIC_MIXER_ITEM.get()),
                    new ItemStack(Reg.ELECTRIC_SAW_ITEM.get()),
                    new ItemStack(Reg.ELECTRIC_DEPLOYER_ITEM.get()),
                    new ItemStack(Reg.HYDRAULIC_PRESS_ITEM.get()),
                    new ItemStack(Reg.MOLTEN_ROSIN.bucket.get())
            );

            for (int i = 0; i < items.size(); i++) {
                int col = i % 9;
                int row = i / 9;
                BlockPos framePos = base.offset(4 - col, 4 - row, -1);
                ItemFrame frame = new ItemFrame(level, framePos, Direction.NORTH);
                frame.setItem(items.get(i), false);
                level.addFreshEntity(frame);
            }

            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1.8, base.getZ() - 5.6, 0, 2);
        }, mc -> {
        }, 20));
    }

    private static void setupBoard(ServerLevel level, BlockPos pos, String example) {
        if (level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
            host.setCard(0, Reg.example(example));
            host.energy().receiveEnergy(20_000, false);
        }
    }

    static void placeCable(ServerLevel level, BlockPos pos) {
        BlockState s = Reg.CABLE.get().defaultBlockState();
        for (Direction d : Direction.values()) {
            BlockState other = level.getBlockState(pos.relative(d));
            if (other.getBlock() instanceof BusNetwork.Conductor c
                    && c.connects(other, d.getOpposite())) {
                s = s.setValue(CableBlock.PROPERTY_BY_DIRECTION.get(d), true);
            }
        }
        level.setBlockAndUpdate(pos, s);
    }

    private static void backdrop(ServerLevel level, BlockPos base, int halfW, int height) {
        for (int x = -halfW; x <= halfW; x++) {
            for (int y = 0; y < height; y++) {
                level.setBlockAndUpdate(base.offset(x, y, 0), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
    }

    private static void floor(ServerLevel level, BlockPos base, int halfW, int depth) {
        for (int x = -halfW; x <= halfW; x++) {
            for (int z = -depth; z <= 0; z++) {
                level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
    }
}

package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.CircuitScreen;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.TableBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * A small world for filming a short video about designing a circuit board: draw it, press it, etch it, drill, fit and
 * solder it, hang it between two levers. Further right on the same wall, finished boards run. Made by tools/showcase.sh.
 * The wall runs along x, z grows towards the camera.
 */
final class Showcase {

    static final String NAME = "Copperlogic Showcase";
    private static final int FLOOR = -61, BUTTONS = 12;
    private static final Direction OUT = Direction.SOUTH;
    private static final BlockPos LOW = new BlockPos(-3, FLOOR, -2), HIGH = new BlockPos(26, FLOOR + 6, 6);
    private static final BlockPos TABLE = at(0, 1), PRINT = at(3, 1), ETCH = at(6, 1), PLACE = at(10, 2), LEFT = PLACE.west(), RIGHT = PLACE.east(), LAMP = PLACE.above();
    private static final BlockPos COMPUTER = at(15, 2), GAME = at(20, 2);
    private static final String[] SMALL = {"running_light", "traffic_light", "rc_blinker", "counter4", "transistor_blinker"};

    private Showcase() {
    }

    /** A block in front of the wall. */
    private static BlockPos at(int x, int up) {
        return new BlockPos(x, FLOOR + up, 0);
    }

    private static Vec3 point(double x, double up, double z) {
        return new Vec3(x, FLOOR + up, z);
    }

    // the set

    private static void build(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(LOW.getX(), FLOOR, -2, HIGH.getX(), FLOOR + 5, HIGH.getZ())) {
            int up = p.getY() - FLOOR;
            boolean post = Math.floorMod(p.getX() + 2, 5) == 0;
            if (up == 0) {
                boolean edge = p.getX() == LOW.getX() || p.getX() == HIGH.getX() || p.getZ() == HIGH.getZ();
                level.setBlockAndUpdate(p, (edge ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE).defaultBlockState());
            } else if (p.getZ() < 0) { // two thick: the motors sit in the front layer
                level.setBlockAndUpdate(p, (up == 5 ? Blocks.DARK_OAK_PLANKS : post ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState());
            }
        }
        level.setBlockAndUpdate(TABLE, Reg.TABLE.get().defaultBlockState().setValue(TableBlock.FACING, OUT));
        ((TableBlock.Entity) level.getBlockEntity(TABLE)).save("Two-key door", Examples.get("two_keys"));

        level.setBlockAndUpdate(PRINT, AllBlocks.BASIN.getDefaultState());
        level.setBlockAndUpdate(PRINT.above(2), AllBlocks.MECHANICAL_PRESS.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, OUT));
        motor(level, PRINT.above(2).north(), OUT, 128);
        level.setBlockAndUpdate(ETCH, AllBlocks.BASIN.getDefaultState());
        level.setBlockAndUpdate(ETCH.above(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        level.setBlockAndUpdate(ETCH.above(2).north(), AllBlocks.COGWHEEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        motor(level, ETCH.above().north(), Direction.UP, 128);
        level.getCapability(Capabilities.FluidHandler.BLOCK, ETCH, null)
                .fill(new FluidStack(Reg.ETCHING_ACID.still.get(), 1000), IFluidHandler.FluidAction.EXECUTE);

        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, OUT);
        level.setBlockAndUpdate(LEFT, lever);
        level.setBlockAndUpdate(RIGHT, lever);
        level.setBlockAndUpdate(LAMP, Blocks.REDSTONE_LAMP.defaultBlockState());

        withScreens(level, COMPUTER, "computer");
        withScreens(level, GAME, "reaction_game");
        WorldShots.placeCable(level, GAME.below().east(1));
        WorldShots.placeCable(level, GAME.below().east(2));
        level.setBlockAndUpdate(GAME.below().east(2).relative(OUT), Reg.KEYBOARD.get().defaultBlockState().setValue(KeyboardBlock.FACING, OUT));
        for (int i = 0; i < SMALL.length; i++) {
            board(level, at(15 + 2 * i, 4), SMALL[i]);
        }
        buttons(level);
    }

    private static void motor(ServerLevel level, BlockPos pos, Direction shaft, int rpm) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, shaft));
        ((SmartBlockEntity) level.getBlockEntity(pos)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(rpm);
    }

    private static void board(ServerLevel level, BlockPos pos, String example) {
        level.setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, OUT));
        CircuitHostEntity host = (CircuitHostEntity) level.getBlockEntity(pos);
        host.setCard(0, Reg.example(example));
        host.energy().receiveEnergy(20_000, false);
    }

    private static void withScreens(ServerLevel level, BlockPos pos, String example) {
        level.setBlockAndUpdate(pos.below(), Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, OUT));
        motor(level, pos.below().north(), OUT, 256);
        board(level, pos, example);
        for (BlockPos p : BlockPos.betweenClosed(pos.east(1), pos.east(3).above())) {
            level.setBlockAndUpdate(p, Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, OUT));
        }
    }

    /** Behind the camera: the two buttons and the order of work, for the person who films. */
    private static void buttons(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(1, FLOOR + 1, BUTTONS, 9, FLOOR + 4, BUTTONS)) {
            level.setBlockAndUpdate(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        button(level, 4, "copperlogic:reset", "Sahneyi sıfırla");
        button(level, 6, "copperlogic:items", "Eşyaları ver");
        DemoWorld.label(level, 5.5, FLOOR + 3.05, BUTTONS - 0.03, Direction.NORTH, Component.literal(
                "1 Masada çiz, Print'e bas   2 Çizim + bakır plaka sol hazneye (Q ile at)   3 Çıkanı asitli hazneye at\n"
                        + "4 Kart sol elde (F), sırayla sağ tık: Matkap, Parça Seti, Havya\n5 Kartı iki kolun arasına as, kolları aç"), 0.8, 1000, "white");
    }

    private static void button(ServerLevel level, int x, String function, String text) {
        BlockPos block = new BlockPos(x, FLOOR + 2, BUTTONS);
        level.setBlockAndUpdate(block, Blocks.COMMAND_BLOCK.defaultBlockState().setValue(CommandBlock.FACING, Direction.NORTH));
        ((CommandBlockEntity) level.getBlockEntity(block)).getCommandBlock().setCommand("function " + function);
        level.setBlockAndUpdate(block.north(), Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH));
        DemoWorld.label(level, x + 0.5, FLOOR + 1.3, BUTTONS - 0.03, Direction.NORTH, Component.literal(text), 0.9, 1000, "gold");
    }

    /** The functions behind the buttons: the set as it is now, and a full hotbar. */
    private static void pack(ServerLevel level) {
        Path root = level.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("copperlogic");
        Path structures = root.resolve("data/copperlogic/structure"), functions = root.resolve("data/copperlogic/function");
        String low = LOW.getX() + " " + LOW.getY() + " " + LOW.getZ(), high = HIGH.getX() + " " + HIGH.getY() + " " + HIGH.getZ();
        CircuitRef ref = Reg.example("two_keys").get(Reg.CIRCUIT.get());
        String[] bar = {id(Reg.COPPER_CLAD_PLATE.get()) + " 16", id(Reg.HAND_DRILL.get()), id(Reg.PARTS_BASIC.get()) + " 16", id(Reg.SOLDERING_IRON.get()),
                id(Reg.DRILLED_PCB.get()) + String.format("[create_circuit:circuit={id:\"%s\",name:\"%s\",parts:%d,cost:%d},create_circuit:fitted=true,create_circuit:pcb_soldered=true]",
                        ref.id(), ref.name(), ref.parts(), ref.cost()), "minecraft:air", "minecraft:air", "minecraft:air", "minecraft:air"};
        StringBuilder items = new StringBuilder("item replace entity @a weapon.offhand with minecraft:air\n");
        for (int i = 0; i < bar.length; i++) {
            items.append("item replace entity @a hotbar.").append(i).append(" with ").append(bar[i]).append('\n');
        }
        try {
            Files.createDirectories(structures);
            Files.createDirectories(functions);
            StructureTemplate template = new StructureTemplate();
            template.fillFromWorld(level, LOW, HIGH.subtract(LOW).offset(1, 1, 1), true, null);
            NbtIo.writeCompressed(template.save(new CompoundTag()), structures.resolve("set.nbt"));
            Files.writeString(root.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":48,\"description\":\"Create: Copperlogic - showcase\"}}");
            Files.writeString(functions.resolve("reset.mcfunction"), "fill " + low + " " + high + " minecraft:air\nplace template copperlogic:set " + low
                    + "\nfunction copperlogic:items\nschedule function copperlogic:sweep 3t\n");
            Files.writeString(functions.resolve("sweep.mcfunction"), String.format("kill @e[type=minecraft:item,x=%d,y=%d,z=%d,dx=36,dy=12,dz=18]\n",
                    LOW.getX() - 3, LOW.getY(), LOW.getZ() - 3));
            Files.writeString(functions.resolve("items.mcfunction"), items);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        DemoWorld.command(level, "reload");
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    // the work of the person who films

    private static void drop(ServerPlayer p, BlockPos basin, ItemStack stack) {
        Vec3 c = basin.getCenter();
        p.serverLevel().addFreshEntity(new ItemEntity(p.serverLevel(), c.x, c.y + 0.7, c.z, stack, 0, 0, 0));
    }

    private static void use(ServerPlayer p, BlockPos pos, Direction face) {
        Vec3 hit = pos.getCenter().add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        p.moveTo(pos.getX() + 0.5, FLOOR + 1, 2.5);
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false));
    }

    /** Takes the plate out of a basin with an empty hand. */
    private static ItemStack take(ServerPlayer p, BlockPos basin, Item wanted) {
        p.getInventory().selected = 8;
        use(p, basin, Direction.UP);
        int slot = p.getInventory().findSlotMatchingItem(new ItemStack(wanted));
        for (int i = 0; slot < 0 && i < 36; i++) {
            slot = p.getInventory().getItem(i).is(wanted) ? i : -1;
        }
        CreateCircuit.LOGGER.info("SHOWCASE {} from the basin: slot {}, left in it {} and {}", wanted, slot,
                ((BasinBlockEntity) p.serverLevel().getBlockEntity(basin)).getInputInventory().getStackInSlot(0),
                ((BasinBlockEntity) p.serverLevel().getBlockEntity(basin)).getOutputInventory().getStackInSlot(0));
        return slot < 0 ? ItemStack.EMPTY : p.getInventory().removeItem(slot, 1);
    }

    private static void finish(ServerPlayer p, ItemStack plate) {
        p.setItemInHand(InteractionHand.OFF_HAND, plate);
        for (int slot = 1; slot <= 3; slot++) {
            p.getInventory().selected = slot;
            p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
            CreateCircuit.LOGGER.info("SHOWCASE {} makes {} {}", p.getMainHandItem(), p.getOffhandItem(), p.getOffhandItem().getComponentsPatch());
        }
    }

    private static void hang(ServerPlayer p) {
        ItemStack board = p.getOffhandItem();
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.getInventory().selected = 8;
        p.setItemInHand(InteractionHand.MAIN_HAND, board);
        use(p, PLACE.north(), OUT);
    }

    private static void lever(ServerPlayer p, BlockPos pos) {
        ((LeverBlock) Blocks.LEVER).pull(p.serverLevel().getBlockState(pos), p.serverLevel(), pos, p);
    }

    private static void report(ServerPlayer p, String when) {
        ServerLevel level = p.serverLevel();
        CreateCircuit.LOGGER.info("SHOWCASE {}: {}, {}", when, level.getBlockState(PLACE).getBlock(), level.getBlockState(LAMP));
        for (BlockPos pos : BlockPos.betweenClosed(at(14, 1), at(25, 5))) {
            if (level.getBlockEntity(pos) instanceof CircuitHostEntity host && host.runner(0) != null) {
                CreateCircuit.LOGGER.info("SHOWCASE   {} {} {} FE", host.runner(0).design().name, host.runner(0).status(), host.energy().getEnergyStored());
            }
        }
    }

    // pictures

    private static final Consumer<Minecraft> NOTHING = mc -> {
    };

    private static void look(ServerPlayer p, Vec3 feet, Vec3 target) {
        WorldShots.look(p, p.serverLevel(), feet, target);
    }

    static void add(List<Shots.Shot> all) {
        all.add(new Shots.Shot("showcase_set", p -> {
            p.serverLevel().setDayTime(4000);
            build(p.serverLevel());
            pack(p.serverLevel());
            look(p, point(11.5, 3, 13), point(11.5, 2.6, 0));
        }, NOTHING, 60));
        film(all, "showcase");
        all.add(new Shots.Shot("showcase_zz_start", p -> {
            ServerLevel level = p.serverLevel();
            report(p, "end");
            DemoWorld.command(level, "function copperlogic:reset");
            DemoWorld.command(level, "gamerule spawnRadius 0");
            DemoWorld.command(level, "gamerule announceAdvancements false");
            level.setDefaultSpawnPos(new BlockPos(5, FLOOR + 1, 5), 180);
            look(p, point(5.5, 1, 5.5), point(5.5, 2.4, 0));
        }, NOTHING, 40));
    }

    /** Opens the packed world again, does the work once more and takes it back with the button on the wall. */
    static void check(List<Shots.Shot> all) {
        all.add(new Shots.Shot("showcase_open_first", p -> CreateCircuit.LOGGER.info("SHOWCASE starts at {} with {}", p.position(),
                p.getInventory().items.subList(0, 9)), NOTHING, 40));
        film(all, "showcase_open");
        all.add(new Shots.Shot("showcase_open_wall", p -> {
            report(p, "before the button");
            BlockPos button = new BlockPos(4, FLOOR + 2, BUTTONS - 1);
            ((ButtonBlock) Blocks.STONE_BUTTON).press(p.serverLevel().getBlockState(button), p.serverLevel(), button, p);
            look(p, point(5.5, 1, 7), point(5.5, 2.6, BUTTONS));
        }, NOTHING, 40));
        all.add(new Shots.Shot("showcase_open_reset", p -> {
            report(p, "after the button");
            look(p, point(11.5, 3, 13), point(11.5, 2.6, 0));
        }, NOTHING, 20));
    }

    private static void film(List<Shots.Shot> all, String name) {
        all.add(new Shots.Shot(name + "_table", p -> {
            DemoWorld.command(p.serverLevel(), "function copperlogic:items");
            p.getInventory().selected = 8;
            look(p, point(0.5, 1, 2.8), TABLE.getCenter());
        }, mc -> {
        }, 10));
        all.add(new Shots.Shot(name + "_editor", p -> use(p, TABLE, OUT), mc -> {
            Screens.openEditor(TABLE, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("two_keys");
            }
        }, 10));
        all.add(new Shots.Shot(name + "_press", p -> {
            ItemStack paper = new ItemStack(Reg.PCB_DESIGN.get());
            paper.set(Reg.CIRCUIT.get(), Reg.example("two_keys").get(Reg.CIRCUIT.get()));
            drop(p, PRINT, paper);
            drop(p, PRINT, new ItemStack(Reg.COPPER_CLAD_PLATE.get()));
            look(p, point(4.6, 1.6, 3), PRINT.above().getCenter());
        }, NOTHING, 80));
        all.add(new Shots.Shot(name + "_etch", p -> {
            drop(p, ETCH, take(p, PRINT, Reg.PATTERNED_PLATE.get()));
            look(p, point(7.6, 1.6, 3), ETCH.above().getCenter());
        }, NOTHING, 100));
        all.add(new Shots.Shot(name + "_hang", p -> {
            finish(p, take(p, ETCH, Reg.BLANK_PCB.get()));
            hang(p);
            lever(p, LEFT);
            look(p, point(10.5, 1.2, 3), PLACE.above().getCenter().add(0, -0.4, 0));
        }, NOTHING, 20));
        all.add(new Shots.Shot(name + "_lamp", p -> {
            report(p, "one lever");
            lever(p, RIGHT);
            look(p, point(10.5, 1.2, 3), PLACE.above().getCenter().add(0, -0.4, 0));
        }, NOTHING, 20));
        all.add(new Shots.Shot(name + "_final", p -> {
            report(p, "both levers");
            look(p, point(19.5, 1.6, 7), point(19.5, 3, 0));
        }, NOTHING, 100));
    }
}

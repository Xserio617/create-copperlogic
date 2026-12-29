package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.gametest.AirshipTests;
import com.cem.create_circuit.gametest.VehicleTests;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.decoration.copycat.CopycatBlock;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatPanelBlock;
import com.simibubi.create.content.decoration.copycat.CopycatStepBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A world to try the vehicles of Create: Aeronautics with a board at the wheel: a car, an airship and a plane, each with a
 * button that leads to it and one that builds it again. Beside them a wall of copycats in our building blocks.
 * Made by tools/world.sh.
 */
final class VehicleWorld {

    static final String NAME = "Copperlogic Araç Testi";
    private static final int FLOOR = -61, WALL = 6, COPYCATS = 14;

    private interface Builder {
        void build(ServerLevel level, BlockPos base, BlockPos goal, Function<Design, ItemStack> card);
    }

    /** {@code low} and {@code high} are the corners seen from the middle of the floor. */
    private record Vehicle(String id, String name, BlockPos base, BlockPos goal, BlockPos low, BlockPos high, Builder builder) {
    }

    private static final List<Vehicle> ALL = List.of(
            new Vehicle("car", "Araba", new BlockPos(5, -57, -20), new BlockPos(85, -57, 10), new BlockPos(-3, 0, -3), new BlockPos(3, 1, 3), VehicleTests::buildCar),
            new Vehicle("airship", "Zeplin", new BlockPos(5, -59, -50), new BlockPos(65, -34, -90), new BlockPos(-5, 0, -4), new BlockPos(5, 9, 4), AirshipTests::build),
            new Vehicle("plane", "Uçak", new BlockPos(5, 0, -90), new BlockPos(125, 0, -160), new BlockPos(-9, 0, -9), new BlockPos(4, 2, 9), VehicleTests::buildPlane));

    private VehicleWorld() {
    }

    private static void build(ServerLevel level) {
        Function<Design, ItemStack> card = d -> {
            DesignLibrary lib = DesignLibrary.get(level.getServer());
            return Reg.finished(CircuitRef.of(lib.add(d), d, lib));
        };
        for (BlockPos p : BlockPos.betweenClosed(0, FLOOR + 1, WALL, 10, FLOOR + 5, WALL)) {
            level.setBlockAndUpdate(p, Reg.WORKSHOP_PLANKS.get().defaultBlockState());
        }
        for (int i = 0; i < ALL.size(); i++) {
            Vehicle v = ALL.get(i);
            v.builder.build(level, v.base, v.goal, card);
            button(level, 8 - 3 * i, 3, "go_" + v.id, v.name + ": yanına git");
            button(level, 8 - 3 * i, 1, "new_" + v.id, v.name + ": yeniden kur");
            // the beam stands behind the place, so that nothing runs into it
            BlockPos beam = new BlockPos(v.goal.getX() + 12, FLOOR + 1, v.goal.getZ());
            for (BlockPos p : BlockPos.betweenClosed(beam.offset(-1, 0, -1), beam.offset(1, 0, 1))) {
                level.setBlockAndUpdate(p, Blocks.IRON_BLOCK.defaultBlockState());
            }
            level.setBlockAndUpdate(beam.above(), Blocks.BEACON.defaultBlockState());
        }
        DemoWorld.label(level, 5.5, FLOOR + 5.05, WALL - 0.03, Direction.NORTH, Component.literal(
                "1 \"yanına git\"e bas   2 Önündeki kola sağ tıkla   3 Kart aracı ışığa götürür\nKalkıştan sonra aracın üstünde kal ya da uçarak izle\n\"yeniden kur\" yola çıkmış araçları siler"), 0.8, 1000, "white");
        copycats(level);
    }

    private static void button(ServerLevel level, int x, int up, String function, String text) {
        BlockPos block = new BlockPos(x, FLOOR + 1 + up, WALL);
        level.setBlockAndUpdate(block, Blocks.COMMAND_BLOCK.defaultBlockState().setValue(CommandBlock.FACING, Direction.NORTH));
        ((CommandBlockEntity) level.getBlockEntity(block)).getCommandBlock().setCommand("function copperlogic:" + function);
        level.setBlockAndUpdate(block.north(), Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH));
        DemoWorld.label(level, x + 0.5, FLOOR + 0.35 + up, WALL - 0.03, Direction.NORTH, Component.literal(text), 0.7, 1000, "gold");
    }

    /** Every full building block as Copycat Panel and Copycat Step, in two rows. */
    private static void copycats(ServerLevel level) {
        List<Block> blocks = new ArrayList<>();
        Reg.BUILDING.forEach(b -> {
            if (!(b.get() instanceof StairBlock) && !(b.get() instanceof SlabBlock)) {
                blocks.add(b.get());
            }
        });
        int row = (blocks.size() + 1) / 2;
        for (int i = 0; i < blocks.size(); i++) {
            BlockPos step = new BlockPos(COPYCATS + i % row, FLOOR + 1 + 2 * (i / row), WALL - 1);
            level.setBlockAndUpdate(step.south(), Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(step.above().south(), Blocks.SMOOTH_STONE.defaultBlockState());
            dress(level, step, AllBlocks.COPYCAT_STEP.getDefaultState().setValue(CopycatStepBlock.FACING, Direction.SOUTH), blocks.get(i));
            dress(level, step.above(), AllBlocks.COPYCAT_PANEL.getDefaultState().setValue(CopycatPanelBlock.FACING, Direction.NORTH), blocks.get(i));
        }
        DemoWorld.label(level, COPYCATS + row / 2.0, FLOOR + 5.4, WALL - 0.03, Direction.NORTH, Component.literal("Copycat Panel ve Step, bizim bloklarla"), 0.9, 1000, "gold");
    }

    private static void dress(ServerLevel level, BlockPos pos, BlockState copycat, Block look) {
        level.setBlockAndUpdate(pos, copycat);
        BlockState material = ((CopycatBlock) copycat.getBlock()).getAcceptedBlockState(level, pos, new ItemStack(look), Direction.NORTH);
        if (material == null) {
            CreateCircuit.LOGGER.error("SHOT FAILED: no copycat of {}", look);
            return;
        }
        ((CopycatBlockEntity) level.getBlockEntity(pos)).setMaterial(material);
    }

    /** The functions behind the buttons. */
    private static void pack(ServerLevel level) {
        Path root = level.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("copperlogic");
        Path structures = root.resolve("data/copperlogic/structure"), functions = root.resolve("data/copperlogic/function");
        try {
            Files.createDirectories(structures);
            Files.createDirectories(functions);
            Files.writeString(root.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":48,\"description\":\"Create: Copperlogic - vehicles\"}}");
            for (Vehicle v : ALL) {
                BlockPos low = v.base.offset(v.low), high = v.base.offset(v.high), size = high.subtract(low).offset(1, 1, 1);
                StructureTemplate template = new StructureTemplate();
                template.fillFromWorld(level, low, size, true, null);
                NbtIo.writeCompressed(template.save(new CompoundTag()), structures.resolve(v.id + ".nbt"));
                String from = low.getX() + " " + low.getY() + " " + low.getZ(), to = high.getX() + " " + high.getY() + " " + high.getZ();
                Files.writeString(functions.resolve("new_" + v.id + ".mcfunction"), "forceload add " + low.getX() + " " + low.getZ() + " " + high.getX() + " " + high.getZ()
                        + "\nsable remove @e\nkill @e[type=create:super_glue,x=" + low.getX() + ",y=" + low.getY() + ",z=" + low.getZ()
                        + ",dx=" + size.getX() + ",dy=" + size.getY() + ",dz=" + size.getZ() + "]\nfill " + from + " " + to + " minecraft:air\nplace template copperlogic:" + v.id + " " + from + "\n");
                BlockPos stand = v.base.offset(-5 + (v.id.equals("car") ? 2 : 0), 1, 0);
                Files.writeString(functions.resolve("go_" + v.id + ".mcfunction"), "tp @p " + stand.getX() + ".5 " + stand.getY() + " " + stand.getZ() + ".5 -90 40\n");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        DemoWorld.command(level, "reload");
    }

    static void add(List<Shots.Shot> all) {
        all.add(new Shots.Shot("vehicles_set", p -> {
            ServerLevel level = p.serverLevel();
            level.setDayTime(4000);
            build(level);
            pack(level);
            WorldShots.look(p, level, new Vec3(5.5, FLOOR + 1, -1), new Vec3(5.5, FLOOR + 3, WALL));
        }, mc -> {
        }, 60));
        all.add(new Shots.Shot("vehicles_copycats", p -> WorldShots.look(p, p.serverLevel(), new Vec3(29, FLOOR + 1, -9), new Vec3(29, FLOOR + 3, WALL)), mc -> {
        }, 40));
        all.add(new Shots.Shot("vehicles_copycats_near", p -> WorldShots.look(p, p.serverLevel(), new Vec3(20, FLOOR + 1.6, 0.5), new Vec3(20, FLOOR + 3, WALL)), mc -> {
        }, 40));
        all.add(new Shots.Shot("vehicles_zz_start", p -> {
            ServerLevel level = p.serverLevel();
            DemoWorld.command(level, "gamerule spawnRadius 0");
            level.setDefaultSpawnPos(new BlockPos(5, FLOOR + 1, -1), 0);
            WorldShots.look(p, level, new Vec3(5.5, FLOOR + 1, -1), new Vec3(5.5, FLOOR + 3, WALL));
        }, mc -> {
        }, 40));
    }

    /** Opens the packed world, starts every vehicle, looks where it is, and builds it again with its button. */
    static void check(List<Shots.Shot> all) {
        for (Vehicle v : ALL) {
            CircuitHostEntity[] pilot = new CircuitHostEntity[1];
            all.add(new Shots.Shot("vehicles_open_" + v.id, p -> DemoWorld.command(p.serverLevel(), "function copperlogic:go_" + v.id), mc -> {
            }, 40));
            all.add(new Shots.Shot("vehicles_open_" + v.id + "_start", p -> AirshipTests.lift(p.serverLevel(), v.base), mc -> {
            }, 30));
            all.add(new Shots.Shot("vehicles_open_" + v.id + "_way", p -> pilot[0] = AirshipTests.find(p.serverLevel(), v.base), mc -> {
            }, 90));
            for (int i = 0; i < (v.id.equals("airship") ? 6 : 2); i++) {
                all.add(new Shots.Shot("vehicles_open_" + v.id + "_later" + i, p -> {
                    CreateCircuit.LOGGER.info("SHOT CHECK {} is {} from its place, player {} away from it, board {}", v.id,
                            pilot[0] == null ? "nowhere" : pilot[0].place().subtract(v.goal.getCenter()), pilot[0] == null ? "" : p.position().distanceTo(pilot[0].place()),
                            pilot[0] == null ? "" : pilot[0].runner(0).status());
                }, mc -> {
                }, 100));
            }
            all.add(new Shots.Shot("vehicles_open_" + v.id + "_new", p -> {
                DemoWorld.command(p.serverLevel(), "function copperlogic:new_" + v.id);
                CreateCircuit.LOGGER.info("SHOT CHECK {} again: {}, glue {}", v.id, p.serverLevel().getBlockState(v.base.offset(v.id.equals("airship") ? 2 : v.id.equals("plane") ? 1 : 0, 1, 0)),
                        p.serverLevel().getEntitiesOfClass(SuperGlueEntity.class, new AABB(v.base).inflate(12)).size());
                DemoWorld.command(p.serverLevel(), "function copperlogic:go_" + v.id);
            }, mc -> {
            }, 40));
            all.add(new Shots.Shot("vehicles_open_" + v.id + "_gone", p -> CreateCircuit.LOGGER.info("SHOT CHECK old {} is {}", v.id,
                    AirshipTests.find(p.serverLevel(), v.goal) == null ? "gone" : "still there"), mc -> {
            }, 20));
        }
    }
}

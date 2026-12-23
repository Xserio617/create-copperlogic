package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

/** The reset button of the sample world: saves the finished place into a data pack and checks that it comes back. */
final class WorldReset {

    private static final String[] TOOLS = {"create_circuit:guide_book", "create:wrench", "create_circuit:cable_scissors", "create:goggles"};
    private static List<BlockState> before;

    private WorldReset() {
    }

    static void pack(ServerLevel level) throws IOException {
        Path root = level.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("copperlogic");
        Path structures = root.resolve("data/copperlogic/structure"), functions = root.resolve("data/copperlogic/function");
        Files.createDirectories(structures);
        Files.createDirectories(functions);
        List<BoundingBox> areas = DemoWorld.areas();
        StringBuilder loaded = new StringBuilder(), clear = new StringBuilder(), place = new StringBuilder();
        StringBuilder kill = new StringBuilder(), sweep = new StringBuilder(), hold = new StringBuilder(), release = new StringBuilder();
        for (int i = 0; i < areas.size(); i++) {
            BoundingBox box = areas.get(i);
            int x0 = box.minX(), x1 = box.maxX(), z0 = box.minZ(), z1 = box.maxZ();
            StructureTemplate template = new StructureTemplate();
            template.fillFromWorld(level, new BlockPos(x0, box.minY(), z0), box.getLength().offset(1, 1, 1), true, null);
            NbtIo.writeCompressed(template.save(new CompoundTag()), structures.resolve("part_" + i + ".nbt"));
            for (int x : new int[]{x0, x1}) {
                for (int z : new int[]{z0, (z0 + z1) / 2, z1}) {
                    loaded.append("execute unless loaded ").append(x + " 0 " + z).append(" run return run schedule function copperlogic:build 10t\n");
                }
            }
            String inside = String.format("x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d", x0, box.minY(), z0, x1 - x0, box.maxY() - box.minY(), z1 - z0);
            kill.append("kill @e[type=!minecraft:player,").append(inside).append("]\n");
            sweep.append("kill @e[type=minecraft:item,").append(inside).append("]\n");
            clear.append(String.format("fill %d %d %d %d %d %d minecraft:air\n", x0, box.minY(), z0, x1, box.maxY(), z1));
            place.append(String.format("place template copperlogic:part_%d %d %d %d\n", i, x0, box.minY(), z0));
            String land = x0 + " " + z0 + " " + x1 + " " + z1;
            hold.append("forceload add ").append(land).append('\n');
            release.append("forceload remove ").append(land).append('\n');
        }
        StringBuilder give = new StringBuilder();
        for (String item : TOOLS) {
            give.append("execute as @a unless items entity @s container.* ").append(item).append(" unless items entity @s armor.head ").append(item)
                    .append(" unless items entity @s weapon.offhand ").append(item).append(" run give @s ").append(item).append('\n');
        }
        Files.writeString(root.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":48,\"description\":\"Create: Copperlogic - reset\"}}");
        // the far end of the walls may not be loaded; "build" waits for it
        Files.writeString(functions.resolve("reset.mcfunction"), "tellraw @a {\"text\":\"Resetting the workshop...\",\"color\":\"gold\"}\n"
                + hold + "schedule function copperlogic:build 40t\n");
        Files.writeString(functions.resolve("build.mcfunction"), "" + loaded + kill + clear + place + sweep + "schedule function copperlogic:finish 10t\n");
        Files.writeString(functions.resolve("finish.mcfunction"), "" + sweep + give + release
                + "tellraw @a {\"text\":\"Everything is back to how it was.\",\"color\":\"green\"}\n");
        DemoWorld.command(level, "reload");
    }

    /** Keeps the first state it sees as the one everything has to come back to. */
    static void remember(ServerLevel level) {
        if (before == null) {
            before = states(level);
            compare(level, "before");
        }
    }

    private static List<BlockState> states(ServerLevel level) {
        List<BlockState> all = new ArrayList<>();
        for (BoundingBox b : DemoWorld.areas()) {
            positions(b).forEach(p -> all.add(level.getBlockState(p)));
        }
        return all;
    }

    private static Iterable<BlockPos> positions(BoundingBox b) {
        return BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
    }

    private static long entities(ServerLevel level, Predicate<Entity> which) {
        return StreamSupport.stream(level.getAllEntities().spliterator(), false).filter(which).count();
    }

    /** Compares with the remembered state: blocks, texts, chests and wires. */
    static void compare(ServerLevel level, String when) {
        List<BlockState> now = states(level);
        int other = 0, changed = 0;
        StringBuilder which = new StringBuilder();
        for (int i = 0; i < now.size(); i++) {
            BlockState is = now.get(i), was = before.get(i);
            boolean ground = List.of(Blocks.DIRT, Blocks.GRASS_BLOCK).containsAll(List.of(is.getBlock(), was.getBlock()));
            if (is != was && !ground) { // grass comes and goes by itself
                changed++;
                if (is.getBlock() != was.getBlock()) {
                    other++;
                }
                if (which.length() < 300) {
                    which.append(was).append(" -> ").append(is).append("; ");
                }
            }
        }
        int items = 0;
        for (BoundingBox b : DemoWorld.areas()) {
            for (BlockPos p : positions(b)) {
                if (level.getBlockEntity(p) instanceof Container c) {
                    for (int k = 0; k < c.getContainerSize(); k++) {
                        items += c.getItem(k).getCount();
                    }
                }
            }
        }
        CreateCircuit.LOGGER.info("DEMO {}: {} blocks differ ({} other blocks), {} texts, {} wire ends, {} items in chests, {} on the ground {}", when,
                changed, other, entities(level, e -> e.getType() == EntityType.TEXT_DISPLAY), DemoWorld.wireEnds(level), items,
                entities(level, e -> e.getType() == EntityType.ITEM), which);
    }
}

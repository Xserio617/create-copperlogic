package com.cem.create_circuit.gametest;

import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.DoorBlock;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CapacitorBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.DiodeBlock;
import com.cem.create_circuit.world.DynamoBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ElectricMotorBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RheostatBlock;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static com.cem.create_circuit.gametest.WorldTests.ROOM;
import static com.cem.create_circuit.gametest.WorldTests.board;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;
import static com.cem.create_circuit.gametest.WorldTests.link;
import static com.cem.create_circuit.gametest.WorldTests.part;
import static com.cem.create_circuit.gametest.WorldTests.signalFrom;

/** What deliberately broken code got past the other tests. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GapTests {

    private GapTests() {
    }

    private static <E extends BlockEntity> E put(GameTestHelper t, int x, int y, int z, BlockState state) {
        t.setBlock(new BlockPos(x, y, z), state);
        return t.getBlockEntity(new BlockPos(x, y, z));
    }

    private static <E extends BlockEntity> E put(GameTestHelper t, int x, int y, int z, Block block) {
        return put(t, x, y, z, block.defaultBlockState());
    }

    private static double volts(BlockEntity e) {
        return ((Electric) e).ports().volts();
    }

    private static boolean lit(BlockEntity bulb) {
        return bulb.getLevel().getBlockState(bulb.getBlockPos()).getValue(ElectricBulbBlock.LIT);
    }

    /** Both ends of one part between the ends of another. */
    private static void across(BlockEntity a, BlockEntity b) {
        PowerGrids.connect(a, 0, b, 0, WireKind.COPPER);
        PowerGrids.connect(a, 1, b, 1, WireKind.COPPER);
    }

    /** Takes a block away and puts it back from its save, as a chunk does. */
    @SuppressWarnings("unchecked")
    private static <E extends BlockEntity> E again(GameTestHelper t, E be) {
        ServerLevel level = t.getLevel();
        BlockPos pos = be.getBlockPos();
        BlockState state = level.getBlockState(pos);
        CompoundTag tag = be.saveWithFullMetadata(level.registryAccess());
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, state);
        E now = (E) level.getBlockEntity(pos);
        now.loadWithComponents(tag, level.registryAccess());
        return now;
    }

    private static int lying(GameTestHelper t, Item item) {
        return t.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static Item item(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, name);
        return BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new IllegalStateException("No item " + id));
    }

    private static Block block(String name) {
        return Block.byItem(item(name));
    }

    // creative battery

    /** Eight resistors take more than a Workshop Battery holds; the voltage must stay, also after loading. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void creativeBatteryOutlastsAWorkshopBattery(GameTestHelper t) {
        BatteryBankBlock.Entity battery = put(t, 4, 2, 4, Reg.CREATIVE_BATTERY.get());
        List<ResistorBlock.Entity> loads = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            ResistorBlock.Entity load = put(t, i, 2, i % 2 == 0 ? 2 : 6, Reg.RESISTOR.get());
            load.setCode(new ColorCode(1, 0, 0)); // 10 ohms: 48 V make 230 W
            across(battery, load);
            loads.add(load);
        }
        double[] used = new double[1];
        for (int i = 10; i < 250; i++) {
            t.runAtTickTime(i, () -> loads.forEach(l -> used[0] += l.ports().watts()));
        }
        t.runAtTickTime(250, () -> {
            check(t, used[0] > 250_000, "The test must take more than 250000 FE, took " + used[0]);
            check(t, Math.abs(volts(battery) - 48) < 0.5, "Still 48 V, has " + volts(battery));
            loads.forEach(l -> check(t, l.ports().watts() > 200, "A load gets only " + l.ports().watts() + " W"));
            BatteryBankBlock.Entity now = again(t, battery);
            across(now, loads.getFirst());
        });
        t.runAtTickTime(270, () -> {
            BatteryBankBlock.Entity now = t.getBlockEntity(new BlockPos(4, 2, 4));
            check(t, Math.abs(volts(now) - 48) < 0.5 && loads.getFirst().ports().watts() > 200, "After loading " + volts(now) + " V");
            t.succeed();
        });
    }

    /** Two batteries in series push current into it: it swallows that and stays at 48 V. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void creativeBatteryTakesChargeFromWires(GameTestHelper t) {
        BatteryBankBlock.Entity creative = put(t, 6, 2, 2, Reg.CREATIVE_BATTERY.get()),
                a = put(t, 1, 2, 1, Reg.BATTERY_BANK.get()), b = put(t, 1, 2, 4, Reg.BATTERY_BANK.get());
        a.setEnergy(200_000);
        b.setEnergy(200_000);
        ResistorBlock.Entity between = put(t, 4, 2, 1, Reg.RESISTOR.get());
        between.setCode(new ColorCode(1, 0, 0));
        PowerGrids.connect(a, 1, b, 0, WireKind.COPPER);
        PowerGrids.connect(a, 0, creative, 0, WireKind.COPPER);
        PowerGrids.connect(b, 1, between, 0, WireKind.COPPER);
        PowerGrids.connect(between, 1, creative, 1, WireKind.COPPER);
        t.runAtTickTime(50, () -> {
            // about 100 V against 48 V over 10 ohms
            check(t, between.ports().amps() > 4.5 && between.ports().amps() < 6, between.ports().amps() + " A flow into it");
            check(t, Math.abs(Math.abs(volts(creative)) - 48) < 0.5, "It holds 48 V, has " + volts(creative));
            check(t, a.energy().getEnergyStored() < 195_000, "The others must pay, left " + a.energy().getEnergyStored());
            eq(t, 100, creative.batteryPercent(), "percent");
            t.succeed();
        });
    }

    /** Endless does not mean that a wire stands it, and a neighbour gets no more than it has room for. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void creativeBatteryRespectsWiresAndNeighbours(GameTestHelper t) {
        BatteryBankBlock.Entity battery = put(t, 4, 2, 4, Reg.CREATIVE_BATTERY.get());
        CircuitHostEntity rack = put(t, 5, 2, 4, Reg.RACK.get());
        BlockEntity end = put(t, 1, 2, 4, Reg.CONNECTOR.get());
        PowerGrids.connect(battery, 0, end, 0, WireKind.COPPER);
        PowerGrids.connect(battery, 1, end, 0, WireKind.COPPER);
        t.runAtTickTime(60, () -> {
            check(t, battery.ports().links().size() < 2, "A short circuit must melt a wire");
            check(t, t.getBlockState(new BlockPos(4, 2, 4)).is(Reg.CREATIVE_BATTERY.get()), "The battery must survive it");
            eq(t, 200_000, rack.energy().getEnergyStored(), "FE in the full rack");
            battery.setRemoteControl(false);
            rack.draw(5_000);
        });
        t.runAtTickTime(70, () -> {
            eq(t, 195_000, rack.energy().getEnergyStored(), "FE while the battery is switched off");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void creativeBatteryCanBeMinedInSurvival(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        BatteryBankBlock.Entity battery = put(t, 4, 2, 4, Reg.CREATIVE_BATTERY.get());
        BlockState state = battery.getBlockState();
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        check(t, state.getDestroyProgress(player, t.getLevel(), t.absolutePos(pos)) > 0, "It cannot be broken");
        drops(t, state, new ItemStack(Items.IRON_PICKAXE), item("creative_battery"), 1);
        t.succeed();
    }

    // blocks to build with

    /** Every full building block can be put into a Copycat Panel and a Copycat Step by hand, and comes out again. */
    @GameTest(template = ROOM)
    public static void buildingBlocksDressCopycats(GameTestHelper t) {
        BlockPos pos = t.absolutePos(new BlockPos(4, 2, 4));
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        int seen = 0;
        for (var built : Reg.BUILDING) {
            if (built.get() instanceof StairBlock || built.get() instanceof SlabBlock) {
                continue; // Create takes full blocks only, also from the game itself
            }
            seen++;
            for (Block copycat : List.of(AllBlocks.COPYCAT_PANEL.get(), AllBlocks.COPYCAT_STEP.get())) {
                t.getLevel().setBlockAndUpdate(pos, copycat.defaultBlockState());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(built.get()));
                BlockHitResult hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
                t.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), t.getLevel(), player, InteractionHand.MAIN_HAND, hit);
                CopycatBlockEntity be = (CopycatBlockEntity) t.getLevel().getBlockEntity(pos);
                check(t, be.getMaterial().is(built.get()), copycat + " does not take " + built.get());
                check(t, be.getConsumedItem().is(built.get().asItem()) && player.getMainHandItem().isEmpty(), copycat + " does not keep the item of " + built.get());
            }
        }
        check(t, seen > 50, "Only " + seen + " blocks");
        t.succeed();
    }

    private static void drops(GameTestHelper t, BlockState state, ItemStack tool, Item item, int count) {
        BlockPos pos = t.absolutePos(new BlockPos(4, 2, 4));
        List<ItemStack> all = Block.getDrops(state, t.getLevel(), pos, t.getLevel().getBlockEntity(pos), null, tool);
        check(t, all.stream().allMatch(s -> s.is(item)) && all.stream().mapToInt(ItemStack::getCount).sum() == count,
                state + " should drop " + count + " " + item + ", drops " + all);
    }

    @GameTest(template = ROOM)
    public static void buildingBlocksDropThemselves(GameTestHelper t) {
        ItemStack axe = new ItemStack(Items.WOODEN_AXE), pickaxe = new ItemStack(Items.WOODEN_PICKAXE);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        List<String> wood = new ArrayList<>(List.of("workshop_planks", "workshop_stairs", "workshop_slab", "workshop_parquet", "workshop_panel", "workshop_beam"));
        Reg.TIMBER.forEach(b -> wood.add(b.getId().getPath()));
        eq(t, 66, wood.size(), "six blocks of eleven trees");
        for (String name : wood) {
            BlockState state = block(name).defaultBlockState();
            drops(t, state, ItemStack.EMPTY, item(name), 1);
            check(t, state.is(BlockTags.MINEABLE_WITH_AXE) && axe.getDestroySpeed(state) > 1, "An axe is no help with " + name);
        }
        for (String name : wood) {
            BlockState state = block(name).defaultBlockState();
            if (name.endsWith("_slab")) {
                drops(t, state.setValue(SlabBlock.TYPE, SlabType.DOUBLE), axe, item(name), 2);
                check(t, state.is(BlockTags.SLABS), "Tag of " + name);
            }
            check(t, name.endsWith("_stairs") == state.is(BlockTags.STAIRS), "Tag of " + name);
        }
        for (String name : List.of("machine_plating", "dark_plating", "hazard_plating",
                "steel_plating", "corrugated_plating", "banded_plating", "vent_panel", "workshop_plaster",
                "copper_plating", "brass_plating", "tread_plating", "concrete_panel", "workshop_bricks", "pipe_panel", "cable_panel", "indicator_panel", "timbered_plaster", "workshop_tiles")) {
            BlockState state = block(name).defaultBlockState();
            drops(t, state, pickaxe, item(name), 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
            check(t, player.hasCorrectToolForDrops(state) && pickaxe.getDestroySpeed(state) > 1, "A pickaxe must do for " + name);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            check(t, !player.hasCorrectToolForDrops(state), "A bare hand must not get " + name);
        }
        for (int i = 0; i < Reg.SHAPED.size(); i++) {
            String name = Reg.SHAPED.get(i).getId().getPath();
            BlockState stairs = Reg.STAIRS.get(i).get().defaultBlockState(), slab = Reg.SLABS.get(i).get().defaultBlockState();
            check(t, stairs.is(BlockTags.STAIRS) && slab.is(BlockTags.SLABS), "Tags of the shapes of " + name);
            check(t, stairs.is(BlockTags.MINEABLE_WITH_PICKAXE) && slab.is(BlockTags.MINEABLE_WITH_PICKAXE), "A pickaxe is no help with the shapes of " + name);
            drops(t, stairs, pickaxe, item(name + "_stairs"), 1);
            drops(t, slab, pickaxe, item(name + "_slab"), 1);
            drops(t, slab.setValue(SlabBlock.TYPE, SlabType.DOUBLE), pickaxe, item(name + "_slab"), 2);
        }
        t.succeed();
    }

    private static void click(GameTestHelper t, Player player, Item item, BlockPos on, Direction side, float yaw) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = t.absolutePos(on);
        Vec3 at = pos.getCenter().add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5));
        stack.useOn(new UseOnContext(t.getLevel(), player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(at, side, pos, false)));
    }

    /** Placed by hand they must do exactly what the ones of oak do. */
    @GameTest(template = ROOM)
    public static void buildingBlocksPlaceLikeVanilla(GameTestHelper t) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        BlockPos floor = new BlockPos(4, 2, 4), at = floor.above(), next = at.north();
        List<List<Map<?, ?>>> seen = new ArrayList<>();
        for (Item stairs : List.of(Items.OAK_STAIRS, item("workshop_stairs"))) {
            t.setBlock(floor, Blocks.STONE);
            t.setBlock(floor.north(), Blocks.STONE);
            click(t, player, stairs, floor, Direction.UP, 0);
            click(t, player, stairs, floor.north(), Direction.UP, 90);
            t.assertBlockPresent(Block.byItem(stairs), at);
            eq(t, StairsShape.INNER_RIGHT, t.getBlockState(at).getValue(StairBlock.SHAPE), "corner of " + stairs);
            seen.add(List.of(t.getBlockState(at).getValues(), t.getBlockState(next).getValues()));
            t.setBlock(at, Blocks.AIR);
            t.setBlock(next, Blocks.AIR);
        }
        eq(t, seen.get(0), seen.get(1), "stairs");

        Item slab = item("workshop_slab");
        click(t, player, slab, floor, Direction.UP, 0);
        eq(t, SlabType.BOTTOM, t.getBlockState(at).getValue(SlabBlock.TYPE), "first slab");
        click(t, player, slab, at, Direction.UP, 0);
        eq(t, SlabType.DOUBLE, t.getBlockState(at).getValue(SlabBlock.TYPE), "second slab");
        click(t, player, slab, at, Direction.UP, 0);
        eq(t, SlabType.BOTTOM, t.getBlockState(at.above()).getValue(SlabBlock.TYPE), "third slab");
        t.setBlock(at.above(), Blocks.AIR);
        t.setBlock(at, Blocks.STONE);
        for (Direction side : List.of(Direction.UP, Direction.NORTH, Direction.EAST)) {
            click(t, player, item("workshop_beam"), at, side, 0);
            eq(t, side.getAxis(), t.getBlockState(at.relative(side)).getValue(RotatedPillarBlock.AXIS), "beam on the side " + side);
            t.setBlock(at.relative(side), Blocks.AIR);
        }
        t.succeed();
    }

    /** Create moves them: that needs its block entity, and its behaviour on trains and elevators. */
    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void doorsOpenLikeThoseOfCreate(GameTestHelper t) {
        int x = 1;
        for (var door : Reg.DOORS) {
            BlockPos low = new BlockPos(x, 2, 2);
            x += 3;
            t.setBlock(low.below(), Blocks.STONE);
            BlockState state = door.get().defaultBlockState();
            t.setBlock(low, state);
            t.setBlock(low.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            check(t, t.getBlockEntity(low) instanceof SlidingDoorBlockEntity, "No block entity in " + door.getId());
            check(t, MovementBehaviour.REGISTRY.get(door.get()) != null, "Stands still on a contraption: " + door.getId());
            check(t, state.is(BlockTags.DOORS), "Tag of " + door.getId());
            drops(t, state, new ItemStack(Items.IRON_PICKAXE), door.get().asItem(), 1);
            t.setBlock(low.west(), Blocks.REDSTONE_BLOCK);
        }
        check(t, Reg.STEEL_FOLDING_DOOR.get().isFoldingDoor() && !Reg.WORKSHOP_SLIDING_DOOR.get().isFoldingDoor(), "The doors have changed places");
        t.runAfterDelay(20, () -> {
            for (int at : new int[]{1, 4}) {
                check(t, t.getBlockState(new BlockPos(at, 2, 2)).getValue(DoorBlock.OPEN), "Redstone does not open door " + at);
                check(t, t.getBlockState(new BlockPos(at, 3, 2)).getValue(DoorBlock.OPEN), "Only half of door " + at + " opens");
            }
            t.succeed();
        });
    }

    /** Everything to build with can be made, and nobody may make a creative battery. */
    @GameTest(template = ROOM)
    public static void buildingBlocksHaveRecipes(GameTestHelper t) {
        Set<Item> made = new HashSet<>();
        t.getLevel().getRecipeManager().getRecipes().forEach(r -> made.add(r.value().getResultItem(t.getLevel().registryAccess()).getItem()));
        check(t, !made.contains(item("creative_battery")), "Somebody can make a creative battery");
        check(t, !made.contains(item("creative_engineers_table")), "Somebody can make a creative table");
        Reg.BUILDING.forEach(b -> check(t, made.contains(b.asItem()), "No recipe for " + b.getId()));
        Reg.DOORS.forEach(b -> check(t, made.contains(b.asItem()), "No recipe for " + b.getId()));
        t.succeed();
    }

    /** What lies in the grid for one of them must not make something else. A Mechanical Crafter asks the recipes of the table first. */
    @GameTest(template = ROOM)
    public static void buildingRecipesDoNotClash(GameTestHelper t) {
        RecipeManager recipes = t.getLevel().getRecipeManager();
        int seen = 0;
        for (var holder : recipes.getRecipes()) {
            if (!holder.id().getNamespace().equals(CreateCircuit.MOD_ID) || !holder.id().getPath().startsWith("building/")
                    || !(holder.value() instanceof CraftingRecipe recipe)) {
                continue;
            }
            List<ItemStack> grid = new ArrayList<>(recipe.getIngredients().stream().map(i -> i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0]).toList());
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            while (grid.size() % width != 0) {
                grid.add(ItemStack.EMPTY);
            }
            CraftingInput input = CraftingInput.of(width, grid.size() / width, grid);
            check(t, recipe.getType() != RecipeType.CRAFTING || recipe.matches(input, t.getLevel()), holder.id() + " does not take its own things");
            for (var other : recipes.getRecipesFor(RecipeType.CRAFTING, input, t.getLevel())) {
                check(t, other.id().equals(holder.id()), holder.id() + " also makes " + other.id());
            }
            seen++;
        }
        eq(t, 44, seen, "recipes in a grid");
        t.succeed();
    }

    /** Planks of a tree become workshop planks on a saw; with a filter those become slabs. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void sawMakesWorkshopWood(GameTestHelper t) {
        BlockState up = Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP);
        Item[] in = {Items.CHERRY_PLANKS, item("workshop_planks")}, out = {item("cherry_workshop_planks"), item("workshop_slab")};
        for (int i = 0; i < 2; i++) {
            BlockPos pos = new BlockPos(1 + 4 * i, 2, 1 + 4 * i);
            MachineTests.machine(t, pos.getX(), 2, pos.getZ(), up, 128);
            int n = i;
            t.runAtTickTime(30, () -> {
                BlockEntityBehaviour.get(t.getLevel(), t.absolutePos(pos), FilteringBehaviour.TYPE).setFilter(new ItemStack(out[n]));
                IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(pos), Direction.UP);
                check(t, ItemHandlerHelper.insertItem(items, new ItemStack(in[n], 3), false).isEmpty(), "No room for " + in[n]);
            });
        }
        t.succeedWhen(() -> {
            eq(t, 3, lying(t, out[0]), "cherry workshop planks");
            eq(t, 6, lying(t, out[1]), "slabs");
        });
    }

    /** The recipes do not only load, they make the right thing in the right number. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void saltAndBasicPartsAreMade(GameTestHelper t) {
        var smelting = t.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(Items.DRIED_KELP)), t.getLevel());
        check(t, smelting.isPresent(), "Dried Kelp does not smelt");
        ItemStack salt = smelting.get().value().getResultItem(t.getLevel().registryAccess());
        check(t, salt.is(item("salt_crystal")) && salt.getCount() == 1, "Dried Kelp gives " + salt);
        BlockPos basin = new BlockPos(1, 2, 1);
        t.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(basin), null);
        for (ItemStack s : List.of(AllItems.COPPER_SHEET.asStack(), new ItemStack(Items.REDSTONE, 2), new ItemStack(Items.IRON_NUGGET))) {
            check(t, ItemHandlerHelper.insertItem(items, s, false).isEmpty(), "No room for " + s);
        }
        MachineTests.machine(t, 1, 4, 1, Reg.ELECTRIC_MIXER.get().defaultBlockState(), 256);
        t.succeedWhen(() -> {
            IItemHandler now = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(basin), null);
            int parts = 0, other = 0;
            for (int i = 0; i < now.getSlots(); i++) {
                ItemStack s = now.getStackInSlot(i);
                parts += s.is(item("parts_basic")) ? s.getCount() : 0;
                other += s.is(item("parts_basic")) ? 0 : s.getCount();
            }
            check(t, parts == 4 && other == 0, "Four kits and nothing left, got " + parts + " and " + other);
        });
    }

    // FE between neighbours

    /** What a battery hands to the block beside it is gone from the battery. */
    @GameTest(template = ROOM)
    public static void batteryPaysForItsNeighbour(GameTestHelper t) {
        BatteryBankBlock.Entity battery = put(t, 3, 2, 3, Reg.BATTERY_BANK.get());
        battery.setEnergy(60_000);
        CircuitHostEntity rack = put(t, 4, 2, 3, Reg.RACK.get());
        t.runAtTickTime(10, () -> {
            int there = rack.energy().getEnergyStored();
            check(t, there > 10_000, "The rack should be fed, has " + there);
            eq(t, 60_000, there + battery.energy().getEnergyStored(), "FE in both");
            battery.setRemoteControl(false);
        });
        int[] before = new int[1];
        t.runAtTickTime(12, () -> before[0] = rack.energy().getEnergyStored());
        t.runAtTickTime(20, () -> {
            eq(t, before[0], rack.energy().getEnergyStored(), "FE in the rack while the battery is off");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void switchedOffBatteryGivesNothing(GameTestHelper t) {
        BatteryBankBlock.Entity battery = put(t, 1, 2, 1, Reg.BATTERY_BANK.get());
        battery.setEnergy(125_000);
        BlockEntity bulb = put(t, 5, 2, 1, Reg.ELECTRIC_BULB.get());
        across(battery, bulb);
        BlockState state = battery.getBlockState();
        t.runAtTickTime(6, () -> {
            check(t, lit(bulb), "It should light first");
            eq(t, 7, state.getAnalogOutputSignal(t.getLevel(), battery.getBlockPos()), "comparator at a half");
            battery.setRemoteControl(false);
        });
        t.runAtTickTime(12, () -> {
            check(t, !lit(bulb), "Switched off, still " + volts(bulb) + " V");
            BatteryBankBlock.Entity now = again(t, battery);
            eq(t, 0, now.voltage(), "volts after loading, still switched off");
            now.setRemoteControl(true);
            check(t, now.voltage() > 40, "Switched on again: " + now.voltage());
            now.setEnergy(250_000);
            eq(t, 15, state.getAnalogOutputSignal(t.getLevel(), now.getBlockPos()), "comparator when full");
            now.setEnergy(0);
            eq(t, 0, state.getAnalogOutputSignal(t.getLevel(), now.getBlockPos()), "comparator when empty");
            t.succeed();
        });
    }

    /** A capacitor that is made larger keeps its energy, so its voltage has to fall. */
    @GameTest(template = ROOM)
    public static void largerCapacitorMakesNoEnergy(GameTestHelper t) {
        BlockEntity battery = put(t, 1, 2, 1, Reg.CREATIVE_BATTERY.get());
        CapacitorBlock.Entity capacitor = put(t, 4, 2, 1, Reg.CAPACITOR.get());
        across(battery, capacitor);
        t.runAtTickTime(30, () -> {
            t.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
            check(t, Math.abs(capacitor.charge() - 48) < 0.5, "Charged to " + capacitor.charge());
            capacitor.setDial(6, 0); // from 10 to 100 mF: 11.5 J are 15.2 V
            check(t, Math.abs(capacitor.charge() - 15.18) < 0.2, "10 times the size has " + capacitor.charge() + " V");
            t.succeed();
        });
    }

    /** 0.01 ohms for each block there and back: 4.8 A lose about 0.6 V on six blocks. */
    @GameTest(template = ROOM)
    public static void longWiresLoseVoltage(GameTestHelper t) {
        BlockEntity battery = put(t, 0, 2, 1, Reg.CREATIVE_BATTERY.get());
        ResistorBlock.Entity load = put(t, 7, 2, 1, Reg.RESISTOR.get());
        load.setCode(new ColorCode(1, 0, 0));
        across(battery, load);
        t.runAtTickTime(10, () -> {
            double lost = Math.abs(volts(battery)) - Math.abs(volts(load));
            check(t, lost > 0.45 && lost < 0.8, "The wires take " + lost + " V");
            t.succeed();
        });
    }

    /** INTEGRATION.md: 36 SU for each RPM, more than any motor gives back. */
    @GameTest(template = ROOM)
    public static void dynamoIsHeavy(GameTestHelper t) {
        eq(t, 36.0, BlockStressValues.getImpact(Reg.DYNAMO.get()), "SU of the Dynamo for each RPM");
        t.succeed();
    }

    // redstone, bus and Create

    /** Analog values arrive as they are, over the air as well. */
    @GameTest(template = ROOM)
    public static void analogSignalsKeepTheirStrength(GameTestHelper t) {
        BlockPos first = new BlockPos(2, 2, 2), second = new BlockPos(3, 2, 2), far = new BlockPos(6, 2, 6);
        Draft d = WorldTests.draft("seven");
        Part merge = d.add("merge4", 10, 3), out = d.add("rs_aout", 20, 5).param(2);
        for (int i = 0; i < 3; i++) {
            d.wire(d.add("const1", 3, 3 + 4 * i).param(1), "Y", merge, "" + i);
        }
        board(t, first, Direction.NORTH, d.wire(merge, "D", out, "A").design);
        // the second board reads the first on its right and hands it on by radio
        String key = "minecraft:apple|minecraft:stick";
        board(t, second, Direction.NORTH, link(part("rs_ain", 3), "Y", part("link_aout").text(key), "A"));
        board(t, far, Direction.NORTH, link(part("link_in").text(key), "S", part("rs_aout", 4), "A"));
        t.runAtTickTime(12, () -> {
            eq(t, 7, signalFrom(t, first, Direction.EAST), "strength of 1 + 2 + 4");
            eq(t, 7, signalFrom(t, far, Direction.UP), "the same after a wire and a radio link");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void modulesTurnMachinesBothWays(GameTestHelper t) {
        board(t, new BlockPos(4, 2, 4), Direction.NORTH, link(part("const8", 64), "Y", part("bus_out", 5), "A"));
        ModuleBlock.Entity[] modules = new ModuleBlock.Entity[2];
        Direction[] sides = {Direction.EAST, Direction.WEST};
        for (int i = 0; i < 2; i++) {
            BlockPos at = new BlockPos(4, 2, 4).relative(sides[i]);
            t.setBlock(at.relative(sides[i]), AllBlocks.ROTATION_SPEED_CONTROLLER.get());
            t.setBlock(at, Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, sides[i]));
            modules[i] = t.getBlockEntity(at);
            modules[i].configure(i == 0 ? ModuleBlock.SPEED_OUT : ModuleBlock.SPEED_REVERSE_OUT, 5);
        }
        t.runAtTickTime(8, () -> {
            for (int i = 0; i < 2; i++) {
                SpeedControllerBlockEntity controller = t.getBlockEntity(new BlockPos(4, 2, 4).relative(sides[i], 2));
                eq(t, i == 0 ? 64 : -64, controller.targetSpeed.getValue(), "speed " + sides[i]);
                ModuleBlock.Entity now = again(t, modules[i]);
                eq(t, i == 0 ? 12 : 13, now.mode(), "mode after loading");
                eq(t, 5, now.channel(), "channel after loading");
            }
            t.succeed();
        });
    }

    /** A structure that is turned takes the front of its blocks along. */
    @GameTest(template = ROOM)
    public static void blocksTurnWithTheirStructure(GameTestHelper t) {
        for (Block block : List.of(Reg.MODULE.get(), Reg.RACK.get(), Reg.BOARD.get(), Reg.SCREEN.get(), Reg.DYNAMO.get())) {
            BlockState state = block.defaultBlockState();
            for (var p : state.getProperties()) {
                if (p.getName().equals("facing") && state.getValue(p) == Direction.NORTH) {
                    eq(t, Direction.EAST, state.rotate(t.getLevel(), BlockPos.ZERO, Rotation.CLOCKWISE_90).getValue(p), block + " turned");
                }
            }
        }
        BatteryBankBlock.Entity battery = put(t, 4, 2, 4, Reg.BATTERY_BANK.get());
        BlockState state = battery.getBlockState();
        for (int i = 0; i < 4; i++) {
            Vec3 before = battery.terminal(state, 0);
            state = state.rotate(t.getLevel(), BlockPos.ZERO, Rotation.CLOCKWISE_90);
            Vec3 now = battery.terminal(state, 0);
            check(t, now.distanceTo(new Vec3(1 - before.z, before.y, before.x)) < 1e-6, "Post of the battery goes from " + before + " to " + now);
        }
        t.succeed();
    }

    // power loss and storage

    /** A board with a processor costs 106: 4 FE each tick. Without them its outputs and its memory go. */
    @GameTest(template = ROOM)
    public static void powerLossClearsOutputsAndMemory(GameTestHelper t) {
        BlockPos pos = new BlockPos(4, 2, 4);
        CircuitHostEntity be = board(t, pos, Direction.NORTH, thirsty().design);
        be.energy().receiveEnergy(4 * 30, false);
        int[] before = new int[1];
        t.runAtTickTime(5, () -> {
            be.runner(0).use(1, 77);
            before[0] = be.energy().getEnergyStored();
        });
        t.runAtTickTime(15, () -> {
            eq(t, 40, before[0] - be.energy().getEnergyStored(), "FE in ten ticks");
            eq(t, 15, signalFrom(t, pos, Direction.EAST), "signal with power");
            eq(t, 77, be.runner(0).sim().cell(2).in(0), "dial with power");
        });
        t.runAtTickTime(40, () -> {
            eq(t, BoardRunner.Status.NO_POWER, be.runner(0).status(), "status");
            eq(t, 0, signalFrom(t, pos, Direction.EAST), "signal without power");
            be.energy().receiveEnergy(4_000, false);
        });
        t.runAtTickTime(50, () -> {
            eq(t, 15, signalFrom(t, pos, Direction.EAST), "signal when power is back");
            eq(t, 0, be.runner(0).sim().cell(2).in(0), "dial after the power loss");
            int stored = be.energy().getEnergyStored();
            check(t, stored > 3_900, "Stored " + stored);
            eq(t, stored, again(t, be).energy().getEnergyStored(), "FE after loading");
            t.succeed();
        });
    }

    /** Processor, dial with a display, and a signal to the left side. */
    static Draft thirsty() {
        Draft d = WorldTests.draft("thirsty");
        d.add("mcu", 3, 3).text("hlt").data(Assembler.assemble("hlt").code());
        Part dial = d.add("dial", 14, 3), hex = d.add("hex", 24, 3);
        Part one = d.add("const1", 14, 10).param(1), out = d.add("rs_out", 24, 10).param(2);
        d.wire(dial, "Y", hex, "A").wire(one, "Y", out, "A");
        return d;
    }

    /** Each of these was lost without a test noticing. */
    @GameTest(template = ROOM)
    public static void settingsSurviveLoading(GameTestHelper t) {
        FuseBoxBlock.Entity fuses = put(t, 2, 2, 1, Reg.FUSE_BOX.get());
        fuses.setLimits(40, 0);
        BatteryBankBlock.Entity battery = put(t, 0, 2, 1, Reg.CREATIVE_BATTERY.get());
        PowerGrids.connect(battery, 0, fuses, 0, WireKind.CORD);
        RheostatBlock.Entity rheostat = put(t, 4, 2, 1, Reg.RHEOSTAT.get());
        rheostat.setDial(0, 2);
        ElectricMotorBlock.Entity motor = put(t, 6, 2, 1, Reg.MOTOR.get());
        PowerGrids.connect(battery, 0, motor, 0, WireKind.CORD);
        BlockPos contactor = new BlockPos(2, 2, 5), signal = contactor.east();
        t.setBlock(contactor, Reg.CONTACTOR.get());
        t.setBlock(signal, Blocks.REDSTONE_BLOCK);
        DynamoBlock.Entity dynamo = put(t, 6, 2, 6, Reg.DYNAMO.get());
        CompoundTag charged = dynamo.saveWithFullMetadata(t.getLevel().registryAccess());
        charged.putInt("Energy", 1234);
        dynamo.loadWithComponents(charged, t.getLevel().registryAccess());
        DiodeBlock.Entity zener = put(t, 4, 2, 4, Reg.ZENER_DIODE.get());
        zener.setDial(0, 0);
        eq(t, 1234, dynamo.energy().getEnergyStored(), "FE of the Dynamo");
        t.runAtTickTime(12, () -> {
            check(t, fuses.overloaded(), "48 V should trip 40 V");
            check(t, again(t, fuses).overloaded(), "A tripped fuse box has to say so after loading");
            eq(t, 10_000L, Math.round(again(t, rheostat).ohms()), "ohms after loading");
            eq(t, 3, again(t, zener).zenerVolts(), "volts of the Zener diode after loading");
            check(t, motor.getGeneratedSpeed() != 0, "The motor should turn");
            motor.setRemoteControl(false);
            ElectricMotorBlock.Entity off = again(t, motor);
            PowerGrids.connect(battery, 0, off, 0, WireKind.CORD);
            check(t, t.getBlockState(contactor).getValue(SwitchBlock.CLOSED), "Redstone closes the contactor");
            again(t, t.getBlockEntity(contactor));
            t.setBlock(signal, Blocks.AIR);
        });
        t.runAtTickTime(30, () -> {
            check(t, !t.getBlockState(contactor).getValue(SwitchBlock.CLOSED), "The contactor must still see that its signal ends");
            ElectricMotorBlock.Entity off = t.getBlockEntity(new BlockPos(6, 2, 1));
            check(t, volts(off) > 45 && off.getGeneratedSpeed() == 0, "A motor that was switched off turns with " + off.getGeneratedSpeed());
            t.succeed();
        });
    }

    /** 48 V light all three bulbs, 96 V only the twisted one, and that one lives on the 240 V of an industrial battery. */
    @GameTest(template = ROOM, timeoutTicks = 150)
    public static void bulbsStandDifferentVoltages(GameTestHelper t) {
        BlockEntity a = put(t, 1, 2, 1, Reg.CREATIVE_BATTERY.get()), b = put(t, 1, 2, 5, Reg.CREATIVE_BATTERY.get());
        ElectricBulbBlock.Entity[] bulbs = {put(t, 5, 2, 1, Reg.ROUND_BULB.get()), put(t, 5, 2, 3, Reg.ELECTRIC_BULB.get()), put(t, 5, 2, 5, Reg.TWISTER_BULB.get())};
        for (var bulb : bulbs) {
            across(a, bulb);
        }
        t.runAtTickTime(50, () -> {
            for (var bulb : bulbs) {
                check(t, lit(bulb) && !bulb.isBurnt(), bulb.getBlockState() + " at " + volts(bulb) + " V");
            }
            eq(t, 11, bulbs[0].getBlockState().getLightEmission(), "light of the round one");
            for (int i = 0; i < 3; i++) {
                t.setBlock(new BlockPos(5, 2, 1 + 2 * i), Blocks.AIR);
            }
            PowerGrids.connect(a, 1, b, 0, WireKind.COPPER);
            Block[] again = {Reg.ROUND_BULB.get(), Reg.ELECTRIC_BULB.get(), Reg.TWISTER_BULB.get()};
            for (int i = 0; i < 3; i++) {
                bulbs[i] = put(t, 5, 2, 1 + 2 * i, again[i]);
                PowerGrids.connect(a, 0, bulbs[i], 0, WireKind.COPPER);
                PowerGrids.connect(b, 1, bulbs[i], 1, WireKind.COPPER);
            }
        });
        t.runAtTickTime(120, () -> {
            check(t, bulbs[0].isBurnt() && bulbs[1].isBurnt(), "96 V should burn the round one and the workshop's");
            check(t, !bulbs[2].isBurnt() && lit(bulbs[2]), "96 V are nothing for the twisted one, has " + volts(bulbs[2]) + " V");
            check(t, Reg.TWISTER_BULB.get().kind.max() > 260 && Reg.ROUND_BULB.get().kind.max() < Reg.ELECTRIC_BULB.get().kind.max(), "Order of the limits");
            t.succeed();
        });
    }

    /** Broken by twice its voltage it stays broken until it gets a new filament. */
    @GameTest(template = ROOM, timeoutTicks = 150)
    public static void burntBulbStaysBurnt(GameTestHelper t) {
        BlockEntity a = put(t, 1, 2, 1, Reg.CREATIVE_BATTERY.get()), b = put(t, 1, 2, 4, Reg.CREATIVE_BATTERY.get());
        ElectricBulbBlock.Entity bulb = put(t, 5, 2, 1, Reg.ELECTRIC_BULB.get());
        PowerGrids.connect(a, 1, b, 0, WireKind.COPPER);
        PowerGrids.connect(a, 0, bulb, 0, WireKind.COPPER);
        PowerGrids.connect(b, 1, bulb, 1, WireKind.COPPER);
        BlockPos pos = new BlockPos(5, 2, 1);
        t.runAtTickTime(60, () -> {
            check(t, bulb.isBurnt(), "96 V should burn it, has " + volts(bulb) + " V");
            across(a, again(t, bulb));
        });
        t.runAtTickTime(70, () -> {
            check(t, !lit(t.getBlockEntity(pos)), "Loading must not repair it");
            Player player = t.makeMockPlayer(GameType.SURVIVAL);
            ItemStack nuggets = AllItems.COPPER_NUGGET.asStack(3);
            player.setItemInHand(InteractionHand.MAIN_HAND, nuggets);
            t.useBlock(pos, player);
            eq(t, 2, nuggets.getCount(), "nuggets left");
        });
        t.runAtTickTime(80, () -> {
            check(t, lit(t.getBlockEntity(pos)), "A nugget should repair it");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void machinesDropWhatTheyHold(GameTestHelper t) {
        BlockPos deployer = new BlockPos(2, 3, 2), saw = new BlockPos(5, 2, 5);
        t.setBlock(deployer, Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        t.setBlock(saw, Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP));
        t.runAtTickTime(5, () -> {
            for (BlockPos p : List.of(deployer, saw)) {
                IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(p), Direction.UP);
                check(t, ItemHandlerHelper.insertItem(items, new ItemStack(p == saw ? Items.OAK_LOG : Items.DIRT, 3), false).isEmpty(), "No room in " + p);
                t.destroyBlock(p);
            }
        });
        t.runAtTickTime(8, () -> {
            eq(t, 3, lying(t, Items.DIRT), "dirt from the Deployer");
            eq(t, 3, lying(t, Items.OAK_LOG), "logs from the saw");
            t.succeed();
        });
    }

    // a chunk that really goes away

    /**
     * Two boards on one cable and a battery with a bulb, four chunks in a row. All of it is unloaded for real, then the
     * half with the battery and the reading board comes back first, the rest later.
     */
    @GameTest(template = ROOM, timeoutTicks = 1200, batch = "chunks")
    public static void circuitsGoOnAfterTheirChunkWasAway(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ChunkPos away = new ChunkPos(t.absolutePos(BlockPos.ZERO).offset(0, 0, 960)), stays = new ChunkPos(away.x + 3, away.z);
        force(level, away, 4, true);
        BlockPos writer = away.getBlockAt(12, 100, 4), reader = stays.getBlockAt(2, 100, 4),
                lamp = away.getBlockAt(12, 100, 10), source = stays.getBlockAt(2, 100, 10);
        for (int x = writer.getX() + 1; x < reader.getX(); x++) {
            level.setBlockAndUpdate(new BlockPos(x, 100, writer.getZ()), Reg.CABLE.get().defaultBlockState());
        }
        far(t, writer, link(part("dial"), "Y", part("bus_out", 5), "A"));
        far(t, reader, link(part("bus_in", 5), "Y", part("hex"), "A"));
        level.setBlockAndUpdate(source, Reg.BATTERY_BANK.get().defaultBlockState());
        level.setBlockAndUpdate(lamp, Reg.ELECTRIC_BULB.get().defaultBlockState());
        BatteryBankBlock.Entity battery = (BatteryBankBlock.Entity) level.getBlockEntity(source);
        BlockEntity bulb = level.getBlockEntity(lamp);
        battery.setEnergy(200_000);
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.HIGH_VOLTAGE);
        BlockEntity board = level.getBlockEntity(writer);
        int[] stored = new int[1];
        t.startSequence()
                .thenWaitUntil(() -> check(t, ticks(level, writer) && ticks(level, reader), "The chunks do not tick yet"))
                .thenIdle(20)
                .thenExecute(() -> ((CircuitHostEntity) board).runner(0).use(0, 77))
                .thenIdle(10)
                .thenExecute(() -> {
                    eq(t, 77, read(level, reader), "value over the cable");
                    check(t, lit(bulb), "The bulb should be lit");
                    battery.setRemoteControl(false);
                    stored[0] = battery.energy().getEnergyStored();
                    force(level, away, 4, false);
                })
                .thenWaitUntil(() -> check(t, board.isRemoved() && bulb.isRemoved() && battery.isRemoved(), "The chunks are still there"))
                .thenIdle(5)
                .thenExecute(() -> force(level, stays, 1, true))
                .thenWaitUntil(() -> check(t, ticks(level, reader), "The first half does not come back"))
                .thenIdle(20)
                .thenExecute(() -> {
                    check(t, !level.isLoaded(writer), "Only one half should be there");
                    eq(t, 0, read(level, reader), "value without the other board");
                    BatteryBankBlock.Entity now = (BatteryBankBlock.Entity) level.getBlockEntity(source);
                    eq(t, 2, now.ports().links().size(), "wires that wait for the bulb");
                    eq(t, stored[0], now.energy().getEnergyStored(), "FE after loading");
                    now.setRemoteControl(true);
                    force(level, away, 4, true);
                })
                .thenWaitUntil(() -> check(t, ticks(level, writer), "The second half does not come back"))
                .thenIdle(20)
                .thenExecute(() -> {
                    eq(t, 77, read(level, reader), "value after loading");
                    BatteryBankBlock.Entity now = (BatteryBankBlock.Entity) level.getBlockEntity(source);
                    check(t, volts(level.getBlockEntity(lamp)) > 45 && now.energy().getEnergyStored() < stored[0],
                            "The bulb should take power again, has " + volts(level.getBlockEntity(lamp)) + " V");
                    now.setRemoteControl(false);
                    force(level, away, 4, false);
                })
                .thenSucceed();
    }

    static void force(ServerLevel level, ChunkPos first, int count, boolean on) {
        for (int i = 0; i < count; i++) {
            level.setChunkForced(first.x + i, first.z, on);
        }
    }

    private static void far(GameTestHelper t, BlockPos pos, com.cem.create_circuit.logic.Design d) {
        t.getLevel().setBlockAndUpdate(pos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
        ((CircuitHostEntity) t.getLevel().getBlockEntity(pos)).setCard(0, WorldTests.item(t, d));
    }

    static boolean ticks(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.shouldTickBlocksAt(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
    }

    private static int read(ServerLevel level, BlockPos reader) {
        return ((CircuitHostEntity) level.getBlockEntity(reader)).runner(0).sim().cell(1).in(0);
    }
}

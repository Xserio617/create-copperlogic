package com.cem.create_circuit.gametest;

import com.cem.create_circuit.AcidBlock;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.compat.DisplayLinks;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.item.RefillableItem;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Verifies Create Deployer automation, Display Links, recipes, and RedstoneLink cleanup. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatTests {

    private static final String ROOM = WorldTests.ROOM;

    private CompatTests() {
    }

    // Deployer automation

    /**
     * Full Deployer production chain over a Depot powered by a Creative Motor:
     * drill -> fit -> empty iron blocked -> solder.
     */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void deployerProductionChain(GameTestHelper t) {
        BlockPos depotPos = new BlockPos(4, 2, 4);
        BlockPos deployerPos = depotPos.above(2);
        BlockPos motorPos = deployerPos.west();

        t.setBlock(depotPos, AllBlocks.DEPOT.get());
        t.setBlock(deployerPos, AllBlocks.DEPLOYER.get().defaultBlockState()
                .setValue(DeployerBlock.FACING, Direction.DOWN)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        t.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(CreativeMotorBlock.FACING, Direction.EAST));

        CircuitRef ref = Reg.example("blinker").get(Reg.CIRCUIT.get());
        ItemStack emptyIron = new ItemStack(Reg.SOLDERING_IRON.get());
        emptyIron.setDamageValue(emptyIron.getMaxDamage() - 1);

        t.runAtTickTime(5, () -> {
            CreativeMotorBlockEntity motor = t.getBlockEntity(motorPos);
            motor.getAllBehaviours().stream()
                    .filter(b -> b instanceof ScrollValueBehaviour)
                    .forEach(b -> ((ScrollValueBehaviour) b).setValue(256));

            DepotBlockEntity depot = t.getBlockEntity(depotPos);
            DeployerBlockEntity deployer = t.getBlockEntity(deployerPos);
            ItemStack blank = new ItemStack(Reg.BLANK_PCB.get());
            blank.set(Reg.CIRCUIT.get(), ref);
            depot.setHeldItem(blank);
            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reg.HAND_DRILL.get()));
        });

        // Step 3 complete: drilled_pcb, hand_drill damaged by 1
        t.runAtTickTime(55, () -> {
            DepotBlockEntity depot = t.getBlockEntity(depotPos);
            DeployerBlockEntity deployer = t.getBlockEntity(deployerPos);
            ItemStack drilled = findOnDepot(t, depotPos, Reg.DRILLED_PCB.get());
            WorldTests.check(t, !drilled.isEmpty(), "expected drilled_pcb on depot");
            WorldTests.eq(t, ref, drilled.get(Reg.CIRCUIT.get()), "design after drill");
            WorldTests.eq(t, 1, deployer.getPlayer().getMainHandItem().getDamageValue(), "hand drill damaged by 1");

            depot.clearContent();
            depot.setHeldItem(drilled.copyWithCount(1));
            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Fabrication.kit(ref)));
        });

        // Step 4 complete: fitted drilled_pcb, then test empty soldering iron is blocked
        t.runAtTickTime(105, () -> {
            DepotBlockEntity depot = t.getBlockEntity(depotPos);
            DeployerBlockEntity deployer = t.getBlockEntity(deployerPos);
            ItemStack fitted = findOnDepot(t, depotPos, Reg.DRILLED_PCB.get());
            WorldTests.check(t, !fitted.isEmpty() && fitted.getOrDefault(Reg.FITTED.get(), false),
                    "expected fitted drilled_pcb on depot");
            WorldTests.check(t, !fitted.getOrDefault(Reg.SOLDERED.get(), false), "not soldered yet");

            depot.clearContent();
            depot.setHeldItem(fitted.copyWithCount(1));
            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, emptyIron.copy());
            WorldTests.check(t, !RefillableItem.usable(emptyIron), "empty iron must not be usable");
            WorldTests.check(t, deployer.getRecipe(fitted) == null, "deployer must not match empty soldering iron");
        });

        // Step 5: empty iron did NOT solder or break; now give full soldering iron
        t.runAtTickTime(155, () -> {
            DepotBlockEntity depot = t.getBlockEntity(depotPos);
            DeployerBlockEntity deployer = t.getBlockEntity(deployerPos);
            ItemStack stillFitted = findOnDepot(t, depotPos, Reg.DRILLED_PCB.get());
            WorldTests.check(t, !stillFitted.isEmpty() && !stillFitted.getOrDefault(Reg.SOLDERED.get(), false),
                    "empty iron must not solder board");
            WorldTests.check(t, deployer.getPlayer().getMainHandItem().is(Reg.SOLDERING_IRON.get()),
                    "empty iron must not break");

            depot.clearContent();
            depot.setHeldItem(stillFitted.copyWithCount(1));
            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reg.SOLDERING_IRON.get()));
        });

        // Step 6 complete: finished board equals example("blinker") and iron damaged by 1
        t.runAtTickTime(215, () -> {
            DeployerBlockEntity deployer = t.getBlockEntity(deployerPos);
            ItemStack finished = findOnDepot(t, depotPos, Reg.DRILLED_PCB.get());
            WorldTests.check(t, !finished.isEmpty(), "expected finished board on depot");
            WorldTests.check(t, ItemStack.isSameItemSameComponents(finished, Reg.example("blinker")),
                    "deployer output must match finished blinker board");
            WorldTests.eq(t, 1, deployer.getPlayer().getMainHandItem().getDamageValue(),
                    "soldering iron damaged by 1");
            t.succeed();
        });
    }

    // Basin: printing and etching

    private static final BlockPos BASIN = new BlockPos(4, 2, 4);

    private static ItemStack with(Item item, String example, int count) {
        ItemStack s = new ItemStack(item, count);
        s.set(Reg.CIRCUIT.get(), Reg.example(example).get(Reg.CIRCUIT.get()));
        return s;
    }

    private static BasinBlockEntity basin(GameTestHelper t, ItemStack... contents) {
        BasinBlockEntity basin = t.getBlockEntity(BASIN);
        for (ItemStack s : contents) {
            ItemStack rest = ItemHandlerHelper.insertItem(basin.getInputInventory(), s, false);
            WorldTests.check(t, rest.isEmpty(), "basin must accept " + s);
        }
        return basin;
    }

    private static int count(IItemHandler items, ItemStack wanted) {
        int n = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            n += ItemStack.isSameItemSameComponents(s, wanted) ? s.getCount() : 0;
        }
        return n;
    }

    private static void crank(GameTestHelper t, BlockPos pos, Direction facing) {
        t.setBlock(pos, AllBlocks.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, facing));
        t.onEachTick(() -> {
            HandCrankBlockEntity crank = t.getBlockEntity(pos);
            crank.turn(false);
        });
    }

    /** A press turned by a hand crank prints plate after plate; the design stays, and without it nothing is printed. */
    @GameTest(template = ROOM, timeoutTicks = 2400)
    public static void pressPrintsInBasin(GameTestHelper t) {
        t.setBlock(BASIN, AllBlocks.BASIN.get());
        t.setBlock(BASIN.above(2), AllBlocks.MECHANICAL_PRESS.get().defaultBlockState()
                .setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        crank(t, BASIN.above(2).west(), Direction.WEST);
        ItemStack design = with(Reg.PCB_DESIGN.get(), "blinker", 1);
        ItemStack plate = new ItemStack(Reg.COPPER_CLAD_PLATE.get());
        ItemStack printed = with(Reg.PATTERNED_PLATE.get(), "blinker", 1);
        t.runAtTickTime(5, () -> basin(t, design.copy(), plate.copyWithCount(2)));
        t.startSequence().thenIdle(10)
                .thenWaitUntil(() -> {
                    BasinBlockEntity basin = basin(t);
                    WorldTests.eq(t, 2, count(basin.getOutputInventory(), printed), "printed plates");
                })
                .thenExecute(() -> {
                    BasinBlockEntity basin = basin(t);
                    WorldTests.eq(t, 1, count(basin.getInputInventory(), design), "the design stays in the basin");
                    basin.getInputInventory().clearContent();
                    basin(t, plate.copyWithCount(1));
                    basin.notifyChangeOfContents();
                })
                .thenIdle(400)
                .thenExecute(() -> {
                    WorldTests.eq(t, 1, count(basin(t).getInputInventory(), plate), "no design, no print");
                    WorldTests.eq(t, 2, count(basin(t).getOutputInventory(), printed), "nothing more was printed");
                })
                .thenSucceed();
    }

    /** One bucket etches five plates of two designs with a hand-cranked mixer and becomes one bucket of spent acid. */
    @GameTest(template = ROOM, timeoutTicks = 2400)
    public static void mixerEtchesInBasin(GameTestHelper t) {
        BlockPos mixer = BASIN.above(2);
        t.setBlock(BASIN, AllBlocks.BASIN.get());
        t.setBlock(mixer, AllBlocks.MECHANICAL_MIXER.get());
        t.setBlock(mixer.west(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        crank(t, mixer.west().above(), Direction.UP);
        t.runAtTickTime(5, () -> {
            basin(t, with(Reg.PATTERNED_PLATE.get(), "blinker", 4), with(Reg.PATTERNED_PLATE.get(), "lamp", 2));
            IFluidHandler tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(BASIN), null);
            WorldTests.eq(t, 1000, tank.fill(new FluidStack(Reg.ETCHING_ACID.still.get(), 1000),
                    IFluidHandler.FluidAction.EXECUTE), "acid filled in");
        });
        t.startSequence().thenIdle(10)
                .thenWaitUntil(() -> {
                    IItemHandler out = basin(t).getOutputInventory();
                    WorldTests.eq(t, 5, count(out, with(Reg.BLANK_PCB.get(), "blinker", 1))
                            + count(out, with(Reg.BLANK_PCB.get(), "lamp", 1)), "etched boards");
                })
                .thenIdle(200)
                .thenExecute(() -> {
                    BasinBlockEntity basin = basin(t);
                    int blinkers = count(basin.getOutputInventory(), with(Reg.BLANK_PCB.get(), "blinker", 1));
                    int lamps = count(basin.getOutputInventory(), with(Reg.BLANK_PCB.get(), "lamp", 1));
                    WorldTests.eq(t, 5, blinkers + lamps, "a bucket is enough for exactly five");
                    WorldTests.eq(t, 4, blinkers + count(basin.getInputInventory(),
                            with(Reg.PATTERNED_PLATE.get(), "blinker", 1)), "every plate keeps its own design");
                    IFluidHandler tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(BASIN), null);
                    int spent = 0;
                    int acid = 0;
                    for (int i = 0; i < tank.getTanks(); i++) {
                        FluidStack f = tank.getFluidInTank(i);
                        spent += f.is(Reg.SPENT_ACID.still.get()) ? f.getAmount() : 0;
                        acid += f.is(Reg.ETCHING_ACID.still.get()) ? f.getAmount() : 0;
                    }
                    WorldTests.eq(t, 1000, spent, "spent acid");
                    WorldTests.eq(t, 0, acid, "acid left");
                })
                .thenSucceed();
    }

    /** Acid burns whoever stands in it, spent acid less, and dropped items survive. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void acidBurns(GameTestHelper t) {
        LivingEntity[] birds = new LivingEntity[3];
        for (int i = 0; i < 3; i++) {
            BlockPos pos = new BlockPos(1 + i * 2, 2, 2);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                t.setBlock(pos.relative(d), Blocks.GLASS);
                t.setBlock(pos.relative(d).above(), Blocks.GLASS);
            }
            t.setBlock(pos.below(), Blocks.GLASS);
            if (i < 2) {
                t.setBlock(pos, (i == 0 ? Reg.ETCHING_ACID : Reg.SPENT_ACID).block.get());
            }
            birds[i] = t.spawnWithNoFreeWill(EntityType.CHICKEN, pos);
            birds[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            birds[i].setHealth(20);
        }
        ItemEntity item = t.spawnItem(Reg.BLANK_PCB.get(), new BlockPos(1, 2, 2));
        t.runAtTickTime(90, () -> {
            float acid = 20 - birds[0].getHealth();
            float spent = 20 - birds[1].getHealth();
            WorldTests.check(t, acid >= 6 && acid <= 10, "acid did " + acid + " damage in 90 ticks");
            WorldTests.check(t, spent >= 1 && spent <= 3, "spent acid did " + spent + " damage in 90 ticks");
            WorldTests.check(t, birds[2].getHealth() == 20, "no acid, no damage");
            WorldTests.check(t, item.isAlive(), "a dropped board must survive");
            WorldTests.check(t, birds[0].getLastDamageSource() != null && birds[0].getLastDamageSource().is(AcidBlock.DAMAGE),
                    "damage must come from the acid");
            t.succeed();
        });
    }

    /** Acid wears down what it touches and nothing else; spent acid is faster. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void acidWearsBlocksDown(GameTestHelper t) {
        BlockPos fresh = new BlockPos(2, 2, 2);
        BlockPos spent = new BlockPos(5, 2, 2);
        for (BlockPos pos : List.of(fresh, spent)) {
            t.setBlock(pos.below(), Blocks.STONE);
            t.setBlock(pos.north(), Blocks.STONE_BRICKS);
            t.setBlock(pos.south(), Blocks.STONE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            t.setBlock(pos.west(), Blocks.GLASS);
            t.setBlock(pos.east(), Blocks.OBSIDIAN);
            t.setBlock(pos.north().west(), Blocks.STONE);
        }
        t.setBlock(fresh, Reg.ETCHING_ACID.block.get());
        t.setBlock(spent, Reg.SPENT_ACID.block.get());
        // three blocks, one after the other: spent acid needs at most 3 * 45 ticks, fresh acid at least 3 * 40
        t.runAtTickTime(115, () -> WorldTests.check(t, !worn(t, fresh), "fresh acid is too fast"));
        t.runAtTickTime(140, () -> WorldTests.check(t, worn(t, spent), "spent acid is too slow"));
        t.runAtTickTime(370, () -> {
            WorldTests.check(t, worn(t, fresh), "fresh acid did not wear everything down");
            for (BlockPos pos : List.of(fresh, spent)) {
                t.assertBlockPresent(Blocks.GLASS, pos.west());
                t.assertBlockPresent(Blocks.OBSIDIAN, pos.east());
                t.assertBlockPresent(Blocks.STONE, pos.north().west());
                t.assertBlockProperty(pos.south(), BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            }
            t.succeed();
        });
    }

    private static boolean worn(GameTestHelper t, BlockPos acid) {
        return t.getBlockState(acid.below()).is(Blocks.COBBLESTONE)
                && t.getBlockState(acid.north()).is(Blocks.CRACKED_STONE_BRICKS)
                && t.getBlockState(acid.south()).is(Blocks.COBBLESTONE_STAIRS);
    }

    /** Small things come from a crafting table, large ones only from Mechanical Crafters. */
    @GameTest(template = ROOM)
    public static void recipesBelongToTheirTable(GameTestHelper t) {
        RecipeManager recipes = t.getLevel().getRecipeManager();
        List<String> table = List.of("engineers_table", "ribbon_cable", "interface_module", "dashboard_gauge", "speaker", "remote", "circuit_dynamo",
                "generator_housing", "voltage_converter", "transformer", "electric_motor", "copper_coil", "high_voltage_insulator", "wire_connector",
                "power_socket", "power_switch", "contactor", "fuse_box", "resistor", "rheostat", "diode", "zener_diode", "capacitor", "voltmeter",
                "ammeter", "iron_tool", "soldering_iron", "parts_basic");
        List<String> crafters = List.of("printer", "alternator", "industrial_generator", "utility_generator", "multimeter", "parts_logic",
                "parts_advanced", "circuit_screen", "tone_screen", "circuit_rack", "circuit_keyboard");
        for (String name : table) {
            var recipe = recipes.byKey(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, name));
            WorldTests.check(t, recipe.isPresent() && recipe.get().value().getType() == RecipeType.CRAFTING, name + " is not made in a crafting table");
        }
        for (String name : crafters) {
            var recipe = recipes.byKey(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, name));
            WorldTests.check(t, recipe.isPresent() && recipe.get().value().getType() == com.simibubi.create.AllRecipeTypes.MECHANICAL_CRAFTING.getType(),
                    name + " is not made in Mechanical Crafters");
        }
        t.succeed();
    }

    private static ItemStack findOnDepot(GameTestHelper t, BlockPos depotPos, Item item) {
        DepotBlockEntity depot = t.getBlockEntity(depotPos);
        if (depot.getHeldItem().is(item)) {
            return depot.getHeldItem();
        }
        IItemHandler handler = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(depotPos), null);
        if (handler != null) {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack s = handler.getStackInSlot(i);
                if (s.is(item)) {
                    return s;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    // Display Links

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void displayLinkReadsTerminal(GameTestHelper t) {
        BlockPos boardPos = new BlockPos(4, 2, 4);
        BlockPos linkPos = boardPos.east();

        t.setBlock(boardPos, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
        CircuitHostEntity host = t.getBlockEntity(boardPos);
        host.setCard(0, Reg.example("hello"));
        host.energy().receiveEnergy(20_000, false);

        t.setBlock(linkPos, AllBlocks.DISPLAY_LINK.get().defaultBlockState()
                .setValue(DisplayLinkBlock.FACING, Direction.EAST));

        List<DisplaySource> sources = DisplaySource.getAll(t.getLevel(), t.absolutePos(boardPos));
        WorldTests.check(t, sources.contains(DisplayLinks.TERMINAL.get()),
                "board must expose CircuitDisplaySource");

        t.runAtTickTime(5, () -> {
            Design d = host.runner(0).design();
            for (int i = 0; i < d.parts.size(); i++) {
                host.runner(0).use(i, 1);
            }
        });

        t.succeedWhen(() -> {
            DisplayLinkBlockEntity linkBe = t.getBlockEntity(linkPos);
            DisplayLinkContext ctx = new DisplayLinkContext(t.getLevel(), linkBe);
            List<MutableComponent> lines = DisplayLinks.TERMINAL.get()
                    .provideText(ctx, new DisplayTargetStats(4, 32, null));
            String joined = lines.stream().map(MutableComponent::getString)
                    .reduce("", (a, b) -> a + "|" + b).toLowerCase(Locale.ROOT);
            WorldTests.check(t, joined.contains("hello"), "display source text was: " + joined);
        });
    }

    // Recipes

    @GameTest(template = ROOM)
    public static void allRecipesLoad(GameTestHelper t) {
        RecipeManager recipes = t.getLevel().getRecipeManager();
        List<String> expected = List.of(
                "engineers_table",
                "transfer_paper",
                "copper_clad_plate",
                "etching_acid",
                "print",
                "etch",
                "spent_acid_recycling",
                "emptying_old_acid",
                "emptying_old_spent_acid",
                "neutralizer",
                "rosin_flux",
                "salt_crystal",
                "drill_bit",
                "hand_drill",
                "solder",
                "soldering_iron",
                "iron_tool",
                "cable_scissors",
                "circuit_rack",
                "ribbon_cable",
                "circuit_screen",
                "circuit_keyboard",
                "interface_module",
                "circuit_dynamo",
                "guide_book",
                "parts_basic",
                "parts_logic",
                "parts_advanced",
                "silica_powder", "silicon", "silicon_wafer", "microchip", "bakelite", "steel_ingot", "steel_plate", "enameled_wire", "laminated_core",
                "winding", "carbon_brush", "electric_grinder", "electric_heater", "electric_mixer", "electric_saw", "electric_deployer", "hydraulic_press",
                "round_bulb", "electric_bulb", "twister_bulb"
        );
        for (String name : expected) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, name);
            WorldTests.check(t, recipes.byKey(id).isPresent(), "missing recipe: " + id);
        }
        t.succeed();
    }

    // RedstoneLink cleanup

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void redstoneLinkCleanupOnRemoveAndUnload(GameTestHelper t) {
        String keyA = "minecraft:emerald|minecraft:gold_ingot";
        String keyB = "minecraft:lapis_lazuli|minecraft:gold_ingot";

        BlockPos senderAPos = new BlockPos(1, 2, 1);
        BlockPos senderBPos = new BlockPos(1, 4, 1);
        BlockPos recvAPos = new BlockPos(6, 2, 6);
        BlockPos recvBPos = new BlockPos(6, 4, 6);

        WorldTests.board(t, senderAPos, Direction.NORTH,
                WorldTests.link(WorldTests.part("const1", 1), "Y", WorldTests.part("link_out").text(keyA), "A"));
        CircuitHostEntity senderB = WorldTests.board(t, senderBPos, Direction.NORTH,
                WorldTests.link(WorldTests.part("const1", 1), "Y", WorldTests.part("link_out").text(keyB), "A"));
        CircuitHostEntity recvA = WorldTests.board(t, recvAPos, Direction.NORTH,
                WorldTests.link(WorldTests.part("link_in").text(keyA), "Y", WorldTests.part("led"), "A"));
        CircuitHostEntity recvB = WorldTests.board(t, recvBPos, Direction.NORTH,
                WorldTests.link(WorldTests.part("link_in").text(keyB), "Y", WorldTests.part("led"), "A"));

        t.runAtTickTime(8, () -> {
            WorldTests.eq(t, 1, recvA.runner(0).sim().cell(1).in(0), "receiver A active");
            WorldTests.eq(t, 1, recvB.runner(0).sim().cell(1).in(0), "receiver B active");
            // Case 1: block removal
            t.setBlock(senderAPos, Blocks.AIR);
            // Case 2: chunk unload
            senderB.onChunkUnloaded();
        });

        t.runAtTickTime(16, () -> {
            WorldTests.eq(t, 0, recvA.runner(0).sim().cell(1).in(0), "no ghost signal after block removal");
            WorldTests.eq(t, 0, recvB.runner(0).sim().cell(1).in(0), "no ghost signal after chunk unload");
            var freqA = CreateBridge.frequency(keyA);
            var freqB = CreateBridge.frequency(keyB);
            Collection<IRedstoneLinkable> netA = Create.REDSTONE_LINK_NETWORK_HANDLER
                    .networksIn(t.getLevel()).getOrDefault(freqA, Set.of());
            Collection<IRedstoneLinkable> netB = Create.REDSTONE_LINK_NETWORK_HANDLER
                    .networksIn(t.getLevel()).getOrDefault(freqB, Set.of());
            boolean ghostA = netA.stream().anyMatch(l -> !l.isListening() && l.getTransmittedStrength() > 0);
            boolean ghostB = netB.stream().anyMatch(l -> !l.isListening() && l.getTransmittedStrength() > 0);
            WorldTests.check(t, !ghostA && !Create.REDSTONE_LINK_NETWORK_HANDLER.hasAnyLoadedPower(freqA),
                    "sender A left a ghost transmitter in RedstoneLink network");
            WorldTests.check(t, !ghostB && !Create.REDSTONE_LINK_NETWORK_HANDLER.hasAnyLoadedPower(freqB),
                    "sender B left a ghost transmitter in RedstoneLink network");
            t.succeed();
        });
    }
}

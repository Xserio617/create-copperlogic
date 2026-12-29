package com.cem.create_circuit.client.ponder;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ElectricGrinderBlock;
import com.cem.create_circuit.world.ElectricHeaterBlock;
import com.cem.create_circuit.world.MeterBlock;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import static com.cem.create_circuit.client.ponder.Stage.at;

/** Batteries of several blocks, meters and the electric machines. */
final class MachineScenes {

    private static final BlockPos BATTERY = at(4, 1, 1), LOW = at(2, 1, 2), TOOL = at(2, 3, 2);

    private MachineScenes() {
    }

    private static void grow(Stage s, BlockPos corner, int width, int height) {
        for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(width - 1, height - 1, width - 1))) {
            BlockPos offset = p.subtract(corner);
            s.scene.world().modifyBlock(p.immutable(), state -> BatteryBankBlock.part(state, offset, width, height), false);
        }
    }

    private static void layer(Stage s, BlockPos corner, int width) {
        s.scene.world().showSection(s.util.select().fromTo(corner, corner.offset(width - 1, 0, width - 1)), Direction.DOWN);
        s.wait(12);
    }

    static void batteries(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "batteries", "Batteries that grow");
        BlockPos small = at(0, 1, 0), large = at(2, 1, 2);
        s.show(small);
        s.say("A Workshop Battery stores 250,000 FE at 48 volts DC", util.vector().topOf(small));
        s.show(at(1, 1, 0), at(0, 1, 1), at(1, 1, 1));
        grow(s, small, 2, 1);
        s.say("Four of them in a square become one battery with one pair of terminals", util.vector().topOf(small));
        layer(s, small.above(), 2);
        grow(s, small, 2, 2);
        s.say("One more layer fits on top. A single column does not join", util.vector().topOf(small.above()));
        layer(s, large, 3);
        layer(s, large.above(), 3);
        layer(s, large.above(2), 3);
        grow(s, large, 3, 3);
        s.say("The Industrial Battery works with 240 volts and grows to 3 by 3 blocks, 8 high", util.vector().topOf(large.above(2)));
        s.say("Click any of its blocks with a wire. It goes to the terminals on top", util.vector().topOf(large.above(2)));
        s.end();
    }

    private static void needle(Stage s, BlockPos meter, double volts, double amps) {
        s.scene.world().modifyBlockEntity(meter, MeterBlock.Entity.class, be -> be.show(volts, amps));
    }

    static void meters(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "meters", "Voltmeter and Ampermeter");
        BlockPos volts = at(2, 1, 1), amps = at(2, 1, 3), bulb = at(0, 1, 1);
        s.show(BATTERY, bulb).wire(BATTERY, 0, bulb, 0, false).wire(BATTERY, 1, bulb, 1, false).wait(5);
        s.scene.world().modifyBlock(bulb, state -> state.setValue(ElectricBulbBlock.LIT, true), false);
        s.show(volts).wire(BATTERY, 0, volts, 0, false).wire(BATTERY, 1, volts, 1, false).wait(5);
        needle(s, volts, 48, 0);
        s.say("A Voltmeter goes across: one wire to + and one to −", volts);
        s.unwire(BATTERY, bulb, volts).show(amps);
        s.wire(BATTERY, 0, amps, 0, false).wire(amps, 1, bulb, 0, false).wire(BATTERY, 1, bulb, 1, false)
                .wire(BATTERY, 0, volts, 0, false).wire(BATTERY, 1, volts, 1, false).wait(5);
        needle(s, amps, 48, 1.25);
        s.say("An Ampermeter goes into the line, so that the current runs through it", amps);
        s.say("Goggles show the exact number. Comparators and Display Links read both", util.vector().topOf(volts));
        s.end();
    }

    private static void power(Stage s, BlockPos machine) {
        s.show(BATTERY).wire(BATTERY, 0, machine, 0, true).wait(5);
        s.scene.world().setKineticSpeed(s.sel(machine), 128);
        s.wait(10);
    }

    static void mixer(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "electric_mixer", "The Electric Mixer");
        s.show(LOW, TOOL);
        power(s, TOOL);
        s.say("This Mixer needs no shaft, only 40 volts or more, AC or DC", TOOL);
        s.say("Set the speed on its side", TOOL);
        s.scene.world().modifyBlockEntity(LOW, BasinBlockEntity.class, b -> {
            b.getInputInventory().setStackInSlot(0, new ItemStack(Items.ANDESITE, 3));
            b.getInputInventory().setStackInSlot(1, new ItemStack(Items.IRON_NUGGET, 3));
        });
        s.wait(10);
        s.scene.world().modifyBlockEntity(TOOL, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        s.wait(60);
        s.scene.world().modifyBlockEntity(LOW, BasinBlockEntity.class, b -> {
            b.getInputInventory().setStackInSlot(0, ItemStack.EMPTY);
            b.getInputInventory().setStackInSlot(1, ItemStack.EMPTY);
            b.getOutputInventory().setStackInSlot(0, AllItems.ANDESITE_ALLOY.asStack(3));
        });
        s.wait(20);
        s.scene.effects().indicateSuccess(LOW);
        s.say("It does a recipe three times in one go", LOW);
        s.say("The price: 64 times the RPM in stress units, not 4 times. That is up to 514 watts", TOOL);
        s.end();
    }

    private static void heat(Stage s, BlockPos heater, HeatLevel level) {
        s.scene.world().modifyBlock(heater, state -> state.setValue(ElectricHeaterBlock.HEAT, level), false);
    }

    static void heater(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "electric_heater", "The Electric Heater");
        BlockPos heater = at(2, 1, 2), basin = heater.above(), mixer = at(2, 4, 2);
        s.show(heater);
        s.say("The Electric Heater does the work of a Blaze Burner, without a blaze and without fuel", heater);
        s.show(BATTERY).wire(BATTERY, 0, heater, 0, true).wait(30);
        heat(s, heater, HeatLevel.KINDLED);
        s.say("It takes 200 watts and is hot after three seconds", heater);
        s.show(basin, mixer).wire(BATTERY, 0, mixer, 0, true).wait(5);
        s.scene.world().setKineticSpeed(s.sel(mixer), 128);
        s.scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, b -> {
            b.getInputInventory().setStackInSlot(0, new ItemStack(material("silica_powder"), 4));
            b.getInputInventory().setStackInSlot(1, new ItemStack(Items.COAL));
        });
        s.say("Put a Basin on top for recipes that need heat, like Silicon", basin);
        s.scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        s.wait(60);
        s.scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, b -> {
            b.getInputInventory().setStackInSlot(0, ItemStack.EMPTY);
            b.getInputInventory().setStackInSlot(1, ItemStack.EMPTY);
            b.getOutputInventory().setStackInSlot(0, new ItemStack(material("silicon")));
        });
        s.wait(20);
        s.scene.effects().indicateSuccess(basin);
        s.wait(20);
        s.scene.overlay().showControls(util.vector().blockSurface(heater, Direction.WEST), Pointing.LEFT, 30).rightClick();
        s.wait(35);
        heat(s, heater, HeatLevel.SEETHING);
        s.say("A click changes the step. The highest one takes 800 watts and is for superheated recipes", heater);
        s.say("One battery is soon empty then. A generator lasts longer", util.vector().topOf(BATTERY));
        s.end();
    }

    static void grinder(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "electric_grinder", "The Electric Grinder");
        BlockPos grinder = at(2, 1, 2), funnel = grinder.west();
        s.show(grinder);
        power(s, grinder);
        s.say("The Electric Grinder is a Millstone on wires. It needs 40 volts or more, AC or DC", grinder);
        var world = s.scene.world();
        var quartz = world.createItemEntity(util.vector().topOf(grinder).add(0, 1.5, 0), util.vector().of(0, 0, 0), new ItemStack(Items.QUARTZ));
        s.wait(12);
        world.modifyEntity(quartz, Entity::discard);
        world.modifyBlockEntity(grinder, ElectricGrinderBlock.Entity.class, be -> be.inputInv.setStackInSlot(0, new ItemStack(Items.QUARTZ)));
        s.say("Throw things in from above. It grinds whatever a Millstone does, three times as fast", util.vector().topOf(grinder));
        world.modifyBlockEntity(grinder, ElectricGrinderBlock.Entity.class, be -> be.inputInv.setStackInSlot(0, ItemStack.EMPTY));
        s.show(funnel);
        world.flapFunnel(funnel, true);
        world.createItemEntity(util.vector().centerOf(funnel).add(-0.2, -0.2, 0), util.vector().of(-0.05, 0, 0), new ItemStack(material("silica_powder"), 2));
        s.wait(15);
        s.scene.effects().indicateSuccess(grinder);
        s.say("Take the result out with a Funnel or a click. Nether Quartz becomes Silica Powder, the start of every Microchip", funnel);
        s.say("Set the speed on its side. At full speed it takes 514 watts", grinder);
        s.end();
    }

    private static Item material(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, name));
    }

    private static void depot(Stage s, BlockPos pos, ItemStack stack) {
        s.scene.world().modifyBlockEntity(pos, DepotBlockEntity.class, d -> d.setHeldItem(stack.copy()));
    }

    private static void drop(Stage s, BlockPos pos, ItemLike item, int count) {
        for (int i = 0; i < count; i++) {
            s.scene.world().createItemEntity(s.util.vector().topOf(pos).add(0, 0.3, 0), s.util.vector().of(-0.06, 0.15, (i - 1) * 0.05), new ItemStack(item));
        }
    }

    static void saw(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "electric_saw", "Electric Saw and Electric Deployer");
        BlockPos saw = at(1, 1, 1), depot = at(2, 1, 3), deployer = at(2, 3, 3);
        s.show(saw);
        power(s, saw);
        s.say("The Electric Saw runs on wires and cuts three items at once", saw);
        s.hand(new ItemStack(Items.OAK_LOG, 3), saw).wait(20);
        drop(s, saw, Items.STRIPPED_OAK_LOG, 3);
        s.wait(20).say("It fells trees three times as fast too. Like the Mixer it takes 64 SU for each RPM", saw);
        s.show(depot, deployer).wire(saw, 0, deployer, 0, true).wait(5);
        s.scene.world().setKineticSpeed(s.sel(deployer), 128);
        s.say("The Electric Deployer is three times as fast as the one with a shaft. It needs up to 514 watts", deployer);
        var world = s.scene.world();
        depot(s, depot, new ItemStack(Items.OAK_LOG));
        world.modifyBlockEntityNBT(s.sel(deployer), DeployerBlockEntity.class,
                t -> t.put("HeldItem", new ItemStack(Items.IRON_AXE).saveOptional(world.getHolderLookupProvider())));
        s.wait(10);
        world.moveDeployer(deployer, 1, 20);
        s.wait(22);
        depot(s, depot, new ItemStack(Items.STRIPPED_OAK_LOG));
        world.moveDeployer(deployer, -1, 20);
        s.wait(30).end();
    }

    static void press(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "hydraulic_press", "The Hydraulic Press");
        s.show(LOW, TOOL);
        power(s, TOOL);
        s.say("The Hydraulic Press runs on wires too", TOOL);
        depot(s, LOW, new ItemStack(Items.IRON_INGOT, 10));
        s.wait(10);
        s.scene.world().modifyBlockEntity(TOOL, MechanicalPressBlockEntity.class, p -> p.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
        s.wait(30);
        depot(s, LOW, AllItems.IRON_SHEET.asStack(10));
        s.wait(30);
        s.scene.effects().indicateSuccess(LOW);
        s.say("One stroke presses ten items, for ten times the power", LOW);
        s.hand(new ItemStack(Reg.MOLTEN_ROSIN.bucket.get()), TOOL);
        s.say("Its oil is Molten Rosin. To build it, stir 4 Rosin Flux in a heated Basin", TOOL);
        s.end();
    }
}

package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.CapacitorBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.Dial;
import com.cem.create_circuit.world.DiodeBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RheostatBlock;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Supplier;

import static com.cem.create_circuit.gametest.WorldTests.board;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.draft;
import static com.cem.create_circuit.gametest.WorldTests.link;
import static com.cem.create_circuit.gametest.WorldTests.part;

/** Diodes, capacitor and rheostat between real wires. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PartTests {

    private static final String ROOM = "empty";

    private PartTests() {
    }

    private static <E extends BlockEntity> E put(GameTestHelper t, int x, int y, int z, Supplier<? extends Block> block) {
        t.setBlock(new BlockPos(x, y, z), block.get());
        return t.getBlockEntity(new BlockPos(x, y, z));
    }

    private static BatteryBankBlock.Entity battery(GameTestHelper t, int x, int z) {
        BatteryBankBlock.Entity e = put(t, x, 2, z, Reg.BATTERY_BANK);
        e.setEnergy(200_000);
        return e;
    }

    private static void wire(BlockEntity a, int from, BlockEntity b, int to) {
        PowerGrids.connect(a, from, b, to, WireKind.COPPER);
    }

    /** Both ends of one part between the ends of another. */
    private static void across(BlockEntity a, BlockEntity b) {
        wire(a, 0, b, 0);
        wire(a, 1, b, 1);
    }

    private static double volts(BlockEntity e) {
        return ((Electric) e).ports().volts();
    }

    private static double amps(BlockEntity e) {
        return ((Electric) e).ports().amps();
    }

    private static boolean lit(BlockEntity bulb) {
        return bulb.getLevel().getBlockState(bulb.getBlockPos()).getValue(ElectricBulbBlock.LIT);
    }

    private static <E extends BlockEntity> E reload(GameTestHelper t, E from, E to) {
        var registries = t.getLevel().registryAccess();
        to.loadWithComponents(from.saveWithoutMetadata(registries), registries);
        return to;
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void diodeWorksOneWayRound(GameTestHelper t) {
        DiodeBlock.Entity[] diodes = new DiodeBlock.Entity[2];
        BlockEntity[] bulbs = new BlockEntity[2];
        for (int i = 0; i < 2; i++) {
            BlockEntity battery = battery(t, 1, 1 + 4 * i);
            diodes[i] = put(t, 4, 2, 1 + 4 * i, Reg.DIODE);
            bulbs[i] = put(t, 7, 2, 1 + 4 * i, Reg.ELECTRIC_BULB);
            wire(battery, 0, diodes[i], i);
            wire(diodes[i], 1 - i, bulbs[i], 0);
            wire(battery, 1, bulbs[i], 1);
        }
        t.runAtTickTime(20, () -> {
            check(t, lit(bulbs[0]) && diodes[0].work() == DiodeBlock.Work.OPEN, "Towards the ring it lets through: " + diodes[0].work());
            check(t, !lit(bulbs[1]) && diodes[1].work() == DiodeBlock.Work.BLOCKS, "Away from it nothing: " + diodes[1].work() + ", " + amps(bulbs[1]) + " A");
            t.succeed();
        });
    }

    /** The creative battery lights a bulb, feeds and swallows any amount and stays full, alone and as one of two by two. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void creativeBatteryNeverEnds(GameTestHelper t) {
        BatteryBankBlock.Entity battery = put(t, 1, 2, 1, Reg.CREATIVE_BATTERY);
        BlockEntity bulb = put(t, 4, 2, 1, Reg.ELECTRIC_BULB);
        across(battery, bulb);
        BatteryBankBlock.Entity empty = put(t, 1, 2, 5, Reg.BATTERY_BANK);
        across(battery, empty);
        var store = battery.energy();
        check(t, store.extractEnergy(50_000_000, false) == 50_000_000 && store.receiveEnergy(70_000_000, false) == 70_000_000, "It moves what is asked for");
        t.runAtTickTime(20, () -> {
            check(t, lit(bulb), "The bulb is dark");
            check(t, Math.abs(volts(battery) - 48) < 1 && battery.voltage() > 0, volts(battery) + " V");
            check(t, battery.batteryPercent() == 100, "It is not full");
            check(t, empty.energy().getEnergyStored() > 0, "The other battery gets nothing");
            BatteryBankBlock.Entity again = reload(t, battery, new BatteryBankBlock.Entity(battery.getBlockPos(), battery.getBlockState()));
            check(t, again.batteryPercent() == 100 && again.energy().extractEnergy(1_000, true) == 1_000, "It is empty after loading");
            for (int i = 1; i < 4; i++) {
                t.setBlock(new BlockPos(1 + (i & 1), 2, 1 + (i >> 1)), Reg.CREATIVE_BATTERY.get());
            }
        });
        t.runAtTickTime(50, () -> {
            check(t, ((BatteryBankBlock.Entity) t.getBlockEntity(new BlockPos(1, 2, 1))).blocks() == 4, "Four do not join");
            t.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
        });
        t.runAtTickTime(70, () -> {
            check(t, ((BatteryBankBlock.Entity) t.getBlockEntity(new BlockPos(1, 2, 1))).energy().extractEnergy(9_000_000, true) == 9_000_000, "It ends after taking it apart");
            t.succeed();
        });
    }

    private static BlockEntity generator(GameTestHelper t, int x) {
        BlockPos motor = new BlockPos(x, 2, 1);
        t.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        ((CreativeMotorBlockEntity) t.getBlockEntity(motor)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(192);
        t.setBlock(motor.north(), Reg.ALTERNATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        return t.getBlockEntity(motor.north());
    }

    private static BlockEntity[] bridge(GameTestHelper t, BlockEntity generator, BlockEntity load) {
        BlockEntity[] diodes = new BlockEntity[4];
        for (int i = 0; i < 4; i++) {
            diodes[i] = put(t, 1 + i, 2, 4, Reg.DIODE);
            // two lead from the generator to plus, two from minus back to it
            wire(generator, i & 1, diodes[i], i < 2 ? 0 : 1);
            wire(diodes[i], i < 2 ? 1 : 0, load, i < 2 ? 0 : 1);
        }
        return diodes;
    }

    /** Diodes and a capacitor fill a battery without burning anything. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void bridgeFillsBattery(GameTestHelper t) {
        BlockEntity generator = generator(t, 1);
        BatteryBankBlock.Entity battery = put(t, 5, 2, 7, Reg.BATTERY_BANK);
        battery.setEnergy(50_000);
        BlockEntity[] diodes = bridge(t, generator, battery);
        CapacitorBlock.Entity capacitor = put(t, 7, 2, 7, Reg.CAPACITOR);
        across(capacitor, battery);
        t.runAtTickTime(150, () -> {
            for (BlockEntity diode : diodes) {
                check(t, t.getLevel().getBlockEntity(diode.getBlockPos()) == diode, "A diode burned");
            }
            check(t, battery.energy().getEnergyStored() > 90_000, "Only " + battery.energy().getEnergyStored() + " FE");
            t.succeed();
        });
    }

    /** Four diodes and a capacitor do what a Rectifier does; without the capacitor less is left. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void fourDiodesAndCapacitorAreARectifier(GameTestHelper t) {
        BlockEntity bought = put(t, 7, 2, 2, Reg.RECTIFIER), first = generator(t, 7), light = put(t, 7, 2, 4, Reg.RESISTOR);
        wire(first, 0, bought, 0);
        wire(first, 1, bought, 1);
        wire(bought, 2, light, 0);
        wire(bought, 3, light, 1);
        BlockEntity generator = generator(t, 1), load = put(t, 5, 2, 7, Reg.RESISTOR);
        bridge(t, generator, load);
        t.runAtTickTime(40, () -> {
            check(t, volts(load) > 45 && volts(load) < 48, "Without a capacitor: " + volts(load) + " V");
            CapacitorBlock.Entity capacitor = put(t, 7, 2, 7, Reg.CAPACITOR);
            across(capacitor, load);
        });
        t.runAtTickTime(180, () -> {
            check(t, volts(light) > 60 && Math.abs(volts(load) - volts(light)) < 2, "The diodes make " + volts(load) + " V, the Rectifier " + volts(light));
            check(t, Math.abs(amps(generator) - amps(first)) < 0.02, "From the generator " + amps(generator) + " A and " + amps(first) + " A");
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void zenerHoldsVoltageAndBurnsWithoutResistor(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 1);
        ResistorBlock.Entity resistor = put(t, 4, 2, 1, Reg.RESISTOR);
        resistor.setCode(new ColorCode(1, 0, 1));
        DiodeBlock.Entity zener = put(t, 7, 2, 1, Reg.ZENER_DIODE);
        zener.setDial(4, 0);
        wire(battery, 0, resistor, 0);
        wire(resistor, 1, zener, 1);
        wire(zener, 0, battery, 1);
        // 144 V on 120 V with 2 ohms between them: more than 1000 W, but no more than the wires stand
        BlockEntity a = battery(t, 1, 4), b = battery(t, 3, 4), c = battery(t, 5, 4);
        ResistorBlock.Entity small = put(t, 7, 2, 4, Reg.RESISTOR);
        small.setCode(new ColorCode(2, 0, -1));
        DiodeBlock.Entity alone = put(t, 4, 2, 7, Reg.ZENER_DIODE);
        alone.setDial(14, 0);
        wire(a, 1, b, 0);
        wire(b, 1, c, 0);
        wire(a, 0, small, 0);
        wire(small, 1, alone, 1);
        wire(c, 1, alone, 0);
        t.runAtTickTime(10, () -> {
            check(t, zener.zenerVolts() == 12 && Math.abs(Math.abs(volts(zener)) - 12) < 0.2, "12 V expected, got " + volts(zener));
            check(t, zener.work() == DiodeBlock.Work.HOLDS && zener.ports().strain() == 0, "State " + zener.work() + ", strain " + zener.ports().strain());
            zener.setDial(7, 0);
        });
        t.runAtTickTime(20, () -> {
            check(t, Math.abs(Math.abs(volts(zener)) - 24) < 0.2, "24 V expected, got " + volts(zener));
            check(t, reload(t, zener, new DiodeBlock.Entity(zener.getBlockPos(), zener.getBlockState())).zenerVolts() == 24, "The voltage should be saved");
        });
        t.succeedWhen(() -> {
            check(t, t.getTick() > 25 && alone.isRemoved(), "It should burn, strain " + alone.ports().strain() + ", " + alone.ports().watts() + " W");
            check(t, !zener.isRemoved(), "The other one is fine");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void capacitorKeepsAndGivesBack(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 1);
        CapacitorBlock.Entity capacitor = put(t, 4, 2, 1, Reg.CAPACITOR);
        capacitor.setDial(6, 0);
        across(battery, capacitor);
        double[] seen = new double[1];
        t.runAtTickTime(40, () -> {
            check(t, Math.abs(capacitor.charge() - volts(battery)) < 0.5, "Charged to " + capacitor.charge() + " V of " + volts(battery));
            t.destroyBlock(new BlockPos(1, 2, 1));
            seen[0] = capacitor.charge();
        });
        t.runAtTickTime(70, () -> {
            check(t, Math.abs(capacitor.charge() - seen[0]) < 0.01, "Alone it keeps its charge: " + capacitor.charge() + " V of " + seen[0]);
            var copy = reload(t, capacitor, new CapacitorBlock.Entity(capacitor.getBlockPos(), capacitor.getBlockState()));
            check(t, copy.charge() == capacitor.charge() && Math.abs(copy.farads() - 0.1) < 1e-9, "Charge and size should be saved");
            BlockEntity load = put(t, 7, 2, 1, Reg.RESISTOR);
            ((ResistorBlock.Entity) load).setCode(new ColorCode(1, 0, 1));
            across(capacitor, load);
        });
        // 100 ohms times 0.1 F: after two seconds 82 percent are left
        t.runAtTickTime(110, () -> {
            double left = capacitor.charge() / seen[0];
            check(t, left > 0.80 && left < 0.84, "Left after two seconds: " + left);
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 80)
    public static void moduleMovesRheostat(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 1);
        RheostatBlock.Entity rheostat = put(t, 4, 2, 1, Reg.RHEOSTAT);
        across(battery, rheostat);
        BlockPos module = new BlockPos(4, 2, 2);
        t.setBlock(module, Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.NORTH));
        t.runAtTickTime(8, () -> {
            check(t, rheostat.dial() == 128 && Math.abs(amps(rheostat) - volts(battery) / rheostat.ohms()) < 0.01, "In the middle: " + amps(rheostat) + " A");
            ((ModuleBlock.Entity) t.getBlockEntity(module)).configure(ModuleBlock.RHEOSTAT_OUT, 5);
            board(t, new BlockPos(4, 2, 3), Direction.SOUTH, link(part("const8", 204), "Y", part("bus_out", 5), "A"));
        });
        t.runAtTickTime(30, () -> {
            check(t, rheostat.dial() == 204 && Math.abs(rheostat.ohms() - 200) < 0.01, "The bus says 204, the slider is at " + rheostat.dial());
            check(t, Math.abs(amps(rheostat) - volts(battery) / 200) < 0.01, "200 ohms let through " + amps(rheostat) + " A");
            var copy = reload(t, rheostat, new RheostatBlock.Entity(rheostat.getBlockPos(), rheostat.getBlockState()));
            check(t, copy.dial() == 204 && copy.range() == 1, "The slider should be saved");
            t.succeed();
        });
    }

    /** A processor beside it needs no module. */
    @GameTest(template = ROOM, timeoutTicks = 80)
    public static void processorMovesRheostat(GameTestHelper t) {
        RheostatBlock.Entity rheostat = put(t, 4, 2, 3, Reg.RHEOSTAT);
        Draft d = draft("slider");
        String program = "mov r1, 77\npact r1\nhlt";
        d.add("mcu", 3, 3).text(program).data(Assembler.assemble(program).code());
        CircuitHostEntity board = board(t, new BlockPos(4, 2, 4), Direction.SOUTH, d.design);
        board.energy().receiveEnergy(40_000, false);
        t.succeedWhen(() -> check(t, rheostat.dial() == 77, "PACT 77 should set the slider, it is at " + rheostat.dial()));
    }

    /** Positions from a packet may be anything. */
    @GameTest(template = ROOM)
    public static void dialsStayInRange(GameTestHelper t) {
        for (Supplier<? extends Block> block : List.<Supplier<? extends Block>>of(Reg.ZENER_DIODE, Reg.CAPACITOR, Reg.RHEOSTAT)) {
            Dial dial = (Dial) PartTests.<BlockEntity>put(t, 4, 2, 4, block);
            dial.setDial(Integer.MAX_VALUE, Integer.MAX_VALUE);
            check(t, dial.dial() == dial.dials() - 1, "Highest position of " + dial);
            dial.setDial(Integer.MIN_VALUE, Integer.MIN_VALUE);
            check(t, dial.dial() == 0 && dial.range() == 0, "Lowest position of " + dial);
        }
        t.succeed();
    }
}

package com.cem.create_circuit.client.ponder;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.ContactorBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RheostatBlock;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.WireKind;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static com.cem.create_circuit.client.ponder.Stage.at;

/** Wires, generators, motor, switches, resistor, high voltage and socket. */
final class PowerScenes {

    private PowerScenes() {
    }

    private static void light(Stage s, BlockPos bulb, boolean on) {
        s.scene.world().modifyBlock(bulb, state -> state.setValue(ElectricBulbBlock.LIT, on), false);
        if (on) {
            s.scene.effects().indicateSuccess(bulb);
        }
    }

    static void wires(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "wires", "Hanging wires");
        BlockPos battery = at(3, 1, 1);
        BlockPos bulb = at(0, 1, 1);
        BlockPos connector = at(3, 3, 3);
        BlockPos second = at(0, 1, 3);
        s.show(battery, bulb);
        s.say("Everything electric has a red + and a blue − terminal", util.vector().topOf(battery));
        s.hand(new ItemStack(Reg.COPPER_WIRE.get()), battery);
        s.hand(new ItemStack(Reg.COPPER_WIRE.get()), bulb);
        s.wire(battery, 0, bulb, 0, false);
        s.say("Click two terminals with Copper Wire. One wire alone does nothing...", util.vector().topOf(bulb));
        s.wire(battery, 1, bulb, 1, false).wait(10);
        light(s, bulb, true);
        s.say("...because current has to come back: the circuit must be closed", util.vector().topOf(bulb));
        Vec3 middle = new Vec3(2, 1.75, 1.5);
        s.say("Careful: a bare wire under power hurts whoever touches it", middle);
        s.hand(new ItemStack(Items.DRIED_KELP), middle).cover(battery, bulb, null).wait(10);
        s.hand(new ItemStack(Items.LIGHT_BLUE_DYE), middle).cover(battery, bulb, DyeColor.LIGHT_BLUE);
        s.say("Click it with Dried Kelp to wrap it, and it is safe. Then dye it as you like", middle);
        s.show(at(3, 1, 3), at(3, 2, 3), connector, second);
        s.hand(new ItemStack(Reg.POWER_CORD.get()), connector);
        s.wire(battery, 0, connector, 0, true).wait(10).wire(connector, 0, second, 0, true).wait(10);
        light(s, second, true);
        s.say("A Power Cord hangs both wires at once. Connectors lead it anywhere", util.vector().topOf(connector));
        s.hand(new ItemStack(Reg.CABLE_SCISSORS.get()), second);
        s.say("Cable Scissors take wires off again. Too much current melts them", util.vector().topOf(second));
        s.end();
    }

    static void power(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "power", "Generator and magnets");
        BlockPos generator = at(2, 1, 2);
        BlockPos magnet = at(2, 2, 2);
        BlockPos rectifier = at(2, 1, 0);
        BlockPos battery = at(0, 1, 1);
        BlockPos bulb = at(0, 1, 3);
        s.show(at(4, 1, 2), at(3, 1, 2), generator);
        s.scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 4, 1, 2), 128);
        s.say("The Generator turns rotation into voltage. Faster means more volts", generator);
        s.show(magnet);
        s.say("An Electromagnet with its pole against it raises the voltage", util.vector().topOf(magnet));
        s.say("It needs no wires: it runs on the machine it touches", util.vector().topOf(magnet));
        s.show(rectifier).wire(generator, 0, rectifier, 0, true).wait(10);
        s.say("It gives alternating current, AC. The Rectifier turns it into direct current, DC...", util.vector().topOf(rectifier));
        s.show(battery).wire(rectifier, 2, battery, 0, true).wait(10);
        s.say("...because only DC charges a Workshop Battery. 40 volts AC are enough", util.vector().topOf(battery));
        s.show(bulb).wire(battery, 0, bulb, 0, true).wait(10);
        light(s, bulb, true);
        s.say("The more power is used, the more stress the Generator takes", generator);
        s.end();
    }

    /** Drawings hang behind the blocks, in this plane. */
    private static final double BACK = 4.5;

    static void rectifier(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "rectifier", "From AC to DC");
        BlockPos generator = at(3, 1, 1), rectifier = at(1, 1, 1), battery = at(0, 1, 0);
        s.show(at(4, 1, 1), generator, rectifier).wire(generator, 0, rectifier, 0, true);
        s.scene.world().setKineticSpeed(util.select().fromTo(3, 1, 1, 4, 1, 1), 125);
        wave(s, 5, 2.8, 0, PonderPalette.RED, 280);
        s.say("A Generator gives alternating current, AC: plus and minus swap places all the time", generator);
        s.show(battery).wire(rectifier, 2, battery, 0, true);
        s.say("A Workshop Battery needs direct current, DC, which always flows the same way", util.vector().topOf(battery));

        Vec3 top = new Vec3(2.5, 5.3, BACK), bottom = new Vec3(2.5, 2.3, BACK), minus = new Vec3(4, 3.8, BACK), plus = new Vec3(1, 3.8, BACK);
        Vec3[][] diodes = {{top, plus}, {minus, bottom}, {bottom, plus}, {minus, top}};
        for (Vec3[] d : diodes) {
            diode(s, d[0], d[1], PonderPalette.WHITE, 130);
        }
        s.say("Inside the Rectifier sit four diodes. Each lets current through in one direction only", util.vector().topOf(rectifier));
        for (int i = 0; i < 4; i++) {
            diode(s, diodes[i][0], diodes[i][1], i < 2 ? PonderPalette.GREEN : PonderPalette.WHITE, 115);
        }
        s.say("When the current comes in from above, two of them pass it on...", top);
        for (int i = 0; i < 4; i++) {
            diode(s, diodes[i][0], diodes[i][1], i < 2 ? PonderPalette.WHITE : PonderPalette.GREEN, 140);
        }
        s.say("...and when it comes from below, the other two. It leaves on the same side both times", plus);
        wave(s, 5, 2.8, 0, PonderPalette.RED, 270);
        wave(s, 2.2, 0, 1, PonderPalette.GREEN, 270);
        s.say("So every wave points up, and a capacitor fills the gaps between them", new Vec3(0.4, 4.4, BACK));
        s.scene.overlay().showBigLine(PonderPalette.BLUE, new Vec3(2.2, 4.7, BACK), new Vec3(0, 4.7, BACK), 130);
        s.say("The voltage stays at the peak of the wave: 40 volts AC become 55 volts DC", new Vec3(0.3, 4.7, BACK));
        s.end();
    }

    /** Two swings of a voltage in the air above the blocks; {@code kind} 1 folds the lower halves up. */
    private static void wave(Stage s, double from, double to, int kind, PonderPalette color, int ticks) {
        int steps = 32;
        Vec3 last = null;
        for (int i = 0; i <= steps; i++) {
            double y = Math.sin(i * 4 * Math.PI / steps);
            Vec3 next = new Vec3(from + (to - from) * i / steps, 3.8 + 0.9 * (kind == 1 ? Math.abs(y) : y), BACK);
            if (last != null) {
                s.scene.overlay().showBigLine(color, last, next, ticks);
            }
            last = next;
        }
    }

    /** The symbol of a diode on a line: an arrow that points to a bar. */
    private static void diode(Stage s, Vec3 from, Vec3 to, PonderPalette color, int ticks) {
        Vec3 along = to.subtract(from).normalize().scale(0.25), across = new Vec3(-along.y, along.x, 0);
        Vec3 middle = from.add(to).scale(0.5), tip = middle.add(along), base = middle.subtract(along);
        // Ponder knows a line by its start, so no two may begin at the same point
        Vec3[][] lines = {{middle, from}, {tip, to}, {base.add(across), tip}, {base.subtract(across), base.add(across)},
                {tip.subtract(across.scale(0.01)), base.subtract(across)}, {tip.add(across), tip.subtract(across)}};
        for (Vec3[] line : lines) {
            s.scene.overlay().showBigLine(color, line[0], line[1], ticks);
        }
    }

    static void housing(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "housing", "The Industrial Generator");
        BlockPos rotor = at(3, 2, 3), top = at(3, 3, 3), corner = at(2, 3, 3);
        BlockPos side = at(2, 2, 3);
        BlockPos transformer = at(0, 1, 3), rectifier = at(0, 1, 1), battery = at(2, 1, 0), bulb = at(4, 1, 0);
        var turning = util.select().fromTo(3, 2, 3, 3, 2, 4);
        s.show(at(3, 2, 4), rotor);
        s.scene.world().setKineticSpeed(turning, 128);
        s.say("The rotor of an Industrial Generator makes nothing on its own", rotor);
        s.show(at(2, 1, 3), at(3, 1, 3), at(4, 1, 3), side, at(4, 2, 3), top, at(4, 3, 3));
        s.say("It needs Generator Housing all around, and the corners count too", util.vector().centerOf(corner));
        s.show(corner);
        s.scene.effects().indicateSuccess(rotor);
        s.say("With all eight in place it gives 2 volts for each RPM", util.vector().topOf(top));
        s.show(transformer).wire(side, 0, transformer, 0, true).wait(10);
        s.say("Wires hang on the housing. A Transformer brings 256 volts AC down to 43", util.vector().topOf(transformer));
        s.show(rectifier).wire(transformer, 2, rectifier, 0, true).wait(10);
        s.say("Behind it a Rectifier makes DC for the battery", util.vector().topOf(rectifier));
        s.show(battery, bulb).wire(rectifier, 2, battery, 0, true).wire(battery, 0, bulb, 0, true).wait(10);
        light(s, bulb, true);
        s.say("It gives far more than a Workshop Generator, but asks for a strong shaft", rotor);
        s.end();
    }

    static void utility(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "utility", "The Utility Generator");
        s.scene.scaleSceneView(0.9f);
        BlockPos rotor = at(2, 3, 3), top = at(2, 5, 3);
        BlockPos transformer = at(4, 1, 1), rack = at(2, 1, 1), socket = at(2, 2, 1), motor = at(0, 1, 1);
        var turning = util.select().fromTo(2, 3, 3, 2, 3, 4);
        s.scene.world().showSection(util.select().fromTo(1, 2, 3, 3, 4, 3).add(s.sel(at(2, 3, 4))), Direction.DOWN);
        s.wait(15).say("The rotor of a Utility Generator is three blocks wide", rotor);
        for (int y = 1; y <= 5; y++) {
            var row = y == 1 || y == 5 ? util.select().fromTo(0, y, 3, 4, y, 3) : s.sel(at(0, y, 3)).add(s.sel(at(4, y, 3)));
            s.scene.world().showSection(row, Direction.DOWN);
            s.wait(6);
        }
        s.scene.world().setKineticSpeed(turning, 128);
        s.say("Sixteen Generator Housings close the ring around it", util.vector().topOf(top));
        s.say("It gives 8 volts for each RPM: more than a thousand at 128 RPM", rotor);
        s.show(transformer, rack, socket).wire(top, 0, transformer, 0, WireKind.HIGH_VOLTAGE).wire(transformer, 2, socket, 0, true).wait(10);
        s.scene.effects().indicateSuccess(rack);
        s.say("A Transformer lowers it, and a Power Socket makes FE of it", util.vector().topOf(transformer));
        s.show(motor).wire(top, 0, motor, 0, WireKind.HIGH_VOLTAGE).wait(20);
        s.say("Never connect it to small machines: above 300 volts they smoke and burn...", util.vector().topOf(motor));
        s.scene.effects().emitParticles(motor.getCenter(), s.scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 6, 2);
        s.unwire(motor);
        s.scene.world().destroyBlock(motor);
        s.say("...and at three times that they explode", util.vector().topOf(motor));
        s.end();
    }

    static void motor(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "motor", "The Electric Motor");
        BlockPos battery = at(4, 1, 1);
        BlockPos motor = at(2, 1, 2);
        BlockPos magnet = at(2, 2, 2);
        var turning = util.select().fromTo(0, 1, 2, 2, 1, 2);
        s.show(motor, at(1, 1, 2), at(0, 1, 2), battery);
        s.wire(battery, 0, motor, 0, false).wire(battery, 1, motor, 1, false).wait(5);
        s.scene.world().setKineticSpeed(turning, 96);
        s.scene.effects().rotationSpeedIndicator(motor);
        s.say("A motor needs DC. Set its speed and direction on the panel, up to 128 RPM", motor);
        s.show(magnet, at(2, 1, 3));
        s.say("Every Electromagnet around it makes it stronger", util.vector().topOf(magnet));
        s.scene.world().setKineticSpeed(turning, 0);
        s.unwire(battery, motor).wait(15);
        s.wire(battery, 0, motor, 1, false).wire(battery, 1, motor, 0, false).wait(5);
        s.scene.world().setKineticSpeed(turning, -96);
        s.scene.effects().rotationSpeedIndicator(motor);
        s.say("Swap + and − and it turns the other way", motor);
        s.end();
    }

    static void contactor(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "contactor", "Switching power");
        BlockPos battery = at(2, 1, 4);
        BlockPos contactor = at(2, 1, 2);
        BlockPos bulb = at(2, 1, 0);
        BlockPos lever = at(1, 1, 2);
        s.show(battery, contactor, bulb);
        s.wire(battery, 0, contactor, 2, true).wire(contactor, 0, bulb, 0, true).wait(10);
        s.say("An open Contactor lets no current through", s.flat(contactor));
        s.show(lever);
        s.scene.world().toggleRedstonePower(s.sel(lever));
        s.scene.effects().indicateRedstone(lever);
        s.scene.world().modifyBlock(contactor, state -> state.setValue(ContactorBlock.CLOSED, true), false);
        light(s, bulb, true);
        s.say("Redstone closes it, for example from one of your circuit boards", s.flat(contactor));
        s.scene.world().modifyBlock(contactor, state -> state.setValue(ContactorBlock.CLOSED, false), false);
        light(s, bulb, false);
        s.say("Without the signal it opens again. It protects nothing, that is what the Fuse Box is for", s.flat(contactor));
        s.end();
    }

    static void fuseBox(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "fuse_box", "Protecting wires and machines");
        BlockPos battery = at(2, 1, 4), fuses = at(2, 1, 2), bulb = at(2, 1, 0);
        s.show(battery, fuses, bulb);
        s.wire(battery, 0, fuses, 2, true).wire(fuses, 0, bulb, 0, true).wait(5);
        light(s, bulb, true);
        s.say("Hang the Fuse Box between the source and what you want to protect", s.flat(fuses));
        s.scene.world().modifyBlock(fuses, state -> state.setValue(FuseBoxBlock.CLOSED, false), false);
        light(s, bulb, false);
        s.say("When too much current or voltage comes, it cuts both wires at once", s.flat(fuses));
        s.scene.overlay().showControls(util.vector().topOf(fuses), Pointing.DOWN, 30).rightClick();
        s.wait(12).scene.world().modifyBlock(fuses, state -> state.setValue(FuseBoxBlock.CLOSED, true), false);
        light(s, bulb, true);
        s.wait(20).say("Remove the cause, then click to switch it on again", s.flat(fuses));
        s.scene.overlay().showControls(util.vector().topOf(fuses), Pointing.DOWN, 60).rightClick().whileSneaking();
        s.say("Sneak and click to set the limits, for the voltage and for the current", s.flat(fuses));
        s.end();
    }

    static void powerSwitch(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "switch", "A plain switch");
        BlockPos battery = at(2, 1, 4), lever = at(2, 1, 2), bulb = at(2, 1, 0);
        s.show(battery, lever, bulb);
        s.wire(battery, 0, lever, 2, true).wire(lever, 0, bulb, 0, true).wait(10);
        s.say("A Power Switch joins and parts both wires", s.flat(lever));
        s.scene.overlay().showControls(util.vector().topOf(lever), Pointing.DOWN, 30).rightClick();
        s.wait(12).scene.world().modifyBlock(lever, state -> state.setValue(SwitchBlock.CLOSED, true), false);
        light(s, bulb, true);
        s.wait(20).say("It protects nothing. Where too much can come, take a Fuse Box", s.flat(lever));
        s.end();
    }

    static void resistor(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "resistor", "Resistor and Multimeter");
        BlockPos battery = at(4, 1, 1), resistor = at(2, 1, 2), bulb = at(0, 1, 1);
        s.show(battery, bulb).wire(battery, 1, bulb, 1, false);
        s.show(resistor).wire(battery, 0, resistor, 0, false).wire(resistor, 1, bulb, 0, false).wait(10);
        s.say("A Resistor in one of the wires holds the current back", util.vector().topOf(resistor));
        s.say("Its rings are its value. Yellow and violet are 4 and 7, brown means one more zero: 470 ohms", util.vector().topOf(resistor));
        s.scene.world().modifyBlockEntity(resistor, ResistorBlock.Entity.class, be -> be.show(new ColorCode(2, 2, 2)));
        s.wait(10).say("Click it to choose other rings. Now it has 2200 ohms", util.vector().topOf(resistor));
        s.hand(new ItemStack(Reg.MULTIMETER.get()), battery).wait(20);
        s.say("Touch two terminals with a Multimeter to see the voltage between them", util.vector().topOf(battery));
        s.hand(new ItemStack(Reg.MULTIMETER.get()), resistor).wait(20);
        s.say("Without voltage it shows the resistance, and it beeps if the two are joined", util.vector().topOf(resistor));
        s.say("Sneak and right-click turns its dial: volts, amps or ohms only", util.vector().topOf(resistor));
        s.end();
    }

    static void diode(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "diode", "Diodes and Capacitor");
        BlockPos battery = at(4, 1, 1), diode = at(2, 1, 1), bulb = at(0, 1, 1), zener = at(1, 1, 3), capacitor = at(3, 1, 3);
        s.show(battery, bulb).wire(battery, 1, bulb, 1, false);
        s.show(diode).wire(battery, 0, diode, 0, false).wire(diode, 1, bulb, 0, false).wait(10);
        light(s, bulb, true);
        s.say("A Diode lets current through one way only: towards its ring", util.vector().topOf(diode));
        s.show(zener).say("A Zener Diode also lets go backwards, but only above the voltage you choose. That keeps a voltage steady", util.vector().topOf(zener));
        s.show(capacitor).say("A Capacitor takes in current and gives it back when the voltage drops", util.vector().topOf(capacitor));
        s.end();
    }

    static void rheostat(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "rheostat", "A Rheostat and a computer");
        BlockPos battery = at(4, 1, 1), rheostat = at(2, 1, 1), bulb = at(0, 1, 1), module = at(2, 1, 2), board = at(2, 1, 3);
        s.show(battery, bulb).wire(battery, 1, bulb, 1, false);
        s.show(rheostat).wire(battery, 0, rheostat, 0, false).wire(rheostat, 1, bulb, 0, false).wait(10);
        s.say("A Rheostat is a Resistor with a slider. Click it to move the slider", util.vector().topOf(rheostat));
        slide(s, rheostat, 128, 255);
        light(s, bulb, true);
        s.say("At 255 it lets nearly everything through, at 0 the least", util.vector().topOf(rheostat));
        s.show(module, board).say("An Interface Module set to Rheostat Out moves it for a circuit", module);
        slide(s, rheostat, 255, 0);
        light(s, bulb, false);
        s.wait(20).say("The number on its channel is the position of the slider", util.vector().topOf(rheostat));
        s.end();
    }

    private static void slide(Stage s, BlockPos rheostat, int from, int to) {
        for (int i = 1; i <= 16; i++) {
            int now = from + (to - from) * i / 16;
            s.scene.world().modifyBlockEntityNBT(s.sel(rheostat), RheostatBlock.Entity.class, tag -> tag.putInt("Slider", now));
            s.wait(1);
        }
    }

    static void highVoltage(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "high_voltage", "Transformer and High-Voltage Line");
        BlockPos generator = at(4, 1, 0), up = at(4, 1, 2), first = at(4, 3, 4), second = at(0, 3, 4), down = at(0, 1, 2), bulb = at(0, 1, 0);
        s.show(at(3, 1, 0), generator, up).wire(generator, 0, up, 2, true).wait(10);
        s.scene.world().setKineticSpeed(util.select().fromTo(3, 1, 0, 4, 1, 0), 192);
        s.say("On its low terminals a Transformer steps the voltage up: 48 volts become 192", util.vector().topOf(up));
        s.say("It works only with AC from a generator. The DC of a battery does not pass", util.vector().topOf(up));
        s.scene.overlay().showControls(util.vector().topOf(up), Pointing.DOWN, 60).rightClick();
        s.say("Click it and scroll over a side to change its turns: 16 to 4 make 4 : 1", util.vector().topOf(up));
        s.show(at(4, 1, 4), at(4, 2, 4), first, at(0, 1, 4), at(0, 2, 4), second);
        s.wire(up, 0, first, 0, WireKind.HIGH_VOLTAGE).wire(first, 0, second, 0, WireKind.HIGH_VOLTAGE).wait(10);
        s.say("A High-Voltage Line reaches 64 blocks and stands 4000 volts. Other wires melt above 300", util.vector().topOf(first));
        s.show(down, bulb).wire(second, 0, down, 0, WireKind.HIGH_VOLTAGE).wire(down, 2, bulb, 0, true).wait(10);
        light(s, bulb, true);
        s.say("On its tall terminals it steps the voltage down again", util.vector().topOf(down));
        s.say("High voltage needs less current for the same power, so less is lost on the way", util.vector().topOf(second));
        s.end();
    }

    static void socket(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "socket", "Wires and other machines");
        BlockPos battery = at(3, 1, 1);
        BlockPos rack = at(1, 1, 1);
        BlockPos out = at(1, 2, 1);
        BlockPos dynamo = at(2, 1, 3);
        BlockPos in = at(2, 2, 3);
        s.show(battery, rack, out);
        s.wire(battery, 0, out, 0, true).wait(10);
        s.scene.effects().indicateSuccess(rack);
        s.say("A Power Socket feeds the block it sits on: racks, boards, machines of other mods", util.vector().topOf(out));
        s.show(at(4, 1, 3), at(3, 1, 3), dynamo, in);
        s.scene.world().setKineticSpeed(util.select().fromTo(2, 1, 3, 4, 1, 3), 64);
        s.wire(in, 0, battery, 0, true).wait(10);
        s.say("On something that makes FE it works the other way and feeds the wires", util.vector().topOf(in));
        s.end();
    }
}

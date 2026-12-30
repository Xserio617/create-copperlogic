package com.cem.create_circuit.client.ponder;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.simibubi.create.AllItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Supplier;

import static com.cem.create_circuit.client.ponder.Stage.at;

/** Drawing a circuit and what a board, module, rack, screen and dynamo do. */
final class BoardScenes {

    private BoardScenes() {
    }

    private static Supplier<Design> example(String id) {
        return () -> Examples.get(id);
    }

    /** The first drawing of a new player, step by step. */
    private static Supplier<Design> drawing(int step) {
        return () -> {
            Draft d = new Draft("Lamp", 0, Examples.SOURCE);
            Part key = d.add("switch", 5, 9);
            if (step > 0) {
                Part lamp = d.add("led", 22, 9).param(1);
                if (step > 1) {
                    d.wire(key, "Y", lamp, "A");
                }
            }
            return d.design;
        };
    }

    static void table(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "table", "Drawing your first circuit");
        BlockPos table = at(3, 1, 2);
        BlockPos sheet = at(1, 2, 2);
        s.show(table);
        s.say("Circuits are drawn at the Engineer's Table", table);
        s.show(at(1, 1, 3), at(1, 2, 3));
        s.card(sheet, 0, drawing(0)).show(sheet);
        s.mark(sheet, 5, 9, 3, 1, 60);
        s.say("Place a switch...", sheet);
        s.card(sheet, 0, drawing(1));
        s.mark(sheet, 22, 9, 3, 1, 60);
        s.say("...and a lamp", sheet);
        s.card(sheet, 0, drawing(2));
        s.mark(sheet, 5, 9, 20, 1, 80);
        s.say("Drag from pin to pin to connect them", sheet);
        s.panel(sheet, 0, 1, 1);
        s.scene.effects().indicateSuccess(sheet);
        s.say("The drawing is alive: click the switch and the lamp lights up", sheet);
        s.end();
    }

    private static Supplier<Design> firstLed(int step) {
        return () -> {
            Draft d = new Draft("Battery and LED", 0, Examples.SOURCE);
            Part battery = d.add("battery", 3, 8).rot(1);
            if (step > 0) {
                Part led = d.add("diode_led", 22, 8).rot(1);
                if (step > 1) {
                    Part ohms = d.add("resistor", 10, 2).param(330);
                    d.wire(battery, "+", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", battery, "-");
                }
            }
            return d.design;
        };
    }

    static void volts(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "volts", "Resistors, LEDs and transistors");
        s.scene.scaleSceneView(1.8f);
        BlockPos sheet = at(2, 2, 2);
        s.show(at(2, 1, 3), at(2, 2, 3));
        s.card(sheet, 0, firstLed(0)).show(sheet);
        s.mark(sheet, 3, 8, 3, 5, 60);
        s.say("The Volts tab has real components, like this battery", sheet);
        s.card(sheet, 0, firstLed(1), 0);
        s.mark(sheet, 22, 8, 3, 5, 60);
        s.say("An LED needs a resistor, or it burns out", sheet);
        s.card(sheet, 0, firstLed(2), 0);
        s.mark(sheet, 10, 2, 5, 3, 60);
        s.panel(sheet, 0, 170);
        s.scene.effects().indicateSuccess(sheet);
        s.say("Current flows from plus through both and back to minus", sheet);
        s.card(sheet, 0, example("transistor_nand"), 0, 0, 1).wait(10);
        s.say("Gates understand volts as well: two transistors make a NAND gate", sheet);
        s.panel(sheet, 0, 1, 0, 1).wait(20);
        s.panel(sheet, 0, 1, 1, 0);
        s.say("Only when both switches are on does the lamp go out", sheet);
        s.end();
    }

    static void board(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "board", "Using a circuit board");
        BlockPos board = at(2, 1, 2);
        BlockPos key = at(0, 1, 2);
        BlockPos lamp = at(3, 1, 2);
        s.card(board, 0, example("door_timer")).show(board);
        s.say("A board works as soon as it is placed", s.flat(board));
        s.show(at(1, 1, 2), key, lamp);
        s.say("Each edge can take in or give out redstone, whatever the drawing says", s.flat(at(1, 1, 2)));
        Selection wires = util.select().fromTo(0, 1, 2, 1, 1, 2);
        s.hand(ItemStack.EMPTY, key);
        s.scene.world().toggleRedstonePower(wires);
        s.scene.effects().indicateRedstone(key);
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.panel(board, 0, 1, 1, 1, 1).wait(20);
        s.scene.world().toggleRedstonePower(wires);
        s.panel(board, 0, 0, 1, 1, 1);
        s.say("This one keeps the lamp on for five seconds after a press", util.vector().topOf(lamp));
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.panel(board, 0, 0, 0, 0, 0).wait(15);
        BlockPos wall = at(1, 2, 3);
        s.show(at(1, 1, 4), at(1, 2, 4));
        s.card(wall, 0, example("blinker"), 1, 1, 1, 1).show(wall);
        s.say("Boards also hang on walls and ceilings", wall);
        for (int i = 0; i < 4; i++) {
            s.panel(wall, 0, 1, i % 2, i % 2, i % 2).wait(10);
        }
        s.end();
    }

    private static Supplier<Design> filler() {
        return () -> {
            Draft d = new Draft("Filler", 0, Examples.SOURCE);
            Part in = d.add("bus_in", 2, 7);
            Part level = d.add("hysteresis", 10, 6).param(30 | 90 << 8);
            Part not = d.add("not", 18, 6);
            Part led = d.add("led", 27, 3).param(2);
            Part out = d.add("rs_out", 27, 9);
            Part show = d.add("hex", 10, 13);
            d.wire(in, "Y", level, "A").wire(level, "Y", not, "A").wire(not, "Y", led, "A").wire(not, "Y", out, "A")
                    .wire(in, "Y", show, "A");
            return d.design;
        };
    }

    static void module(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "module", "Reading machines from a distance");
        BlockPos store = at(4, 1, 3);
        BlockPos module = at(3, 1, 3);
        BlockPos board = at(1, 1, 2);
        BlockPos lamp = at(2, 1, 2);
        s.show(store, module);
        s.say("An Interface Module reads the machine or storage it is attached to", module);
        s.show(at(2, 1, 3), at(1, 1, 3));
        s.say("Ribbon Cable carries the reading...", at(1, 1, 3));
        s.card(board, 0, filler(), 20, 0, 1, 1, 1, 20).show(board, lamp);
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.say("...to a board that decides what to do", s.flat(board));
        s.say("Below 30 percent it asks for more", util.vector().topOf(lamp));
        s.hand(new ItemStack(Items.WHEAT), store);
        for (int level = 40; level <= 100; level += 20) {
            boolean full = level > 90;
            s.panel(board, 0, level, full ? 1 : 0, full ? 0 : 1, full ? 0 : 1, full ? 0 : 1, level).wait(8);
        }
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.scene.effects().indicateSuccess(store);
        s.say("At 90 percent it stops", util.vector().topOf(lamp));
        s.end();
    }

    static void gauge(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "gauge", "Reading a gauge");
        BlockPos tank = at(4, 1, 2), near = at(4, 1, 1), module = at(4, 1, 3), far = at(0, 1, 3);
        s.show(tank, near);
        needle(s, near, 80);
        s.say("A Gauge reads the block it is fixed to. Here it shows how full the tank is", near);
        s.show(module);
        s.say("For a tank far away, put an Interface Module on the tank...", module);
        s.show(at(3, 1, 3), at(2, 1, 3), at(1, 1, 3), far);
        needle(s, far, 80);
        s.say("...and let the Gauge show the same channel of the Ribbon Cable", far);
        for (int level = 60; level >= 20; level -= 20) {
            needle(s, near, level);
            needle(s, far, level);
            s.wait(20);
        }
        s.say("Both show the same", far);
        s.end();
    }

    private static void needle(Stage s, BlockPos pos, int level) {
        s.scene.world().modifyBlockEntity(pos, DashboardGaugeBlock.Entity.class,
                be -> be.show(DashboardGaugeBlock.Source.FLUID, 100, level));
    }

    static void gaugePanel(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "gauge_panel", "Three dials on a panel");
        BlockPos tank = at(4, 1, 2), near = at(4, 1, 1), module = at(4, 1, 3), far = at(0, 1, 3), board = at(2, 1, 2);
        s.show(tank, near);
        needle(s, near, GaugePanelBlock.RED, DashboardGaugeBlock.Source.FLUID, 80);
        s.say("A Gauge Panel is flat and fits on a wall, the floor or a tank. The red needle shows how full the tank is", near);
        s.hand(ItemStack.EMPTY, near);
        s.say("Right-click a dial to choose what its needle shows", near);
        s.show(module);
        s.say("For a tank far away, put an Interface Module on the tank...", module);
        s.show(at(3, 1, 3), at(2, 1, 3), at(1, 1, 3), far);
        needle(s, far, GaugePanelBlock.RED, DashboardGaugeBlock.Source.CHANNEL, 80);
        s.say("...and let a needle show the same channel of the Ribbon Cable", s.flat(far));
        s.card(board, 0, filler(), 20, 0, 1, 1, 1, 20).show(board);
        s.say("A board can move all four needles over one cable, each on a channel of its own", s.flat(board));
        for (int i = 0; i < 4; i++) {
            needle(s, far, GaugePanelBlock.LEFT, DashboardGaugeBlock.Source.CHANNEL, 30 + i * 20);
            needle(s, far, GaugePanelBlock.BLACK, DashboardGaugeBlock.Source.CHANNEL, 20 + i * 10);
            needle(s, far, GaugePanelBlock.RIGHT, DashboardGaugeBlock.Source.CHANNEL, 90 - i * 25);
            s.wait(20);
        }
        s.say("The large dial has a red and a black needle, the small ones have one each", s.flat(far));
        s.end();
    }

    private static void needle(Stage s, BlockPos pos, int hand, DashboardGaugeBlock.Source source, int value) {
        s.scene.world().modifyBlockEntity(pos, GaugePanelBlock.Entity.class, be -> be.show(hand, source, 100, value));
    }

    static void speaker(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "speaker", "Music from a speaker");
        BlockPos board = at(1, 1, 2), speaker = at(3, 1, 2);
        s.show(speaker);
        s.say("A Speaker plays the sounds of note blocks", speaker);
        BlockPos battery = at(1, 1, 0);
        s.show(battery).wire(battery, 0, speaker, 0, true).wait(10);
        s.say("Its inputs are on the back: the wires bring power, 12 volts or more...", speaker);
        s.show(at(2, 1, 2));
        s.say("...and Ribbon Cable brings the notes", s.flat(at(2, 1, 2)));
        s.card(board, 0, filler(), 20, 0, 1, 1, 1, 20).show(board);
        s.say("A board sends the note over Ribbon Cable: 1 is low, 25 is high", s.flat(board));
        for (int i = 0; i < 5; i++) {
            s.scene.effects().emitParticles(speaker.getCenter().add(0.7, 0.2, 0),
                    s.scene.effects().simpleParticleEmitter(ParticleTypes.NOTE, new Vec3(i / 5.0, 0, 0)), 1, 1);
            s.wait(8);
        }
        s.hand(ItemStack.EMPTY, speaker);
        s.say("Right-click it for the instrument and how far it is heard", speaker);
        s.end();
    }

    static void remote(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "remote", "A remote with one button");
        BlockPos lamp = at(2, 1, 2), link = at(2, 2, 2);
        s.show(lamp, link);
        s.hand(new ItemStack(Reg.REMOTE.get()), link);
        s.say("Click a Redstone Link, and the Remote takes over its frequency", link);
        Selection both = util.select().fromTo(lamp, link);
        s.scene.world().toggleRedstonePower(both);
        s.scene.effects().indicateRedstone(link);
        s.say("It sends for as long as you hold right click", lamp);
        s.scene.world().toggleRedstonePower(both);
        s.wait(20);
        s.end();
    }

    static void rack(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "rack", "Many boards in one block");
        BlockPos rack = at(2, 1, 2);
        s.show(rack);
        String[] cards = {"gate_cpu", "register8", "gate_alu", "decoder3"};
        for (int i = 0; i < cards.length; i++) {
            if (i == 0) {
                s.hand(new ItemStack(Reg.DRILLED_PCB.get()), rack);
            }
            s.card(rack, i * 2, example(cards[i]), i % 2).wait(6);
        }
        s.say("A Circuit Rack holds eight boards", rack);
        s.say("They all share the same data lines, without any wiring between them", rack);
        s.show(at(3, 1, 2), at(3, 2, 2));
        for (int i = 0; i < 6; i++) {
            s.panel(rack, i % 4 * 2, i % 2).wait(4);
        }
        s.say("Ribbon Cable adds screens, keyboards, modules and more racks", util.vector().topOf(at(3, 2, 2)));
        s.end();
    }

    static void screen(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "screen", "Screen and keyboard");
        BlockPos keys = at(2, 1, 2);
        BlockPos rack = at(0, 1, 3);
        Selection screens = util.select().fromTo(1, 1, 3, 3, 2, 3);
        // the blocks only find each other on the server
        s.scene.world().modifyBlockEntityNBT(screens, ScreenBlock.Entity.class, t -> {
            t.putLong("Origin", at(3, 2, 3).asLong());
            t.putInt("Columns", 3);
            t.putInt("Rows", 2);
        });
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 2; y++) {
                boolean left = x < 3, right = x > 1, up = y < 2;
                s.scene.world().modifyBlock(at(x, y, 3), b -> b.setValue(ScreenBlock.LEFT, left).setValue(ScreenBlock.RIGHT, right)
                        .setValue(ScreenBlock.UP, up).setValue(ScreenBlock.DOWN, !up), false);
            }
        }
        s.scene.world().showSection(screens, Direction.DOWN);
        s.wait(12);
        s.say("Screens placed side by side join into one large screen", at(1, 2, 3));
        s.card(rack, 0, example("computer"), 1).show(rack);
        s.say("Blocks that touch are connected; Ribbon Cable covers longer distances", util.vector().topOf(rack));
        s.show(keys);
        s.hand(ItemStack.EMPTY, keys);
        String text = "> HELLO WORLD";
        for (int i = 3; i <= text.length(); i++) {
            print(s, text.substring(0, i));
            s.wait(3);
        }
        s.say("What you type goes to the boards, and they answer on the screen", at(1, 2, 3));
        s.say("A processor on a board runs programs you write in Wrench, a simple language", util.vector().topOf(rack));
        s.end();
    }

    private static void print(Stage s, String line) {
        s.scene.world().modifyBlockEntity(at(3, 2, 3), ScreenBlock.Entity.class, be -> {
            byte[] page = new byte[Sim.COLS * Sim.ROWS];
            Arrays.fill(page, (byte) ' ');
            byte[] t = line.getBytes(StandardCharsets.US_ASCII);
            System.arraycopy(t, 0, page, 0, t.length);
            be.accept(false, page);
        });
    }

    static void dynamo(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "dynamo", "Power for large circuits");
        BlockPos dynamo = at(2, 1, 2);
        BlockPos rack = at(2, 1, 1);
        s.card(rack, 1, example("gate_cpu")).card(rack, 3, example("gate_alu")).show(rack);
        s.say("Small circuits run on their own battery; large ones need power", rack);
        s.show(dynamo, at(3, 1, 2), at(4, 1, 2));
        s.scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 4, 1, 2), 64);
        s.scene.effects().rotationSpeedIndicator(at(3, 1, 2));
        s.say("The Workshop Dynamo turns rotation into power", dynamo);
        s.panel(rack, 1, 1).panel(rack, 3, 1);
        s.scene.effects().indicateSuccess(rack);
        s.say("It feeds the blocks next to it. The faster it turns, the more it makes", dynamo);
        s.end();
    }

    static void rule(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "rule", "A rule instead of a circuit");
        BlockPos table = at(4, 1, 3);
        BlockPos store = at(2, 1, 3);
        BlockPos card = at(2, 1, 2);
        BlockPos lamp = at(3, 1, 2);
        s.show(table);
        s.hand(new ItemStack(Reg.TRANSFER_PAPER.get()), table);
        s.say("Pick a rule at the Engineer's Table, print it and make a board of it", table);
        s.show(store);
        s.rules(card, Rules.TEMPLATES.getFirst().rules()).show(card, lamp);
        s.say("Hang the board on the store it should watch", util.vector().blockSurface(card, Direction.NORTH));
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.scene.effects().indicateRedstone(lamp);
        s.say("Below 20 percent it switches your machine on...", util.vector().topOf(lamp));
        s.hand(new ItemStack(Items.WHEAT), store).wait(20);
        s.scene.world().toggleRedstonePower(s.sel(lamp));
        s.scene.effects().indicateSuccess(store);
        s.say("...and at 90 percent off again", util.vector().topOf(lamp));
        s.scene.overlay().showControls(util.vector().topOf(card), Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
        s.say("Look through Goggles to see why it is on or off", util.vector().blockSurface(card, Direction.NORTH));
        s.end();
    }
}

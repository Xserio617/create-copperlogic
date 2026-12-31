package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.CircuitScreen;
import com.cem.create_circuit.client.guide.GuidePage.Callout;
import com.cem.create_circuit.client.guide.GuidePage.CodeBlock;
import com.cem.create_circuit.client.guide.GuidePage.Element;
import com.cem.create_circuit.client.guide.GuidePage.ExampleCard;
import com.cem.create_circuit.client.guide.GuidePage.Heading;
import com.cem.create_circuit.client.guide.GuidePage.ItemStrip;
import com.cem.create_circuit.client.guide.GuidePage.Link;
import com.cem.create_circuit.client.guide.GuidePage.LiveCircuit;
import com.cem.create_circuit.client.guide.GuidePage.Paragraph;
import com.cem.create_circuit.client.guide.GuidePage.PartCard;
import com.cem.create_circuit.client.guide.GuidePage.StepStrip;
import com.cem.create_circuit.client.guide.GuidePage.Table;
import com.cem.create_circuit.client.guide.GuidePage.Title;
import com.cem.create_circuit.compat.Compat;
import com.cem.create_circuit.logic.Autopilots;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Lessons;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** All topics and chapters of the Engineer's Handbook, with the catalogs of parts and ready boards. */
final class GuideChapters {

    /**
     * @param elements what the chapter shows first
     * @param details  every number and table, behind a link; empty if there is nothing more
     */
    record Chapter(String id, String titleKey, Supplier<ItemStack> icon, List<Element> elements, List<Element> details) {
        Chapter(String id, String titleKey, List<Element> elements) {
            this(id, titleKey, () -> ItemStack.EMPTY, elements, List.of());
        }
    }

    /** One of the main topics. Its picture is book/subject_id, the small one on its bookmark book/mini_id. */
    record Subject(String id, int color, List<Chapter> chapters) {
        String key() {
            return "guide.create_circuit.subject." + id;
        }
    }

    private GuideChapters() {
    }

    private static Supplier<ItemStack> item(Supplier<? extends Item> item) {
        return () -> new ItemStack(item.get());
    }

    private static Supplier<ItemStack> stack(Item item) {
        return () -> new ItemStack(item);
    }

    static List<Subject> build() {
        return List.of(
                new Subject("start", 0xFFE8B04A, List.of(
                        shown(chStart(), item(Reg.TABLE_ITEM), Scenes.first()),
                        shown(chFabrication(), item(Reg.PATTERNED_PLATE), Scenes.make()),
                        shown(chTroubleshooting(), item(Reg.MULTIMETER), Scenes.trouble()))),
                new Subject("electric", 0xFFE0705A, List.of(
                        shown(chPower(), item(Reg.DYNAMO_ITEM), Scenes.dynamo()),
                        shown(chWiring(), item(Reg.POWER_CORD), Scenes.loop(), Scenes.generator(), Scenes.motor()),
                        shown(chMeasure(), item(Reg.VOLTMETER_ITEM), Scenes.meter(), Scenes.line()),
                        shown(chVolts(), item(Reg.RESISTOR_ITEM), Scenes.led()))),
                new Subject("automation", 0xFFD08A50, automation()),
                new Subject("circuits", 0xFF6FBF8A, List.of(
                        shown(chGates(), item(Reg.PARTS_LOGIC), Scenes.gates()),
                        shown(chMemory(), stack(Items.CLOCK), Scenes.memory()),
                        shown(chChips(), item(Reg.PARTS_ADVANCED), Scenes.chip()),
                        partCatalog(),
                        exampleCatalog())),
                new Subject("computer", 0xFF6FA8CC, List.of(
                        shown(chBuses(), item(Reg.CABLE_ITEM), Scenes.cable()),
                        shown(chScreens(), item(Reg.SCREEN_ITEM), Scenes.screen()),
                        shown(chWrench(), AllItems.WRENCH::asStack, Scenes.program()),
                        shown(chProcessor(), item(Reg.MODULE_ITEM), Scenes.processor()),
                        shown(chComputer(), item(Reg.RACK_ITEM), Scenes.ladder()))),
                new Subject("advanced", 0xFF9C7FD0, Advanced.chapters())
        );
    }

    private static List<Chapter> automation() {
        List<Chapter> all = new ArrayList<>(List.of(
                shown(chRedstone(), stack(Items.REDSTONE), Scenes.redstone()),
                shown(chSensors(), stack(Items.OBSERVER), Scenes.sensor()),
                shown(chLinks(), AllBlocks.REDSTONE_LINK::asStack, Scenes.air()),
                shown(chAutomation(), AllItems.BELT_CONNECTOR::asStack, Scenes.belt()),
                shown(chCompat(), AllBlocks.DISPLAY_LINK::asStack, Scenes.friends())));
        if (Compat.AERONAUTICS) {
            all.add(shown(chVehicles(), Scenes.PROPELLER, Scenes.vehicles()));
        }
        return all;
    }

    /** The moving pictures come first, then a circuit to play with; the long texts wait behind a link. */
    private static Chapter shown(Chapter text, Supplier<ItemStack> icon, Scene... scenes) {
        List<Element> first = new ArrayList<>(), rest = new ArrayList<>(text.elements);
        first.add(new Title(text.titleKey, icon));
        first.add(new Link(Link.To.DETAILS, text.id, "part/chip", "guide.create_circuit.book.details", "guide.create_circuit.book.details.d"));
        first.addAll(List.of(scenes));
        text.elements.stream().filter(LiveCircuit.class::isInstance).findFirst().ifPresent(live -> {
            first.add(live);
            rest.remove(live);
        });
        return new Chapter(text.id, text.titleKey, icon, first, rest);
    }

    private static Chapter chStart() {
        return new Chapter("start", "guide.create_circuit.ch.start", List.of(
                new Heading("guide.create_circuit.start.h1"),
                new Paragraph("guide.create_circuit.start.p1"),
                new ItemStrip(List.of(
                        item(Reg.TABLE_ITEM),
                        item(Reg.PCB_DESIGN),
                        item(Reg.COPPER_CLAD_PLATE),
                        () -> Reg.example("lamp")
                )),
                new Heading("guide.create_circuit.start.h2"),
                new Paragraph("guide.create_circuit.start.steps"),
                new LiveCircuit(new LiveCircuitWidget("lamp"), "guide.create_circuit.start.demo"),
                new Callout("guide.create_circuit.start.tip")
        ));
    }

    private static Chapter chFabrication() {
        return new Chapter("fabrication", "guide.create_circuit.ch.fabrication", List.of(
                new Heading("guide.create_circuit.fab.h0"),
                new Paragraph("guide.create_circuit.fab.basin"),
                new ItemStrip(List.of(AllBlocks.MECHANICAL_PRESS::asStack, AllBlocks.MECHANICAL_MIXER::asStack,
                        AllBlocks.BASIN::asStack, item(Reg.ETCHING_ACID.bucket), item(Reg.SPENT_ACID.bucket))),
                new StepStrip(item(Reg.COPPER_CLAD_PLATE), item(Reg.PCB_DESIGN), item(Reg.PATTERNED_PLATE),
                        "guide.create_circuit.fab.s1"),
                new StepStrip(item(Reg.PATTERNED_PLATE), item(Reg.ETCHING_ACID.bucket), item(Reg.BLANK_PCB),
                        "guide.create_circuit.fab.s2"),
                new Callout("guide.create_circuit.fab.waste"),
                new Heading("guide.create_circuit.fab.h1"),
                new Paragraph("guide.create_circuit.fab.intro"),
                new StepStrip(item(Reg.BLANK_PCB), item(Reg.HAND_DRILL), item(Reg.DRILLED_PCB),
                        "guide.create_circuit.fab.s3"),
                new StepStrip(item(Reg.DRILLED_PCB), item(Reg.PARTS_BASIC), item(Reg.DRILLED_PCB),
                        "guide.create_circuit.fab.s4"),
                new StepStrip(item(Reg.DRILLED_PCB), item(Reg.SOLDERING_IRON), () -> Reg.example("lamp"),
                        "guide.create_circuit.fab.s5"),
                new Heading("guide.create_circuit.fab.h2"),
                new StepStrip(item(Reg.PATTERNED_PLATE), item(Reg.IRON_TOOL), item(Reg.COPPER_CLAD_PLATE),
                        "guide.create_circuit.fab.clean"),
                new Paragraph("guide.create_circuit.fab.refill"),
                new ItemStrip(List.of(
                        item(Reg.HAND_DRILL), item(Reg.DRILL_BIT),
                        item(Reg.SOLDERING_IRON), item(Reg.SOLDER)
                )),
                new Heading("guide.create_circuit.fab.h3"),
                new Table(
                        List.of("guide.create_circuit.tbl.machine", "guide.create_circuit.tbl.makes"),
                        List.of(
                                List.of("guide.create_circuit.fab.m1", "guide.create_circuit.fab.m1.d"),
                                List.of("guide.create_circuit.fab.m2", "guide.create_circuit.fab.m2.d"),
                                List.of("guide.create_circuit.fab.m3", "guide.create_circuit.fab.m3.d"),
                                List.of("guide.create_circuit.fab.m4", "guide.create_circuit.fab.m4.d")
                        ),
                        true, true
                )
        ));
    }

    private static Chapter chPower() {
        return new Chapter("power", "guide.create_circuit.ch.power", List.of(
                new Heading("guide.create_circuit.power.h1"),
                new Paragraph("guide.create_circuit.power.free"),
                new ItemStrip(List.of(item(Reg.DYNAMO_ITEM), item(Reg.RACK_ITEM), () -> Reg.example("blinker"))),
                new Heading("guide.create_circuit.power.h2"),
                new Paragraph("guide.create_circuit.power.dynamo"),
                new Table(
                        List.of("guide.create_circuit.tbl.rpm", "guide.create_circuit.tbl.stress", "guide.create_circuit.tbl.output"),
                        List.of(
                                List.of("32 RPM", "1152 SU", "8 FE/t"),
                                List.of("64 RPM", "2304 SU", "16 FE/t"),
                                List.of("128 RPM", "4608 SU", "32 FE/t"),
                                List.of("256 RPM", "9216 SU", "64 FE/t")
                        ),
                        true, false
                ),
                new Heading("guide.create_circuit.power.h3"),
                new Paragraph("guide.create_circuit.power.mods"),
                new Callout("guide.create_circuit.power.outage")
        ));
    }

    // Wires, generator, motor
    private static Chapter chWiring() {
        String g = "guide.create_circuit.wiring.", m = "guide.create_circuit.machines.";
        return new Chapter("wiring", "guide.create_circuit.ch.wiring", List.of(
                new Heading(g + "h1"),
                new Paragraph(g + "loop"),
                new ItemStrip(List.of(item(Reg.POWER_CORD), item(Reg.COPPER_WIRE), item(Reg.CONNECTOR_ITEM), item(Reg.CABLE_SCISSORS))),
                new Paragraph(g + "wire"),
                new Paragraph(g + "bare"),
                new Paragraph(g + "turn"),
                new Callout(g + "first"),
                new Heading(g + "h2"),
                new Paragraph(g + "generator"),
                new ItemStrip(List.of(item(Reg.ALTERNATOR_ITEM), item(Reg.COPPER_COIL_ITEM), item(Reg.BATTERY_ITEM))),
                new Table(
                        List.of("guide.create_circuit.tbl.rpm", g + "m0", g + "m2", g + "m4"),
                        List.of(
                                List.of("64 RPM", "16 V", "36 V", "61 V"),
                                List.of("128 RPM", "32 V", "78 V", "126 V"),
                                List.of("256 RPM", "64 V", "159 V", "255 V")
                        ),
                        true, false
                ),
                new Heading(g + "ac.h"),
                new Paragraph(g + "ac"),
                new GuidePage.Waves(g + "ac."),
                new Paragraph(g + "ac.rectifier"),
                new ItemStrip(List.of(item(Reg.ALTERNATOR_ITEM), item(Reg.RECTIFIER_ITEM), item(Reg.BATTERY_ITEM))),
                new Paragraph(g + "ac.peak"),
                new Table(
                        List.of(g + "ac.who", g + "ac.blocks"),
                        List.of(
                                List.of(g + "ac.only_ac", g + "ac.list_ac"),
                                List.of(g + "ac.only_dc", g + "ac.list_dc"),
                                List.of(g + "ac.both", g + "ac.list_both")
                        ),
                        true, true
                ),
                new Callout(g + "ac.honest"),
                new Paragraph(g + "battery"),
                new Heading(m + "h1"),
                new Paragraph(m + "grow"),
                new ItemStrip(List.of(item(Reg.BATTERY_ITEM), item(Reg.INDUSTRIAL_BATTERY_ITEM))),
                new Table(
                        List.of(m + "kind", m + "volts", m + "stands"),
                        List.of(
                                List.of(m + "workshop", "44 - 52", "300 V"),
                                List.of(m + "industrial", "220 - 260", "1000 V")
                        ),
                        true, true
                ),
                new Paragraph(m + "charge"),
                new Heading(g + "big.h"),
                new Paragraph(g + "big"),
                new ItemStrip(List.of(item(Reg.INDUSTRIAL_GENERATOR_ITEM), item(Reg.UTILITY_GENERATOR_ITEM), item(Reg.HOUSING_ITEM), item(Reg.RECTIFIER_ITEM))),
                new Table(
                        List.of(g + "big.name", g + "big.volts", g + "big.su"),
                        List.of(
                                List.of(g + "big.n1", "32 - 126 V", "144"),
                                List.of(g + "big.n2", "256 V", "96"),
                                List.of(g + "big.n3", "1024 V", "72")
                        ),
                        true, true
                ),
                new Paragraph(g + "big.converter"),
                new Callout(g + "big.danger"),
                new Heading(g + "h3"),
                new Paragraph(g + "motor"),
                new ItemStrip(List.of(item(Reg.MOTOR_ITEM), item(Reg.COPPER_COIL_ITEM))),
                new Paragraph(g + "magnet"),
                new Heading(m + "h2"),
                new Paragraph(m + "how"),
                new ItemStrip(List.of(item(Reg.ELECTRIC_MIXER_ITEM), item(Reg.ELECTRIC_SAW_ITEM), item(Reg.HYDRAULIC_PRESS_ITEM), item(Reg.ELECTRIC_DEPLOYER_ITEM), item(Reg.ELECTRIC_GRINDER_ITEM))),
                new Table(
                        List.of(m + "name", m + "does", m + "power"),
                        List.of(
                                List.of(m + "mixer", m + "mixer.d", "514 W"),
                                List.of(m + "saw", m + "saw.d", "514 W"),
                                List.of(m + "grinder", m + "grinder.d", "514 W"),
                                List.of(m + "press", m + "press.d", "642 W"),
                                List.of(m + "deployer", m + "deployer.d", "34 W")
                        ),
                        true, true
                ),
                new Paragraph(m + "cube"),
                new Paragraph(m + "rosin"),
                new ItemStrip(List.of(item(Reg.ROSIN_FLUX), item(Reg.MOLTEN_ROSIN.bucket), item(Reg.HYDRAULIC_PRESS_ITEM))),
                new Paragraph(m + "heater"),
                new ItemStrip(List.of(item(Reg.ELECTRIC_HEATER_ITEM))),
                new Heading(m + "h3"),
                new Paragraph(m + "raw"),
                new ItemStrip(Reg.MATERIALS.stream().map(GuideChapters::item).toList()),
                new Table(
                        List.of(m + "item", m + "made"),
                        List.of(
                                List.of("item.create_circuit.silica_powder", m + "raw.silica"),
                                List.of("item.create_circuit.silicon", m + "raw.silicon"),
                                List.of("item.create_circuit.silicon_wafer", m + "raw.wafer"),
                                List.of("item.create_circuit.microchip", m + "raw.chip"),
                                List.of("item.create_circuit.bakelite", m + "raw.bakelite"),
                                List.of("item.create_circuit.steel_ingot", m + "raw.steel"),
                                List.of("item.create_circuit.enameled_wire", m + "raw.wire"),
                                List.of("item.create_circuit.laminated_core", m + "raw.core"),
                                List.of("item.create_circuit.winding", m + "raw.winding"),
                                List.of("item.create_circuit.carbon_brush", m + "raw.brush")
                        ),
                        true, true
                ),
                new Heading(g + "h4"),
                new Paragraph(g + "contactor"),
                new Paragraph(g + "fuse"),
                new ItemStrip(List.of(item(Reg.CONTACTOR_ITEM), item(Reg.FUSE_BOX_ITEM), item(Reg.SOCKET_ITEM), item(Reg.BULB_ITEM))),
                new Paragraph(g + "socket"),
                new Heading(g + "h5"),
                new Table(
                        List.of("guide.create_circuit.tbl.issue", "guide.create_circuit.tbl.cause"),
                        List.of(
                                List.of(g + "t1", g + "t1.d"),
                                List.of(g + "t2", g + "t2.d"),
                                List.of(g + "t3", g + "t3.d"),
                                List.of(g + "t4", g + "t4.d"),
                                List.of(g + "t5", g + "t5.d")
                        ),
                        true, true
                )
        ));
    }

    // Multimeter, resistor, high voltage, transformer, protection
    private static Chapter chMeasure() {
        String g = "guide.create_circuit.measure.";
        return new Chapter("measure", "guide.create_circuit.ch.measure", List.of(
                new Heading(g + "h1"),
                new Paragraph(g + "meter"),
                new ItemStrip(List.of(item(Reg.MULTIMETER), item(Reg.RESISTOR_ITEM), item(Reg.SWITCH_ITEM), item(Reg.CONTACTOR_ITEM), item(Reg.FUSE_BOX_ITEM))),
                new Callout(g + "dead"),
                new Heading(g + "gauges.h"),
                new Paragraph(g + "gauges"),
                new ItemStrip(List.of(item(Reg.VOLTMETER_ITEM), item(Reg.AMMETER_ITEM))),
                new Heading(g + "h2"),
                new Paragraph(g + "ohm"),
                new Paragraph(g + "rings"),
                new Table(
                        List.of(g + "c.color", g + "c.digit", g + "c.times"),
                        List.of(
                                List.of(g + "c.black", "0", "×1"),
                                List.of(g + "c.brown", "1", "×10"),
                                List.of(g + "c.red", "2", "×100"),
                                List.of(g + "c.orange", "3", "×1k"),
                                List.of(g + "c.yellow", "4", "×10k"),
                                List.of(g + "c.green", "5", "×100k"),
                                List.of(g + "c.blue", "6", "-"),
                                List.of(g + "c.violet", "7", "-"),
                                List.of(g + "c.grey", "8", "-"),
                                List.of(g + "c.white", "9", "-"),
                                List.of(g + "c.gold", "-", "×0.1")
                        ),
                        true, true
                ),
                new Heading(g + "parts.h"),
                new ItemStrip(List.of(item(Reg.DIODE_ITEM), item(Reg.ZENER_DIODE_ITEM), item(Reg.CAPACITOR_ITEM), item(Reg.RHEOSTAT_ITEM))),
                new Paragraph(g + "diode"),
                new Paragraph(g + "zener"),
                new Paragraph(g + "capacitor"),
                new Paragraph(g + "rheostat"),
                new Callout(g + "rheostat.computer"),
                new Heading(g + "h3"),
                new Paragraph(g + "why"),
                new Table(
                        List.of(g + "w.kind", g + "w.volts", g + "w.reach"),
                        List.of(
                                List.of(g + "w.thin", "300 V", g + "w.b24"),
                                List.of(g + "w.line", "4000 V", g + "w.b64")
                        ),
                        true, true
                ),
                new ItemStrip(List.of(item(Reg.HIGH_VOLTAGE_LINE), item(Reg.INSULATOR_ITEM), item(Reg.TRANSFORMER_ITEM), item(Reg.RECTIFIER_ITEM))),
                new Paragraph(g + "line"),
                new Heading(g + "h4"),
                new Paragraph(g + "trafo"),
                new Callout(g + "honest"),
                new Heading(g + "h5"),
                new Paragraph(g + "switch"),
                new Callout(g + "tip")
        ));
    }

    private static Chapter chRedstone() {
        return new Chapter("redstone", "guide.create_circuit.ch.redstone", List.of(
                new Heading("guide.create_circuit.rs.h1"),
                new Paragraph("guide.create_circuit.rs.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.side", "guide.create_circuit.tbl.meaning"),
                        List.of(
                                List.of("ANY", "guide.create_circuit.rs.any"),
                                List.of("BACK", "guide.create_circuit.rs.back"),
                                List.of("LEFT / RIGHT", "guide.create_circuit.rs.lr"),
                                List.of("TOP / BOTTOM", "guide.create_circuit.rs.tb"),
                                List.of("FRONT", "guide.create_circuit.rs.front")
                        ),
                        true, true
                ),
                new Paragraph("guide.create_circuit.rs.analog"),
                new LiveCircuit(new LiveCircuitWidget("two_keys"), "guide.create_circuit.rs.demo")
        ));
    }

    private static Chapter chSensors() {
        return new Chapter("sensors", "guide.create_circuit.ch.sensors", List.of(
                new Heading("guide.create_circuit.sens.h1"),
                new Paragraph("guide.create_circuit.sens.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.mode", "guide.create_circuit.tbl.range", "guide.create_circuit.tbl.reads"),
                        List.of(
                                List.of("ITEMS", "0-100", "guide.create_circuit.sens.items"),
                                List.of("FLUID", "0-100", "guide.create_circuit.sens.fluid"),
                                List.of("ENERGY", "0-100", "guide.create_circuit.sens.energy"),
                                List.of("SPEED", "0-255", "guide.create_circuit.sens.speed"),
                                List.of("STRESS", "0-100", "guide.create_circuit.sens.stress"),
                                List.of("COMPARATOR", "0-15", "guide.create_circuit.sens.comp"),
                                List.of("REVERSED", "0 / 1", "guide.create_circuit.sens.rev"),
                                List.of("ITEM_COUNT", "0-255", "guide.create_circuit.sens.count"),
                                List.of("LIGHT", "0-15", "guide.create_circuit.sens.light"),
                                List.of("VOLTAGE", "0-255", "guide.create_circuit.sens.volt")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.sens.h2"),
                new Paragraph("guide.create_circuit.sens.speedout"),
                new LiveCircuit(new LiveCircuitWidget("speed_dial"), "guide.create_circuit.sens.demo")
        ));
    }

    private static Chapter chLinks() {
        return new Chapter("links", "guide.create_circuit.ch.links", List.of(
                new Heading("guide.create_circuit.links.h1"),
                new Paragraph("guide.create_circuit.links.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.part", "guide.create_circuit.tbl.io", "guide.create_circuit.tbl.role"),
                        List.of(
                                List.of("link_in", "Y(1), S(4)", "guide.create_circuit.links.in"),
                                List.of("link_out", "A(1)", "guide.create_circuit.links.out"),
                                List.of("link_aout", "A(4)", "guide.create_circuit.links.aout")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.links.h2"),
                new Paragraph("guide.create_circuit.links.freq"),
                new Callout("guide.create_circuit.links.tip")
        ));
    }

    private static Chapter chAutomation() {
        return new Chapter("automation", "guide.create_circuit.ch.automation", List.of(
                new Heading("guide.create_circuit.auto.h1"),
                new Paragraph("guide.create_circuit.auto.intro"),
                new ItemStrip(List.of(
                        item(Reg.PCB_DESIGN),
                        item(Reg.ETCHING_ACID.bucket),
                        item(Reg.HAND_DRILL),
                        item(Reg.PARTS_LOGIC),
                        item(Reg.SOLDERING_IRON)
                )),
                new Table(
                        List.of("#", "guide.create_circuit.tbl.tool", "guide.create_circuit.tbl.note"),
                        List.of(
                                List.of("1", "guide.create_circuit.auto.t1", "guide.create_circuit.auto.d1"),
                                List.of("2", "guide.create_circuit.auto.t2", "guide.create_circuit.auto.d2"),
                                List.of("3", "guide.create_circuit.auto.t3", "guide.create_circuit.auto.d3"),
                                List.of("4", "guide.create_circuit.auto.t4", "guide.create_circuit.auto.d4"),
                                List.of("5", "guide.create_circuit.auto.t5", "guide.create_circuit.auto.d5")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.auto.h2"),
                new Paragraph("guide.create_circuit.auto.kits"),
                new ItemStrip(List.of(item(Reg.PARTS_BASIC), item(Reg.PARTS_LOGIC), item(Reg.PARTS_ADVANCED)))
        ));
    }

    private static Chapter chGates() {
        return new Chapter("gates", "guide.create_circuit.ch.gates", List.of(
                new Heading("guide.create_circuit.gates.h1"),
                new Paragraph("guide.create_circuit.gates.intro"),
                new Table(
                        List.of("A", "B", "AND", "OR", "NAND", "NOR", "XOR"),
                        List.of(
                                List.of("0", "0", "0", "0", "1", "1", "0"),
                                List.of("0", "1", "0", "1", "1", "0", "1"),
                                List.of("1", "0", "0", "1", "1", "0", "1"),
                                List.of("1", "1", "1", "1", "0", "0", "0")
                        ),
                        false, false
                ),
                new Paragraph("guide.create_circuit.gates.wide"),
                new LiveCircuit(new LiveCircuitWidget("switch_lock"), "guide.create_circuit.gates.demo1"),
                new LiveCircuit(new LiveCircuitWidget("nand_reg1"), "guide.create_circuit.gates.demo2")
        ));
    }

    private static Chapter chVolts() {
        return new Chapter("volts", "guide.create_circuit.ch.volts", List.of(
                new Heading("guide.create_circuit.volts.h1"),
                new Paragraph("guide.create_circuit.volts.intro"),
                new LiveCircuit(new LiveCircuitWidget("first_led"), "guide.create_circuit.volts.demo1"),
                new Paragraph("guide.create_circuit.volts.ohm"),
                new CodeBlock(List.of("I = (5 V - 1.9 V) / 330 ohm = 9 mA")),
                new Callout("guide.create_circuit.volts.burn"),
                new Heading("guide.create_circuit.volts.h2"),
                new Table(
                        List.of("guide.create_circuit.tbl.part", "guide.create_circuit.tbl.role"),
                        List.of(
                                List.of("part.create_circuit.battery", "guide.create_circuit.volts.battery"),
                                List.of("part.create_circuit.ground", "guide.create_circuit.volts.ground"),
                                List.of("part.create_circuit.resistor", "guide.create_circuit.volts.resistor"),
                                List.of("part.create_circuit.pot", "guide.create_circuit.volts.pot"),
                                List.of("part.create_circuit.capacitor", "guide.create_circuit.volts.capacitor"),
                                List.of("part.create_circuit.diode", "guide.create_circuit.volts.diode"),
                                List.of("part.create_circuit.npn", "guide.create_circuit.volts.npn"),
                                List.of("part.create_circuit.pnp", "guide.create_circuit.volts.pnp")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.volts.h3"),
                new Paragraph("guide.create_circuit.volts.mixed"),
                new LiveCircuit(new LiveCircuitWidget("transistor_nand"), "guide.create_circuit.volts.demo2"),
                new Heading("guide.create_circuit.volts.h4"),
                new Paragraph("guide.create_circuit.volts.time"),
                new LiveCircuit(new LiveCircuitWidget("rc_blinker"), "guide.create_circuit.volts.demo3"),
                new Callout("guide.create_circuit.volts.limits")
        ));
    }

    private static Chapter chMemory() {
        return new Chapter("memory", "guide.create_circuit.ch.memory", List.of(
                new Heading("guide.create_circuit.mem.h1"),
                new Paragraph("guide.create_circuit.mem.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.part", "guide.create_circuit.tbl.role"),
                        List.of(
                                List.of("latch / toggle", "guide.create_circuit.mem.latch"),
                                List.of("dff", "guide.create_circuit.mem.dff"),
                                List.of("reg8 / counter8", "guide.create_circuit.mem.reg"),
                                List.of("rom / ram", "guide.create_circuit.mem.ram"),
                                List.of("clock / delay / pulse", "guide.create_circuit.mem.time")
                        ),
                        true, true
                ),
                new Callout("guide.create_circuit.mem.fastclock"),
                new LiveCircuit(new LiveCircuitWidget("blinker"), "guide.create_circuit.mem.demo")
        ));
    }

    private static Chapter chChips() {
        return new Chapter("chips", "guide.create_circuit.ch.chips", List.of(
                new Heading("guide.create_circuit.chips.h1"),
                new Paragraph("guide.create_circuit.chips.intro"),
                new Paragraph("guide.create_circuit.chips.pins"),
                new Callout("guide.create_circuit.chips.limits"),
                new Heading("guide.create_circuit.chips.h2"),
                new Paragraph("guide.create_circuit.chips.share")
        ));
    }

    private static Chapter chBuses() {
        return new Chapter("buses", "guide.create_circuit.ch.buses", List.of(
                new Heading("guide.create_circuit.bus.h1"),
                new ItemStrip(List.of(
                        item(Reg.RACK_ITEM),
                        item(Reg.CABLE_ITEM),
                        item(Reg.MODULE_ITEM)
                )),
                new Paragraph("guide.create_circuit.bus.rack"),
                new Paragraph("guide.create_circuit.bus.cable"),
                new Heading("guide.create_circuit.bus.h2"),
                new Paragraph("guide.create_circuit.bus.module"),
                new Heading("guide.create_circuit.bus.h3"),
                new ItemStrip(List.of(item(Reg.DASHBOARD_GAUGE_ITEM), item(Reg.GAUGE_PANEL_ITEM), item(Reg.SPEAKER_ITEM), item(Reg.REMOTE))),
                new Paragraph("guide.create_circuit.bus.gauge"),
                new Paragraph("guide.create_circuit.bus.gauge_panel"),
                new Paragraph("guide.create_circuit.bus.speaker"),
                new Paragraph("guide.create_circuit.bus.remote"),
                new Callout("guide.create_circuit.bus.tip")
        ));
    }

    private static Chapter chScreens() {
        return new Chapter("screens", "guide.create_circuit.ch.screens", List.of(
                new Heading("guide.create_circuit.scr.h1"),
                new ItemStrip(List.of(item(Reg.SCREEN_ITEM), item(Reg.KEYBOARD_ITEM), item(Reg.CABLE_ITEM))),
                new Paragraph("guide.create_circuit.scr.multi"),
                new Table(
                        List.of("guide.create_circuit.tbl.part", "guide.create_circuit.tbl.mode", "guide.create_circuit.tbl.role"),
                        List.of(
                                List.of("terminal", "32x12", "guide.create_circuit.scr.term"),
                                List.of("pixels", "64x64", "guide.create_circuit.scr.pix"),
                                List.of("keyboard", "32 keys", "guide.create_circuit.scr.kb")
                        ),
                        true, true
                ),
                new Callout("guide.create_circuit.scr.switch"),
                new Callout("guide.create_circuit.scr.program")
        ));
    }

    // Programs in the mod's own language
    private static Chapter chWrench() {
        return new Chapter("wrench", "guide.create_circuit.ch.wrench", List.of(
                new Heading("guide.create_circuit.wrench.h1"),
                new Paragraph("guide.create_circuit.wrench.intro"),
                new CodeBlock(Examples.TANK_PROGRAM.lines().toList()),
                new LiveCircuit(new LiveCircuitWidget("tank_program"), "guide.create_circuit.wrench.demo"),
                new Heading("guide.create_circuit.wrench.h2"),
                new Table(
                        List.of("guide.create_circuit.tbl.command", "guide.create_circuit.tbl.effect"),
                        List.of(
                                List.of("x = 5", "guide.create_circuit.wrench.set"),
                                List.of("output 0 = x", "guide.create_circuit.wrench.output"),
                                List.of("if ... else ... end", "guide.create_circuit.wrench.if"),
                                List.of("forever ... end", "guide.create_circuit.wrench.forever"),
                                List.of("while x < 5 ... end", "guide.create_circuit.wrench.while"),
                                List.of("repeat 3 times ...", "guide.create_circuit.wrench.repeat"),
                                List.of("wait 2 seconds", "guide.create_circuit.wrench.wait"),
                                List.of("print \"HI\", x, line", "guide.create_circuit.wrench.print"),
                                List.of("print letter x", "guide.create_circuit.wrench.letter"),
                                List.of("for i = 1 to 9 ... end", "guide.create_circuit.wrench.for"),
                                List.of("break", "guide.create_circuit.wrench.break"),
                                List.of("define beep ... end", "guide.create_circuit.wrench.define"),
                                List.of("define add x, y", "guide.create_circuit.wrench.takes"),
                                List.of("return x + y", "guide.create_circuit.wrench.return"),
                                List.of("import \"screen\"", "guide.create_circuit.wrench.import"),
                                List.of("big score", "guide.create_circuit.wrench.big"),
                                List.of("list a 8", "guide.create_circuit.wrench.list"),
                                List.of("table t = 5, 7, \"HI\"", "guide.create_circuit.wrench.table"),
                                List.of("power on, power off", "guide.create_circuit.wrench.power"),
                                List.of("stop", "guide.create_circuit.wrench.stop")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.wrench.h3"),
                new Table(
                        List.of("guide.create_circuit.tbl.command", "guide.create_circuit.tbl.effect"),
                        List.of(
                                List.of("input 0, input 1", "guide.create_circuit.wrench.input"),
                                List.of("key", "guide.create_circuit.wrench.key"),
                                List.of("random", "guide.create_circuit.wrench.random"),
                                List.of("volts, battery, watts", "guide.create_circuit.wrench.electric"),
                                List.of("send 3, x", "guide.create_circuit.wrench.send"),
                                List.of("receive(3), waiting(3)", "guide.create_circuit.wrench.receive"),
                                List.of("go 120, 64, -300", "guide.create_circuit.wrench.go"),
                                List.of("distance, left, right, above, below", "guide.create_circuit.wrench.course"),
                                List.of("+ - * / mod", "guide.create_circuit.wrench.math"),
                                List.of("< > <= >= == !=", "guide.create_circuit.wrench.compare"),
                                List.of("and, or, not", "guide.create_circuit.wrench.logic")
                        ),
                        true, true
                ),
                new Callout("guide.create_circuit.wrench.limits"),
                new Heading("guide.create_circuit.wrench.h5"),
                new Paragraph("guide.create_circuit.wrench.bigger"),
                new CodeBlock(Examples.PASSWORD_PROGRAM.lines().toList()),
                new LiveCircuit(new LiveCircuitWidget("password_door"), "guide.create_circuit.wrench.bigger.demo"),
                new Heading("guide.create_circuit.wrench.h6"),
                new Paragraph("guide.create_circuit.wrench.try"),
                new Paragraph("guide.create_circuit.wrench.keys"),
                new Heading("guide.create_circuit.wrench.h4"),
                new Paragraph("guide.create_circuit.wrench.assembly")
        ));
    }

    private static Chapter chProcessor() {
        return new Chapter("processor", "guide.create_circuit.ch.processor", List.of(
                new Heading("guide.create_circuit.cpu.h1"),
                new Paragraph("guide.create_circuit.cpu.arch"),
                new Paragraph("guide.create_circuit.cpu.ports"),
                new Heading("guide.create_circuit.cpu.h2"),
                new Table(
                        List.of("guide.create_circuit.tbl.inst", "guide.create_circuit.tbl.effect"),
                        List.of(
                                List.of("mov r, v/r", "guide.create_circuit.asm.mov"),
                                List.of("add/adc/sub", "guide.create_circuit.asm.add"),
                                List.of("and/or/xor/not", "guide.create_circuit.asm.bit"),
                                List.of("mul/div/mod", "guide.create_circuit.asm.mul"),
                                List.of("inc/dec/shl/shr", "guide.create_circuit.asm.shift"),
                                List.of("cmp r, v/r", "guide.create_circuit.asm.cmp"),
                                List.of("ld / st [a/r]", "guide.create_circuit.asm.mem"),
                                List.of("lpm r, [r]", "guide.create_circuit.asm.lpm"),
                                List.of("in / out", "guide.create_circuit.asm.io"),
                                List.of("jmp/jz/jnz/jc/jnc", "guide.create_circuit.asm.jmp"),
                                List.of("call / ret", "guide.create_circuit.asm.call"),
                                List.of("wait/rnd/nop/hlt", "guide.create_circuit.asm.sys")
                        ),
                        true, true
                ),
                new Paragraph("guide.create_circuit.cpu.directives"),
                new CodeBlock(List.of(
                        "; blink OUT0 every second",
                        "loop: inc r0",
                        "      out 0, r0",
                        "      wait 20",
                        "      jmp loop"
                ))
        ));
    }

    private static Chapter chComputer() {
        return new Chapter("computer", "guide.create_circuit.ch.computer", List.of(
                new Heading("guide.create_circuit.comp.h1"),
                new Paragraph("guide.create_circuit.comp.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.stage", "guide.create_circuit.tbl.example", "guide.create_circuit.tbl.goal"),
                        List.of(
                                List.of("1", "nand_reg1", "guide.create_circuit.comp.s1"),
                                List.of("2", "full_adder", "guide.create_circuit.comp.s2"),
                                List.of("3", "alu_slice", "guide.create_circuit.comp.s3"),
                                List.of("4", "bit_register", "guide.create_circuit.comp.s4"),
                                List.of("5", "gate_counter", "guide.create_circuit.comp.s5"),
                                List.of("6", "gate_cpu", "guide.create_circuit.comp.s6"),
                                List.of("7", "computer", "guide.create_circuit.comp.s7")
                        ),
                        true, true
                ),
                new Callout("guide.create_circuit.comp.tip")
        ));
    }

    private static Chapter chCompat() {
        return new Chapter("compat", "guide.create_circuit.ch.compat", List.of(
                new Heading("guide.create_circuit.compat.h1"),
                new Paragraph("guide.create_circuit.compat.intro"),
                new Table(
                        List.of("guide.create_circuit.tbl.mod", "guide.create_circuit.tbl.bridge"),
                        List.of(
                                List.of("Better Computer", "guide.create_circuit.compat.bc"),
                                List.of("CC: Tweaked", "guide.create_circuit.compat.cc"),
                                List.of("Display Links", "guide.create_circuit.compat.dl"),
                                List.of("TFMG / Power Grid", "guide.create_circuit.compat.elec"),
                                List.of("FE / Items / Fluid", "guide.create_circuit.compat.cap")
                        ),
                        true, true
                ),
                new ItemStrip(List.of(item(Reg.MODULE_ITEM), item(Reg.DYNAMO_ITEM), stack(Items.REDSTONE)))
        ));
    }

    /** Only there while Create: Aeronautics is in the game. */
    private static Chapter chVehicles() {
        String k = "guide.create_circuit.veh.";
        return new Chapter("vehicles", "guide.create_circuit.ch.vehicles", List.of(
                new Heading(k + "h1"),
                new Paragraph(k + "intro"),
                new Table(
                        List.of(k + "word", "guide.create_circuit.tbl.role"),
                        List.of(
                                List.of("distance", k + "distance"),
                                List.of("left, right", k + "turn"),
                                List.of("above, below", k + "climb"),
                                List.of("speed", k + "speed"),
                                List.of("nose_up, nose_down", k + "nose"),
                                List.of("lean_left, lean_right", k + "lean")
                        ),
                        true, true
                ),
                new Paragraph(k + "wires"),
                new Callout(k + "wrong"),
                new Heading(k + "h.airship"),
                new Paragraph(k + "airship"),
                new CodeBlock(Autopilots.AIRSHIP.lines().toList()),
                new Heading(k + "h.car"),
                new Paragraph(k + "car"),
                new CodeBlock(Autopilots.CAR.lines().toList()),
                new Heading(k + "h.plane"),
                new Paragraph(k + "plane"),
                new Callout(k + "plane.note"),
                new CodeBlock(Autopilots.PLANE.lines().toList())
        ));
    }

    private static Chapter chTroubleshooting() {
        return new Chapter("troubleshooting", "guide.create_circuit.ch.troubleshooting", List.of(
                new Heading("guide.create_circuit.trb.h1"),
                new Table(
                        List.of("guide.create_circuit.tbl.status", "guide.create_circuit.tbl.cause"),
                        List.of(
                                List.of("OK", "guide.create_circuit.trb.ok"),
                                List.of("NO_POWER", "guide.create_circuit.trb.nopower"),
                                List.of("MISSING", "guide.create_circuit.trb.missing"),
                                List.of("BROKEN", "guide.create_circuit.trb.broken"),
                                List.of("OVERLOAD", "guide.create_circuit.trb.overload"),
                                List.of("OSCILLATING", "guide.create_circuit.trb.osc"),
                                List.of("unsoldered", "guide.create_circuit.trb.unsold")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.trb.h2"),
                new Table(
                        List.of("guide.create_circuit.tbl.issue", "guide.create_circuit.tbl.cause"),
                        List.of(
                                List.of("short", "guide.create_circuit.iss.short"),
                                List.of("width", "guide.create_circuit.iss.width"),
                                List.of("missing_chip", "guide.create_circuit.iss.mchip"),
                                List.of("missing_inner", "guide.create_circuit.iss.minner"),
                                List.of("too_big", "guide.create_circuit.iss.big"),
                                List.of("open", "guide.create_circuit.iss.open")
                        ),
                        true, true
                ),
                new Heading("guide.create_circuit.trb.h3"),
                new Table(
                        List.of("guide.create_circuit.tbl.config", "guide.create_circuit.tbl.cause"),
                        List.of(
                                List.of("needsPower", "guide.create_circuit.cfg.power"),
                                List.of("freeCost (64)", "guide.create_circuit.cfg.free"),
                                List.of("costPerFe (32)", "guide.create_circuit.cfg.rate"),
                                List.of("budgetMicros (2000)", "guide.create_circuit.cfg.budget"),
                                List.of("gatesOnly", "guide.create_circuit.cfg.gates")
                        ),
                        true, true
                )
        ));
    }

    private static Chapter partCatalog() {
        List<Element> index = new ArrayList<>(), cards = new ArrayList<>();
        index.add(new Title("guide.create_circuit.ch.part_catalog", item(Reg.PARTS_BASIC)));
        index.add(new Paragraph("guide.create_circuit.cat.part_intro"));
        for (PartSpec.Category kind : PartSpec.Category.values()) {
            List<PartSpec> parts = Parts.all().stream().filter(p -> p.category() == kind).toList();
            if (parts.isEmpty()) {
                continue;
            }
            String name = "editor.create_circuit.cat." + (kind == PartSpec.Category.CHIP ? "chips" : kind.name().toLowerCase(Locale.ROOT));
            String icon = parts.stream().map(PartSpec::id).filter(CircuitScreen::hasPicture).findFirst().orElse("chip");
            index.add(new Link(Link.To.KIND, parts.getFirst().id(), "part/" + icon, name, null));
            for (PartSpec spec : parts) {
                cards.add(new PartCard(spec, new LiveCircuitWidget(Lessons.PREFIX + spec.id())));
            }
        }
        return new Chapter("part_catalog", "guide.create_circuit.ch.part_catalog", item(Reg.PARTS_BASIC), index, cards);
    }

    private static Chapter exampleCatalog() {
        List<Element> index = new ArrayList<>(), cards = new ArrayList<>();
        index.add(new Title("guide.create_circuit.ch.example_catalog", () -> Reg.example("lamp")));
        index.add(new Paragraph("guide.create_circuit.cat.ex_intro"));
        for (String id : Examples.ids()) {
            index.add(new Link(Link.To.EXAMPLE, id, null, "example.create_circuit." + id, null));
            cards.add(new ExampleCard(id));
        }
        return new Chapter("example_catalog", "guide.create_circuit.ch.example_catalog", () -> Reg.example("lamp"), index, cards);
    }
}

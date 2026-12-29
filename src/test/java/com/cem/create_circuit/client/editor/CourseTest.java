package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Sim;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Goes through the live lessons like a player who does what the texts say. */
final class CourseTest {

    private EditorModel m;
    private Sim sim;
    private Netlist net;
    private int version = -1;
    private Design before;

    private Course.Lab lab(boolean printing) {
        if (version != m.version()) {
            version = m.version();
            net = Compiler.compile(m.design(), Examples.SOURCE);
            sim = new Sim(net);
        }
        return new Course.Lab(m.design(), net, sim, before, printing);
    }

    @Test
    void everyPartHasItsStep() {
        assertEquals(130, Course.STEPS.size());
        assertEquals(Course.BASICS + 1, Course.firstOf(6));
        java.util.Set<String> taught = new java.util.HashSet<>();
        for (Course.Step s : Course.STEPS) {
            s.puts().forEach(p -> taught.add(p.type()));
            if (s.act() != Course.Act.TRIAL && s.part() != null) {
                taught.add(s.part());
            }
            if (s.act() == Course.Act.TRIAL) {
                assertTrue(taught.add(s.part()), s.part() + " comes twice");
            }
        }
        for (com.cem.create_circuit.logic.PartSpec p : com.cem.create_circuit.logic.Parts.all()) {
            assertTrue(taught.contains(p.id()), "no step for " + p.id());
        }
        for (int c = 0; c < Course.CHAPTERS; c++) {
            assertEquals(c, Course.step(Course.firstOf(c)).chapter());
        }
    }

    @Test
    void everyStepIsOpenAtFirstAndEndsWhenItIsDone() {
        for (int n = 1; n <= Course.BASICS; n++) {
            Course.Step s = Course.step(n);
            if (n == Course.firstOf(s.chapter()) && (n == 1 || !Course.goesOn(s.chapter(), lab(false)))) {
                m = new EditorModel(Course.start(s.chapter(), Examples.SOURCE), Examples.SOURCE);
                version = -1;
            }
            before = m.design().copy();
            boolean armed = s.first() == null || s.first().test(lab(false));
            assertFalse(armed && s.met(lab(false)), "step " + n + " is over before it begins");
            for (int i = 0; i < 20; i++) {
                sim.tick();
            }
            assertFalse(s.first() == null && s.met(lab(false)), "step " + n + " ends by itself");

            if (s.act() == Course.Act.UNDO) {
                assertTrue(m.undo());
            } else {
                Course.solve(m, s);
            }
            // SETTINGS writes the number directly, so compile again
            version = -1;
            if (s.act() == Course.Act.PRESS) {
                version = m.version();
                assertTrue(armed || n == 5 || n == 21, "step " + n);
                if (n == 14) {
                    lab(false).press(1); // the first one is on since step 13
                } else if (n == 5 || n == 21) {
                    lab(false).press(0);
                } else {
                    s.press().accept(lab(false));
                }
            }
            boolean met = false;
            lab(s.act() == Course.Act.PRINT);
            for (int i = 0; i < 400 && !met; i++) {
                met = s.met(lab(s.act() == Course.Act.PRINT));
                sim.tick();
            }
            assertTrue(met, "step " + n + " does not end");
            assertFalse(net.hasErrors(), "step " + n + ": " + net.issues);
            assertEquals(m.design().parts.size(), Course.partsAfter(n, Examples.SOURCE), "parts after step " + n);
        }
    }

    @Test
    void everyPartCanBeTried() {
        List<String> wrong = new ArrayList<>();
        for (int n = Course.BASICS + 1; n <= Course.STEPS.size(); n++) {
            Course.Step s = Course.step(n);
            if (s.act() != Course.Act.TRIAL) {
                continue;
            }
            Course.Trial t = s.trial();
            m = new EditorModel(Examples.get(s.board()).copy(), Examples.SOURCE);
            version = -1;
            before = m.design().copy();
            int stage = t.stage(0, lab(false));
            sim.mail().echo();
            for (int i = 0; i < 40; i++) {
                sim.tick();
                stage = t.stage(stage, lab(false));
            }
            if (stage == t.goal().size()) {
                wrong.add(s.part() + " ends by itself");
            }
            Course.solve(m, s);
            version = -1;
            Course.Lab l = lab(false);
            sim.mail().echo();
            sim.settle();
            if (net.hasErrors()) {
                wrong.add(s.part() + " has errors " + net.issues);
            }
            stage = t.stage(0, l);
            for (String act : t.how()) {
                int ticks = act.startsWith("~") ? Integer.parseInt(act.substring(1)) : 0;
                if (ticks == 0) {
                    assertTrue(act.startsWith("~") || l.find(act.split("[=!@#]")[0]) >= 0, s.part() + ": " + act);
                    l.act(act);
                }
                assertTrue(l.acted(act) || act.endsWith("!") || act.startsWith("keyboard"), s.part() + " does not notice " + act);
                stage = t.stage(stage, l);
                for (int i = 0; i < Math.max(1, ticks); i++) {
                    sim.tick();
                    stage = t.stage(stage, l);
                }
            }
            for (int i = 0; i < 10; i++) {
                sim.tick();
                stage = t.stage(stage, l);
            }
            if (stage < t.goal().size()) {
                wrong.add(s.part() + " stops before " + t.goal().get(stage) + " "
                        + t.goal().get(stage).stream().map(g -> l.read(g.name().replace("#", ""))).toList());
            }
        }
        assertEquals(List.of(), wrong);
    }

    /** The answers are right, what stands there at first is not. */
    @Test
    void wrenchStepsWantTheirProgram() {
        List<String> wrong = new ArrayList<>();
        for (int n = Course.BASICS + 1; n <= Course.STEPS.size(); n++) {
            WrenchTask t = Course.step(n).task();
            if (t == null || t.cases().isEmpty()) {
                continue;
            }
            if (t.check(t.answer()) != null) {
                wrong.add(n + " " + t.check(t.answer()) + " " + com.cem.create_circuit.logic.wrench.Wrench.compile(t.answer()).error());
            }
            if (t.kind() == WrenchTask.Kind.WRITE && t.check(t.start()) == null) {
                wrong.add(n + " is right from the start");
            }
        }
        assertEquals(List.of(), wrong);
        WrenchTask blink = Course.step(Course.firstOf(16)).task();
        assertNotNull(blink.check("output 0 = 1 # else"), "a comment is not a command");
    }

    /** What the texts tell about the board. */
    @Test
    void theTextsAreTrue() {
        m = new EditorModel(Course.start(2, Examples.SOURCE), Examples.SOURCE);
        Course.draw(m, 17);
        Course.Lab l = lab(false);
        sim.tick();
        assertEquals(0, sim.cell(2).in(0), "with both switches off the first lamp is dark");
        assertEquals(1, sim.cell(5).in(0), "and the second one is lit");
        l.press(0, 1);
        sim.tick();
        assertEquals(1, sim.cell(2).in(0));
        assertEquals(0, sim.cell(5).in(0));

        m = new EditorModel(Course.start(3, Examples.SOURCE), Examples.SOURCE);
        version = -1;
        Course.draw(m, 19);
        l = lab(false);
        l.press(0);
        for (int i = 0; i < 60; i++) {
            sim.tick();
        }
        assertEquals(0, sim.cell(0).out(0), "the button is up again");
        assertTrue(l.lit("led"), "but the lamp stays lit");
    }

    /** The button that shows a step starts from the board of the chapter. */
    @Test
    void everyStepCanBeShown() {
        for (int n = 1; n <= Course.STEPS.size(); n++) {
            m = new EditorModel(Course.step(n).board() == null ? Course.start(Course.step(n).chapter(), Examples.SOURCE)
                    : Examples.get(Course.step(n).board()).copy(), Examples.SOURCE);
            version = -1;
            before = m.design().copy();
            Course.draw(m, n);
            assertFalse(lab(false).netlist().hasErrors(), "step " + n);
            Course.step(n).press().accept(lab(false));
        }
    }

    @Test
    void wiresPointAtPartsThatAreStillFree() {
        m = new EditorModel(Course.start(2, Examples.SOURCE), Examples.SOURCE);
        Course.draw(m, 10);
        Course.Wire a = Course.step(11).wires().getFirst(), b = Course.step(11).wires().getLast();
        assertEquals(0, a.ends(lab(false))[0]);
        int[] p = Course.pin(m.design(), 0, "Y"), q = Course.pin(m.design(), 3, "A");
        assertTrue(m.routeWire(p[0], p[1], q[0], q[1]));
        assertTrue(a.met(lab(false)) && !b.met(lab(false)));
        assertEquals(1, b.ends(lab(false))[0], "the second switch");
        // one switch on both pins is not what the step wants
        q = Course.pin(m.design(), 3, "B");
        assertTrue(m.routeWire(p[0], p[1], q[0], q[1]));
        assertFalse(Course.step(11).met(lab(false)));
    }

    @Test
    void everyStepHasItsTexts() throws Exception {
        for (String lang : new String[]{"en_us", "tr_tr"}) {
            String all = Files.readString(Path.of("src/main/resources/assets/create_circuit/lang/" + lang + ".json"));
            for (int n = 1; n <= Course.STEPS.size(); n++) {
                Course.Step s = Course.step(n);
                String name = s.act() == Course.Act.TRIAL ? "part." + s.part() : s.act() == Course.Act.CODE ? "code." + (n - Course.firstOf(15) + 1) : "" + n;
                for (String end : s.act() == Course.Act.TRIAL ? new String[]{".why"} : new String[]{"", ".why"}) {
                    assertTrue(all.contains("\"editor.create_circuit.lesson." + name + end + "\""), lang + " " + name + end);
                }
            }
            for (int c = 0; c < Course.CHAPTERS; c++) {
                assertTrue(all.contains("\"editor.create_circuit.lesson.chapter." + c + "\""), lang + " chapter " + c);
            }
        }
        assertNotNull(Course.STEPS);
    }
}

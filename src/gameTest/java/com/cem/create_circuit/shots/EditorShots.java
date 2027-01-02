package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.CircuitScreen;
import com.cem.create_circuit.client.editor.Course;
import com.cem.create_circuit.client.editor.EditorModel;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.client.editor.WrenchTask;
import com.cem.create_circuit.logic.Tracer;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.TableBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

/** Automated screenshot scenarios for the circuit editor, live view, module and keyboard screens. */
final class EditorShots {

    private static final BlockPos POS = new BlockPos(0, -59, 0);

    static final List<Rules.Rule> MANY = List.of(
            new Rules.Rule(false, List.of(Rules.fresh(Rules.When.FLUID), Rules.fresh(Rules.When.REDSTONE)),
                    new Rules.Result(Rules.Then.SPEED, 0, 64, ""), 0),
            new Rules.Rule(true, List.of(Rules.fresh(Rules.When.TIME), Rules.fresh(Rules.When.BUTTON)),
                    new Rules.Result(Rules.Then.SPEED, 0, 128, ""), 5),
            new Rules.Rule(false, List.of(Rules.fresh(Rules.When.WIRELESS)),
                    new Rules.Result(Rules.Then.LAMP, 0, 2, ""), 0));

    private EditorShots() {
    }

    private static void useMouse(CircuitScreen screen) {
        Object code = object(screen, "codeModal");
        double x = field(code, "edX") + 29, y = field(code, "edY") + 6;
        String before = programOf(code);
        screen.mouseClicked(x, y + 30, 0);
        screen.mouseDragged(x + 200, y + 50, 0, 200, 20);
        screen.mouseReleased(x + 200, y + 50, 0);
        screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE, 0, 0);
        int left = programOf(code).split("\n").length;
        screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Z, 0, org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL);
        CreateCircuit.LOGGER.info("SHOT {} of {} lines left, should be 2 less; undone: {}", left, before.split("\n").length, before.equals(programOf(code)));
        screen.mouseClicked(field(code, "tabX") + 130, field(code, "tabY") + 5, 0);
        CompletableFuture.runAsync(() -> {
            double px = field(code, "mx") + field(code, "mw");
            screen.mouseClicked(px - 20, field(code, "applyY") + 5, 0);
            screen.mouseClicked(px - 20, field(code, "applyY") + 5, 0);
            double in0 = field(code, "edX") + field(code, "edW") + 20;
            double pinY = field(code, "edY") + field(code, "edH") - 70;
            for (int i = 0; i < 4; i++) {
                screen.mouseClicked(in0, pinY, i < 3 ? 0 : 1);
            }
            Tracer trial = (Tracer) object(code, "trial");
            CreateCircuit.LOGGER.info("SHOT trial at line {}, should be 7; IN0 is {}, should be 2", trial.line(), trial.input(0));
        }, CompletableFuture.delayedExecutor(300, TimeUnit.MILLISECONDS, net.minecraft.client.Minecraft.getInstance()));
    }

    private static String programOf(Object code) {
        try {
            Object text = object(code, "text");
            var m = text.getClass().getDeclaredMethod("text");
            m.setAccessible(true);
            return (String) m.invoke(text);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object object(Object owner, String name) {
        try {
            var f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static double field(Object screen, String name) {
        try {
            var f = screen.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return ((Number) f.get(screen)).doubleValue();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void volts(List<Shots.Shot> all, String name, String example, int part, int ohms) {
        all.add(new Shots.Shot(name, player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample(example);
                if (ohms > 0) {
                    screen.selectPartIndex(1);
                    screen.setSelectedParam(ohms);
                }
                screen.setSimRunning(true);
                if (part != -1) {
                    var parts = Examples.get(example).parts;
                    point(mc, example, part >= 0 ? part : IntStream.range(0, parts.size()).filter(i -> parts.get(i).type.equals("terminal")).findFirst().orElseThrow());
                }
            }
        }, 50));
    }

    /** Puts the mouse on a part a second later, when the drawing has its place. */
    /** Clicks a part of a running board with the right button, and then the button for its program. */
    private static void read(Minecraft mc, String example, String type, boolean code) {
        CompletableFuture.runAsync(() -> {
            var s = mc.screen;
            Part p = Examples.get(example).parts.stream().filter(q -> q.type.equals(type)).findFirst().orElseThrow();
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            double zoom = field(s, "zoom"), x = field(s, "viewX") + (p.x + spec.width(p.rot) / 2.0 - field(s, "camX")) * zoom;
            double y = field(s, "viewY") + (p.y + spec.height(p.rot) / 2.0 - field(s, "camY")) * zoom;
            s.mouseClicked(x, y, 1);
            s.mouseReleased(x, y, 1);
            if (code) {
                drawn(mc, s);
                s.mouseClicked(field(s, "propX") + 20, field(s, "propY") + field(s, "propH") - 12, 0);
                s.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, 0, 0);
                s.charTyped('x', 0);
            }
        }, CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
            if (e != null) {
                CreateCircuit.LOGGER.error("SHOT FAILED reading {}", example, e);
            }
        });
    }

    private static void point(Minecraft mc, String example, int part) {
        CompletableFuture.runAsync(() -> {
            var s = mc.screen;
            Part p = Examples.get(example).parts.get(part);
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            double zoom = field(s, "zoom"), scale = mc.getWindow().getGuiScale();
            double x = field(s, "viewX") + (p.x + spec.width(p.rot) / 2.0 - field(s, "camX")) * zoom;
            double y = field(s, "viewY") + (p.y + spec.height(p.rot) / 2.0 - field(s, "camY")) * zoom;
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * scale, y * scale);
            try { // a window in the background is not told where the mouse went
                for (String axis : List.of("xpos", "ypos")) {
                    var f = net.minecraft.client.MouseHandler.class.getDeclaredField(axis);
                    f.setAccessible(true);
                    f.setDouble(mc.mouseHandler, (axis.equals("xpos") ? x : y) * scale);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }, CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
            if (e != null) {
                CreateCircuit.LOGGER.error("SHOT FAILED {}", example, e);
            }
        });
    }

    /** Copy, open and close with unsaved changes, by clicking as a player would. The log says what the table holds after that. */
    private static void drafts(Minecraft mc) {
        Screens.openEditor(POS, List.of("Door", "Design"));
        CircuitScreen screen = (CircuitScreen) mc.screen;
        int mw = Math.min(screen.width - 20, 340), mh = Math.min(screen.height - 20, 224);
        int right = (screen.width + mw) / 2, top = (screen.height - mh) / 2;
        int door = Examples.get("door_timer").parts.size(), lock = Examples.get("combination_lock").parts.size();
        Design lights = Examples.get("traffic_light");
        screen.loadExample("traffic_light");
        project(screen);
        later(mc, 1, () -> screen.mouseClicked(right - 70, top + 70, 0)); // Copy in the row of Door
        later(mc, 2, () -> {
            expect("the copy has the parts of its row", door, parts(mc, "Door 2"));
            expect("the open board is still open", lights.name, object(screen, "activeDraftName"));
            screen.placePart("led", 1, 1);
            project(screen);
        });
        later(mc, 3, () -> screen.mouseClicked(right - 105, top + 70, 0)); // Open Door
        later(mc, 4, () -> {
            expect("the other design is open", "Door", object(screen, "activeDraftName"));
            expect("changes are kept when another design opens", lights.parts.size() + 1, parts(mc, lights.name));
            project(screen);
        });
        later(mc, 5, () -> screen.mouseClicked(right - mw + 60, top + 48, 0)); // new small board
        later(mc, 6, () -> {
            screen.placePart("led", 1, 1);
            screen.onClose();
        });
        later(mc, 7, () -> {
            expect("a new board does not replace a design of the same name", lock, parts(mc, "Design"));
            expect("the new board is kept as well", 1, parts(mc, "Design 2"));
            CreateCircuit.LOGGER.info("SHOT CHECK finished");
        });
    }

    private static void project(CircuitScreen screen) {
        try {
            var f = CircuitScreen.class.getDeclaredField("modal");
            f.setAccessible(true);
            for (Object kind : f.getType().getEnumConstants()) {
                if (kind.toString().equals("PROJECT")) {
                    f.set(screen, kind);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Parts of a design on the table; -1 when there is none of that name. */
    private static int parts(Minecraft mc, String name) {
        return CompletableFuture.supplyAsync(() -> {
            byte[] data = ((TableBlock.Entity) mc.getSingleplayerServer().overworld().getBlockEntity(POS)).drafts().get(name);
            try {
                return data == null ? -1 : Design.fromBytes(data).parts.size();
            } catch (java.io.IOException e) {
                return -2;
            }
        }, mc.getSingleplayerServer()).join();
    }

    private static void expect(String what, Object want, Object is) {
        CreateCircuit.LOGGER.info("SHOT CHECK {}: {} (wanted {}, is {})", want.equals(is) ? "ok" : "WRONG", what, want, is);
    }

    private static void later(Minecraft mc, int seconds, Runnable what) {
        CompletableFuture.runAsync(what, CompletableFuture.delayedExecutor(seconds, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
            if (e != null) {
                CreateCircuit.LOGGER.error("SHOT FAILED drafts", e);
            }
        });
    }

    /** Clicks something the editor remembers the place of: a card, a group, the run button. */
    private static void clickPlace(CircuitScreen screen, String name) {
        Object r = ((java.util.Map<?, ?>) object(screen, "places")).get(name);
        screen.mouseClicked(field(r, "x") + 4, field(r, "y") + 4, 0);
        screen.mouseReleased(field(r, "x") + 4, field(r, "y") + 4, 0);
    }

    private static double[] cell(Object s, double gx, double gy) {
        return new double[]{field(s, "viewX") + (gx - field(s, "camX")) * field(s, "zoom"), field(s, "viewY") + (gy - field(s, "camY")) * field(s, "zoom")};
    }

    private static void clickCell(CircuitScreen screen, double gx, double gy) {
        double[] at = cell(screen, gx, gy);
        screen.mouseClicked(at[0], at[1], 0);
        screen.mouseReleased(at[0], at[1], 0);
    }

    private static void set(Object owner, String name, Object value) {
        try {
            var f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            if (f.getType().isEnum() && value instanceof String text) {
                for (Object each : f.getType().getEnumConstants()) {
                    if (each.toString().equals(text)) {
                        value = each;
                    }
                }
            }
            f.set(owner, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static EditorModel model(CircuitScreen screen) {
        return (EditorModel) object(screen, "model");
    }

    /** All thirty lessons, by clicks. */
    private static void lesson(Minecraft mc) {
        CircuitScreen screen = editor(mc, true);
        later(mc, 1, () -> play(mc, screen, 1));
    }

    private static void play(Minecraft mc, CircuitScreen screen, int n) {
        drawn(mc, screen);
        expect("step", n, object(screen, "lessonStep"));
        expect("step " + n + " is open", false, object(screen, "lessonDone"));
        Course.Step step = Course.step(n);
        EditorModel m = model(screen);
        if (step.act() == Course.Act.TRIAL) {
            settings(mc, screen, step.trial());
            tryPart(mc, screen, n, 0, 40);
            return;
        }
        if (step.act() == Course.Act.CODE) {
            code(mc, screen, step.task());
            soon(2, () -> finish(mc, screen, n, 60));
            return;
        }
        if (n == 3) {
            m.undo();
            expect("the lamp is gone again", true, drawn(mc, screen));
            m.redo();
            expect("the lamp is back", true, drawn(mc, screen));
        }
        for (Course.Put put : step.puts()) {
            drawn(mc, screen);
            clickPlace(screen, "part." + put.type());
            clickCell(screen, put.x() + 0.5, put.y() + 0.5);
            drawn(mc, screen);
        }
        for (Course.Wire wire : step.wires()) {
            List<Integer> from = parts(m, wire.a()), to = parts(m, wire.b());
            // the second switch goes to B, and a lamp that was put down last is the one without a wire
            drag(screen, Course.pin(m.design(), wire.to().equals("B") ? from.getLast() : from.getFirst(), wire.from()), Course.pin(m.design(), to.getLast(), wire.to()));
            drawn(mc, screen);
        }
        int part = step.part() == null ? -1 : Course.first(m.design(), step.part());
        switch (step.act()) {
            case PRESS -> {
                Part p = m.design().parts.get(n == 14 ? part + 1 : part);
                clickCell(screen, p.x + 1.5, p.y + 0.5);
            }
            case SETTINGS -> {
                screen.selectPartIndex(part);
                screen.setSelectedParam(switch (step.part()) {
                    case "clock" -> 4;
                    case "threshold" -> 10;
                    case "rs_out" -> 2;
                    default -> 1;
                });
            }
            case MOVE -> {
                Part p = m.design().parts.get(part);
                drag(screen, new int[]{p.x + 1, p.y}, new int[]{p.x + 1, p.y + 4});
            }
            case UNDO -> m.undo();
            case CUT -> {
                int[] pin = Course.pin(m.design(), Course.first(m.design(), "led"), "A");
                clickCell(screen, pin[0] - 0.5, pin[1] + 0.5);
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE, 0, 0);
                expect("the parts stay", 2, m.design().parts.size());
            }
            case PRINT -> clickPlace(screen, "print");
            default -> {
            }
        }
        later(mc, 1, () -> finish(mc, screen, n, 60));
    }

    /** Settings of a practice board; the items of a frequency are typed. */
    private static void settings(Minecraft mc, CircuitScreen screen, Course.Trial trial) {
        for (String act : trial.how()) {
            int at = act.indexOf('#');
            if (at < 0) {
                continue;
            }
            screen.selectPartIndex(Course.first(model(screen).design(), act.substring(0, at)));
            drawn(mc, screen);
            if (act.contains(":")) {
                set(screen, "frequencySlot", 0);
                drawn(mc, screen);
                var box = (net.minecraft.client.gui.components.EditBox) object(screen, "itemBox");
                box.setValue("");
                screen.mouseClicked(box.getX() + 3, box.getY() + 3, 0);
                screen.charTyped('a', 0);
                List<?> found = (List<?>) object(screen, "foundItems");
                boolean all = found.stream().allMatch(s -> com.cem.create_circuit.client.Search.plain(((net.minecraft.world.item.ItemStack) s).getHoverName().getString()).startsWith("a"));
                expect("items that begin with a", true, all && found.size() > 5);
                int before = found.size();
                screen.charTyped('l', 0);
                expect("fewer with al", true, found.size() < before && !found.isEmpty());
                drawn(mc, screen);
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                expect("the first one is taken", false, model(screen).selectedPart().text.startsWith("minecraft:redstone|"));
            } else {
                screen.setSelectedParam(Integer.parseInt(act.substring(at + 1)));
            }
            drawn(mc, screen);
        }
    }

    /** After some ticks. */
    private static void soon(int ticks, Runnable what) {
        CompletableFuture.delayedExecutor(50L * ticks, TimeUnit.MILLISECONDS).execute(() -> Minecraft.getInstance().execute(what));
    }

    /** Clicks what the arrow points at until the step is over. */
    private static void tryPart(Minecraft mc, CircuitScreen screen, int n, int at, int left) {
        drawn(mc, screen);
        List<String> how = Course.step(n).trial().how();
        if (at == how.size() || Boolean.TRUE.equals(object(screen, "lessonDone"))) {
            finish(mc, screen, n, 60);
            return;
        }
        String act = how.get(at);
        if (act.startsWith("~")) {
            soon(Integer.parseInt(act.substring(1)), () -> tryPart(mc, screen, n, at + 1, 40));
            return;
        }
        String name = act.split("[=!@#]")[0];
        if (!act.contains("#")) {
            Course.Lab lab = new Course.Lab(model(screen).design(), null, (com.cem.create_circuit.logic.Sim) object(screen, "sim"), null, false);
            boolean met = !act.endsWith("!") && lab.acted(act);
            if (!met || act.endsWith("!")) {
                Part p = model(screen).design().parts.get(lab.find(name));
                PartSpec spec = Parts.get(p.type);
                boolean down = act.contains("=") && lab.read(name) > Integer.parseInt(act.substring(act.indexOf('=') + 1));
                double[] c = cell(screen, p.x + spec.width(p.rot) / 2.0, p.y + spec.height(p.rot) / 2.0);
                screen.mouseClicked(c[0], c[1], down && Parts.turns(p.type) ? 1 : 0);
                screen.mouseReleased(c[0], c[1], down && Parts.turns(p.type) ? 1 : 0);
            }
            if (!met && !act.endsWith("!") && left > 0) {
                soon(1, () -> tryPart(mc, screen, n, at, left - 1));
                return;
            }
        }
        soon(2, () -> tryPart(mc, screen, n, at + 1, 40));
    }

    private static void code(Minecraft mc, CircuitScreen screen, WrenchTask task) {
        if (task.kind() == WrenchTask.Kind.OPEN) {
            screen.selectPartIndex(Course.first(model(screen).design(), "mcu"));
            drawn(mc, screen);
            call(screen, "openLessonCode");
        } else if (task.kind() == WrenchTask.Kind.WRITE) {
            if (task.start().isEmpty() && !task.answer().contains("\n")) {
                task.answer().chars().forEach(c -> screen.charTyped((char) c, 0));
            } else {
                clickPlace(screen, "lesson.go");
            }
        } else {
            clickPlace(screen, "lesson.go");
        }
        drawn(mc, screen);
    }

    private static void call(CircuitScreen screen, String name) {
        try {
            var method = CircuitScreen.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void finish(Minecraft mc, CircuitScreen screen, int n, int tries) {
        if (Boolean.FALSE.equals(object(screen, "lessonDone")) && tries > 0) {
            soon(4, () -> finish(mc, screen, n, tries - 1));
            return;
        }
        expect("step " + n + " is done", true, object(screen, "lessonDone"));
        if (Boolean.FALSE.equals(object(screen, "lessonDone"))) {
            // stop here, the steps after it would only fail as well
            var sim = (com.cem.create_circuit.logic.Sim) object(screen, "sim");
            for (int i = 0; i < model(screen).design().parts.size(); i++) {
                Part p = model(screen).design().parts.get(i);
                CreateCircuit.LOGGER.info("SHOT STATE {} {} {} {} out {}", n, p.type, p.label, p.x + "," + p.y, sim.cell(i) == null ? -1 : sim.look(sim.cell(i)));
            }
            return;
        }
        if (Course.step(n).act() == Course.Act.PRINT) {
            screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0);
        }
        drawn(mc, screen);
        clickPlace(screen, "lesson.go");
        if (n < Course.STEPS.size()) {
            play(mc, screen, n + 1);
            return;
        }
        expect("the lessons are closed", false, object(screen, "hintVisible"));
        expect("lessons are remembered", true, com.cem.create_circuit.client.ClientConfig.LESSON_DONE.get());
        Part p = model(screen).design().parts.getFirst();
        clickCell(screen, p.x + 1.5, p.y + 0.5);
        model(screen).mutateSelectedPart(q -> q.label = "door");
        screen.resize(mc, screen.width, screen.height);
        drawn(mc, screen);
        expect("the name stays when the window changes", "door", ((net.minecraft.client.gui.components.EditBox) object(screen, "labelBox")).getValue());
        CreateCircuit.LOGGER.info("SHOT CHECK finished lesson");
    }

    private static List<Integer> parts(EditorModel m, String type) {
        return IntStream.range(0, m.design().parts.size()).filter(i -> m.design().parts.get(i).type.equals(type)).boxed().toList();
    }

    private static void drag(CircuitScreen screen, int[] from, int[] to) {
        double[] a = cell(screen, from[0] + 0.5, from[1] + 0.5), b = cell(screen, to[0] + 0.5, to[1] + 0.5);
        screen.mouseClicked(a[0], a[1], 0);
        screen.mouseDragged(b[0], b[1], 0, b[0] - a[0], b[1] - a[1]);
        screen.mouseReleased(b[0], b[1], 0);
    }

    private static void call(CircuitScreen screen, String name, int value) {
        try {
            var method = CircuitScreen.class.getDeclaredMethod(name, int.class);
            method.setAccessible(true);
            method.invoke(screen, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Draws a frame at once, before the next tick. */
    static boolean drawn(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        var g = new net.minecraft.client.gui.GuiGraphics(mc, mc.renderBuffers().bufferSource());
        try {
            screen.render(g, 0, 0, 0);
            return true;
        } catch (RuntimeException e) {
            CreateCircuit.LOGGER.error("SHOT FAILED to draw the editor", e);
            return false;
        } finally {
            g.flush();
        }
    }

    private static int pin(Design d, int part, boolean x) {
        Part p = d.parts.get(part);
        PartSpec spec = Parts.get(p.type);
        return x ? p.x + spec.portX(spec.ports().getFirst(), p.rot) : p.y + spec.portY(spec.ports().getFirst(), p.rot);
    }

    private static CircuitScreen editor(Minecraft mc, boolean lesson) {
        Screens.openEditor(POS, List.of());
        CircuitScreen screen = (CircuitScreen) mc.screen;
        set(screen, "hintVisible", lesson);
        return screen;
    }

    private static void view(List<Shots.Shot> all, String name, java.util.function.Consumer<CircuitScreen> prepare, boolean lesson) {
        all.add(new Shots.Shot(name, player -> {
        }, mc -> prepare.accept(editor(mc, lesson)), 12));
    }

    static void add(List<Shots.Shot> all) {
        all.add(new Shots.Shot("simple_play", player ->
                player.serverLevel().setBlockAndUpdate(POS, Reg.TABLE.get().defaultBlockState()), EditorShots::lesson, 4000));
        for (int step : new int[]{1, 4, 6, 11, 20, 23, 26, 28, 30}) {
            view(all, "simple_lesson_" + step, s -> {
                int chapter = Course.step(step).chapter();
                call(s, "openChapter", chapter);
                if (step > 1 && Course.step(step - 1).chapter() == chapter) {
                    Course.draw(model(s), step - 1);
                }
                call(s, "enterStep", step);
                if (step == 6) {
                    s.selectPartIndex(1);
                }
            }, true);
        }
        for (int step : new int[]{44, 51, 53, 86, 94, 109, 111, 114, 117, 130}) {
            view(all, "simple_more_" + step, s -> call(s, "openStep", step), true);
        }
        // the arrows go step by step through all lessons and back, over the borders of the chapters as well
        view(all, "simple_steps", s -> {
            Minecraft mc = Minecraft.getInstance();
            call(s, "openStep", 1);
            for (int n = 1; n < Course.STEPS.size(); n++) {
                drawn(mc, s);
                expect("step", n, object(s, "lessonStep"));
                clickPlace(s, "lesson.next");
            }
            for (int n = Course.STEPS.size(); n > 7; n--) {
                drawn(mc, s);
                expect("step back", n, object(s, "lessonStep"));
                clickPlace(s, "lesson.prev");
            }
        }, true);
        view(all, "simple_items", s -> {
            call(s, "openStep", 93);
            s.selectPartIndex(Course.first(model(s).design(), "link_in"));
            set(s, "frequencySlot", 0);
            drawn(Minecraft.getInstance(), s);
            var box = (net.minecraft.client.gui.components.EditBox) object(s, "itemBox");
            s.mouseClicked(box.getX() + 3, box.getY() + 3, 0);
            s.charTyped('a', 0);
            s.charTyped('l', 0);
        }, true);
        view(all, "simple_lesson_drop", s -> model(s).startPlacing("switch"), true);
        view(all, "simple_lesson_why", s -> {
            call(s, "openChapter", 4);
            Course.draw(model(s), 24);
            call(s, "enterStep", 24);
        }, true);
        view(all, "simple_logic", s -> {
            s.loadExample("two_keys");
            set(s, "hintVisible", false);
            set(s, "group", "LOGIC");
        }, false);
        view(all, "simple_led", s -> {
            s.placePart("switch", 6, 10);
            s.placePart("led", 22, 10);
            set(s, "group", "OUTPUT");
        }, false);
        view(all, "simple_all", s -> set(s, "group", "ALL"), false);
        view(all, "simple_volts", s -> {
            s.loadExample("transistor_blinker");
            set(s, "group", "ALL");
            set(s, "paletteTab", "ANALOG");
            s.selectPartIndex(3);
        }, false);
        view(all, "simple_advanced", s -> {
            s.loadExample("tank_keeper");
            set(s, "advanced", true);
            set(s, "group", "ALL");
            set(s, "paletteTab", "EXAMPLES");
            s.selectPartIndex(0);
        }, false);
        view(all, "simple_wire", s -> {
            s.loadExample("two_keys");
            var d = model(s).design();
            for (int i = 0; i < d.copper[0].length; i++) {
                int x = i % d.width, y = i / d.width;
                if (d.copper[0][i] != 0 && model(s).hitPart(x, y) < 0) {
                    clickCell(s, x + 0.5, y + 0.5);
                    break;
                }
            }
        }, false);
        all.add(new Shots.Shot("editor_drafts", player -> {
            player.teleportTo(POS.getX() + 0.5, POS.getY(), POS.getZ() + 2.5);
            player.serverLevel().setBlockAndUpdate(POS, Reg.TABLE.get().defaultBlockState());
            var table = (TableBlock.Entity) player.serverLevel().getBlockEntity(POS);
            table.save("Door", Examples.get("door_timer"));
            table.save("Design", Examples.get("combination_lock"));
        }, EditorShots::drafts, 160));
        // the creative table beside the normal one, its windows, and the board it gives
        all.add(new Shots.Shot("ctable_world", player -> {
            var level = player.serverLevel();
            level.setDayTime(6000);
            level.setBlockAndUpdate(POS, Reg.CREATIVE_TABLE.get().defaultBlockState());
            level.setBlockAndUpdate(POS.east(2), Reg.TABLE.get().defaultBlockState());
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(Reg.CREATIVE_TABLE_ITEM.get()));
            player.getInventory().setItem(1, new ItemStack(Reg.TABLE_ITEM.get()));
            player.teleportTo(level, POS.getX() + 1.5, POS.getY() + 0.6, POS.getZ() - 2.2, 0, 32);
        }, mc -> mc.setScreen(null), 20));
        all.add(new Shots.Shot("ctable_window", player -> {
        }, mc -> Screens.openTable(POS, Map.of()), 5));
        all.add(new Shots.Shot("ctable_rules", player -> {
        }, mc -> Screens.openRules(POS, "Store keeper", Rules.TEMPLATES.getFirst().rules()), 5));
        all.add(new Shots.Shot("ctable_print", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            ((CircuitScreen) mc.screen).loadExample("tank_keeper");
            ((CircuitScreen) mc.screen).openPrint();
        }, 5));
        all.add(new Shots.Shot("ctable_taken", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            CircuitScreen screen = (CircuitScreen) mc.screen;
            screen.loadExample("tank_keeper");
            screen.openPrint();
            int mw = Math.min(screen.width - 20, 300);
            later(mc, 1, () -> screen.mouseClicked((screen.width + mw) / 2.0 - 36, (screen.height + 132) / 2.0 - 13, 0));
            later(mc, 3, () -> {
                expect("the player holds a finished board", true, mc.player.getInventory().contains(
                        i -> i.is(Reg.DRILLED_PCB.get()) && i.getOrDefault(Reg.SOLDERED.get(), false)));
                CreateCircuit.LOGGER.info("SHOT CHECK finished");
            });
        }, 80));
        // empty Engineer's Table with first-time hint and palette
        all.add(new Shots.Shot("editor_empty", player -> {
            player.serverLevel().setBlockAndUpdate(POS, Reg.TABLE.get().defaultBlockState());
        }, mc -> Screens.openEditor(POS, List.of("Blinker", "My Adder")), 5));
        all.add(new Shots.Shot("editor_table", player -> {
        }, mc -> Screens.openTable(POS, Map.of()), 5));
        all.add(new Shots.Shot("editor_rules", player -> {
        }, mc -> Screens.openRules(POS, "Store keeper", Rules.TEMPLATES.getFirst().rules()), 5));
        all.add(new Shots.Shot("editor_rules_many", player -> {
        }, mc -> Screens.openRules(POS, "Factory", MANY), 5));
        all.add(new Shots.Shot("editor_print", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("tank_keeper");
                screen.openPrint();
            }
        }, 5));
        all.add(new Shots.Shot("editor_print_big", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("computer");
                screen.openPrint();
            }
        }, 5));

        // first steps: the hint names the next step while the property panel is open
        all.add(new Shots.Shot("editor_hint", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.placePart("switch", 8, 9);
                screen.placePart("led", 18, 9);
            }
        }, 8));

        // blinker example running in simulation
        all.add(new Shots.Shot("editor_blinker", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of("Blinker"));
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("blinker");
                screen.setSimRunning(true);
            }
        }, 12));

        // 8-bit computer example fitted to canvas
        all.add(new Shots.Shot("editor_computer", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("computer");
                screen.setSimRunning(true);
            }
        }, 10));

        // palette search active
        all.add(new Shots.Shot("editor_search", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("two_keys");
                screen.setSearchQuery("and");
            }
        }, 5));

        all.add(new Shots.Shot("editor_link", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.setSearchQuery("mesaj");
            }
        }, 5));

        // property panel open for a selected part (sensor in tank_keeper)
        all.add(new Shots.Shot("editor_props", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("tank_keeper");
                screen.selectPartIndex(0);
            }
        }, 5));

        // MCU program editor modal open with hello example
        all.add(new Shots.Shot("editor_code", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("hello");
                screen.selectPartIndex(0);
                screen.openCodeModalForSelected();
            }
        }, 5));

        // the same program as assembly, a program with a mistake, and an empty one
        all.add(new Shots.Shot("editor_code_assembly", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("tank_program");
                screen.selectPartIndex(0);
                screen.openCodeModalForSelected();
                screen.showAssembly();
            }
        }, 5));
        all.add(new Shots.Shot("editor_code_mistake", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("hello");
                screen.selectPartIndex(0);
                screen.openCodeModalForSelected();
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_UP, 0, 0);
                // typed like a player would, with automatic steps in and out
                for (char c : "forever\nif key > 0\nprint \"HI\", line\nelse\nx = lebel\nend\nend\nlevel = 1\n".toCharArray()) {
                    if (c == '\n') {
                        screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                    } else {
                        screen.charTyped(c, 0);
                    }
                }
            }
        }, 5));

        // a program becomes a library, and another one uses it
        for (String shot : new String[]{"libraries", "import"}) {
            all.add(new Shots.Shot("editor_code_" + shot, player -> {
            }, mc -> {
                Screens.openEditor(POS, List.of());
                if (mc.screen instanceof CircuitScreen screen) {
                    screen.loadExample("hello");
                    screen.selectPartIndex(0);
                    screen.openCodeModalForSelected();
                    screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_A, 0, org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL);
                    write(screen, "# Counts what comes in\nbig total\ndefine add big x\ntotal = total + x\nreturn total\nend\n");
                    screen.showLibraries();
                    write(screen, "rpm save counter\nrpm list\nrpm dance\n");
                    if (shot.equals("import")) {
                        screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0);
                        screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_A, 0, org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL);
                        write(screen, "import \"counter\"\nbig sum\nsum = counter.add(1000)\nprint sum");
                        screen.tryProgram(3);
                    }
                }
            }, 5));
        }

        // the page that runs a program line by line, a selection, and the search for an example
        for (String shot : new String[]{"trial", "select"}) {
            all.add(new Shots.Shot("editor_code_" + shot, player -> {
            }, mc -> {
                Screens.openEditor(POS, List.of());
                if (mc.screen instanceof CircuitScreen screen) {
                    screen.loadExample("password_door");
                    screen.selectPartIndex(2);
                    screen.openCodeModalForSelected();
                    if (shot.equals("trial")) {
                        screen.tryProgram(4);
                        for (char c : "BRA".toCharArray()) {
                            screen.charTyped(c, 0);
                            screen.nextTrialLines(11);
                        }
                    } else {
                        for (int i = 0; i < 6; i++) {
                            screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, 0, i < 2 ? 0 : org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT);
                        }
                    }
                }
            }, 5));
        }
        // selecting by mouse, erasing, undo, and the buttons of the trial page
        all.add(new Shots.Shot("editor_code_mouse", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("password_door");
                screen.selectPartIndex(2);
                screen.openCodeModalForSelected();
                CompletableFuture.runAsync(() -> useMouse(screen), CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
                    if (e != null) {
                        CreateCircuit.LOGGER.error("SHOT FAILED editor_code_mouse", e);
                    }
                });
            }
        }, 40));
        all.add(new Shots.Shot("editor_search_example", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.setSearchQuery("password");
            }
        }, 5));

        // live board inspection view
        all.add(new Shots.Shot("editor_live", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example("running_light"));
        }, mc -> {
            CircuitRef ref = Reg.example("running_light").get(Reg.CIRCUIT.get());
            if (ref != null) {
                Screens.openBoard(POS, 0, ref);
            }
        }, 15));

        // the window of the printer with a picture of ours
        all.add(new Shots.Shot("editor_printer", player -> {
        }, mc -> {
            Screens.openPrinter(POS, 5);
            try {
                java.nio.file.Path file = java.nio.file.Files.createTempFile("stripes", ".jpg");
                java.nio.file.Files.write(file, com.cem.create_circuit.gametest.PanelTests.stripes(600, 300));
                var field = mc.screen.getClass().getDeclaredField("picture");
                field.setAccessible(true);
                field.set(mc.screen, com.cem.create_circuit.client.PictureFiles.read(file));
                java.nio.file.Files.delete(file);
            } catch (ReflectiveOperationException | java.io.IOException e) {
                throw new IllegalStateException(e);
            }
        }, 10));

        // both bytes of a 16-bit number have to arrive in the window
        all.add(new Shots.Shot("editor_live_wide", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example(com.cem.create_circuit.logic.Lessons.PREFIX + "add16"));
        }, mc -> Screens.openBoard(POS, 0, Reg.example(com.cem.create_circuit.logic.Lessons.PREFIX + "add16").get(Reg.CIRCUIT.get())), 40));

        all.add(new Shots.Shot("editor_wide_code", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example(com.cem.create_circuit.logic.Lessons.PREFIX + "mcu16"));
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example(com.cem.create_circuit.logic.Lessons.PREFIX + "mcu16").get(Reg.CIRCUIT.get()));
            read(mc, com.cem.create_circuit.logic.Lessons.PREFIX + "mcu16", "mcu16", true);
        }, 60));
        all.add(new Shots.Shot("editor_wide_part", player -> {
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example(com.cem.create_circuit.logic.Lessons.PREFIX + "mcu16").get(Reg.CIRCUIT.get()));
            read(mc, com.cem.create_circuit.logic.Lessons.PREFIX + "mcu16", "mcu16", false);
        }, 60));

        // reading a running board: a part, its program, and a wire
        all.add(new Shots.Shot("editor_read_part", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example("pong"));
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example("pong").get(Reg.CIRCUIT.get()));
            read(mc, "pong", "mcu", false);
        }, 60));
        all.add(new Shots.Shot("editor_read_code", player -> {
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example("pong").get(Reg.CIRCUIT.get()));
            read(mc, "pong", "mcu", true);
        }, 60));
        all.add(new Shots.Shot("editor_read_hover", player -> {
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example("pong").get(Reg.CIRCUIT.get()));
            point(mc, "pong", 0);
        }, 60));

        // changing a card in place: the settings of a wireless part, the search for its item, and what is saved
        for (int i = 0; i < 3; i++) {
            int step = i;
            all.add(new Shots.Shot("editor_tune_" + i, player -> {
                var level = player.serverLevel();
                level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
                ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example("remote_toggle"));
            }, mc -> {
                Screens.openBoard(POS, 0, Reg.example("remote_toggle").get(Reg.CIRCUIT.get()));
                read(mc, "remote_toggle", "link_in", false);
                CompletableFuture.runAsync(() -> {
                    var s = mc.screen;
                    drawn(mc, s);
                    s.mouseClicked(field(s, "propX") + 20, field(s, "propY") + field(s, "propH") - 12, 0);
                    if (step > 0) {
                        drawn(mc, s);
                        s.mouseClicked(field(s, "propX") + 50, field(s, "propY") + 40, 0);
                        drawn(mc, s);
                        "clo".chars().forEach(c -> s.charTyped((char) c, 0));
                    }
                    if (step > 1) {
                        drawn(mc, s);
                        s.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                        drawn(mc, s);
                        s.mouseClicked(field(s, "propX") + 20, field(s, "propY") + field(s, "propH") - 12, 0);
                    }
                }, CompletableFuture.delayedExecutor(1500, TimeUnit.MILLISECONDS, mc)).whenComplete((v, e) -> {
                    if (e != null) {
                        CreateCircuit.LOGGER.error("SHOT FAILED tuning", e);
                    }
                });
            }, 60));
        }

        // 7b. Turning a dial there: 5 left clicks, 2 right clicks, wheel 3 up and 1 down make 5
        all.add(new Shots.Shot("editor_dial", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example("combination_lock"));
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example("combination_lock").get(Reg.CIRCUIT.get()));
            CompletableFuture.runAsync(() -> {
                var s = mc.screen;
                double zoom = field(s, "zoom"), x = field(s, "viewX") + (4.5 - field(s, "camX")) * zoom, y = field(s, "viewY") + (5.5 - field(s, "camY")) * zoom;
                for (int i = 0; i < 7; i++) {
                    s.mouseClicked(x, y, i < 5 ? 0 : 1);
                    s.mouseReleased(x, y, i < 5 ? 0 : 1);
                }
                for (int i = 0; i < 4; i++) {
                    s.mouseScrolled(x, y, 0, i < 3 ? 1 : -1);
                }
                double scale = mc.getWindow().getGuiScale();
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * scale, y * scale);
            }, CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
                if (e != null) {
                    CreateCircuit.LOGGER.error("SHOT FAILED editor_dial", e);
                }
            });
        }, 50));
        all.add(new Shots.Shot("editor_dial_after", player -> CreateCircuit.LOGGER.info("SHOT dial is {}, should be 5",
                ((CircuitHostEntity) player.serverLevel().getBlockEntity(POS)).runner(0).sim().cell(0).out(0)), mc -> {
        }, 5));

        // boards with volts: part pointed at (-1 for none), and the resistor value that burns the LED
        volts(all, "editor_volts_nand", "transistor_nand", 4, 0);
        volts(all, "editor_volts_led", "first_led", 1, 330);
        volts(all, "editor_volts_burnt", "first_led", 2, 10);
        volts(all, "editor_volts_flasher", "transistor_blinker", -1, 0);
        volts(all, "editor_volts_rc", "rc_blinker", -1, 0);
        volts(all, "editor_volts_terminal", "hello", -2, 0);
        all.add(new Shots.Shot("editor_volts_tab", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of());
            if (mc.screen instanceof CircuitScreen screen) {
                screen.loadExample("transistor_blinker");
                screen.selectPartIndex(3);
                screen.setSearchQuery("volt");
            }
        }, 15));
        all.add(new Shots.Shot("editor_volts_live", player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(POS, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
            ((CircuitHostEntity) level.getBlockEntity(POS)).setCard(0, Reg.example("transistor_nand"));
        }, mc -> {
            Screens.openBoard(POS, 0, Reg.example("transistor_nand").get(Reg.CIRCUIT.get()));
            point(mc, "transistor_nand", 8);
        }, 50));

        // Interface Module configuration screen
        all.add(new Shots.Shot("editor_module", player -> {
        }, mc -> Screens.openModule(POS, 2, 5, 78), 5));

        for (int source : new int[]{1, 6, 7}) {
            all.add(new Shots.Shot("editor_panel_gauge_" + source, player -> {
                player.serverLevel().setBlockAndUpdate(POS.above(3), Reg.DASHBOARD_GAUGE.get().defaultBlockState());
                ((DashboardGaugeBlock.Entity) player.serverLevel().getBlockEntity(POS.above(3))).configure(source, 4, 100);
            }, mc -> Screens.openGauge(POS.above(3), 0), 5));
        }
        all.add(new Shots.Shot("editor_panel_gauges", player -> player.serverLevel().setBlockAndUpdate(POS.above(3), Reg.GAUGE_PANEL.get().defaultBlockState()),
                mc -> Screens.openGauge(POS.above(3), 2), 5));
        all.add(new Shots.Shot("editor_panel_speaker", player -> {
        }, mc -> Screens.openSpeaker(POS, 6, 4, 2), 5));
        all.add(new Shots.Shot("editor_panel_files", player -> {
        }, mc -> {
            Screens.openEditor(POS, List.of("Door", "Design"));
            project((CircuitScreen) mc.screen);
        }, 5));

        all.add(new Shots.Shot("editor_fuse_box", player -> {
        }, mc -> Screens.openFuseBox(POS, 300, 16), 5));
        all.add(new Shots.Shot("editor_resistor", player -> {
        }, mc -> Screens.openResistor(POS, new ColorCode(4, 7, 1)), 5));

        // keyboard typing overlay
        all.add(new Shots.Shot("editor_keyboard", player -> {
        }, mc -> Screens.openKeyboard(POS), 5));
    }

    private static void write(CircuitScreen screen, String text) {
        for (char c : text.toCharArray()) {
            if (c == '\n') {
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
            } else {
                screen.charTyped(c, 0);
            }
        }
    }
}

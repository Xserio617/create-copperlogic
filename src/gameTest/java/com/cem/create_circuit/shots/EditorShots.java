package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.CircuitScreen;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.logic.Tracer;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.List;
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
    private static void point(Minecraft mc, String example, int part) {
        CompletableFuture.runAsync(() -> {
            var s = mc.screen;
            Part p = Examples.get(example).parts.get(part);
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            double zoom = field(s, "zoom"), scale = mc.getWindow().getGuiScale();
            double x = field(s, "viewX") + (p.x + spec.width(p.rot) / 2.0 - field(s, "camX")) * zoom;
            double y = field(s, "viewY") + (p.y + spec.height(p.rot) / 2.0 - field(s, "camY")) * zoom;
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * scale, y * scale);
        }, CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, mc)).whenComplete((v, e) -> {
            if (e != null) {
                CreateCircuit.LOGGER.error("SHOT FAILED {}", example, e);
            }
        });
    }

    static void add(List<Shots.Shot> all) {
        // empty Engineer's Table with first-time hint and palette
        all.add(new Shots.Shot("editor_empty", player -> {
            player.serverLevel().setBlockAndUpdate(POS, Reg.TABLE.get().defaultBlockState());
        }, mc -> Screens.openEditor(POS, List.of("Blinker", "My Adder")), 5));
        all.add(new Shots.Shot("editor_table", player -> {
        }, mc -> Screens.openTable(POS, List.of()), 5));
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

        all.add(new Shots.Shot("editor_fuse_box", player -> {
        }, mc -> Screens.openFuseBox(POS, 300, 16), 5));
        all.add(new Shots.Shot("editor_resistor", player -> {
        }, mc -> Screens.openResistor(POS, new ColorCode(4, 7, 1)), 5));

        // keyboard typing overlay
        all.add(new Shots.Shot("editor_keyboard", player -> {
        }, mc -> Screens.openKeyboard(POS), 5));
    }
}

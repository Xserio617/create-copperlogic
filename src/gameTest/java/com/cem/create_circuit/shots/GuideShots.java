package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.client.guide.GuideScreen;
import com.cem.create_circuit.compat.Compat;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/** Automated screenshots of the Engineer's Handbook, including its moving pages and live circuits. */
final class GuideShots {

    private static final String[] CHAPTERS = {"start", "fabrication", "troubleshooting", "power", "wiring", "measure", "volts", "redstone",
            "sensors", "links", "automation", "compat", "vehicles", "gates", "memory", "chips", "part_catalog", "example_catalog", "buses", "screens", "wrench",
            "processor", "computer"};

    private GuideShots() {
    }

    private static void open(List<Shots.Shot> all, String name, int ticks, boolean still, Consumer<GuideScreen> then) {
        all.add(new Shots.Shot(name, p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            if (still) {
                screen.skipAnimation();
            }
            then.accept(screen);
        }, ticks));
    }

    private static void check(boolean ok, String what) {
        CreateCircuit.LOGGER.info("SHOT CHECK {} {}", ok ? "ok" : "WRONG", what);
    }


    static void add(List<Shots.Shot> all) {
        // the cover opens
        for (int ticks : new int[]{2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23}) {
            open(all, "guide_open_" + ticks, ticks, false, s -> {
            });
        }
        open(all, "guide_menu", 12, true, s -> {
            List<String> missing = s.sceneKeys().stream().filter(k -> !I18n.exists(k)).toList();
            check(missing.isEmpty(), "every moving picture has its sentence " + missing);
        });
        open(all, "guide_menu_search", 5, true, s -> {
            s.mouseClicked(-1, -1, 0);
            s.children().getFirst().setFocused(true);
            s.setFocused(s.children().getFirst());
            for (char c : "lamba".toCharArray()) {
                s.charTyped(c, 0);
            }
        });
        for (String subject : List.of("start", "electric", "automation", "circuits", "computer", "advanced")) {
            open(all, "guide_subject_" + subject, 8, true, s -> s.selectSubject(subject));
        }
        // leaves on their way
        for (int ticks : new int[]{1, 2, 3, 4, 5, 6, 7, 8}) {
            open(all, "guide_turn_" + ticks, ticks, true, s -> {
                s.selectChapter("wiring");
                s.turn(false);
            });
            open(all, "guide_turnback_" + ticks, ticks, true, s -> {
                s.selectChapter("wiring");
                s.setPage(2);
                s.turn(true);
            });
            open(all, "guide_turnmany_" + ticks, ticks + 1, true, s -> s.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0));
        }
        // F1 in the editor: the cover alone opens, and the second Escape leads back at once
        for (int ticks : new int[]{7, 30}) {
            all.add(new Shots.Shot("guide_editor_" + ticks, p -> {
            }, mc -> {
                var before = new net.minecraft.client.gui.screens.ChatScreen("");
                GuideScreen screen = GuideScreen.forPart("led", before, d -> {
                });
                mc.setScreen(screen);
                screen.onClose();
                screen.onClose();
                check(mc.screen == before, "closing twice leads back to the editor");
                mc.setScreen(GuideScreen.forPart("led", before, d -> {
                }));
            }, ticks));
        }
        open(all, "guide_close_8", 8, true, GuideScreen::onClose);
        open(all, "guide_close_16", 16, true, GuideScreen::onClose);
        open(all, "guide_closed", 30, true, GuideScreen::onClose);
        all.add(new Shots.Shot("guide_walk", p -> {
        }, mc -> {
            check(mc.screen == null, "the book is gone after closing");
            GuideScreen s = new GuideScreen();
            mc.setScreen(s);
            s.skipAnimation();
            // every leaf from the first to the last and back again
            int there = walk(s, false), back = walk(s, true);
            check(there == back && there > 25, "leaves there " + there + ", back " + back);
            check(s.currentChapterId().isEmpty(), "back at the menu");
        }, 5));

        for (String chapter : CHAPTERS) {
            if (chapter.equals("vehicles") && !Compat.AERONAUTICS) {
                continue;
            }
            open(all, "guide_main_" + chapter, 6, true, s -> s.selectChapter(chapter));
        }
        // every step of every moving picture; the number of steps, and on which pages the chapter goes on
        String[] scenes = {"start 0 5", "fabrication 0 5", "troubleshooting 0 3", "power 0 4", "wiring 0 4", "wiring 2 5", "measure 0 5", "measure 2 3",
                "volts 0 3", "redstone 0 3", "sensors 0 3", "links 0 2", "automation 0 3", "compat 0 2", "gates 0 4", "memory 0 3", "chips 0 3",
                "buses 0 3", "screens 0 3", "wrench 0 4", "processor 0 4", "computer 0 3", "vehicles 0 4"};
        for (String line : scenes) {
            String[] scene = line.split(" ");
            if (scene[0].equals("vehicles") && !Compat.AERONAUTICS) {
                continue;
            }
            for (int step = 0; step < Integer.parseInt(scene[2]); step++) {
                int at = step;
                open(all, "guide_step_" + scene[0] + "_" + scene[1] + "_" + (step + 1), 24, true, s -> {
                    s.selectChapter(scene[0]);
                    s.setPage(Integer.parseInt(scene[1]));
                    s.showStep(at);
                });
            }
        }
        open(all, "guide_live", 5, true, s -> {
            s.selectChapter("start");
            s.clickDemoSwitch();
        });
        for (String chapter : CHAPTERS) {
            if (chapter.equals("vehicles") && !Compat.AERONAUTICS) {
                continue;
            }
            for (int page = 0; page < 14; page += 2) {
                int at = page;
                open(all, "guide_details_" + chapter + "_" + page, 4, true, s -> {
                    s.selectChapter(chapter);
                    s.selectDetails();
                    s.setPage(at);
                });
            }
        }
        for (String part : List.of("nand", "not", "tri8", "reg_file", "terminal", "mcu", "control_unit", "sensor", "led", "battery", "ground",
                "resistor", "pot", "capacitor", "diode", "diode_led", "npn", "pnp", "adc8", "dac8")) {
            open(all, "guide_part_" + part, 5, true, s -> s.selectPart(part));
        }
        for (String chapter : GuideScreen.topicsOfAdvanced().keySet()) {
            open(all, "guide_adv_index_" + chapter, 5, true, s -> s.selectChapter("adv_" + chapter));
        }
        // the first page of every topic at every step, then its other pages
        GuideScreen.topicsOfAdvanced().forEach((chapter, topics) -> topics.forEach((topic, pictures) -> {
            for (int page = 0; page < 24; page += 2) {
                int on = page;
                for (int step = 0; step < (page == 0 ? Math.max(1, pictures) : 1); step++) {
                    int at = step;
                    all.add(new Shots.Shot("guide_adv_" + chapter + "_" + topic + "_" + (page < 10 ? "0" : "") + page + "_" + (step + 1), p -> {
                    }, mc -> {
                        GuideScreen s = new GuideScreen();
                        mc.setScreen(s);
                        s.skipAnimation();
                        s.selectTopic(topic);
                        Shots.skip = !s.forward(on);
                        s.showStep(at);
                    }, on == 0 ? 30 : 4));
                }
            }
        }));
        open(all, "guide_example_catalog", 5, true, s -> s.selectExample("tank_keeper"));
    }

    private static int walk(GuideScreen s, boolean back) {
        int n = 0;
        while (n < 2000) {
            s.turn(back);
            if (s.isStill()) {
                break;
            }
            s.skipAnimation();
            n++;
        }
        return n;
    }
}

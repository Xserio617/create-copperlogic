package com.cem.create_circuit.shots;

import com.cem.create_circuit.client.guide.GuideScreen;

import java.util.List;

/** Automated screenshots of the Engineer's Handbook, including live interactive circuits. */
final class GuideShots {

    private GuideShots() {
    }

    static void add(List<Shots.Shot> all) {
        all.add(new Shots.Shot("guide_start", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("start");
        }, 5));

        all.add(new Shots.Shot("guide_start_lit", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("start");
            screen.clickDemoSwitch();
        }, 5));

        all.add(new Shots.Shot("guide_fabrication", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("fabrication");
        }, 5));

        all.add(new Shots.Shot("guide_fabrication_next", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("fabrication");
            screen.setPage(2);
        }, 5));

        // wires and motors, page by page
        for (int page = 0; page < 10; page += 2) {
            int at = page;
            all.add(new Shots.Shot("guide_wiring_" + page, p -> {
            }, mc -> {
                GuideScreen screen = new GuideScreen();
                mc.setScreen(screen);
                screen.selectChapter("wiring");
                screen.setPage(at);
            }, 10));
        }

        for (int page = 0; page < 10; page += 2) {
            int at = page;
            all.add(new Shots.Shot("guide_volts_" + page, p -> {
            }, mc -> {
                GuideScreen screen = new GuideScreen();
                mc.setScreen(screen);
                screen.selectChapter("volts");
                screen.setPage(at);
            }, 25));
        }

        for (int page = 0; page < 10; page += 2) {
            int at = page;
            all.add(new Shots.Shot("guide_measure_" + page, p -> {
            }, mc -> {
                GuideScreen screen = new GuideScreen();
                mc.setScreen(screen);
                screen.selectChapter("measure");
                screen.setPage(at);
            }, 10));
        }

        all.add(new Shots.Shot("guide_automation", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("automation");
        }, 5));

        all.add(new Shots.Shot("guide_gates", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("gates");
            screen.clickDemoSwitch();
        }, 5));

        for (int spread = 0; spread < 4; spread++) {
            int page = spread * 2;
            all.add(new Shots.Shot("guide_wrench_" + (spread + 1), p -> {
            }, mc -> {
                GuideScreen screen = new GuideScreen();
                mc.setScreen(screen);
                screen.selectChapter("wrench");
                screen.setPage(page);
            }, 5));
        }

        all.add(new Shots.Shot("guide_processor", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("processor");
        }, 5));

        all.add(new Shots.Shot("guide_processor_next", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("processor");
            screen.setPage(2);
        }, 5));

        all.add(new Shots.Shot("guide_troubleshooting", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectChapter("troubleshooting");
        }, 5));

        all.add(new Shots.Shot("guide_part_catalog", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectPart("nand");
        }, 5));

        for (String part : List.of("not", "tri8", "reg_file", "terminal", "mcu", "control_unit", "sensor", "led", "battery", "ground", "resistor", "pot",
                "capacitor", "diode", "diode_led", "npn", "pnp", "adc8", "dac8")) {
            all.add(new Shots.Shot("guide_part_" + part, p -> {
            }, mc -> {
                GuideScreen screen = new GuideScreen();
                mc.setScreen(screen);
                screen.selectPart(part);
            }, 5));
        }

        all.add(new Shots.Shot("guide_example_catalog", p -> {
        }, mc -> {
            GuideScreen screen = new GuideScreen();
            mc.setScreen(screen);
            screen.selectExample("tank_keeper");
        }, 5));
    }
}

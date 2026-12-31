package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.client.ClientConfig;
import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Rpm;
import com.cem.create_circuit.logic.wrench.Shelf;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** The page of the program window with the player's libraries and the command line for them. */
final class LibraryPage {

    static final Shelf SHELF = new Shelf(FMLPaths.GAMEDIR.get().resolve("copperlogic").resolve("libraries"));

    private static final int LINE_H = 10;
    private static final int LONGEST_COMMAND = 80;
    private static final int LINES_KEPT = 200;

    private final CodeModal window;
    private final Rpm rpm = new Rpm(SHELF, this::say, ClientConfig.LIBRARY_DOWNLOADS.get() ? new BoltWeb() : null,
            Util.ioPool(), Minecraft.getInstance());
    private List<Library> all = List.of();
    private final List<Component> said = new ArrayList<>();
    private String typed = "";
    private String last = "";
    private int scroll;
    private int x, y, w, listH, saveX, saveY, saveW;

    LibraryPage(CodeModal window) {
        this.window = window;
    }

    /** Reads the shelf again; files may have been put there by hand. */
    void open() {
        all = SHELF.all();
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - 1));
        if (said.isEmpty()) {
            run("help");
        }
    }

    private void say(String message) {
        if (message.startsWith("line:")) {
            said.add(Component.literal(message.substring(5)));
        } else if (message.startsWith("wrong:")) {
            int bar = message.indexOf('|');
            said.add(Component.literal(CodeModal.message("wrench.create_circuit.",
                    Integer.parseInt(message.substring(6, bar)), message.substring(bar + 1))));
        } else {
            said.add(CodeModal.sentence("rpm.create_circuit.", message));
        }
        while (said.size() > LINES_KEPT) {
            said.removeFirst();
        }
    }

    void run(String command) {
        rpm.run(command, window.source(), () -> say("renewed:" + window.renewLibraries()), () -> {
            all = SHELF.all();
            window.shelfChanged();
        });
    }

    private int rows() {
        return Math.max(1, (listH - 4) / LINE_H);
    }

    void render(GuiGraphics g, Font font, int x, int y, int w, int h, int mouseX, int mouseY, boolean blink) {
        this.x = x;
        this.y = y;
        this.w = w;
        listH = h * 2 / 5;
        UiTheme.drawPanel(g, x, y, w, listH);
        g.enableScissor(x + 2, y + 2, x + w - 2, y + listH - 2);
        if (all.isEmpty()) {
            int ty = y + 5;
            for (FormattedCharSequence line : font.split(Component.translatable("rpm.create_circuit.empty"), w - 12)) {
                g.drawString(font, line, x + 5, ty, UiTheme.TEXT_MUTED, false);
                ty += LINE_H;
            }
        }
        for (int i = 0; i < rows() && scroll + i < all.size(); i++) {
            Library l = all.get(scroll + i);
            int ly = y + 4 + i * LINE_H;
            boolean used = window.imports(l);
            boolean over = mouseX >= x && mouseX < x + w && mouseY >= ly - 1 && mouseY < ly + LINE_H - 1;
            if (over && !used) {
                g.fill(x + 2, ly - 1, x + w - 2, ly + LINE_H - 1, 0x33FFC24A);
            }
            g.drawString(font, used ? "=" : "+", x + 5, ly, used ? UiTheme.OK : UiTheme.BRASS_LIGHT, false);
            String name = l.name() + (l.version().isEmpty() ? "" : " " + l.version());
            g.drawString(font, name, x + 14, ly, used ? UiTheme.OK : UiTheme.TEXT, false);
            int ax = x + 14 + Math.max(110, font.width(name) + 8);
            g.drawString(font, font.plainSubstrByWidth(l.about(), x + w - 6 - ax), ax, ly, UiTheme.TEXT_MUTED, false);
        }
        g.disableScissor();

        int logY = y + listH + 3;
        int inputY = y + h - 14;
        int logH = inputY - 2 - logY;
        UiTheme.drawWell(g, x, logY, w, logH);
        List<FormattedCharSequence> lines = new ArrayList<>();
        said.forEach(s -> lines.addAll(font.split(s, w - 10)));
        int fit = Math.max(1, (logH - 4) / LINE_H);
        int from = Math.max(0, lines.size() - fit);
        for (int i = from; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + 5, logY + 3 + (i - from) * LINE_H, UiTheme.TEXT, false);
        }

        String save = Component.translatable("rpm.create_circuit.save_button").getString();
        saveW = font.width(save) + 10;
        saveX = x + w - saveW;
        UiTheme.drawWell(g, x, inputY, w - saveW - 3, 14);
        String line = "> " + typed;
        int room = w - saveW - 16;
        while (font.width(line) > room) {
            line = line.substring(1);
        }
        g.drawString(font, line, x + 5, inputY + 3, UiTheme.SIGNAL, false);
        if (blink) {
            g.fill(x + 5 + font.width(line), inputY + 2, x + 6 + font.width(line), inputY + 11, UiTheme.SIGNAL);
        }
        UiTheme.drawButton(g, font, saveX, inputY, saveW, 14, save, false,
                mouseX >= saveX && mouseX < saveX + saveW && mouseY >= inputY && mouseY < inputY + 14, true);
        saveY = inputY;
    }

    boolean mouseClicked(double mouseX, double mouseY) {
        if (mouseX >= saveX && mouseX < saveX + saveW && mouseY >= saveY && mouseY < saveY + 14) {
            typed = "rpm save ";
            return true;
        }
        if (mouseX < x || mouseX >= x + w || mouseY < y + 3 || mouseY >= y + listH) {
            return false;
        }
        int row = scroll + (int) (mouseY - y - 3) / LINE_H;
        if (row < all.size() && row < scroll + rows() && !window.imports(all.get(row))) {
            window.addImport(all.get(row));
            say("imported:" + all.get(row).name());
        }
        return true;
    }

    void scroll(int by) {
        scroll = Math.clamp(scroll + by, 0, Math.max(0, all.size() - rows()));
    }

    void type(char c) {
        if (typed.length() < LONGEST_COMMAND) {
            typed += c;
        }
    }

    void keyPressed(int key, boolean ctrl) {
        if (ctrl && key == GLFW.GLFW_KEY_V) {
            Minecraft.getInstance().keyboardHandler.getClipboard().lines().findFirst().ifPresent(s -> s.chars().forEach(c -> type((char) c)));
        } else if (key == GLFW.GLFW_KEY_BACKSPACE && !typed.isEmpty()) {
            typed = typed.substring(0, typed.length() - 1);
        } else if (key == GLFW.GLFW_KEY_UP) {
            typed = last;
        } else if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && !typed.isBlank()) {
            last = typed;
            typed = "";
            said.add(Component.literal("> " + last).withColor(UiTheme.SIGNAL));
            run(last);
        }
    }
}

package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.Rules.Condition;
import com.cem.create_circuit.logic.Rules.Result;
import com.cem.create_circuit.logic.Rules.Rule;
import com.cem.create_circuit.logic.Rules.Then;
import com.cem.create_circuit.logic.Rules.When;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Side;
import com.cem.create_circuit.world.TableBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Builds a card from sentences. Every coloured word can be clicked; the order of the words comes from
 * the language file, so each language reads naturally.
 */
final class RuleScreen extends Screen {

    /** @param action gets the mouse button: 0 left, 1 right */
    private record Hit(int x, int y, int w, int h, IntConsumer action, IntConsumer wheel, String tooltip) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private record Menu(int x, int y, List<String> options, int chosen, IntConsumer pick) {
    }

    private static final int LINE = 17;
    private static final int CHIP = 14;

    private final BlockPos pos;
    private final List<String> drafts;
    private final List<Rule> rules;
    private String name;

    private Rules.Plan plan;
    private int cost;
    private boolean dirty;
    private int closing;
    private EditBox nameBox;
    private int scroll;
    private int contentHeight;
    private Menu menu;
    /** The only drawing on the table that saving may replace. */
    private String own;
    /** The player knows that these rules cannot be saved. */
    private boolean leaveAnyway;
    private String toast;
    private boolean toastOk;
    private int toastTicks;

    private final List<Hit> hits = new ArrayList<>();
    private String tooltip;

    // where the next word goes
    private int px, py, pw, ph;
    private int left, right, cx, cy;
    private int clipTop, clipBottom;
    private int mouseX, mouseY;

    /** {@code own}: the drawing on the table that the rules came from, null if they are new. */
    RuleScreen(BlockPos pos, List<String> drafts, String name, String own, List<Rule> rules) {
        super(Component.translatable("rule.create_circuit.title"));
        this.pos = pos;
        this.drafts = drafts;
        this.name = name;
        this.own = own;
        this.rules = new ArrayList<>(rules);
        rebuild();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        layout();
        nameBox = new TextField(font, px + 8, py + 21, 140, 16, Component.translatable("editor.create_circuit.project.name"));
        nameBox.setMaxLength(48);
        nameBox.setValue(name);
        nameBox.setResponder(s -> name = s);
        addWidget(nameBox);
    }

    private void layout() {
        pw = Math.min(width - 12, 430);
        ph = Math.min(height - 10, 280);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    private void rebuild() {
        plan = null;
        cost = 0;
        if (!rules.isEmpty()) {
            try {
                plan = Rules.plan(cardName(), rules);
                cost = plan.design().cost(ClientDesigns.INSTANCE);
            } catch (IllegalStateException e) {
                // no room for the circuit; the footer says so
                plan = null;
            }
        }
    }

    private void changed() {
        dirty = true;
        leaveAnyway = false;
        rebuild();
    }

    private String cardName() {
        return name == null || name.isBlank() ? Component.translatable("template.create_circuit.new").getString() : name.strip();
    }

    @Override
    public void tick() {
        if (closing > 0 && --closing == 0) {
            receiveResult(false, "no_answer", "", "");
        }
        if (toastTicks > 0) {
            toastTicks--;
        }
    }

    @Override
    public void onClose() {
        if (closing == 0 && dirty && plan == null && !rules.isEmpty() && !leaveAnyway) {
            leaveAnyway = true;
            receiveResult(false, "no_room", "", "");
            return;
        }
        // waits for the answer, so work that finds no place on the table is not lost
        if (closing > 0 || !dirty || plan == null) {
            super.onClose();
            return;
        }
        save();
        closing = 60;
    }

    /** Like in the circuit editor, leaving never loses work. */
    private void save() {
        if (dirty && plan != null) {
            String as = Design.saveName(cardName(), own, drafts::contains);
            if (!as.equals(cardName())) {
                nameBox.setValue(as);
                name = as; // the field cuts long names
            }
            own = as;
            plan.design().name = as;
            Net.saveDraft(pos, as, Screens.seen(as), plan.design(), ClientDesigns.INSTANCE);
            dirty = false;
        }
    }

    void receiveResult(boolean ok, String key, String asked, String saved) {
        if (ok && !saved.isEmpty()) {
            if (!asked.equals(saved) && asked.equals(cardName())) {
                own = saved;
                nameBox.setValue(saved);
            }
            if (closing > 0) {
                super.onClose();
                return;
            }
        } else if (!ok && closing > 0) {
            closing = 0; // dirty is off, so the next Esc leaves
        }
        toast = Component.translatable("result.create_circuit." + key).getString();
        toastOk = ok;
        toastTicks = 100;
    }

    // rendering

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        layout();
        hits.clear();
        tooltip = null;
        // an open menu covers everything else
        mouseX = menu == null ? mx : -1;
        mouseY = menu == null ? my : -1;
        g.fill(0, 0, width, height, 0x88000000);
        UiTheme.drawWindow(g, font, title, px, py, pw, ph);
        UiTheme.drawFooter(g, px, py, pw, ph);
        nameBox.setPosition(px + 8, py + 21);
        nameBox.render(g, mouseX, mouseY, partialTick);
        var mount = font.split(Component.translatable("rule.create_circuit.mount"), pw - 166);
        for (int i = 0; i < Math.min(2, mount.size()); i++) {
            g.drawString(font, mount.get(i), px + 156, py + (mount.size() == 1 ? 25 : 20) + i * 10, UiTheme.TEXT_MUTED, false);
        }

        clipTop = py + 42;
        clipBottom = py + ph - 42;
        UiTheme.drawWell(g, px + 6, clipTop - 1, pw - 12, clipBottom - clipTop + 2);
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight - (clipBottom - clipTop)));
        g.enableScissor(px + 7, clipTop, px + pw - 7, clipBottom);
        int y = clipTop + 4 - scroll;
        for (int i = 0; i < rules.size(); i++) {
            y = rule(g, i, y) + 5;
        }
        if (rules.size() < Rules.MAX_RULES) {
            begin(px + 12, px + pw - 14, y);
            chip(g, tr("add_rule"), true, null, b -> {
                rules.add(Rules.fresh());
                changed();
            }, null);
            y += LINE + 2;
        }
        contentHeight = y - (clipTop + 4 - scroll) + 4;
        g.disableScissor();
        if (contentHeight > clipBottom - clipTop) {
            int track = clipBottom - clipTop;
            int bar = Math.max(12, track * track / contentHeight);
            int at = clipTop + (track - bar) * scroll / Math.max(1, contentHeight - track);
            g.fill(px + pw - 10, at, px + pw - 8, at + bar, UiTheme.BRASS);
        }
        footer(g);
        if (menu != null) {
            menu(g, mx, my);
        } else if (tooltip != null) {
            g.renderTooltip(font, font.split(Component.literal(tooltip), 220), mx, my);
        }
    }

    private int rule(GuiGraphics g, int index, int y) {
        Rule r = rules.get(index);
        int top = y;
        // the box behind the words needs their height first
        int bottom = words(null, index, r, y + 4) + 3;
        UiTheme.drawPanel(g, px + 9, top, pw - 21, bottom - top);
        g.fill(px + 10, top + 1, px + 12, bottom - 1, UiTheme.BRASS);
        words(g, index, r, y + 4);
        return bottom;
    }

    /** Draws a rule and returns where it ends; without graphics it only measures. */
    private int words(GuiGraphics g, int index, Rule r, int y) {
        begin(px + 15, px + pw - 48, y);
        int n = r.conditions().size();
        for (int k = 0; k < n; k++) {
            int c = k;
            Condition condition = r.conditions().get(k);
            if (k == 0) {
                text(g, tr("if"), UiTheme.BRASS_LIGHT);
            } else {
                newLine();
                chip(g, tr(r.any() ? "or" : "and"), false, tr("join.tip"), b -> set(index,
                        new Rule(!r.any(), r.conditions(), r.result(), r.hold())), null);
            }
            condition(g, index, c, condition);
            if (n > 1) {
                chip(g, "x", false, tr("remove_condition"), b -> {
                    List<Condition> list = new ArrayList<>(r.conditions());
                    list.remove(c);
                    set(index, new Rule(r.any(), list, r.result(), r.hold()));
                }, null);
            }
        }
        if (n < Rules.MAX_CONDITIONS) {
            chip(g, "+", false, tr("add_condition"), b -> {
                List<Condition> list = new ArrayList<>(r.conditions());
                list.add(Rules.fresh(When.REDSTONE));
                set(index, new Rule(r.any(), list, r.result(), r.hold()));
            }, null);
        }
        newLine();
        text(g, tr("then"), UiTheme.BRASS_LIGHT);
        result(g, index, r);
        int end = cy + LINE;

        int save = cy;
        cx = px + pw - 42;
        cy = y;
        right = px + pw;
        if (index > 0) {
            chip(g, "^", false, tr("up"), b -> {
                rules.add(index - 1, rules.remove(index));
                changed();
            }, null);
        }
        cx = px + pw - 27;
        cy = y;
        chip(g, "x", false, tr("remove_rule"), b -> {
            rules.remove(index);
            changed();
        }, null);
        cy = save;
        return end;
    }

    private void condition(GuiGraphics g, int index, int c, Condition k) {
        When w = k.when();
        String pattern = w.measured() ? "measured" : w.name().toLowerCase(Locale.ROOT);
        for (String word : tr("pattern." + pattern).split(" ")) {
            switch (word) {
                case "{when}" -> choose(g, tr("when." + w.name().toLowerCase(Locale.ROOT)), tr("when.tip"),
                        Arrays.stream(When.values()).map(v -> tr("when." + v.name().toLowerCase(Locale.ROOT))).toList(),
                        w.ordinal(), i -> set(index, c, Rules.fresh(When.values()[i])));
                case "{side}" -> side(g, k.side(), w.measured() ? "read" : "in", s ->
                        set(index, c, new Condition(w, s, k.above(), k.value(), k.release(), k.link())));
                case "{dir}" -> {
                    String key = w.measured() ? k.above() ? "above" : "below" : k.above() ? "on" : "off";
                    chip(g, tr("dir." + key), false, tr("dir.tip"), b -> set(index, c, w.measured() && k.release() != k.value()
                            ? new Condition(w, k.side(), !k.above(), k.release(), k.value(), k.link())
                            : new Condition(w, k.side(), !k.above(), k.value(), k.value(), k.link())), null);
                }
                case "{value}" -> number(g, amount(w, k.value()), step(w, k.value()), d -> {
                    int v = Math.clamp(k.value() + d, 1, w.max);
                    boolean same = k.release() == k.value();
                    set(index, c, new Condition(w, k.side(), k.above(), v, same ? v : k.release(), k.link()));
                });
                case "{release}" -> number(g, amount(w, k.release()), step(w, k.release()), d ->
                        set(index, c, new Condition(w, k.side(), k.above(), k.value(), k.release() + d, k.link())));
                case "{link}" -> link(g, k.link(), l -> set(index, c, new Condition(w, k.side(), k.above(), k.value(), k.release(), l)));
                default -> text(g, word, UiTheme.TEXT);
            }
        }
    }

    private void result(GuiGraphics g, int index, Rule r) {
        Result o = r.result();
        for (String word : tr("pattern.then." + o.then().name().toLowerCase(Locale.ROOT)).split(" ")) {
            switch (word) {
                case "{then}" -> choose(g, tr("then." + o.then().name().toLowerCase(Locale.ROOT)), tr("then.tip"),
                        Arrays.stream(Then.values()).map(v -> tr("then." + v.name().toLowerCase(Locale.ROOT))).toList(),
                        o.then().ordinal(), i -> {
                            Then t = Then.values()[i];
                            set(index, new Result(t, 0, t == Then.SPEED ? 64 : t == Then.LAMP ? 2 : 0,
                                    t == Then.WIRELESS ? "minecraft:redstone|minecraft:lantern" : ""));
                        });
                case "{side}" -> side(g, o.side(), "out", s -> set(index, new Result(o.then(), s, o.value(), o.link())));
                case "{value}" -> number(g, o.value() + " RPM", 8, d -> set(index, new Result(o.then(), o.side(), o.value() + d, o.link())));
                case "{color}" -> {
                    List<String> colors = new ArrayList<>();
                    for (int i = 0; i < LedColors.COUNT; i++) {
                        colors.add(Component.translatable("led.create_circuit." + i).getString());
                    }
                    choose(g, colors.get(LedColors.index(o.value())), null, colors, LedColors.index(o.value()),
                            i -> set(index, new Result(o.then(), 0, i, "")));
                }
                case "{link}" -> link(g, o.link(), l -> set(index, new Result(o.then(), o.side(), o.value(), l)));
                case "{hold}" -> number(g, r.hold() == 0 ? tr("hold.while") : Component.translatable("rule.create_circuit.hold.seconds",
                        r.hold()).getString(), r.hold() >= 60 ? 10 : 1, d -> set(index,
                        new Rule(r.any(), r.conditions(), o, r.hold() + d)));
                default -> text(g, word, UiTheme.TEXT);
            }
        }
    }

    private void footer(GuiGraphics g) {
        int limit = Config.FREE_COST.get();
        String note;
        int color = UiTheme.TEXT_MUTED;
        if (toastTicks > 0) {
            note = toast;
            color = toastOk ? UiTheme.OK : UiTheme.WARN;
        } else if (rules.isEmpty()) {
            note = tr("note.empty");
        } else if (plan == null) {
            note = tr("note.no_room");
            color = UiTheme.ERROR;
        } else if (Rules.feedsItself(rules)) {
            note = tr("note.feeds_itself");
            color = UiTheme.WARN;
        } else if (rules.stream().filter(r -> r.result().then() == Then.SPEED).count() > 1) {
            note = tr("note.speed");
        } else {
            note = Component.translatable("rule.create_circuit.note." + (cost > limit ? "power" : "cost"), cost, limit).getString();
        }
        int y = py + ph - 38;
        g.drawString(font, font.plainSubstrByWidth(note, pw - 16), px + 8, y, color, false);
        if (font.width(note) > pw - 16 && mouseY >= y && mouseY < y + 10 && mouseX >= px && mouseX < px + pw) {
            tooltip = note;
        }
        clipTop = 0;
        clipBottom = height;
        int w = (pw - 24) / 3;
        boolean finished = TableBlock.creative(minecraft.level, pos);
        y = py + ph - 22;
        button(g, px + 8, y, w, tr("show"), false, plan != null, tr("show.tip"), this::showCircuit);
        button(g, px + 12 + w, y, w, tr("save"), false, plan != null, tr("save.tip"), () -> {
            dirty = true;
            save();
        });
        button(g, px + 16 + 2 * w, y, w, tr(finished ? "make" : "print"), true, plan != null, tr(finished ? "make.tip" : "print.tip"), () -> {
            plan.design().name = cardName();
            Net.print(pos, plan.design(), ClientDesigns.INSTANCE);
        });
    }

    private void showCircuit() {
        save();
        CircuitScreen editor = new CircuitScreen(pos, drafts);
        minecraft.setScreen(editor);
        var design = plan.design().copy();
        design.name = cardName();
        editor.open(design, own);
    }

    // words

    private static String tr(String key) {
        return Component.translatable("rule.create_circuit." + key).getString();
    }

    private void begin(int x0, int x1, int y) {
        left = x0;
        right = x1;
        cx = x0;
        cy = y;
    }

    private void newLine() {
        cx = left;
        cy += LINE;
    }

    /** Reserves room for a word and wraps when the line is full. */
    private int take(int w) {
        if (cx + w > right && cx > left) {
            newLine();
            cx += 10;
        }
        int x = cx;
        cx += w + 4;
        return x;
    }

    private void text(GuiGraphics g, String s, int color) {
        int x = take(font.width(s));
        if (g != null) {
            g.drawString(font, s, x, cy + 3, color, false);
        }
    }

    private void hit(GuiGraphics g, int x, int y, int w, String tip, IntConsumer action, IntConsumer wheel) {
        // words that are scrolled out cannot be clicked
        int top = Math.max(y, clipTop);
        int bottom = Math.min(y + CHIP, clipBottom);
        if (g == null || bottom <= top) {
            return;
        }
        Hit hit = new Hit(x, top, w, bottom - top, action, wheel, tip);
        hits.add(hit);
        if (tip != null && hit.contains(mouseX, mouseY)) {
            tooltip = tip;
        }
    }

    private boolean over(int x, int y, int w) {
        return mouseX >= x && mouseX < x + w && mouseY >= Math.max(y, clipTop) && mouseY < Math.min(y + CHIP, clipBottom);
    }

    private void chip(GuiGraphics g, String label, boolean active, String tip, IntConsumer action, IntConsumer wheel) {
        int w = font.width(label) + 8;
        int x = take(w);
        if (g != null) {
            UiTheme.drawButton(g, font, x, cy, w, CHIP, label, active, over(x, cy, w), true);
            hit(g, x, cy, w, tip, action, wheel);
        }
    }

    private void choose(GuiGraphics g, String label, String tip, List<String> options, int chosen, IntConsumer pick) {
        int w = font.width(label) + 16;
        int x = take(w);
        if (g == null) {
            return;
        }
        int y = cy;
        UiTheme.drawButton(g, font, x, y, w, CHIP, "", false, over(x, y, w), true);
        g.drawString(font, label, x + 4, y + 3, UiTheme.SIGNAL, false);
        for (int i = 0; i < 3; i++) {
            g.fill(x + w - 9 + i, y + 6 + i, x + w - 4 - i, y + 7 + i, UiTheme.BRASS_LIGHT);
        }
        hit(g, x, y, w, tip, b -> menu = new Menu(x, y + CHIP, options, chosen, pick), null);
    }

    private void side(GuiGraphics g, int side, String use, IntConsumer pick) {
        List<String> names = new ArrayList<>();
        for (Side s : Side.values()) {
            names.add(s == Side.ANY ? tr("side.any." + use)
                    : Component.translatable("side.create_circuit." + s.name().toLowerCase(Locale.ROOT)).getString());
        }
        choose(g, names.get(Side.of(side).ordinal()), tr("side.tip." + use), names, Side.of(side).ordinal(), pick);
    }

    /** "- 20 % +"; the wheel works as well. */
    private void number(GuiGraphics g, String label, int step, IntConsumer add) {
        int text = Math.max(24, font.width(label) + 6);
        int w = text + 2 * CHIP;
        int x = take(w);
        if (g == null) {
            return;
        }
        UiTheme.drawWell(g, x + CHIP, cy, text, CHIP);
        g.drawString(font, label, x + CHIP + (text - font.width(label)) / 2, cy + 3, UiTheme.SIGNAL, false);
        UiTheme.drawButton(g, font, x, cy, CHIP, CHIP, "-", false, over(x, cy, CHIP), true);
        UiTheme.drawButton(g, font, x + w - CHIP, cy, CHIP, CHIP, "+", false, over(x + w - CHIP, cy, CHIP), true);
        IntConsumer wheel = d -> add.accept(d * (hasShiftDown() ? 1 : step));
        hit(g, x, cy, CHIP, tr("number.tip"), b -> wheel.accept(-1), wheel);
        hit(g, x + w - CHIP, cy, CHIP, tr("number.tip"), b -> wheel.accept(1), wheel);
        hit(g, x + CHIP, cy, text, tr("number.tip"), b -> {
        }, wheel);
    }

    /** The two items of a Redstone Link frequency. */
    private void link(GuiGraphics g, String link, Consumer<String> set) {
        String[] parts = (link + "|").split("\\|", -1);
        String[] items = {parts[0].strip(), parts[1].strip()};
        for (int i = 0; i < 2; i++) {
            int slot = i;
            int x = take(18);
            if (g == null) {
                continue;
            }
            UiTheme.drawWell(g, x, cy - 2, 18, 18);
            ItemStack stack = CircuitScreen.itemFromId(items[i]);
            g.renderItem(stack, x + 1, cy - 1);
            hit(g, x, cy, 18, (stack.isEmpty() ? "" : stack.getHoverName().getString() + ": ") + tr("link.tip"), b -> {
                items[slot] = b == 1 ? "" : CircuitScreen.nextFrequency(items[slot]);
                set.accept(items[0] + "|" + items[1]);
            }, null);
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, boolean active, boolean enabled, String tip, Runnable action) {
        UiTheme.drawButton(g, font, x, y, w, 18, label, active && enabled, over(x, y, w), enabled);
        hit(g, x, y, w, tip, b -> {
            if (enabled) {
                action.run();
            }
        }, null);
    }

    private String amount(When w, int v) {
        if (w.percent()) {
            return Component.translatable("rule.create_circuit.percent", v).getString();
        }
        return w == When.SPEED ? v + " RPM" : w == When.TIME ? Component.translatable("rule.create_circuit.seconds", v).getString() : "" + v;
    }

    private static int step(When w, int v) {
        return w.percent() ? 5 : w == When.COUNT || w == When.SPEED ? 8 : w == When.TIME ? v >= 120 ? 30 : 5 : 1;
    }

    private void set(int index, Rule rule) {
        rules.set(index, rule);
        changed();
    }

    private void set(int index, Result result) {
        Rule r = rules.get(index);
        set(index, new Rule(r.any(), r.conditions(), result, r.hold()));
    }

    private void set(int index, int c, Condition condition) {
        Rule r = rules.get(index);
        List<Condition> list = new ArrayList<>(r.conditions());
        list.set(c, condition);
        // things that happen in a moment start with a useful duration
        set(index, new Rule(r.any(), list, r.result(), condition.when().moment() && r.hold() == 0 ? 5 : r.hold()));
    }

    // menu and input

    private int menuWidth() {
        return menu.options.stream().mapToInt(font::width).max().orElse(40) + 10;
    }

    private int menuX() {
        return Math.clamp(menu.x, 2, Math.max(2, width - menuWidth() - 2));
    }

    private int menuY() {
        int h = menu.options.size() * 12 + 2;
        return menu.y + h > height - 2 ? Math.max(2, height - 2 - h) : menu.y;
    }

    private void menu(GuiGraphics g, int mx, int my) {
        int x = menuX();
        int y = menuY();
        int w = menuWidth();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        UiTheme.drawModal(g, x, y, w, menu.options.size() * 12 + 2);
        for (int i = 0; i < menu.options.size(); i++) {
            int oy = y + 1 + i * 12;
            if (mx >= x && mx < x + w && my >= oy && my < oy + 12) {
                g.fill(x + 1, oy, x + w - 1, oy + 12, UiTheme.PANEL_ACTIVE);
            }
            g.drawString(font, menu.options.get(i), x + 5, oy + 2, i == menu.chosen ? UiTheme.SIGNAL : UiTheme.TEXT, false);
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (menu != null) {
            Menu m = menu;
            int row = (int) Math.floor((my - menuY() - 1) / 12);
            boolean inside = mx >= menuX() && mx < menuX() + menuWidth() && row >= 0 && row < m.options.size();
            menu = null;
            if (inside && row != m.chosen) {
                m.pick.accept(row);
            }
            return true;
        }
        if (nameBox.mouseClicked(mx, my, button)) {
            setFocused(nameBox);
            return true;
        }
        setFocused(null);
        for (Hit hit : List.copyOf(hits)) {
            if (hit.contains(mx, my)) {
                hit.action.accept(button);
                UiTheme.click();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (menu != null) {
            return true;
        }
        for (Hit hit : List.copyOf(hits)) {
            if (hit.wheel != null && hit.contains(mx, my)) {
                hit.wheel.accept(dy > 0 ? 1 : -1);
                return true;
            }
        }
        scroll -= (int) (dy * 14);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (menu != null && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            menu = null;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}

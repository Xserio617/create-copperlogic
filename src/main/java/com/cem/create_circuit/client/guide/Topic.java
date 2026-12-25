package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.guide.GuidePage.Callout;
import com.cem.create_circuit.client.guide.GuidePage.CodeBlock;
import com.cem.create_circuit.client.guide.GuidePage.Element;
import com.cem.create_circuit.client.guide.GuidePage.Heading;
import com.cem.create_circuit.client.guide.GuidePage.Link;
import com.cem.create_circuit.client.guide.GuidePage.Paragraph;
import com.cem.create_circuit.client.guide.GuidePage.Table;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Lessons;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Trial;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Everything about one part or one thing of the editor. It begins on a left page and takes as many as it needs. Its
 * texts are {@code guide.create_circuit.adv.<id>.<name>}.
 */
final class Topic {

    private static final String KEY = "guide.create_circuit.adv.";

    final String id, icon, nameKey;
    final List<Element> elements = new ArrayList<>();
    /** Every text it needs, for a check that none is missing. */
    final Set<String> keys = new LinkedHashSet<>();
    /** Its boards, for a check that all of them work. */
    final List<Supplier<Design>> boards = new ArrayList<>();
    private final boolean part;

    private Topic(String id, String icon, boolean part) {
        this.id = id;
        this.icon = icon;
        this.part = part;
        nameKey = part ? "part.create_circuit." + id : own("title");
        keys.add(nameKey);
        elements.add(new Name(this));
    }

    /** A part of the editor; its name is known already. */
    static Topic part(String id, String icon) {
        if (Parts.get(id) == null) {
            throw new IllegalArgumentException("no part " + id);
        }
        return new Topic(id, icon, true);
    }

    /** Anything else; its name is the text {@code title}. */
    static Topic of(String id, String icon) {
        return new Topic(id, icon, false);
    }

    boolean isPart() {
        return part;
    }

    private String own(String name) {
        String key = KEY + id + "." + name;
        keys.add(key);
        return key;
    }

    /** "@name" is an own text, "#name" one that all share, anything else stands as it is. */
    private String cell(String text) {
        if (text.startsWith("@")) {
            return own(text.substring(1));
        }
        if (text.startsWith("#")) {
            keys.add(KEY + "h." + text.substring(1));
            return KEY + "h." + text.substring(1);
        }
        return text;
    }

    /** A moving picture; the sentence of step n is the text {@code <name>.<n>}, counted from 1. */
    @SafeVarargs
    final Topic scene(String name, Consumer<Stage>... steps) {
        for (int i = 1; i <= steps.length; i++) {
            own(name + "." + i);
        }
        elements.add(new Scene("/" + KEY + id + "." + name, steps));
        return this;
    }

    Topic heading(String name) {
        elements.add(new Heading(cell(name.startsWith("#") ? name : "@" + name)));
        return this;
    }

    Topic text(String name) {
        elements.add(new Paragraph(own(name)));
        return this;
    }

    /** A box for a tip, a limit or a common mistake. */
    Topic note(String name) {
        elements.add(new Callout(own(name)));
        return this;
    }

    Topic code(String... lines) {
        elements.add(new CodeBlock(List.of(lines)));
        return this;
    }

    /** What every pin does: the text {@code pin.<name of the pin>}. */
    Topic pins() {
        List<List<String>> rows = new ArrayList<>();
        boolean analog = Parts.get(id).category() == com.cem.create_circuit.logic.PartSpec.Category.ANALOG;
        for (boolean out : new boolean[]{false, true}) {
            for (Port p : Parts.get(id).ports()) {
                if (p.output() == out) {
                    rows.add(List.of(p.width() > 1 ? p.name() + " (" + p.width() + ")" : p.name(),
                            cell(analog ? "#pin" : out ? "#out" : "#in"), own("pin." + p.name())));
                }
            }
        }
        elements.add(new Table(List.of(cell("#pin"), cell("#way"), cell("#does")), rows, true, true));
        return this;
    }

    /** @param rows cells separated by " | ", as in {@link #cell}; the last column may be long, the others are short */
    Topic table(String headers, String... rows) {
        List<List<String>> all = Arrays.stream(rows).map(this::split).toList();
        elements.add(new Table(split(headers), all, true, true));
        return this;
    }

    private List<String> split(String row) {
        return Arrays.stream(row.split(" \\| ")).map(c -> cell(c.trim())).toList();
    }

    /** The practice board of this part and what to try on it. */
    Topic practice() {
        elements.add(new Heading(cell("#try")));
        String key = "catalog.create_circuit.part." + id + ".try";
        keys.add(key);
        elements.add(new Paragraph(key));
        return board(null, () -> Examples.get(Lessons.PREFIX + id));
    }

    /** A board to play with. {@code name} is the text above it, or null. */
    Topic board(String name, Supplier<Design> design) {
        boards.add(design);
        elements.add(new Board(design, name == null ? null : own(name)));
        return this;
    }

    /** A table that is worked out on the practice board, see {@link Trial}; every row starts anew. */
    Topic tried(String outputs, String... rows) {
        return tried(() -> Examples.get(Lessons.PREFIX + id), outputs, rows);
    }

    /**
     * @param outputs labels to read after the steps, separated by spaces
     * @param rows    steps; if all rows set the same things, each of them gets its own column
     */
    Topic tried(Supplier<Design> design, String outputs, String... rows) {
        cell("#steps");
        elements.add(new Tried(design, List.of(outputs.split(" ")), List.of(rows)));
        return this;
    }

    /** A row that leads to a ready board of the catalog. */
    Topic example(String exampleId) {
        if (Examples.get(exampleId) == null) {
            throw new IllegalArgumentException("no board " + exampleId);
        }
        elements.add(new Link(Link.To.EXAMPLE, exampleId, "part/examples", "example.create_circuit." + exampleId, null));
        return this;
    }

    /** A row that leads to another part or topic of these chapters. */
    Topic see(Topic other) {
        elements.add(other.link());
        return this;
    }

    Link link() {
        return new Link(Link.To.TOPIC, id, "part/" + icon, nameKey, null);
    }

    /** The head of the first page. */
    record Name(Topic topic) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            return 25;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY,
                           List<GuidePage.TooltipHit> tooltips) {
            g.fill(x, y, x + width, y + 21, GuidePalette.ANDESITE_DARK);
            GuidePalette.drawBorder(g, x, y, width, 21, GuidePalette.BRASS_DARK);
            com.cem.create_circuit.client.editor.UiTheme.sprite(g, "part/" + topic.icon, x + 3, y + 2, 16, 16);
            String below = topic.part ? topic.id + ", " + Component.translatable("guide.create_circuit.cat.cost", Parts.get(topic.id).cost()).getString() : "";
            int room = width - 26;
            Component name = Component.translatable(topic.nameKey);
            float size = Math.min(1, (float) (below.isEmpty() ? room : room - font.width(below) * 0.7f - 6) / font.width(name));
            g.pose().pushPose();
            g.pose().translate(x + 23, y + 11 - 4 * size, 0);
            g.pose().scale(size, size, 1);
            g.drawString(font, name, 0, 0, GuidePalette.BRASS_LIGHT, false);
            g.pose().popPose();
            if (!below.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + width - 4 - font.width(below) * 0.7f, y + 8, 0);
                g.pose().scale(0.7f, 0.7f, 1);
                g.drawString(font, below, 0, 0, GuidePalette.SIDEBAR_MUTED, false);
                g.pose().popPose();
            }
        }

        @Override
        public String searchableText() {
            return Component.translatable(topic.nameKey).getString() + " " + topic.id;
        }
    }

    /** A board that is only built when its page is open. */
    static final class Board implements Element {
        private final Supplier<Design> design;
        private final String caption;
        private GuidePage.LiveCircuit live;

        Board(Supplier<Design> design, String caption) {
            this.design = design;
            this.caption = caption;
        }

        private GuidePage.LiveCircuit live() {
            if (live == null) {
                live = new GuidePage.LiveCircuit(new LiveCircuitWidget(design.get()), caption);
            }
            return live;
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return live().measure(font, width, maxPageH);
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY,
                           List<GuidePage.TooltipHit> tooltips) {
            live().render(g, font, x, y, width, height, mouseX, mouseY, tooltips);
        }

        @Override
        public LiveCircuitWidget liveWidget() {
            return live().widget();
        }

        @Override
        public String searchableText() {
            return caption == null ? "" : Component.translatable(caption).getString();
        }
    }

    /** Turned into a {@link Table} when its page is made. */
    static final class Tried implements Element {
        private final Supplier<Design> design;
        final List<String> outputs, rows;
        private Table table;

        Tried(Supplier<Design> design, List<String> outputs, List<String> rows) {
            this.design = design;
            this.outputs = outputs;
            this.rows = rows;
        }

        Table table() {
            if (table == null) {
                table = make();
            }
            return table;
        }

        private static String names(String row) {
            return row.contains("!") || row.contains("~") ? null : row.replaceAll("=\\S*", "");
        }

        private Table make() {
            String names = names(rows.getFirst());
            boolean apart = names != null && names.split(" ").length <= 4 && rows.stream().allMatch(r -> names.equals(names(r)));
            List<String> head = new ArrayList<>(apart ? List.of(names.split(" ")) : List.of(KEY + "h.steps"));
            head.addAll(outputs);
            List<List<String>> cells = new ArrayList<>();
            for (String row : rows) {
                Trial trial = new Trial(design.get()).run(row);
                List<String> line = new ArrayList<>(apart ? List.of(row.replaceAll("[^ =]*=", "").split(" ")) : List.of(row));
                outputs.forEach(o -> line.add(Integer.toString(trial.read(o))));
                cells.add(line);
            }
            return new Table(head, cells, true, false);
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return table().measure(font, width, maxPageH);
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY,
                           List<GuidePage.TooltipHit> tooltips) {
            table().render(g, font, x, y, width, height, mouseX, mouseY, tooltips);
        }
    }
}

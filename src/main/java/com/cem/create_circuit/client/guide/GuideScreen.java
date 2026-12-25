package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.client.editor.TextField;
import com.cem.create_circuit.client.editor.UiTheme;
import com.cem.create_circuit.client.guide.BookPages.Picture;
import com.cem.create_circuit.client.guide.GuideChapters.Chapter;
import com.cem.create_circuit.client.guide.GuideChapters.Subject;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The Engineer's Handbook, a real book: its cover opens, a menu shows the topics, every topic has a page with its
 * chapters, and the leaves turn from one place to the next.
 */
public final class GuideScreen extends Screen {

    /** Where the book is open. The menu has no topic, the page of a topic no chapter. */
    private record Place(Subject subject, Chapter chapter, boolean details, int page) {
        static final Place MENU = new Place(null, null, false, 0);

        static Place of(Subject subject) {
            return new Place(subject, null, false, 0);
        }

        Place at(int page) {
            return new Place(subject, chapter, details, page / 2 * 2);
        }
    }

    private record Hit(int x, int y, int w, int h, Runnable action) {
    }

    private record Found(String title, String below, ItemStack icon, Runnable open) {
    }

    private enum State { OPENING, STILL, TURNING, CLOSING }

    /** Milliseconds each drawn picture stays, and how many pictures one leaf follows the other by. */
    private static final int RIM = 6, FRAME = 55, APART = 2;
    /** Pictures of the closed book coming up, then of the opening cover, then of two leaves. */
    private static final int RISE = 4, COVER = RISE + BookPages.FRAMES - 1, OPEN = COVER + BookPages.FRAMES + APART;
    private static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "textures/gui/logo.png");

    /** Chapter, details and page the reader was at; kept while the game runs. */
    private static String lastChapter;
    private static boolean lastDetails;
    private static int lastPage;

    private final List<Subject> subjects = GuideChapters.build();
    private final Map<Chapter, List<List<GuidePage>>> paginated = new HashMap<>();
    private final BookPages book = new BookPages();
    private final List<Hit> hits = new ArrayList<>();
    private final Screen returnTo;
    private final Consumer<Design> openOnTable;

    private EditBox searchBox;
    private String query = "";
    private List<Found> found = List.of();

    private Place place = Place.MENU, before = Place.MENU;
    private String wantedPart, wantedExample;
    private State state = State.OPENING;
    private long began = -1, stillSince;
    private boolean backward, captured;
    private int leaves;
    private String bannerText;
    private int bannerTicks;

    private int bookX, bookY, bookW, bookH, spine;
    private int leftX, rightX, top, pageW, pageH, footY;

    public GuideScreen() {
        this(null, null);
    }

    private GuideScreen(Screen returnTo, Consumer<Design> openOnTable) {
        super(Component.translatable("item.create_circuit.guide_book"));
        this.returnTo = returnTo;
        this.openOnTable = openOnTable;
    }

    /** Opens the handbook from the editor, at a part's card if there is one. */
    public static GuideScreen forPart(String partId, Screen returnTo, Consumer<Design> openOnTable) {
        GuideScreen screen = new GuideScreen(returnTo, openOnTable);
        if (partId != null && !partId.isEmpty()) {
            screen.selectPart(partId);
        }
        return screen;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- layout

    @Override
    protected void init() {
        int side = width < 400 ? 18 : 28;
        int[] size = BookPages.fitting(width - side * 2, height - 12);
        bookW = size[0];
        bookH = size[1];
        bookX = (width - bookW) / 2;
        bookY = (height - bookH) / 2;
        spine = bookX + bookW / 2;
        book.place(bookX, bookY, bookW, bookH);

        int margin = width < 400 ? 8 : 12;
        leftX = bookX + RIM + margin;
        pageW = bookW / 2 - RIM - margin - 11;
        rightX = spine + 11;
        top = bookY + RIM + 19;
        footY = bookY + bookH - RIM - 17;
        pageH = footY - top - 1;

        paginated.clear();
        if (state == State.TURNING) {
            settle();
        }
        captured = false; // the pictures have the size of the old window

        searchBox = new TextField(font, leftX, 0, pageW, 15, Component.translatable("guide.create_circuit.search"));
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.translatable("guide.create_circuit.search"));
        searchBox.setValue(query);
        searchBox.setResponder(q -> {
            query = q;
            search();
        });
        addWidget(searchBox); // drawn as a part of its page
        search();

        findWanted();
        place = inside(place);
        showField();
    }

    private Place inside(Place p) {
        if (p.chapter == null) {
            return p;
        }
        return p.at(Math.clamp(p.page, 0, pages(p).size() - 1));
    }

    private List<GuidePage> pages(Place p) {
        return pages(p.chapter, p.details);
    }

    private List<GuidePage> pages(Chapter chapter, boolean details) {
        return paginated.computeIfAbsent(chapter, c -> List.of(GuidePage.paginate(c.elements(), font, pageW, pageH),
                GuidePage.paginate(c.details(), font, pageW, pageH))).get(details ? 1 : 0);
    }

    // ---- where to go

    private int order(Place p) {
        int subject = number(p.subject);
        int chapter = p.chapter == null ? 0 : p.subject.chapters().indexOf(p.chapter) + 1;
        return subject * 100_000 + chapter * 2_000 + (p.details ? 1_000 : 0) + p.page;
    }

    /** From 1; the menu is 0. */
    private int number(Subject subject) {
        return subject == null ? 0 : subjects.indexOf(subject) + 1;
    }

    private Place placeOf(String chapterId, boolean details, int page) {
        for (Subject subject : subjects) {
            for (Chapter chapter : subject.chapters()) {
                if (chapter.id().equals(chapterId)) {
                    return new Place(subject, chapter, details && !chapter.details().isEmpty(), page / 2 * 2);
                }
            }
        }
        return Place.MENU;
    }

    /** Turns the leaves until the book is open at this place. */
    private void go(Place target) {
        if (state == State.CLOSING) {
            return;
        }
        settle();
        target = inside(target);
        if (target.equals(place)) {
            return;
        }
        before = place;
        place = target;
        backward = order(target) < order(before);
        boolean next = target.chapter != null && target.chapter == before.chapter && target.details == before.details;
        leaves = next ? 1 : 3;
        state = State.TURNING;
        began = -1;
        captured = false;
        remember();
        showField();
        restartScenes();
        play(SoundEvents.BOOK_PAGE_TURN);
    }

    private void remember() {
        if (place.chapter != null) {
            lastChapter = place.chapter.id();
            lastDetails = place.details;
            lastPage = place.page;
        }
    }

    private void showField() {
        boolean menu = place.chapter == null && place.subject == null;
        searchBox.visible = menu;
        searchBox.active = menu;
        if (!menu) {
            searchBox.setFocused(false);
            if (getFocused() == searchBox) {
                setFocused(null);
            }
        }
    }

    private void restartScenes() {
        for (GuidePage.Element e : visible()) {
            if (e instanceof Scene scene) {
                scene.restart();
            }
        }
    }

    private List<GuidePage.Element> visible() {
        List<GuidePage.Element> out = new ArrayList<>();
        if (place.chapter != null && font != null) {
            List<GuidePage> pages = pages(place);
            for (int i = place.page; i < Math.min(place.page + 2, pages.size()); i++) {
                pages.get(i).items.forEach(placed -> out.add(placed.element()));
            }
        }
        return out;
    }

    /** The next leaf; null at the end of the book. */
    private Place after() {
        if (place.chapter != null && place.page + 2 < pages(place).size()) {
            return place.at(place.page + 2);
        }
        if (place.subject != null) {
            int next = place.chapter == null ? 0 : place.subject.chapters().indexOf(place.chapter) + 1;
            if (next < place.subject.chapters().size()) {
                return new Place(place.subject, place.subject.chapters().get(next), false, 0);
            }
        }
        int subject = number(place.subject);
        return subject < subjects.size() ? Place.of(subjects.get(subject)) : null;
    }

    private Place ahead() {
        if (place.subject == null) {
            return null;
        }
        if (place.chapter != null && place.page >= 2) {
            return place.at(place.page - 2);
        }
        if (place.details) {
            return last(place.subject, place.chapter);
        }
        if (place.chapter != null) {
            int at = place.subject.chapters().indexOf(place.chapter);
            return at == 0 ? Place.of(place.subject) : last(place.subject, place.subject.chapters().get(at - 1));
        }
        int subject = number(place.subject) - 1;
        return subject == 0 ? Place.MENU : last(subjects.get(subject - 1), subjects.get(subject - 1).chapters().getLast());
    }

    private Place last(Subject subject, Chapter chapter) {
        return new Place(subject, chapter, false, 0).at(pages(chapter, false).size() - 1);
    }

    /** One level up: from the details to the chapter, to its topic, to the menu. */
    private Place up() {
        return place.details ? new Place(place.subject, place.chapter, false, 0)
                : place.chapter != null ? Place.of(place.subject) : Place.MENU;
    }

    /** Opens a chapter without turning leaves. */
    public void selectChapter(String id) {
        jump(placeOf(id, false, 0));
    }

    /** Opens the page of a topic without turning leaves; an unknown one is the menu. */
    public void selectSubject(String id) {
        jump(subjects.stream().filter(s -> s.id().equals(id)).findFirst().map(Place::of).orElse(Place.MENU));
    }

    /** Opens the tables and texts of the open chapter. */
    public void selectDetails() {
        jump(placeOf(place.chapter.id(), true, 0));
    }

    public void selectPart(String partId) {
        wantedPart = partId;
        findWanted();
    }

    public void selectExample(String exampleId) {
        wantedExample = exampleId;
        findWanted();
    }

    private void findWanted() {
        if (font == null || wantedPart == null && wantedExample == null) {
            return;
        }
        jump(wantedPart != null ? cardOf(wantedPart, true) : cardOf(wantedExample, false));
        wantedPart = null;
        wantedExample = null;
    }

    private Place cardOf(String id, boolean part) {
        Place cards = placeOf(part ? "part_catalog" : "example_catalog", true, 0);
        List<GuidePage> pages = pages(cards);
        for (int i = 0; i < pages.size(); i++) {
            for (GuidePage.Placed placed : pages.get(i).items) {
                if (part ? placed.element() instanceof GuidePage.PartCard c && c.spec().id().equals(id)
                        : placed.element() instanceof GuidePage.ExampleCard e && e.exampleId().equals(id)) {
                    return cards.at(i);
                }
            }
        }
        return cards;
    }

    /** The first page about a part or a thing of the editor. */
    private Place topic(String id) {
        for (Chapter chapter : subjects.getLast().chapters()) {
            if (chapter.details().stream().anyMatch(e -> e instanceof Topic.Name n && n.topic().id.equals(id))) {
                Place first = new Place(subjects.getLast(), chapter, true, 0);
                List<GuidePage> pages = pages(first);
                for (int i = 0; i < pages.size(); i++) {
                    if (pages.get(i).items.stream().anyMatch(p -> p.element() instanceof Topic.Name n && n.topic().id.equals(id))) {
                        return first.at(i);
                    }
                }
            }
        }
        return Place.MENU;
    }

    /** Opens the pages about a part or a thing of the editor without turning leaves. */
    public void selectTopic(String id) {
        jump(topic(id));
    }

    private void jump(Place target) {
        place = font == null ? target : inside(target);
        captured = false;
        if (state == State.TURNING) {
            settle();
        }
        remember();
        if (searchBox != null) {
            showField();
        }
        restartScenes();
    }

    /** Jumps to a page of the open chapter, counted from 0. */
    public void setPage(int page) {
        jump(place.at(page));
    }

    public String currentChapterId() {
        return place.chapter == null ? "" : place.chapter.id();
    }

    public int pageCount() {
        return place.chapter == null ? 0 : pages(place).size();
    }

    /** Puts the open book on the screen at once. */
    public void skipAnimation() {
        if (state != State.CLOSING) {
            settle();
            stillSince = 0;
        }
    }

    /** Turns to the next leaf as a click on the arrow does. */
    public void turn(boolean back) {
        Place target = back ? ahead() : after();
        if (target != null) {
            go(target);
        }
    }

    public boolean isStill() {
        return state == State.STILL;
    }

    /** Chapters of the last topic, what each of them explains and in how many pictures, for a check of all pages. */
    public static Map<String, Map<String, Integer>> topicsOfAdvanced() {
        Map<String, Map<String, Integer>> out = new java.util.LinkedHashMap<>();
        Advanced.topics().forEach((chapter, topics) -> {
            Map<String, Integer> steps = new java.util.LinkedHashMap<>();
            topics.forEach(t -> steps.put(t.id, t.elements.stream().filter(Scene.class::isInstance).mapToInt(e -> ((Scene) e).steps()).findFirst().orElse(0)));
            out.put(chapter, steps);
        });
        return out;
    }

    /** Goes on by so many pages, but not into what the next topic says. */
    public boolean forward(int pages) {
        List<GuidePage> all = pages(place);
        for (int i = 2; i <= pages; i += 2) {
            int at = place.page + i;
            if (at >= all.size() || !all.get(at).items.isEmpty() && all.get(at).items.getFirst().element() instanceof Topic.Name) {
                return false;
            }
        }
        jump(place.at(place.page + pages));
        return true;
    }

    /** Every sentence of every moving picture, for a check that none is missing. */
    public List<String> sceneKeys() {
        List<String> out = new ArrayList<>();
        for (Subject subject : subjects) {
            for (Chapter chapter : subject.chapters()) {
                for (GuidePage.Element e : java.util.stream.Stream.concat(chapter.elements().stream(), chapter.details().stream()).toList()) {
                    if (e instanceof Scene scene) {
                        for (int i = 0; i < scene.steps(); i++) {
                            out.add(scene.key(i));
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Shows this step in every moving picture on the open pages. */
    public void showStep(int step) {
        for (GuidePage.Element e : visible()) {
            if (e instanceof Scene scene) {
                scene.show(step);
            }
        }
    }

    /** Triggers the first interactive part on the open pages. */
    public boolean clickDemoSwitch() {
        for (GuidePage.Element e : visible()) {
            if (e.liveWidget() != null && e.liveWidget().clickFirstInteractive()) {
                return true;
            }
        }
        return false;
    }

    // ---- search

    private void search() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            found = List.of();
            return;
        }
        List<Found> titles = new ArrayList<>(), texts = new ArrayList<>(), cards = new ArrayList<>();
        for (Subject subject : subjects) {
            for (Chapter chapter : subject.chapters()) {
                String title = Component.translatable(chapter.titleKey()).getString();
                boolean named = title.toLowerCase(Locale.ROOT).contains(q);
                if (named || chapter.elements().stream().anyMatch(e -> has(e, q)) || !isCatalog(chapter) && chapter.details().stream().anyMatch(e -> has(e, q))) {
                    (named ? titles : texts).add(new Found(title, Component.translatable(subject.key()).getString(), chapter.icon().get(),
                            () -> go(named ? new Place(subject, chapter, false, 0) : pageWith(subject, chapter, q))));
                }
                if (!isCatalog(chapter)) {
                    for (GuidePage.Element e : chapter.details()) {
                        if (e instanceof Topic.Name name && has(e, q)) {
                            cards.add(new Found(Component.translatable(name.topic().nameKey).getString(),
                                    Component.translatable(subject.key()).getString(), chapter.icon().get(), () -> go(topic(name.topic().id))));
                        }
                    }
                    continue;
                }
                for (GuidePage.Element e : chapter.details()) {
                    boolean part = e instanceof GuidePage.PartCard;
                    String id = e instanceof GuidePage.PartCard c ? c.spec().id() : ((GuidePage.ExampleCard) e).exampleId();
                    String name = Component.translatable((part ? "part" : "example") + ".create_circuit." + id).getString();
                    if (id.contains(q) || name.toLowerCase(Locale.ROOT).contains(q)) {
                        cards.add(new Found(name, Component.translatable("guide.create_circuit.book." + (part ? "part" : "example")).getString(),
                                chapter.icon().get(), () -> go(cardOf(id, part))));
                    }
                }
            }
        }
        titles.addAll(cards);
        titles.addAll(texts);
        found = titles;
    }

    private static boolean isCatalog(Chapter chapter) {
        return chapter.id().endsWith("_catalog");
    }

    private static boolean has(GuidePage.Element e, String q) {
        return e.searchableText().toLowerCase(Locale.ROOT).contains(q);
    }

    private Place pageWith(Subject subject, Chapter chapter, String q) {
        for (boolean details : new boolean[]{false, true}) {
            List<GuidePage> pages = pages(chapter, details);
            for (int i = 0; i < pages.size(); i++) {
                if (pages.get(i).items.stream().anyMatch(p -> has(p.element(), q))) {
                    return new Place(subject, chapter, details, i / 2 * 2);
                }
            }
        }
        return new Place(subject, chapter, false, 0);
    }

    // ---- moving

    @Override
    public void tick() {
        super.tick();
        if (bannerTicks > 0) {
            bannerTicks--;
        }
        for (GuidePage.Element e : visible()) {
            if (e.liveWidget() != null) {
                e.liveWidget().tick();
            }
        }
    }

    /** Ends whatever moves; the book lies open. */
    private void settle() {
        if (state != State.STILL) {
            state = State.STILL;
            stillSince = Util.getMillis();
            restartScenes();
        }
    }

    private void play(SoundEvent sound) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
        }
    }

    /** The first call closes the book, a second one does not wait for it. */
    @Override
    public void onClose() {
        if (state == State.CLOSING || minecraft == null) {
            leave();
            return;
        }
        state = State.CLOSING;
        began = -1;
        captured = false;
        play(SoundEvents.BOOK_PAGE_TURN);
    }

    private void leave() {
        if (minecraft != null) {
            minecraft.setScreen(returnTo);
        }
    }

    @Override
    public void removed() {
        book.free();
        captured = false;
        super.removed();
    }

    /** Pictures the movement has. A question from the editor wants its answer, so there the cover alone opens. */
    private int length() {
        return state == State.TURNING ? BookPages.FRAMES + (leaves - 1) * APART : returnTo == null ? OPEN : COVER;
    }

    // ---- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // done in render(), so that nothing is blurred over the book
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (state != State.STILL && !captured) {
            capture(g);
            began = Util.getMillis();
            if (state == State.OPENING) {
                play(SoundEvents.BOOK_PAGE_TURN);
            }
        }
        int frame = (int) ((Util.getMillis() - began) / FRAME);
        if (state != State.STILL && frame >= length()) {
            if (state == State.CLOSING) {
                play(SoundEvents.BOOK_PUT);
                leave();
                return;
            }
            settle();
        }
        int shown = state == State.OPENING ? frame : state == State.CLOSING ? length() - 1 - frame : RISE;
        g.fill(0, 0, width, height, 0xA0 * Math.min(RISE, shown + 1) / RISE << 24 | 0x0B0D0C);
        switch (state) {
            case STILL -> renderStill(g, mouseX, mouseY);
            case TURNING -> {
                bookmarks(g, 1, -1, -1);
                shadow(g, bookX, bookW, 0);
                ribbonTail(g);
                renderLeaves(g, backward ? length() - 1 - frame : frame, leaves, backward ? Picture.NEW : Picture.OLD, backward ? Picture.OLD : Picture.NEW);
            }
            default -> renderCover(g, shown);
        }
    }

    /**
     * The open book with leaves on their way from the right to the left. The first one goes first.
     *
     * @param left  what the left page shows until a leaf comes to lie on it
     * @param right what the right page shows once all leaves are gone
     */
    private void renderLeaves(GuiGraphics g, int frame, int count, Picture left, Picture right) {
        book.half(g, frame >= BookPages.FRAMES ? Picture.BLANK : left, false, 0, 0);
        book.half(g, frame < (count - 1) * APART ? Picture.BLANK : right, true, 0, 0);
        for (int i = count - 1; i >= 0; i--) {
            leaf(g, frame - i * APART, false);
        }
        for (int i = 0; i < count; i++) {
            leaf(g, frame - i * APART, true);
        }
    }

    private void leaf(GuiGraphics g, int frame, boolean onTheLeft) {
        if (frame >= 0 && frame < BookPages.FRAMES && frame >= BookPages.FRAMES / 2 == onTheLeft) {
            book.leaf(g, frame);
        }
    }

    /** The closed book comes up, moves aside for its cover and opens; closing is the same the other way round. */
    private void renderCover(GuiGraphics g, int frame) {
        if (frame >= COVER) {
            shadow(g, bookX, bookW, 0);
            ribbonTail(g);
            renderLeaves(g, frame - COVER, 2, Picture.BLANK, Picture.NEW);
            return;
        }
        int cover = Math.max(0, frame - RISE + 1), last = BookPages.FRAMES - 1;
        int dx = -bookW / 4 * (last - cover) / last;
        int up = Math.max(0, RISE - 1 - frame), dy = (height - bookY) * up * up / (RISE * RISE);
        shadow(g, spine + dx, bookW / 2, dy);
        if (cover > 0) {
            book.half(g, returnTo == null ? Picture.BLANK : Picture.NEW, true, dx, dy);
        }
        book.cover(g, cover, dx, dy);
    }

    private static float ease(float t) {
        t = Math.clamp(t, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    private void shadow(GuiGraphics g, int x, int w, int dy) {
        for (int i = 1; i <= 4; i++) {
            g.fill(x - i + 3, bookY - i + 5 + dy, x + w + i + 3, bookY + bookH + i + 5 + dy, 0x20000000);
        }
    }

    private void capture(GuiGraphics g) {
        captured = true;
        List<GuidePage.TooltipHit> none = new ArrayList<>();
        if (state == State.TURNING) {
            Place now = place;
            place = before;
            boolean menu = place.subject == null;
            searchBox.visible = menu;
            book.capture(Picture.OLD, g, () -> renderBook(g, -1, -1, none));
            place = now;
            searchBox.visible = place.subject == null;
        }
        book.capture(Picture.NEW, g, () -> renderBook(g, -1, -1, none));
        book.capture(Picture.BLANK, g, () -> paper(g));
    }

    private void paper(GuiGraphics g) {
        UiTheme.sprite(g, "book/cover", bookX, bookY, bookW, bookH);
        UiTheme.sprite(g, "book/spine", spine - 9, bookY, 18, bookH);
        UiTheme.sprite(g, "book/page_left", bookX + RIM, bookY + RIM, bookW / 2 - RIM, bookH - 2 * RIM);
        UiTheme.sprite(g, "book/page_right", spine, bookY + RIM, bookW / 2 - RIM, bookH - 2 * RIM);
        for (int y = bookY + RIM; y < bookY + bookH; y += 16) {
            g.enableScissor(spine - 6, y, spine + 6, Math.min(y + 16, bookY + bookH));
            UiTheme.sprite(g, "book/ribbon", spine - 6, y, 12, 16);
            g.disableScissor();
        }
    }

    /** The end of the silk ribbon hangs out of the open book. */
    private void ribbonTail(GuiGraphics g) {
        UiTheme.sprite(g, "book/ribbon_tail", spine - 6, Math.min(bookY + bookH, height - 20), 12, 20);
    }

    private void renderStill(GuiGraphics g, int mouseX, int mouseY) {
        List<GuidePage.TooltipHit> tooltips = new ArrayList<>();
        hits.clear();
        bookmarks(g, ease((Util.getMillis() - stillSince) / 250f), mouseX, mouseY);
        shadow(g, bookX, bookW, 0);
        renderBook(g, mouseX, mouseY, tooltips);
        ribbonTail(g);

        if (bannerTicks > 0 && bannerText != null) {
            int bw = Math.min(bookW - 40, font.width(bannerText) + 12), bx = spine - bw / 2, by = footY - 6;
            UiTheme.drawModal(g, bx, by, bw, 15);
            g.drawString(font, font.plainSubstrByWidth(bannerText, bw - 8), bx + 6, by + 4, GuidePalette.SIGNAL_LIVE, false);
        }
        if (!tooltips.isEmpty()) {
            GuidePage.TooltipHit hit = tooltips.getFirst();
            g.pose().pushPose();
            g.pose().translate(0, 0, 600); // in front of the items on a stage
            if (!hit.stack().isEmpty()) {
                g.renderTooltip(font, hit.stack(), mouseX, mouseY);
            } else if (hit.text() != null) {
                g.renderTooltip(font, hit.text(), mouseX, mouseY);
            }
            g.pose().popPose();
        }
    }

    /** The ribbons at the right edge: the menu and the topics. They look out from under the cover. */
    private void bookmarks(GuiGraphics g, float out, int mouseX, int mouseY) {
        int step = Math.min(28, (bookH - 50) / (subjects.size() + 1));
        for (int i = 0; i <= subjects.size(); i++) {
            Subject subject = i == 0 ? null : subjects.get(i - 1);
            boolean here = place.subject == subject;
            int y = bookY + 26 + i * step, edge = bookX + bookW;
            boolean hover = mouseX >= edge && mouseX < edge + 22 && mouseY >= y && mouseY < y + 20;
            int reach = Math.round((here ? 21 : hover ? 19 : 15) * out);
            int color = subject == null ? 0xFFF0E2C0 : subject.color();
            g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
            UiTheme.sprite(g, "book/tab", edge + reach - 28, y, 28, 20);
            g.setColor(1, 1, 1, 1);
            UiTheme.sprite(g, "book/mini_" + (subject == null ? "home" : subject.id()), edge + reach - 14, y + 4, 12, 12);
            if (mouseX >= 0) {
                hits.add(new Hit(edge, y, 22, 20, () -> go(subject == null ? Place.MENU : Place.of(subject))));
                if (hover) {
                    Component name = Component.translatable(subject == null ? "guide.create_circuit.book.menu" : subject.key());
                    setTooltipForNextRenderPass(name);
                }
            }
        }
    }

    private void renderBook(GuiGraphics g, int mouseX, int mouseY, List<GuidePage.TooltipHit> tooltips) {
        paper(g);
        if (place.subject == null) {
            renderMenu(g, mouseX, mouseY);
        } else if (place.chapter == null) {
            renderSubject(g, mouseX, mouseY);
        } else {
            renderChapter(g, mouseX, mouseY, tooltips);
        }
        footer(g, mouseX, mouseY);
    }

    private boolean spot(int mouseX, int mouseY, int x, int y, int w, int h, Runnable action) {
        if (mouseX < 0) {
            return false; // only a picture for the turning leaf
        }
        hits.add(new Hit(x, y, w, h, action));
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void middle(GuiGraphics g, FormattedCharSequence text, int x, int w, int y, float size, int color) {
        g.pose().pushPose();
        g.pose().translate(x + (w - font.width(text) * size) / 2, y, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void renderMenu(GuiGraphics g, int mouseX, int mouseY) {
        int start = bookY + RIM + 10, room = footY - start;
        boolean small = room < 190;
        int emblem = small ? 48 : 64, y = start + Math.max(0, (room - emblem - 116) / 3);
        g.blit(LOGO, leftX + (pageW - emblem) / 2, y, emblem, emblem, 0, 0, 256, 256, 256, 256);
        y += emblem + 7;
        float size = Math.min(1.5f, (float) pageW / font.width(title));
        middle(g, title.getVisualOrderText(), leftX, pageW, y, size, GuidePalette.INK);
        y += 14;
        middle(g, Component.translatable("guide.create_circuit.book.subtitle").getVisualOrderText(), leftX, pageW, y, 0.8f, GuidePalette.INK_MUTED);
        y += 11;
        UiTheme.sprite(g, "book/ornament", leftX + (pageW - 80) / 2, y, 80, 9);
        y += 16;
        searchBox.setPosition(leftX, y);
        searchBox.setWidth(pageW);
        searchBox.render(g, mouseX, mouseY, 0);
        y += 23;

        boolean read = lastChapter != null;
        Place target = read ? placeOf(lastChapter, lastDetails, lastPage) : placeOf("start", false, 0);
        boolean hover = spot(mouseX, mouseY, leftX, y, pageW, 28, () -> go(target));
        row(g, leftX, y, pageW, 28, hover, target.chapter.icon().get(), Component.translatable(target.chapter.titleKey()).getString(),
                "guide.create_circuit.book." + (read ? "continue" : "first"));

        y = bookY + RIM + 9;
        if (!query.trim().isEmpty()) {
            renderFound(g, y, mouseX, mouseY);
            return;
        }
        middle(g, Component.translatable("guide.create_circuit.book.topics").getVisualOrderText(), rightX, pageW, y, 1.25f, GuidePalette.BRASS_DARK);
        y += 14;
        int h = Math.min(66, (footY - y - 2) / subjects.size());
        for (Subject subject : subjects) {
            boolean over = spot(mouseX, mouseY, rightX, y, pageW, h - 3, () -> go(Place.of(subject)));
            UiTheme.sprite(g, over ? "book/card_hover" : "book/card", rightX, y, pageW, h - 3);
            int lift = over ? 1 + (int) Math.round(Math.sin(Util.getMillis() / 130.0)) : 0;
            g.enableScissor(rightX, y + 1, rightX + pageW, y + h - 4);
            UiTheme.sprite(g, "book/subject_" + subject.id(), rightX + 5, y + (h - 3 - 32) / 2 - lift, 32, 32);
            g.disableScissor();
            int tx = rightX + 42, ty = y + (h - 3) / 2 - 9;
            g.drawString(font, Component.translatable(subject.key()), tx, ty, over ? GuidePalette.BRASS_DARK : GuidePalette.INK, false);
            wrapped(g, subject.key() + ".d", tx, ty + 10, pageW - 46, 0.7f, h - 3 >= 38 ? 2 : 1);
            y += h;
        }
    }

    /** Small text in at most so many lines. */
    private void wrapped(GuiGraphics g, String key, int x, int y, int w, float size, int most) {
        List<FormattedCharSequence> lines = font.split(Component.translatable(key), (int) (w / size));
        if (lines.size() > most) {
            GuidePalette.small(g, font, key, x, y, w, GuidePalette.INK_MUTED);
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushPose();
            g.pose().translate(x, y + i * 9 * size, 0);
            g.pose().scale(size, size, 1);
            g.drawString(font, lines.get(i), 0, 0, GuidePalette.INK_MUTED, false);
            g.pose().popPose();
        }
    }

    private void renderFound(GuiGraphics g, int y, int mouseX, int mouseY) {
        middle(g, Component.translatable("guide.create_circuit.book.found").getVisualOrderText(), rightX, pageW, y, 1.25f, GuidePalette.BRASS_DARK);
        y += 16;
        if (found.isEmpty()) {
            for (FormattedCharSequence line : font.split(Component.translatable("guide.create_circuit.book.nothing"), pageW)) {
                g.drawString(font, line, rightX, y, GuidePalette.INK, false);
                y += 10;
            }
        }
        for (Found f : found) {
            if (y + 26 > footY) {
                break;
            }
            boolean over = spot(mouseX, mouseY, rightX, y, pageW, 24, f.open);
            UiTheme.sprite(g, over ? "book/card_hover" : "book/card", rightX, y, pageW, 24);
            g.renderItem(f.icon, rightX + 5, y + 4);
            g.drawString(font, font.plainSubstrByWidth(f.title, pageW - 32), rightX + 26, y + 4, GuidePalette.INK, false);
            GuidePalette.small(g, font, f.below, rightX + 26, y + 14, pageW - 32, GuidePalette.INK_MUTED);
            y += 26;
        }
    }

    private void row(GuiGraphics g, int x, int y, int w, int h, boolean over, ItemStack icon, String name, String belowKey) {
        UiTheme.sprite(g, over ? "book/card_hover" : "book/card", x, y, w, h);
        g.renderItem(icon, x + 6, y + (h - 16) / 2);
        int ty = y + h / 2 - 8;
        boolean low = h < 24; // no room for a second line
        g.drawString(font, font.width(name) <= w - 42 ? name : font.plainSubstrByWidth(name, w - 48) + "..", x + 28, low ? y + h / 2 - 4 : ty, GuidePalette.INK, false);
        if (!low) GuidePalette.small(g, font, belowKey, x + 28, ty + 10, w - 42, GuidePalette.INK_MUTED);
        g.drawString(font, ">", x + w - 10 + (over ? 1 : 0), y + (h - 7) / 2, GuidePalette.BRASS_DARK, false);
    }

    private void renderSubject(GuiGraphics g, int mouseX, int mouseY) {
        Subject subject = place.subject;
        int start = bookY + RIM + 8, room = footY - start, y = start + Math.max(4, (room - 128) / 3);
        int sway = mouseX < 0 ? 0 : (int) Math.round(Math.sin(Util.getMillis() / 700.0) * 2);
        UiTheme.sprite(g, "book/subject_" + subject.id(), leftX + (pageW - 64) / 2, y + sway, 64, 64);
        y += 76;
        Component name = Component.translatable(subject.key());
        middle(g, name.getVisualOrderText(), leftX, pageW, y, Math.min(1.75f, (float) pageW / font.width(name)), GuidePalette.INK);
        y += 17;
        UiTheme.sprite(g, "book/ornament", leftX + (pageW - 80) / 2, y, 80, 9);
        y += 14;
        for (FormattedCharSequence line : font.split(Component.translatable(subject.key() + ".d"), pageW - 8)) {
            middle(g, line, leftX, pageW, y, 1, GuidePalette.INK_MUTED);
            y += 10;
        }

        List<Chapter> chapters = subject.chapters();
        y = bookY + RIM + 9;
        middle(g, Component.translatable("guide.create_circuit.book.chapters", chapters.size()).getVisualOrderText(), rightX, pageW, y, 1, GuidePalette.BRASS_DARK);
        y += 12;
        int h = Math.min(56, (footY - y - 2) / Math.max(4, chapters.size()));
        for (Chapter chapter : chapters) {
            boolean over = spot(mouseX, mouseY, rightX, y, pageW, h - 3, () -> go(new Place(subject, chapter, false, 0)));
            row(g, rightX, y, pageW, h - 3, over, chapter.icon().get(), Component.translatable(chapter.titleKey()).getString(), chapter.titleKey() + ".d");
            y += h;
        }
    }

    private void renderChapter(GuiGraphics g, int mouseX, int mouseY, List<GuidePage.TooltipHit> tooltips) {
        int y = bookY + RIM + 6;
        String way = "< " + Component.translatable(place.details ? place.chapter.titleKey() : place.subject.key()).getString();
        boolean over = spot(mouseX, mouseY, leftX - 3, y - 2, font.width(way) + 6, 12, () -> go(up()));
        g.drawString(font, way, leftX, y, over ? GuidePalette.BRASS : GuidePalette.BRASS_DARK, false);
        String here = Component.translatable(place.details ? "guide.create_circuit.book.details" : place.chapter.titleKey()).getString();
        g.drawString(font, here, rightX + pageW - font.width(here), y, GuidePalette.INK_MUTED, false);
        g.fill(leftX, y + 10, leftX + pageW, y + 11, GuidePalette.PAGE_BORDER);
        g.fill(rightX, y + 10, rightX + pageW, y + 11, GuidePalette.PAGE_BORDER);
        List<GuidePage> pages = pages(place);
        for (int side = 0; side < 2; side++) {
            int index = place.page + side;
            if (index < pages.size()) {
                int px = side == 0 ? leftX : rightX;
                for (GuidePage.Placed placed : pages.get(index).items) {
                    placed.element().render(g, font, px, top + placed.y(), pageW, placed.height(), mouseX, mouseY, tooltips);
                }
                String number = Integer.toString(index + 1);
                g.drawString(font, number, px + (pageW - font.width(number)) / 2, footY + 5, GuidePalette.INK_MUTED, false);
            }
        }
    }

    private void footer(GuiGraphics g, int mouseX, int mouseY) {
        if (ahead() != null) {
            boolean over = spot(mouseX, mouseY, leftX - 4, footY, 30, 16, () -> turn(true));
            UiTheme.sprite(g, over ? "book/prev_hover" : "book/prev", leftX - (over ? 1 : 0), footY + 3, 20, 12);
        }
        if (after() != null) {
            boolean over = spot(mouseX, mouseY, rightX + pageW - 26, footY, 30, 16, () -> turn(false));
            UiTheme.sprite(g, over ? "book/next_hover" : "book/next", rightX + pageW - 20 + (over ? 1 : 0), footY + 3, 20, 12);
        }
    }

    // ---- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (state == State.CLOSING) {
            return true;
        }
        if (state != State.STILL) {
            settle();
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (searchBox.isFocused()) {
            searchBox.setFocused(false);
            setFocused(null);
        }
        for (GuidePage.Element e : visible()) {
            if (e instanceof GuidePage.ExampleCard card && card.hitOpenButton(mouseX, mouseY)) {
                openExampleOnTable(card.exampleId());
                return true;
            }
            if (e instanceof GuidePage.Link link && link.hit(mouseX, mouseY)) {
                switch (link.to) {
                    case DETAILS -> go(new Place(place.subject, place.chapter, true, 0));
                    case KIND -> go(cardOf(link.target, true));
                    case EXAMPLE -> go(cardOf(link.target, false));
                    case TOPIC -> go(topic(link.target));
                }
                return true;
            }
            if (e.clicked(mouseX, mouseY) || e.liveWidget() != null && e.liveWidget().mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        for (Hit hit : List.copyOf(hits)) {
            if (mouseX >= hit.x && mouseX < hit.x + hit.w && mouseY >= hit.y && mouseY < hit.y + hit.h) {
                hit.action.run();
                return true;
            }
        }
        return false;
    }

    private void openExampleOnTable(String exampleId) {
        Design src = Examples.get(exampleId);
        if (src == null || minecraft == null) {
            return;
        }
        if (openOnTable != null && returnTo != null) {
            Design copy = src.copy();
            copy.name = Component.translatable("example.create_circuit." + exampleId).getString();
            openOnTable.accept(copy);
            minecraft.setScreen(returnTo);
        } else {
            minecraft.keyboardHandler.setClipboard(src.toText());
            bannerText = Component.translatable("guide.create_circuit.cat.copied").getString();
            bannerTicks = 80;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (state != State.STILL || scrollY == 0) {
            return true;
        }
        for (GuidePage.Element e : visible()) {
            if (e.liveWidget() != null && e.liveWidget().mouseScrolled(mouseX, mouseY, scrollY)) {
                return true;
            }
        }
        turn(scrollY > 0);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchBox.setFocused(false);
                setFocused(null);
                return true;
            }
            if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && !found.isEmpty()) {
                found.getFirst().open.run();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> turn(true);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> turn(false);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_BACKSPACE -> go(up());
            case GLFW.GLFW_KEY_HOME -> go(Place.MENU);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }
}

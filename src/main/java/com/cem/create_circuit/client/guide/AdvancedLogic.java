package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;

import static com.cem.create_circuit.client.guide.Stage.*;

/** Every logic gate with its table, its moving picture and something to build from it. */
final class AdvancedLogic {

    private static final IntBinaryOperator AND = (a, b) -> a & b, OR = (a, b) -> a | b, XOR = (a, b) -> a ^ b,
            NAND = (a, b) -> (a & b) ^ 1, NOR = (a, b) -> (a | b) ^ 1, XNOR = (a, b) -> a ^ b ^ 1;
    private static final String[] PAIRS = {"A=0 B=0", "A=1 B=0", "A=0 B=1", "A=1 B=1"};
    private static final int DARK = 0xFF24322C;

    private AdvancedLogic() {
    }

    static List<Topic> topics() {
        Topic not = not(), and = and(), or = or(), nand = nand(), nor = nor(), xor = xor(), xnor = xnor(), tri = tri(), mux = mux();
        Topic not8 = not8(), and8 = and8(), or8 = or8(), xor8 = xor8(), tri8 = tri8(), mux8 = mux8();
        not.see(nand).see(not8);
        and.see(nand).see(and8);
        or.see(nor).see(or8);
        nand.see(and).see(nor);
        nor.see(or).see(nand);
        xor.see(xnor).see(xor8);
        xnor.see(xor);
        tri.see(mux).see(tri8);
        mux.see(tri).see(mux8);
        not8.see(not);
        and8.see(not8).see(or8);
        or8.see(not8).see(and8);
        xor8.see(not8).see(xor);
        tri8.see(tri).see(mux8);
        mux8.see(mux).see(tri8);
        return List.of(not, and, or, nand, nor, xor, xnor, tri, mux, not8, and8, or8, xor8, tri8, mux8);
    }

    // ---- topics: one bit

    private static Topic not() {
        return Topic.part("not", "not")
                .scene("scene", flip(0), flip(1), AdvancedLogic::emptyTank)
                .text("what")
                .heading("#pins").pins()
                .heading("#table").tried("Y", "A=0", "A=1")
                .heading("#how").text("how").text("loop")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("stock_alarm").example("tank_keeper")
                .note("wrong");
    }

    private static Topic and() {
        return gate("and", AND, story("and", AND, 5.5, 1, 9, 2.6, 9, (s, on) -> door(s, on ? s.go(2.8, 0.6) : 0)))
                .heading("more.h").text("more")
                .board("three", AdvancedLogic::threeKeys)
                .tried(AdvancedLogic::threeKeys, "Y", "A=1 B=1 C=0", "A=0 B=1 C=1", "A=1 B=1 C=1")
                .heading("#use").text("use")
                .example("two_keys").example("switch_lock")
                .note("wrong");
    }

    private static Topic or() {
        return gate("or", OR, story("or", OR, 5.8, 1, 2.4, 3.6, 5, (s, on) -> s.item(of(Items.BELL), 126 + (on ? Math.sin(s.t * 30) * 2 : 0), 42, 34)))
                .heading("#use").text("use")
                .example("farm_timer").example("elevator_call")
                .heading("hold.h").text("hold")
                .board("held", AdvancedLogic::holding)
                .tried(AdvancedLogic::holding, "Y", "A=0", "A=1", "A=1 A=0")
                .note("wrong");
    }

    private static Topic nand() {
        return gate("nand", NAND)
                .heading("build.h").text("build")
                .scene("inside", joined("nand", NAND), twice("nand", NAND), crossed("nand", NAND), four("nand", NAND))
                .board("or", () -> crossedBoard("nand"))
                .tried(() -> crossedBoard("nand"), "Y", PAIRS)
                .board("xor", AdvancedLogic::fourNands)
                .tried(AdvancedLogic::fourNands, "Y", PAIRS)
                .heading("#use").text("use")
                .example("nand_latch").example("full_adder").example("transistor_nand")
                .note("wrong");
    }

    private static Topic nor() {
        return gate("nor", NOR, AdvancedLogic::quiet)
                .heading("build.h").text("build")
                .scene("inside", joined("nor", NOR), twice("nor", NOR), crossed("nor", NOR))
                .board("and", () -> crossedBoard("nor"))
                .tried(() -> crossedBoard("nor"), "Y", PAIRS)
                .heading("memory.h").text("memory")
                .board("latch", AdvancedLogic::norLatch)
                .tried(AdvancedLogic::norLatch, "Q", "~1", "S!", "S! ~12", "S! ~12 R! ~12")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic xor() {
        return gate("xor", XOR, story("xor", XOR, 5.6, 1, 4.2, 2.6, 9, AdvancedLogic::lamp))
                .heading("#use").text("use")
                .heading("invert.h").text("invert")
                .heading("add.h").text("add")
                .board("half", AdvancedLogic::halfAdder)
                .tried(AdvancedLogic::halfAdder, "S C", PAIRS)
                .example("full_adder").example("alu_slice")
                .note("wrong");
    }

    private static Topic xnor() {
        return gate("xnor", XNOR, story("xnor", XNOR, 5, 1.2, 3.4, -1, 9, (s, on) -> door(s, s.go(1.3, 0.5) - s.go(3.5, 0.4))))
                .heading("#use").text("use")
                .board("code", AdvancedLogic::code)
                .tried(AdvancedLogic::code, "Y", PAIRS)
                .note("wrong");
    }

    /** What all gates with two inputs have in common, up to the practice board. */
    private static Topic gate(String id, IntBinaryOperator rule, Consumer<Stage> last) {
        return rest(Topic.part(id, id).scene("scene", press(id, rule, 0, 0, false), press(id, rule, 1, 0, true), press(id, rule, 1, 1, false), last));
    }

    private static Topic gate(String id, IntBinaryOperator rule) {
        return rest(Topic.part(id, id).scene("scene", press(id, rule, 0, 0, false), press(id, rule, 1, 0, true), press(id, rule, 1, 1, false)));
    }

    private static Topic rest(Topic topic) {
        return topic.text("what")
                .heading("#pins").pins()
                .heading("#table").tried("Y", PAIRS)
                .heading("#how").text("how")
                .practice();
    }

    private static Topic tri() {
        return Topic.part("tri", "chip")
                .scene("scene", contact(t -> t > 1.1 ? 1 : 0, t -> 1, false, 1.1), contact(t -> 1, t -> t > 1.1 ? 0 : 1, true, 1.1),
                        contact(t -> (int) t % 2, t -> 0, false, 1))
                .text("what")
                .heading("#pins").pins()
                .heading("third.h").text("third")
                .table("A | EN | Y", "0 | 1 | 0", "1 | 1 | 1", "0 | 0 | Z", "1 | 0 | Z")
                .heading("#how").text("how")
                .heading("line.h").text("line")
                .scene("share", shared(false, t -> (int) (t * 2) % 2, t -> 1, t -> 1, t -> 0, 0),
                        shared(false, t -> (int) (t * 2) % 2, t -> t > 1.2 ? 0 : 1, t -> 1, t -> t > 1.2 ? 1 : 0, 0),
                        shared(false, t -> 1, t -> t > 1.2 ? 0 : 1, t -> 1, t -> 0, 1.2),
                        shared(false, t -> 1, t -> 1, t -> 0, t -> t > 1.2 ? 1 : 0, -1.2),
                        shared(false, t -> 1, t -> 1, t -> 1, t -> t > 1.2 ? 1 : 0, -1.2))
                .practice()
                .tried("Y", "A=1 B=0 EN=1", "A=1 B=0 EN=0", "A=0 B=1 EN=1", "A=0 B=1 EN=0")
                .heading("clash.h").text("clash")
                .board("free", () -> twoSources("tri"))
                .tried(() -> twoSources("tri"), "Y", "A=1 EN1=0 B=1 EN2=0", "A=1 EN1=1 B=0 EN2=0", "A=1 EN1=0 B=0 EN2=1", "A=1 EN1=1 B=1 EN2=1", "A=1 EN1=1 B=0 EN2=1")
                .text("mixed")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic mux() {
        return Topic.part("mux", "chip")
                .scene("scene", select(false, 0, false), select(false, 0, true), select(false, 1, true))
                .text("what")
                .heading("#pins").pins()
                .heading("#table").tried("Y", "S=0 A=0 B=1", "S=0 A=1 B=0", "S=1 A=0 B=1", "S=1 A=1 B=0")
                .heading("#how").text("how")
                .practice()
                .heading("build.h").text("build")
                .board("gates", AdvancedLogic::muxOfGates)
                .tried(AdvancedLogic::muxOfGates, "Y", "S=0 A=0 B=1", "S=0 A=1 B=0", "S=1 A=0 B=1", "S=1 A=1 B=0")
                .heading("#use").text("use")
                .example("alu_slice")
                .note("wrong");
    }

    // ---- topics: eight bits

    private static Topic not8() {
        return Topic.part("not8", "not")
                .scene("scene", s -> turn(s, "NOT 8", "not", (a, b) -> a ^ 255, 0, -1, 3), all("NOT", (a, b) -> a ^ 255, 48, -1),
                        counting("NOT", (a, b) -> a ^ 255, -1))
                .text("what")
                .heading("#pins").pins()
                .heading("bits.h").text("bits")
                .scene("byte", AdvancedLogic::worth, s -> bitsOf(s, (int) (s.t * 2) % 256))
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=0", "A=1", "A=48", "A=85", "A=170", "A=255")
                .practice()
                .heading("minus.h").text("minus")
                .board("sub", AdvancedLogic::minus)
                .tried(AdvancedLogic::minus, "S CO", "A=80 B=48", "A=48 B=48", "A=16 B=48")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic and8() {
        return Topic.part("and8", "and")
                .scene("scene", s -> turn(s, "AND 8", "and", AND, 0, 16, 3), all("AND", AND, 53, 15), all("AND", AND, 53, 240), counting("AND", AND, 4))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=48 B=16", "A=53 B=15", "A=53 B=240", "A=53 B=255", "A=53 B=0", "A=12 B=3")
                .practice()
                .heading("masks.h").text("masks")
                .table("B | #meaning", "15 | @m.low", "240 | @m.high", "1 | @m.odd", "128 | @m.top", "7 | @m.eight", "254 | @m.even")
                .heading("single.h").text("single")
                .board("bit", AdvancedLogic::oneBit)
                .tried(AdvancedLogic::oneBit, "Y L", "A=5", "A=16", "A=48", "A=32", "A=255")
                .heading("#use").text("use")
                .example("gate_cpu")
                .note("wrong");
    }

    private static Topic or8() {
        return Topic.part("or8", "or")
                .scene("scene", s -> turn(s, "OR 8", "or", OR, 0, 128, 3), all("OR", OR, 48, 5), all("OR", OR, 48, 16), counting("OR", OR, 128))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=32 B=16", "A=48 B=5", "A=48 B=16", "A=48 B=48", "A=9 B=128", "A=77 B=255")
                .practice()
                .heading("set.h").text("set")
                .heading("halves.h").text("halves")
                .board("mix", AdvancedLogic::halves)
                .tried(AdvancedLogic::halves, "Y", "A=48 B=5", "A=63 B=5", "A=48 B=245", "A=255 B=0")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic xor8() {
        return Topic.part("xor8", "xor")
                .scene("scene", s -> turn(s, "XOR 8", "xor", XOR, 0, 48, 3), all("XOR", XOR, 53, 15), all("XOR", XOR, 53, 53), counting("XOR", XOR, 255))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=48 B=16", "A=53 B=15", "A=58 B=15", "A=53 B=53", "A=53 B=0", "A=53 B=255")
                .practice()
                .heading("flip.h").text("flip")
                .heading("same.h").text("same")
                .board("equal", AdvancedLogic::equal)
                .tried(AdvancedLogic::equal, "Y L", "A=48 B=48", "A=48 B=49", "A=48 B=32")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic tri8() {
        return Topic.part("tri8", "chip")
                .scene("scene", shared(true, t -> 32, t -> 1, t -> 128, t -> 0, 0),
                        shared(true, t -> 32, t -> t > 1.2 ? 0 : 1, t -> 128, t -> t > 1.2 ? 1 : 0, 0),
                        shared(true, t -> 32, t -> t > 1.2 ? 0 : 1, t -> 128, t -> 0, 1.2),
                        shared(true, t -> 32, t -> 1, t -> 128, t -> t > 1.2 ? 1 : 0, -1.2))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .practice()
                .tried("Y", "A=32 B=128 EN=1", "A=32 B=128 EN=0", "A=77 B=128 EN=1")
                .heading("clash.h").text("clash")
                .scene("bits", all("OR", OR, 32, 128))
                .board("free", () -> twoSources("tri8"))
                .tried(() -> twoSources("tri8"), "Y", "A=32 EN1=0 B=128 EN2=0", "A=32 EN1=1 B=128 EN2=0", "A=32 EN1=0 B=128 EN2=1",
                        "A=32 EN1=1 B=128 EN2=1", "A=32 EN1=1 B=32 EN2=1")
                .heading("bus.h").text("bus")
                .board("four", AdvancedLogic::bus)
                .tried(AdvancedLogic::bus, "Y", "N=0", "N=1", "N=2", "N=3", "N=4")
                .heading("#use").text("use")
                .example("gate_cpu")
                .note("wrong");
    }

    private static Topic mux8() {
        return Topic.part("mux8", "chip")
                .scene("scene", select(true, 0, false), select(true, 0, true), AdvancedLogic::choice)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "S=0 A=32 B=128", "S=1 A=32 B=128", "S=0 A=77 B=128", "S=1 A=77 B=200")
                .practice()
                .heading("four.h").text("four")
                .board("speeds", AdvancedLogic::speeds)
                .tried(AdvancedLogic::speeds, "Y", "S1=0 S0=0", "S1=0 S0=1", "S1=1 S0=0", "S1=1 S0=1")
                .heading("or.h").text("or")
                .heading("#use").text("use")
                .example("computer").example("modular_cpu")
                .note("wrong");
    }

    // ---- boards

    private static Draft draft(String name, int size) {
        return new Draft(name, size, Examples.SOURCE);
    }

    private static Part named(Draft d, String type, int x, int y, String label) {
        return d.add(type, x, y).label(label);
    }

    private static Design threeKeys() {
        Draft d = draft("Three keys", 0);
        Part a = named(d, "switch", 2, 3, "A"), b = named(d, "switch", 2, 9, "B"), c = named(d, "switch", 2, 15, "C");
        Part first = d.add("and", 9, 5), second = d.add("and", 18, 8), y = named(d, "led", 27, 9, "Y");
        d.wire(a, "Y", first, "A").wire(b, "Y", first, "B").wire(first, "Y", second, "A").wire(c, "Y", second, "B").wire(second, "Y", y, "A");
        return d.design;
    }

    private static Design holding() {
        Draft d = draft("Holds itself", 0);
        Part a = named(d, "switch", 3, 8, "A"), or = d.add("or", 13, 8), y = named(d, "led", 26, 9, "Y");
        d.wire(a, "Y", or, "A").wire(or, "Y", y, "A").wire(or, "Y", or, "B");
        return d.design;
    }

    /** One gate on each input that turns it round, and a third one behind them. */
    private static Design crossedBoard(String type) {
        Draft d = draft("Three gates", 0);
        Part a = named(d, "switch", 2, 4, "A"), b = named(d, "switch", 2, 14, "B");
        Part notA = d.add(type, 10, 3), notB = d.add(type, 10, 13), last = d.add(type, 19, 8), y = named(d, "led", 27, 9, "Y");
        d.wire(a, "Y", notA, "A").wire(a, "Y", notA, "B").wire(b, "Y", notB, "A").wire(b, "Y", notB, "B");
        d.wire(notA, "Y", last, "A").wire(notB, "Y", last, "B").wire(last, "Y", y, "A");
        return d.design;
    }

    private static Design fourNands() {
        Draft d = draft("XOR from NAND", 0);
        Part a = named(d, "switch", 1, 3, "A"), b = named(d, "switch", 1, 15, "B");
        Part mid = d.add("nand", 8, 8), up = d.add("nand", 15, 3), down = d.add("nand", 15, 13), last = d.add("nand", 22, 8);
        Part y = named(d, "led", 28, 9, "Y");
        d.wire(a, "Y", up, "A").wire(a, "Y", mid, "A").wire(b, "Y", mid, "B").wire(b, "Y", down, "B");
        d.wire(mid, "Y", up, "B").wire(mid, "Y", down, "A").wire(up, "Y", last, "A").wire(down, "Y", last, "B").wire(last, "Y", y, "A");
        return d.design;
    }

    private static Design norLatch() {
        Draft d = draft("Latch from NOR", 0);
        Part r = named(d, "button", 2, 4, "R"), set = named(d, "button", 2, 15, "S");
        Part up = d.add("nor", 13, 4), down = d.add("nor", 13, 13), q = named(d, "led", 26, 5, "Q");
        d.wire(r, "Y", up, "A").wire(set, "Y", down, "B").wire(up, "Y", q, "A").wire(up, "Y", down, "A").wire(down, "Y", up, "B");
        return d.design;
    }

    private static Design halfAdder() {
        Draft d = draft("Half adder", 0);
        Part a = named(d, "switch", 2, 5, "A"), b = named(d, "switch", 2, 13, "B");
        Part xor = d.add("xor", 14, 4), and = d.add("and", 14, 12);
        Part sum = named(d, "led", 26, 5, "S"), carry = named(d, "led", 26, 13, "C");
        d.wire(a, "Y", xor, "A").wire(b, "Y", xor, "B").wire(a, "Y", and, "A").wire(b, "Y", and, "B").wire(xor, "Y", sum, "A").wire(and, "Y", carry, "A");
        return d.design;
    }

    private static Design code() {
        Draft d = draft("Code 1-0", 0);
        Part a = named(d, "switch", 2, 3, "A"), one = d.add("const1", 2, 7).param(1), b = named(d, "switch", 2, 12, "B"), zero = d.add("const1", 2, 16).param(0);
        Part first = d.add("xnor", 9, 4), second = d.add("xnor", 9, 13), both = d.add("and", 18, 8), y = named(d, "led", 27, 9, "Y");
        d.wire(a, "Y", first, "A").wire(one, "Y", first, "B").wire(b, "Y", second, "A").wire(zero, "Y", second, "B");
        d.wire(first, "Y", both, "A").wire(second, "Y", both, "B").wire(both, "Y", y, "A");
        return d.design;
    }

    /** Two sources on one line, each with its own EN: also nobody or both at once. */
    private static Design twoSources(String type) {
        boolean one = type.equals("tri");
        Draft d = draft("One line", 0);
        String source = one ? "switch" : "dial";
        Part a = named(d, source, 2, 3, "A"), b = named(d, source, 2, 12, "B");
        Part en1 = named(d, "switch", 2, 7, "EN1"), en2 = named(d, "switch", 2, 16, "EN2");
        if (!one) {
            a.param(32);
            b.param(128);
        }
        Part first = d.add(type, 13, 4), second = d.add(type, 13, 13), y = named(d, one ? "led" : "probe", 26, 9, "Y");
        d.wire(a, "Y", first, "A").wire(en1, "Y", first, "EN").wire(b, "Y", second, "A").wire(en2, "Y", second, "EN");
        d.wire(first, "Y", y, "A").wire(second, "Y", y, "A");
        return d.design;
    }

    private static Design muxOfGates() {
        Draft d = draft("Selector from gates", 0);
        Part a = named(d, "switch", 1, 3, "A"), b = named(d, "switch", 1, 9, "B"), s = named(d, "switch", 1, 16, "S");
        Part not = d.add("not", 7, 5), first = d.add("and", 14, 3), second = d.add("and", 14, 12), or = d.add("or", 21, 8), y = named(d, "led", 28, 9, "Y");
        d.wire(a, "Y", first, "A").wire(s, "Y", not, "A").wire(not, "Y", first, "B").wire(b, "Y", second, "A").wire(s, "Y", second, "B");
        d.wire(first, "Y", or, "A").wire(second, "Y", or, "B").wire(or, "Y", y, "A");
        return d.design;
    }

    private static Design minus() {
        Draft d = draft("A - B", 0);
        Part a = named(d, "dial", 2, 5, "A").param(80), b = named(d, "dial", 2, 12, "B").param(48);
        Part not = d.add("not8", 8, 11), one = d.add("const1", 8, 16).param(1), add = d.add("add8", 16, 7);
        Part sum = named(d, "probe", 27, 6, "S"), carry = named(d, "led", 27, 12, "CO");
        d.wire(a, "Y", add, "A").wire(b, "Y", not, "A").wire(not, "Y", add, "B").wire(one, "Y", add, "CI");
        d.wire(add, "S", sum, "A").wire(add, "CO", carry, "A");
        return d.design;
    }

    private static Design oneBit() {
        Draft d = draft("Is bit 4 on?", 0);
        Part a = named(d, "dial", 2, 6, "A"), mask = named(d, "const8", 2, 12, "mask").param(16);
        Part and = d.add("and8", 9, 8), y = named(d, "probe", 18, 4, "Y"), any = d.add("threshold", 18, 8).param(1), lamp = named(d, "led", 27, 9, "L");
        d.wire(a, "Y", and, "A").wire(mask, "Y", and, "B").wire(and, "Y", y, "A").wire(and, "Y", any, "A").wire(any, ">=", lamp, "A");
        return d.design;
    }

    private static Design halves() {
        Draft d = draft("Two halves", 0);
        Part a = named(d, "dial", 1, 3, "A").param(48), high = d.add("const8", 1, 7).param(240);
        Part b = named(d, "dial", 1, 12, "B").param(5), low = d.add("const8", 1, 16).param(15);
        Part up = d.add("and8", 9, 4), down = d.add("and8", 9, 13), or = d.add("or8", 18, 8), y = named(d, "probe", 27, 9, "Y");
        d.wire(a, "Y", up, "A").wire(high, "Y", up, "B").wire(b, "Y", down, "A").wire(low, "Y", down, "B");
        d.wire(up, "Y", or, "A").wire(down, "Y", or, "B").wire(or, "Y", y, "A");
        return d.design;
    }

    private static Design equal() {
        Draft d = draft("Are they equal?", 0);
        Part a = named(d, "dial", 1, 6, "A").param(48), b = named(d, "dial", 1, 12, "B").param(16);
        Part xor = d.add("xor8", 7, 8), y = named(d, "probe", 14, 4, "Y"), any = d.add("threshold", 14, 8).param(1), not = d.add("not", 21, 8);
        Part lamp = named(d, "led", 28, 9, "L");
        d.wire(a, "Y", xor, "A").wire(b, "Y", xor, "B").wire(xor, "Y", y, "A").wire(xor, "Y", any, "A").wire(any, ">=", not, "A").wire(not, "Y", lamp, "A");
        return d.design;
    }

    /** Four numbers on one line; the decoder lets exactly one of them speak. */
    private static Design bus() {
        Draft d = draft("Bus of four", 1);
        Part n = named(d, "dial", 2, 14, "N x16"), half = d.add("nibbles", 8, 13), dec = d.add("dec4", 15, 13), split = d.add("split8", 22, 8);
        Part y = named(d, "probe", 49, 14, "Y");
        d.wire(n, "Y", half, "D").wire(half, "HI", dec, "A").wire(dec, "LO", split, "D");
        Part[] gates = new Part[4];
        for (int i = 0; i < 4; i++) {
            Part number = d.add("const8", 30, 2 + i * 7).param(10 + i * 10);
            gates[i] = d.add("tri8", 38, 2 + i * 7);
            d.wire(number, "Y", gates[i], "A");
        }
        for (int i = 0; i < 4; i++) {
            d.wire(split, "" + i, gates[i], "EN").wire(gates[i], "Y", y, "A");
        }
        return d.design;
    }

    private static Design speeds() {
        Draft d = draft("Four speeds", 1);
        int[] numbers = {16, 64, 128, 255}, rows = {3, 7, 17, 21};
        Part[] speed = new Part[4];
        for (int i = 0; i < 4; i++) {
            speed[i] = d.add("const8", 4, rows[i]).param(numbers[i]);
        }
        Part s0 = named(d, "switch", 4, 12, "S0"), s1 = named(d, "switch", 4, 27, "S1");
        Part up = d.add("mux8", 16, 4), down = d.add("mux8", 16, 18), last = d.add("mux8", 30, 11), y = named(d, "probe", 44, 13, "Y");
        d.wire(speed[0], "Y", up, "A").wire(speed[1], "Y", up, "B").wire(speed[2], "Y", down, "A").wire(speed[3], "Y", down, "B");
        d.wire(s0, "Y", up, "S").wire(s0, "Y", down, "S").wire(s1, "Y", last, "S");
        d.wire(up, "Y", last, "A").wire(down, "Y", last, "B").wire(last, "Y", y, "A");
        return d.design;
    }

    // ---- pictures: one bit

    private interface At {
        int of(double t);
    }

    private interface Result {
        void draw(Stage s, boolean on);
    }

    private static ItemStack of(ItemLike item) {
        return new ItemStack(item);
    }

    private static int color(int value) {
        return value > 0 ? LIVE : COPPER;
    }

    /** A wire of which the first part, from 0 to 1, carries the new signal already. */
    private static void signal(Stage s, double reach, double... at) {
        s.wire(COPPER, at);
        double length = 0;
        for (int i = 0; i + 3 < at.length; i += 2) {
            length += Math.abs(at[i + 2] - at[i]) + Math.abs(at[i + 3] - at[i + 1]);
        }
        double left = reach * length;
        for (int i = 0; i + 3 < at.length && left > 0; i += 2) {
            double part = Math.abs(at[i + 2] - at[i]) + Math.abs(at[i + 3] - at[i + 1]), v = part == 0 ? 1 : Math.min(1, left / part);
            s.wire(LIVE, at[i], at[i + 1], mix(at[i], at[i + 2], v), mix(at[i + 1], at[i + 3], v));
            left -= part;
        }
        if (reach >= 1) {
            s.flow(26, at);
        }
    }

    /** How far a signal has come: a new 1 runs along, a 0 is there at once. */
    private static double reach(int before, int after, double v) {
        return before == after ? after : after > 0 ? v : v > 0 ? 0 : 1;
    }

    private static void digit(Stage s, int value, double x, double y) {
        s.text(Integer.toString(value), x, y, value > 0 ? LIVE : MUTED, 0.85);
    }

    private static void lamp(Stage s, boolean on) {
        s.pic(on ? "lamp_on" : "lamp", 130, 40);
    }

    private static void door(Stage s, double open) {
        s.item(of(Items.IRON_DOOR), 128, 48 - 24 * Math.max(0, open), 34);
    }

    /** One switch of a gate is clicked and the change runs through to the lamp. */
    private static Consumer<Stage> press(String id, IntBinaryOperator rule, int a, int b, boolean second) {
        return all -> {
            Stage s = all.at(all.loop(4.5));
            int a1 = second ? a : a ^ 1, b1 = second ? b ^ 1 : b, before = rule.applyAsInt(a, b), after = rule.applyAsInt(a1, b1);
            boolean clicked = s.t > 1.1;
            double in = s.go(1.1, 0.5), out = s.go(1.7, 0.4);
            int aNow = clicked ? a1 : a, bNow = clicked ? b1 : b;
            boolean on = (s.t > 2.1 ? after : before) == 1;
            Draw.block(s, id.toUpperCase(java.util.Locale.ROOT), id, 74, 42, 36, 44, "A B", "Y");
            signal(s, reach(a, a1, in), 30, 24, 42, 24, 42, 31, 54, 31);
            signal(s, reach(b, b1, in), 30, 60, 42, 60, 42, 53, 54, 53);
            signal(s, reach(before, after, out), 93, 42, 117, 42);
            s.pic(aNow == 1 ? "switch_on" : "switch", 17, 24);
            s.pic(bNow == 1 ? "switch_on" : "switch", 17, 60);
            digit(s, aNow, 49, 22);
            digit(s, bNow, 49, 62);
            digit(s, on ? 1 : 0, 104, 33);
            lamp(s, on);
            s.hand(17, second ? 58 : 24, 1.1);
        };
    }

    private static Consumer<Stage> flip(int a) {
        return all -> {
            Stage s = all.at(all.loop(4.5));
            int now = s.t > 1.1 ? a ^ 1 : a, out = s.t > 2.1 ? a : a ^ 1;
            Draw.block(s, "NOT", "not", 74, 42, 36, 36, "A", "Y");
            signal(s, reach(a, a ^ 1, s.go(1.1, 0.5)), 30, 42, 54, 42);
            signal(s, reach(a ^ 1, a, s.go(1.7, 0.4)), 93, 42, 117, 42);
            s.pic(now == 1 ? "switch_on" : "switch", 17, 42);
            digit(s, now, 44, 33);
            digit(s, out, 104, 33);
            lamp(s, out == 1);
            s.hand(17, 42, 1.1);
        };
    }

    /** Water in the tank gives a 1; the warning lamp wants to know when there is none. */
    private static void emptyTank(Stage all) {
        Stage s = all.at(all.loop(6));
        double level = Math.max(0, 0.9 - s.t * 0.36) + 0.9 * s.go(4.8, 0.8);
        int water = level > 0.01 ? 1 : 0;
        s.pic("tank", 26, 42, 1.2, 0);
        s.column(13, 25, 26, 33, level, BLUE);
        Draw.block(s, "NOT", "not", 82, 42, 34, 34, "A", "Y");
        s.wire(color(water), 45, 42, 64, 42);
        s.wire(color(1 - water), 100, 42, 116, 42);
        if (water == 1) {
            s.flow(26, 45, 42, 62, 42);
        } else {
            s.flow(26, 101, 42, 116, 42);
        }
        digit(s, water, 55, 33);
        digit(s, 1 - water, 108, 33);
        lamp(s, water == 0);
    }

    /** Two switches in the world that are on for a while, a gate, and what it moves. */
    private static Consumer<Stage> story(String pic, IntBinaryOperator rule, double seconds, double aOn, double aOff, double bOn, double bOff, Result result) {
        return all -> {
            Stage s = all.at(all.loop(seconds));
            int a = s.t > aOn && s.t < aOff ? 1 : 0, b = s.t > bOn && s.t < bOff ? 1 : 0, y = rule.applyAsInt(a, b);
            network(s, a, b);
            mini(s, pic, 72, 42);
            net(s, a, 32, 22, 48, 22, 48, 37, 62, 37);
            net(s, b, 32, 62, 48, 62, 48, 47, 62, 47);
            net(s, y, 82, 42, 110, 42);
            if (y == 1) {
                s.flow(26, 84, 42, 109, 42);
            }
            digit(s, y, 96, 33);
            result.draw(s, y == 1);
            if (s.t < aOn + 0.7) {
                s.hand(19, 22, aOn);
            } else if (bOn > 0 && s.t < bOn + 0.7) {
                s.hand(19, 58, bOn);
            } else if (aOff > bOn && aOff < seconds) {
                s.hand(19, 22, aOff);
            }
        };
    }

    /** Two machines run out; when both stand still NOR says so. */
    private static void quiet(Stage all) {
        Stage s = all.at(all.loop(6));
        double[] stop = {1.6, 3};
        int a = s.t < stop[0] ? 1 : 0, b = s.t < stop[1] ? 1 : 0, y = NOR.applyAsInt(a, b);
        s.pic("gear", 22, 21, 1, Math.min(s.t, stop[0]) * 140);
        s.pic("gear", 22, 63, 1, Math.min(s.t, stop[1]) * 140);
        mini(s, "nor", 76, 42);
        net(s, a, 40, 21, 54, 21, 54, 37, 66, 37);
        net(s, b, 40, 63, 54, 63, 54, 47, 66, 47);
        net(s, y, 86, 42, 115, 42);
        digit(s, a, 47, 12);
        digit(s, b, 47, 73);
        digit(s, y, 100, 33);
        if (y == 1) {
            s.flow(26, 88, 42, 115, 42);
        }
        lamp(s, y == 1);
    }

    // ---- pictures: gates made of gates

    /** A small gate of 20 x 20; its inputs are 5 above and below its middle. */
    private static void mini(Stage s, String pic, double x, double y) {
        s.box(x - 10, y - 10, 20, 20, 0xFF121412);
        s.box(x - 9, y - 9, 18, 18, 0xFF3C423E);
        s.pic(pic, x, y);
    }

    private static void net(Stage s, int on, double... at) {
        s.wire(color(on), at);
    }

    private static void network(Stage s, int a, int b) {
        source(s, "A", a, 22);
        source(s, "B", b, 62);
    }

    private static void source(Stage s, String name, int on, double y) {
        s.pic(on == 1 ? "switch_on" : "switch", 19, y);
        s.text(name + " " + on, 19, y < 40 ? y + 14 : y - 14, on == 1 ? LIVE : MUTED, 0.7);
    }

    private static int turn(Stage s, int count) {
        return (int) (s.t / 1.6) % count;
    }

    private static Consumer<Stage> joined(String pic, IntBinaryOperator rule) {
        return s -> {
            int a = turn(s, 2), y = rule.applyAsInt(a, a);
            source(s, "A", a, 42);
            net(s, a, 32, 42, 48, 42, 48, 37, 64, 37);
            net(s, a, 48, 42, 48, 47, 64, 47);
            net(s, y, 84, 42, 116, 42);
            mini(s, pic, 74, 42);
            digit(s, y, 100, 33);
            lamp(s, y == 1);
        };
    }

    private static Consumer<Stage> twice(String pic, IntBinaryOperator rule) {
        return s -> {
            int k = turn(s, 4), a = k & 1, b = k >> 1, n = rule.applyAsInt(a, b), y = rule.applyAsInt(n, n);
            network(s, a, b);
            net(s, a, 32, 22, 42, 22, 42, 37, 50, 37);
            net(s, b, 32, 62, 42, 62, 42, 47, 50, 47);
            net(s, n, 70, 42, 78, 42, 78, 37, 86, 37);
            net(s, n, 78, 42, 78, 47, 86, 47);
            net(s, y, 106, 42, 116, 42);
            mini(s, pic, 60, 42);
            mini(s, pic, 96, 42);
            digit(s, n, 78, 28);
            digit(s, y, 111, 28);
            lamp(s, y == 1);
        };
    }

    private static Consumer<Stage> crossed(String pic, IntBinaryOperator rule) {
        return s -> {
            int k = turn(s, 4), a = k & 1, b = k >> 1, na = rule.applyAsInt(a, a), nb = rule.applyAsInt(b, b), y = rule.applyAsInt(na, nb);
            network(s, a, b);
            for (int i = 0; i < 2; i++) {
                int on = i == 0 ? a : b;
                double m = i == 0 ? 22 : 62;
                net(s, on, 32, m, 42, m, 42, m - 5, 50, m - 5);
                net(s, on, 42, m, 42, m + 5, 50, m + 5);
            }
            net(s, na, 70, 22, 78, 22, 78, 37, 86, 37);
            net(s, nb, 70, 62, 78, 62, 78, 47, 86, 47);
            net(s, y, 106, 42, 116, 42);
            mini(s, pic, 60, 22);
            mini(s, pic, 60, 62);
            mini(s, pic, 96, 42);
            digit(s, na, 84, 20);
            digit(s, nb, 84, 65);
            digit(s, y, 111, 28);
            lamp(s, y == 1);
        };
    }

    private static Consumer<Stage> four(String pic, IntBinaryOperator rule) {
        return s -> {
            int k = turn(s, 4), a = k & 1, b = k >> 1, m = rule.applyAsInt(a, b), up = rule.applyAsInt(a, m), down = rule.applyAsInt(m, b);
            int y = rule.applyAsInt(up, down);
            source(s, "A", a, 14);
            source(s, "B", b, 70);
            net(s, a, 32, 13, 74, 13);
            net(s, a, 38, 13, 38, 37, 46, 37);
            net(s, b, 32, 71, 74, 71);
            net(s, b, 38, 71, 38, 47, 46, 47);
            net(s, m, 66, 42, 70, 42, 70, 23, 74, 23);
            net(s, m, 70, 42, 70, 61, 74, 61);
            net(s, up, 94, 18, 97, 18, 97, 37, 100, 37);
            net(s, down, 94, 66, 97, 66, 97, 47, 100, 47);
            net(s, y, 120, 42, 126, 42);
            mini(s, pic, 56, 42);
            mini(s, pic, 84, 18);
            mini(s, pic, 84, 66);
            mini(s, pic, 110, 42);
            digit(s, m, 78, 42);
            digit(s, up, 103, 18);
            digit(s, down, 103, 66);
            s.pic(y == 1 ? "lamp_on" : "lamp", 135, 40, 0.8, 0);
        };
    }

    // ---- pictures: the third state

    /** A buffer drawn as the contact it is: closed while EN is on. */
    private static void buffer(Stage s, double x, double y, double w, double h, int a, int en, boolean values) {
        double left = x - w / 2, right = x + w / 2, top = y - h / 4;
        Draw.block(s, null, null, x, y, w, h, "A EN", "Y", values ? a : -1, values ? en : -1);
        s.wire(color(a), left + 10, top, left + 14, top, left + 14, y, left + (en == 1 ? w - 8 : 19), y);
        if (en == 0) {
            s.wire(color(a), left + 20, y - 5, left + 26, y - 5);
            s.wire(DIM, left + 28, y, right - 8, y);
        }
    }

    private static Consumer<Stage> contact(At aAt, At enAt, boolean onEn, double click) {
        return all -> {
            Stage s = all.at(all.loop(4));
            int a = aAt.of(s.t), en = enAt.of(s.t);
            buffer(s, 78, 42, 44, 44, a, en, false);
            net(s, a, 30, 24, 42, 24, 42, 31, 54, 31);
            net(s, en, 30, 60, 42, 60, 42, 53, 54, 53);
            s.wire(en == 0 ? DIM : color(a), 101, 42, 116, 42);
            if (a == 1) {
                s.flow(26, 30, 24, 42, 24, 42, 31, 54, 31);
            }
            if (a == 1 && en == 1) {
                s.flow(26, 103, 42, 116, 42);
            }
            s.pic(a == 1 ? "switch_on" : "switch", 17, 24);
            s.pic(en == 1 ? "switch_on" : "switch", 17, 60);
            digit(s, a, 49, 22);
            digit(s, en, 49, 62);
            if (en == 0) {
                s.text("Z", 109, 33, TEXT, 0.85);
            } else {
                digit(s, a, 109, 33);
            }
            lamp(s, a == 1 && en == 1);
            s.hand(17, onEn ? 58 : 24, click);
        };
    }

    /** Two buffers on one line. A click at {@code click} seconds, on the lower EN if negative; 0 is none. */
    private static Consumer<Stage> shared(boolean wide, At aAt, At enA, At bAt, At enB, double click) {
        return all -> {
            Stage s = all.at(all.loop(4.4));
            int a = aAt.of(s.t), b = bAt.of(s.t), ea = enA.of(s.t), eb = enB.of(s.t);
            boolean clash = ea == 1 && eb == 1 && a != b, free = ea == 0 && eb == 0;
            int line = (ea == 1 ? a : 0) | (eb == 1 ? b : 0);
            int color = clash ? s.blink(0.5) ? RED : 0xFF7A2A20 : free ? DIM : color(line);
            buffer(s, 56, 21, 38, 28, a, ea, true);
            buffer(s, 56, 63, 38, 28, b, eb, true);
            s.wire(color, 76, 21, 100, 21, 100, 63, 76, 63);
            s.wire(color, 100, 42, 116, 42);
            if (!clash && line > 0) {
                s.flow(26, 78, ea == 1 ? 21 : 63, 100, ea == 1 ? 21 : 63, 100, 42, wide ? 112 : 116, 42);
            }
            if (wide) {
                s.box(115, 33, 30, 18, 0xFF121412);
                s.text(Integer.toString(line), 130, 42, clash ? RED : line > 0 ? LIVE : MUTED, 0.95);
            } else {
                lamp(s, line == 1);
            }
            if (free) {
                s.text("Z", 90, 42, TEXT, 0.85);
            }
            if (clash) {
                s.pic("spark", 100, 42, 1 + 0.3 * Math.sin(s.t * 20), s.t * 90);
            }
            if (click != 0) {
                s.hand(16, click > 0 ? 28 : 66, Math.abs(click));
            }
        };
    }

    // ---- pictures: selectors

    /** The points of a railway: A goes through while S is off, B while it is on. */
    private static Consumer<Stage> select(boolean wide, int from, boolean press) {
        return all -> {
            double click = 1.6;
            Stage s = all.at(all.loop(5));
            int a = wide ? 32 : (int) (s.t * 2.5) % 2, b = wide ? 128 : 1, sel = press && s.t > click ? from ^ 1 : from, y = sel == 1 ? b : a;
            double up = 42 - 52 / 3.0, low = 42 + 52 / 3.0;
            Draw.block(s, null, null, 78, 42, 46, 52, "A B S", "Y", a, b, -1, wide ? y : -1);
            if (sel == 0) {
                s.wire(DIM, 66, 42, 72, 42);
                s.wire(color(a), 66, up, 80, up, 80, 42, 91, 42);
            } else {
                s.wire(DIM, 66, up, 72, up);
                s.wire(color(b), 66, 42, 91, 42);
            }
            s.wire(DIM, 66, low, 80, low, 80, 48);
            net(s, sel, 30, 66, 41, 66, 41, low, 54, low);
            s.pic(sel == 1 ? "switch_on" : "switch", 17, 66);
            if (y > 0) {
                s.flow(26, 101, 42, 114, 42);
            }
            if (wide) {
                int before = from == 1 ? b : a;
                double turned = s.t < click ? s.t * before : click * before + (s.t - click) * y;
                s.pic("gear", 128, 63, 1, turned * 2.5);
            } else {
                net(s, y, 101, 42, 117, 42);
                s.pic(y == 1 ? "lamp_on" : "lamp", 132, 40);
            }
            if (press) {
                s.hand(17, 62, click);
            }
        };
    }

    /** Three selectors pick one of four numbers. */
    private static void choice(Stage s) {
        int k = turn(s, 4), s0 = k & 1, s1 = k >> 1;
        int[] numbers = {16, 64, 128, 255};
        double[] rows = {11, 27, 47, 63};
        for (int i = 0; i < 4; i++) {
            boolean taken = (i & 1) == s0;
            s.line(Integer.toString(numbers[i]), 5, rows[i], i == k ? LIVE : MUTED, 0.85);
            s.wire(i == k ? LIVE : taken ? COPPER : DIM, 24, rows[i], 44, rows[i]);
        }
        selector(s, 56, 19, s0);
        selector(s, 56, 55, s0);
        s.wire(s1 == 0 ? LIVE : DIM, 69, 19, 78, 19, 78, 29, 86, 29);
        s.wire(s1 == 1 ? LIVE : DIM, 69, 55, 78, 55, 78, 45, 86, 45);
        selector(s, 98, 37, s1);
        s.wire(LIVE, 111, 37, 122, 37);
        s.line(Integer.toString(numbers[k]), 126, 37, LIVE, 0.95);
        s.text("S0 = " + s0, 56, 77, s0 == 1 ? LIVE : MUTED, 0.75);
        s.text("S1 = " + s1, 98, 60, s1 == 1 ? LIVE : MUTED, 0.75);
    }

    private static void selector(Stage s, double x, double y, int sel) {
        s.box(x - 12, y - 14, 24, 28, 0xFF121412);
        s.box(x - 11, y - 13, 22, 26, 0xFF3C423E);
        double from = sel == 0 ? y - 8 : y + 8;
        s.wire(LIVE, x - 9, from, x, from, x, y, x + 9, y);
    }

    // ---- pictures: eight bits

    /** A hand clicks a dial a few times, 16 each, and the result follows. A negative b leaves out the second input. */
    private static void turn(Stage all, String name, String pic, IntBinaryOperator rule, int start, int b, int clicks) {
        Stage s = all.at(all.loop(clicks * 0.8 + 3));
        int done = (int) Math.clamp((s.t - 0.2) / 0.8, 0, clicks), a = start + 16 * done, y = rule.applyAsInt(a, b);
        boolean two = b >= 0;
        double ay = two ? 30.5 : 42;
        if (two) {
            Draw.block(s, name, pic, 78, 42, 46, 46, "A B", "Y", a, b, y);
            s.pic("dial", 12, 53.5);
        } else {
            Draw.block(s, name, pic, 78, 42, 46, 46, "A", "Y", a, y);
        }
        s.pic("dial", 12, ay, 1, done * 25);
        if (a > 0) {
            s.flow(20, 41, ay, 53, ay);
        }
        if (y > 0) {
            s.flow(20, 102, 42, 114, 42);
        }
        double near = s.go(0.3, 0.5), last = 0.2 + 0.8 * done;
        s.pic("hand", 16 + 16 * (1 - near), ay + 8 + 14 * (1 - near) - (done > 0 && s.t < last + 0.18 ? 2 : 0));
    }

    /** The columns are worked out one after the other. */
    private static Consumer<Stage> all(String sign, IntBinaryOperator rule, int a, int b) {
        return s -> calculation(s, sign, rule, a, b, (int) Math.clamp((s.loop(7) - 0.5) / 0.5, 0, 8));
    }

    /** A counts up and the result follows at once. */
    private static Consumer<Stage> counting(String sign, IntBinaryOperator rule, int b) {
        return s -> calculation(s, sign, rule, (int) (s.t * 2.5) % 256, b, 9);
    }

    /** @param done finished columns; the next one has a frame, 9 is a result without any frame or waiting */
    private static void calculation(Stage s, String sign, IntBinaryOperator rule, int a, int b, int done) {
        boolean two = b >= 0;
        int y = rule.applyAsInt(a, b), ready = Math.min(done, 8);
        double top = two ? 14 : 25, last = two ? 80 : 72;
        s.g.pose().pushPose();
        s.g.pose().scale(0.8f, 0.8f, 1);
        row(s, "A", a, top, true);
        if (two) {
            row(s, "B", b, 42, true);
        }
        s.text(sign, 13, two ? 28 : 48, TEXT, 0.7);
        s.box(26, two ? 61 : 48, 128, 0.7, DIM);
        row(s, "Y", y & 0xFF00 >> ready, last, ready == 8);
        for (int i = ready; i < 8; i++) {
            s.box(28 + i * 16, last - 6, 12, 11, DARK);
            s.text("?", 34.5 + i * 16, last, DIM, 0.8);
        }
        if (done < 8) {
            s.box(26 + done * 16 - 0.4, top - 9, 0.8, last - top + 26, LIVE);
            s.box(42 + done * 16 - 0.4, top - 9, 0.8, last - top + 26, LIVE);
        }
        s.g.pose().popPose();
    }

    private static void row(Stage s, String name, int value, double y, boolean number) {
        s.line(name, 10, y, TEXT, 0.9);
        Draw.bits(s, value, 90, y);
        if (number) {
            s.line(Integer.toString(value), 160, y, value > 0 ? LIVE : MUTED, 1);
        }
    }

    /** One light after the other goes on and its worth is added. */
    private static void worth(Stage all) {
        Stage s = all.at(all.loop(6));
        int[] sums = {0, 32, 48, 52, 53};
        String[] text = {"0", "32", "32 + 16", "32 + 16 + 4", "32 + 16 + 4 + 1"};
        int k = Math.min(4, (int) s.t);
        Draw.bits(s, sums[k], 76, 30);
        s.text(k == 4 ? text[k] + " = 53" : text[k], 76, 62, LIVE, 0.9);
    }

    private static void bitsOf(Stage s, int value) {
        Draw.bits(s, value, 76, 30);
        s.text(Integer.toString(value), 76, 62, LIVE, 1.4);
    }
}

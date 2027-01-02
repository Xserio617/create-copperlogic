package com.cem.create_circuit.logic;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

public final class Sim {

    enum Op {
        NOT, AND, OR, NAND, NOR, XOR, XNOR, TRI, MUX, NOT8, AND8, OR8, XOR8, TRI8, MUX8, MUX16,
        SPLIT8, MERGE8, SPLIT4, MERGE4, NIBBLES, BYTE, SPLIT16, MERGE16,
        PIN_IN, PIN_IN4, PIN_IN8, PIN_IN16, PIN_OUT, PIN_OUT4, PIN_OUT8, PIN_OUT16,
        LATCH, DFF, TOGGLE, REG8, COUNTER8, REG16, COUNTER16, ROM, RAM, ROM16, RAM16, FLAG_REG, REG_FILE, STACK8,
        ADD8, ALU8, ALU8_PRO, CMP8, ADD16, ALU16, CMP16, DEC4, THRESHOLD, HYSTERESIS,
        CLOCK, DELAY, PULSE,
        BATTERY, GROUND, RESISTOR, POT, CAPACITOR, DIODE, DIODE_LED, NPN, PNP, ADC8, DAC8,
        CONST1, CONST8, CONST16, SWITCH, BUTTON, DIAL, LED, HEX, PROBE, PROBE16, BUZZER,
        RS_IN, RS_OUT, RS_AIN, RS_AOUT, LINK_IN, LINK_OUT, LINK_AOUT, SENSOR, SPEED_OUT, BUS_IN, BUS_OUT, DATA_IN,
        MSG_OUT, MSG_IN, CODE_OUT, CODE_IN,
        MCU, MCU16, TERMINAL, PIXELS, PICTURE16, KEYBOARD, CONTROL_UNIT
    }

    public static final int COLS = 32, ROWS = 12;

    public static final int PIXELS = 64;

    public static final int MAX_CYCLES = 64;

    public static final int MAX_INSTRUCTIONS = 2000;

    public static final int MAX_INSTRUCTIONS_16 = 20_000;

    public static final int PAINT_LIMIT = 64_000;

    private static final int FLOAT = 1 << 16;

    private static final int SAVED_FLOAT = 256;
    private static final int KEYS = 32;

    private static final int RAM16 = 2 * 65536;
    private static final int DELTA_LIMIT = 400;
    private static final int LOOP_LIMIT = 4000;
    private static final int VOLTAGE_LIMIT = 60;

    private static final Set<String> PULL_UP = Set.of("EN", "RUN", "ON");

    public final class Cell {
        final Op op;
        final Part part;
        final int top;
        final int[] in;
        final int[] out;
        final int[] outVal;

        final int[] outMask;
        final int[] next;
        int s;
        byte[] mem;
        PictureChip picture;
        Mcu mcu;

        byte[] sent;
        boolean queued;

        Cell(Netlist.Node n) {
            part = n.part();
            top = n.top();
            op = Op.valueOf(part.type.toUpperCase(Locale.ROOT));
            in = n.in().clone();
            out = n.out();
            outVal = new int[out.length];
            next = new int[out.length];
            outMask = new int[out.length];
            int k = 0;
            for (Port p : n.spec().ports()) {
                if (p.output()) {
                    outMask[k++] = mask(p.width());
                }
            }
        }

        public Part part() {
            return part;
        }

        public int top() {
            return top;
        }

        public String type() {
            return part.type;
        }

        public int in(int k) {
            return val[in[k]];
        }

        public int out(int k) {
            return outVal[k] & outMask[k];
        }

        public void drive(int k, int value) {
            next[k] = value & outMask[k];
            for (int i = 0; i < out.length; i++) {
                if (i != k) {
                    next[i] = outVal[i];
                }
            }
            publish(this);
        }

        byte[] program() {
            return sent != null ? sent : part.data;
        }

        public byte[] memory() {
            return picture != null ? picture.front() : mem;
        }
    }

    private final Netlist netlist;
    private final List<Cell> cells = new ArrayList<>();
    private final List<Cell> timed = new ArrayList<>();
    private final List<Cell> fastClocks = new ArrayList<>();
    private final List<Cell> mcus = new ArrayList<>();
    private int pwrVolts;
    private int pwrLevel;
    private int pwrWatts;
    private int pendingPowerAction = -1;
    private final Mail mail = new Mail();
    private final Course course = new Course();
    private final Cell[] byPart;
    private final int[] val;

    private final int[] fits;

    private final byte[] flag;
    private final Cell[][] readers;

    private final Cell[][] driverCell;
    private final int[][] driverPort;

    private final int[] driver;
    private final Analog analog;

    private Cell[] queue = new Cell[64];
    private Cell[] spare = new Cell[64];
    private int queued;
    private boolean boot;
    private int evals;
    private int evalLimit = 200_000;
    private boolean overloaded;
    private boolean oscillating;
    private int screenVersion;
    private int painted;

    private int firstMcu;

    public Sim(Netlist netlist) {
        this.netlist = netlist;
        int nets = netlist.nets;
        val = new int[nets + 1];
        flag = new byte[nets + 1];
        fits = new int[nets + 1];
        Arrays.fill(fits, mask(16));
        fits[nets] = mask(8);
        driver = new int[nets + 1];
        val[nets] = 255;
        int[] readerCount = new int[nets + 1];
        int[] driverCount = new int[nets + 1];
        int tops = 0;
        for (Netlist.Node n : netlist.nodes) {
            cells.add(new Cell(n));
            tops = Math.max(tops, n.top() + 1);
            for (int o : n.out()) {
                driverCount[o]++;
            }
            int i = 0, o = 0;
            for (Port p : n.spec().ports()) {
                fits[p.output() ? n.out()[o++] : n.in()[i++]] &= mask(p.width());
            }
        }
        byPart = new Cell[Math.max(tops, netlist.portNet.length)];
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            List<Port> ports = netlist.nodes.get(i).spec().ports();
            for (int k = 0; k < c.in.length; k++) {
                if (driverCount[c.in[k]] == 0 && !netlist.analog[c.in[k]] && PULL_UP.contains(ports.get(k).name())) {
                    c.in[k] = nets;
                }
                readerCount[c.in[k]]++;
            }
            if (c.top >= 0) {
                byPart[c.top] = c;
            }
        }
        readers = new Cell[nets + 1][];
        driverCell = new Cell[nets + 1][];
        driverPort = new int[nets + 1][];
        for (int i = 0; i <= nets; i++) {
            readers[i] = new Cell[readerCount[i]];
            if (driverCount[i] > 1) {
                driverCell[i] = new Cell[driverCount[i]];
                driverPort[i] = new int[driverCount[i]];
            }
        }
        int[] r = new int[nets + 1];
        int[] d = new int[nets + 1];
        for (Cell c : cells) {
            for (int n : c.in) {
                readers[n][r[n]++] = c;
            }
            for (int k = 0; k < c.out.length; k++) {
                int n = c.out[k];
                if (driverCell[n] != null) {
                    driverCell[n][d[n]] = c;
                    driverPort[n][d[n]++] = k;
                }
            }
            switch (c.op) {
                case CLOCK -> (c.part.param < 0 ? fastClocks : timed).add(c);
                case DELAY, PULSE, BUTTON, MSG_IN, CODE_IN -> timed.add(c);
                case KEYBOARD -> {
                    timed.add(c);
                    c.mem = new byte[KEYS];
                }
                case RAM -> c.mem = new byte[4096];
                case RAM16 -> c.mem = new byte[RAM16];
                case REG_FILE -> c.mem = new byte[4];
                case STACK8 -> c.mem = new byte[16];
                case TERMINAL -> c.mem = new byte[COLS * ROWS];
                case PIXELS -> c.mem = new byte[PIXELS * PIXELS / 8];
                case PICTURE16 -> c.picture = new PictureChip(Cartridge.of(c.part.label));
                case MCU, MCU16 -> {
                    c.mcu = c.op == Op.MCU ? new Mcu(mail, course) : new Mcu16(mail, course);
                    mcus.add(c);
                }
                default -> {
                }
            }
        }
        analog = Analog.of(this, cells, netlist);
        reset();
    }

    private static int mask(int width) {
        return width > 8 ? 0xFFFF : 255;
    }

    public Mail mail() {
        return mail;
    }

    public Course course() {
        return course;
    }

    public boolean reprogrammed() {
        return mcus.stream().anyMatch(c -> c.sent != null);
    }

    public Netlist netlist() {
        return netlist;
    }

    public List<Cell> cells() {
        return Collections.unmodifiableList(cells);
    }

    public Cell cell(int partIndex) {
        return partIndex >= 0 && partIndex < byPart.length ? byPart[partIndex] : null;
    }

    public int net(int net) {
        return net < 0 ? 0 : val[net];
    }

    public boolean conflict(int net) {
        return net >= 0 && flag[net] == 2;
    }

    public boolean floating(int net) {
        return net < 0 || flag[net] == 1;
    }

    boolean driven(int net) {
        return flag[net] != 1;
    }

    int driver(int net) {
        return driver[net];
    }

    public double volts(int net) {
        return net < 0 || analog == null ? Double.NaN : analog.volts(net);
    }

    public double amps(Cell c) {
        return analog == null ? 0 : analog.amps(c);
    }

    public static boolean burnt(Cell c) {
        return Analog.burnt(c);
    }

    public int look(Cell c) {
        return switch (c.op) {
            case POT -> c.s;
            case DIODE_LED -> brightness(amps(c));
            default -> 0;
        };
    }

    public static int brightness(double amps) {
        return amps < 2e-4 ? 0 : (int) Math.clamp(Math.sqrt(amps / 0.02) * 255, 1, 255);
    }

    public boolean overloaded() {
        return overloaded;
    }

    public boolean oscillating() {
        return oscillating;
    }

    public int evals() {
        return evals;
    }

    public void evalLimit(int limit) {
        evalLimit = limit;
    }

    public int screenVersion() {
        return screenVersion;
    }

    int painted() {
        return painted;
    }

    // ##power

    public void reset() {
        mail.clear();
        Arrays.fill(course.target, 0);
        Arrays.fill(val, 0, netlist.nets, 0);
        Arrays.fill(flag, 0, netlist.nets, (byte) 1);
        Arrays.fill(driver, 0);
        if (analog != null) {
            analog.reset();
        }
        for (Cell c : cells) {
            c.s = c.op == Op.DIAL ? c.part.param & 255 : Analog.start(c);
            Arrays.fill(c.outVal, 0);
            if (c.mem != null) {
                Arrays.fill(c.mem, (byte) 0);
            }
            if (c.picture != null) {
                c.picture.reset();
            }
            if (c.mcu != null) {
                c.mcu.reset();
            }
        }
        for (Cell c : cells) {
            for (int n : c.out) {
                resolve(n);
            }
        }
        wake();
        boot = true;
        evals = 0;
        settleOneByOne();
        settle();
        boot = false;
        for (Cell c : cells) {
            if (startsOn(c)) {
                enqueue(c);
            }
        }
        screenVersion++;
    }

    static final int STARTS_ON = 1 << 16;

    private static boolean startsOn(Cell c) {
        return c.op == Op.HYSTERESIS && (c.part.param & STARTS_ON) != 0;
    }

    void wakeForTest() {
        evals = 0;
        wake();
    }

    private void wake() {
        for (Cell c : cells) {
            enqueue(c);
        }
    }

    // ##user-interaction

    public void use(Cell c, int amount) {
        switch (c.op) {
            case SWITCH -> c.s ^= 1;
            case BUTTON -> c.s = Math.max(1, c.part.param);
            case DIAL, POT -> c.s = Math.clamp(c.s + amount, 0, 255);
            default -> {
                return;
            }
        }
        enqueue(c);
    }

    public void set(Cell c, int value) {
        if (c.op == Op.DIAL || c.op == Op.POT) {
            c.s = Math.clamp(value, 0, 255);
            enqueue(c);
        }
    }

    public void type(int key) {
        for (Cell c : timed) {
            if (c.op == Op.KEYBOARD) {
                int n = c.s >> 8 & 255;
                if (n < KEYS) {
                    c.mem[n] = (byte) key;
                    c.s += 256;
                }
            }
        }
    }

    // ##time

    public void tick() {
        evals = 0;
        painted = 0;
        overloaded = false;
        oscillating = false;
        mail.tick();
        for (Cell c : timed) {
            advance(c);
        }
        settle();
        if (analog != null) {
            for (int i = 0; i < Analog.steps(); i++) {
                evals += analog.pass(evalLimit - evals);
                overloaded |= analog.behind();
                analog.report(listener);
                settle();
            }
            analog.heat();
            settle();
        }
        int most = 0;
        for (Cell c : fastClocks) {
            most = Math.max(most, cycles(c));
        }
        for (int k = 0; k < most * 2 && !overloaded; k++) {
            for (Cell c : fastClocks) {
                int edges = cycles(c) * 2;
                if (val[c.in[0]] != 0 && (k + 1) * edges / (most * 2) > k * edges / (most * 2)) {
                    c.drive(0, c.outVal[0] ^ 1);
                }
            }
            settle();
        }
        int first = firstMcu;
        firstMcu = 0;
        for (int i = 0; i < mcus.size(); i++) {
            int at = (first + i) % mcus.size();
            boolean free = painted <= PAINT_LIMIT;
            runMcu(mcus.get(at));
            if (free && painted > PAINT_LIMIT) {
                firstMcu = (at + 1) % mcus.size();
            }
        }
    }

    public void step() {
        evals = 0;
        painted = 0;
        overloaded = false;
        oscillating = false;
        for (Cell c : cells) {
            if (c.op == Op.CLOCK && val[c.in[0]] != 0) {
                c.drive(0, c.outVal[0] ^ 1);
            }
        }
        settle();
    }

    private static int cycles(Cell c) {
        return Math.min(MAX_CYCLES, -c.part.param);
    }

    private void advance(Cell c) {
        switch (c.op) {
            case CLOCK -> {
                if (val[c.in[0]] != 0 && ++c.s >= Math.max(1, c.part.param)) {
                    c.s = 0;
                    c.drive(0, c.outVal[0] ^ 1);
                }
            }
            case DELAY -> {
                if (val[c.in[0]] == c.outVal[0]) {
                    c.s = 0;
                } else if (++c.s >= Math.max(1, c.part.param)) {
                    c.s = 0;
                    c.drive(0, val[c.in[0]]);
                }
            }
            case PULSE -> {
                int left = c.s >> 1;
                if (left > 0) {
                    c.s -= 2;
                    if (left == 1) {
                        c.drive(0, 0);
                    }
                }
            }
            case BUTTON -> {
                if (c.s > 0 && --c.s == 0) {
                    enqueue(c);
                }
            }
            case KEYBOARD -> {
                int n = c.s >> 8 & 255;
                if (c.outVal[1] != 0) {
                    c.drive(1, 0);
                } else if (n > 0) {
                    c.drive(0, c.mem[0]);
                    settle();
                    c.drive(1, 1);
                    System.arraycopy(c.mem, 1, c.mem, 0, KEYS - 1);
                    c.s -= 256;
                }
            }
            case MSG_IN -> {
                if (c.outVal[1] != 0) {
                    c.drive(1, 0);
                } else {
                    int v = mail.share(c.part.param);
                    if (v >= 0) {
                        c.drive(0, v);
                        settle();
                        c.drive(1, 1);
                    }
                }
            }
            case CODE_IN -> {
                if (c.s > 0 && --c.s == 0) {
                    c.drive(0, 0);
                }
                if (mail.hasProgram(c.part.param) && !mcus.isEmpty()) {
                    byte[] program = mail.program(c.part.param);
                    mail.forget(c.part.param);
                    boolean fits = false;
                    for (Cell m : mcus) {

                        if (Mcu16.is(program) == (m.op == Op.MCU16)) {
                            m.sent = program;
                            m.mcu.reset();
                            fits = true;
                        }
                    }
                    if (fits) {
                        c.s = 10;
                        c.drive(0, 1);
                    }
                }
            }
            default -> {
            }
        }
    }

    public void setPowerTelemetry(int volts, int level, int watts) {
        this.pwrVolts = Math.clamp(volts, 0, 255);
        this.pwrLevel = Math.clamp(level, 0, 100);
        this.pwrWatts = Math.clamp(watts, 0, 255);
    }

    public int consumePowerAction() {
        int a = pendingPowerAction;
        pendingPowerAction = -1;
        return a;
    }

    public static int speed(String type) {
        return type.equals("mcu16") ? MAX_INSTRUCTIONS_16 : MAX_INSTRUCTIONS;
    }

    private void runMcu(Cell c) {
        Mcu m = c.mcu;
        if (val[c.in[3]] != 0) {
            m.reset();
            return;
        }
        m.pwrVolts = pwrVolts;
        m.pwrLevel = pwrLevel;
        m.pwrWatts = pwrWatts;
        m.tick();
        int budget = val[c.in[2]] != 0 ? Math.clamp(c.part.param, 1, speed(c.part.type)) : 0;
        while (budget > 0 && !overloaded && painted <= PAINT_LIMIT) {
            budget = m.run(c.program(), budget, val[c.in[0]], val[c.in[1]]);
            if (m.powerAction >= 0) {
                pendingPowerAction = m.powerAction;
            }
            evals++;
            if (m.outPort >= 0) {
                c.drive(m.outPort, m.outValue);
                settle();
                if (m.outPort == 2) {

                    c.drive(3, 1);
                    settle();
                    c.drive(3, 0);
                    settle();
                }
            }
        }
    }

    // ##events

    private void enqueue(Cell c) {
        if (!c.queued) {
            c.queued = true;
            if (queued == queue.length) {
                queue = Arrays.copyOf(queue, queued * 2);
            }
            queue[queued++] = c;
        }
    }

    public void settle() {
        settleLogic();
        if (analog == null) {
            return;
        }
        for (int rounds = 0; !overloaded; rounds++) {
            int work = analog.follow(evalLimit - evals);
            if (analog.behind()) {
                overloaded = true;
            }
            if (work == 0) {
                return;
            }
            if (rounds > VOLTAGE_LIMIT) {
                oscillating = true;
                return;
            }
            evals += work;
            analog.report(listener);
            settleLogic();
        }
    }

    private final Analog.Listener listener = new Analog.Listener() {
        @Override
        public void level(int net, int value) {
            set(net, value);
        }

        @Override
        public void number(Cell converter, int value) {
            if (converter.s != value) {
                converter.s = value;
                enqueue(converter);
            }
        }
    };

    private void settleLogic() {
        int rounds = 0;
        while (queued > 0) {
            if (++rounds > DELTA_LIMIT) {
                settleOneByOne();
                return;
            }
            if (evals > evalLimit) {
                overloaded = true;
                return;
            }
            Cell[] batch = queue;
            int n = queued;
            queue = spare;
            queued = 0;
            for (int i = 0; i < n; i++) {
                batch[i].queued = false;
                eval(batch[i]);
            }
            for (int i = 0; i < n; i++) {
                publish(batch[i]);
                batch[i] = null;
            }
            spare = batch;
            evals += n;
        }
    }

    private void settleOneByOne() {
        ArrayDeque<Cell> fifo = new ArrayDeque<>();
        int limit = Math.max(LOOP_LIMIT, cells.size() * 20);
        while (true) {
            for (int i = 0; i < queued; i++) {
                fifo.add(queue[i]);
                queue[i] = null;
            }
            queued = 0;
            Cell c = fifo.poll();
            if (c == null) {
                return;
            }
            if (limit-- == 0) {
                oscillating = true;
                c.queued = false;
                enqueue(c);
                for (Cell rest : fifo) {
                    rest.queued = false;
                    enqueue(rest);
                }
                return;
            }
            c.queued = false;
            eval(c);
            publish(c);
            evals++;
        }
    }

    private void publish(Cell c) {
        for (int k = 0; k < c.out.length; k++) {
            if (c.next[k] != c.outVal[k]) {
                c.outVal[k] = c.next[k];
                int net = c.out[k];
                if (driverCell[net] == null) {
                    change(net, c.out(k), c.outVal[k] >> 16);
                } else {
                    resolve(net);
                }
            }
        }
    }

    private void resolve(int net) {
        Cell[] d = driverCell[net];
        if (d == null) {
            flag[net] = 0;
            return;
        }
        int value = 0;
        int state = 1;
        for (int i = 0; i < d.length; i++) {
            int v = d[i].outVal[driverPort[net][i]];
            if ((v & FLOAT) == 0) {
                state = state == 1 || state == 0 && value == v ? 0 : 2;
                value |= v;
            }
        }
        change(net, value, state);
    }

    private void change(int net, int wanted, int state) {
        int value = wanted & fits[net];
        if (analog != null && analog.has(net)) {
            if (flag[net] != state || driver[net] != value) {
                flag[net] = (byte) state;
                driver[net] = value;
                analog.touch(net);
            }
            return;
        }
        flag[net] = (byte) state;
        set(net, value);
    }

    private void set(int net, int value) {
        if (val[net] != value) {
            val[net] = value;
            for (Cell r : readers[net]) {
                enqueue(r);
            }
        }
    }

    // ##parts

    private void eval(Cell c) {
        int[] in = c.in;
        int[] o = c.next;
        switch (c.op) {
            case NOT -> o[0] = val[in[0]] ^ 1;
            case ADC8 -> o[0] = c.s;
            case DAC8, POT -> {
                if (analog != null) {
                    for (int net : in) {
                        analog.touch(net);
                    }
                }
            }
            case AND -> o[0] = val[in[0]] & val[in[1]];
            case OR -> o[0] = val[in[0]] | val[in[1]];
            case NAND -> o[0] = (val[in[0]] & val[in[1]]) ^ 1;
            case NOR -> o[0] = (val[in[0]] | val[in[1]]) ^ 1;
            case XOR -> o[0] = val[in[0]] ^ val[in[1]];
            case XNOR -> o[0] = val[in[0]] ^ val[in[1]] ^ 1;
            case TRI, TRI8 -> o[0] = val[in[1]] != 0 ? val[in[0]] : FLOAT;
            case MUX, MUX8, MUX16 -> o[0] = val[in[val[in[2]] != 0 ? 1 : 0]];
            case NOT8 -> o[0] = val[in[0]] ^ 255;
            case AND8 -> o[0] = val[in[0]] & val[in[1]];
            case OR8 -> o[0] = val[in[0]] | val[in[1]];
            case XOR8 -> o[0] = val[in[0]] ^ val[in[1]];
            case SPLIT8, SPLIT4 -> {
                for (int k = 0; k < o.length; k++) {
                    o[k] = val[in[0]] >> k & 1;
                }
            }
            case MERGE8, MERGE4 -> {
                int v = 0;
                for (int k = 0; k < in.length; k++) {
                    v |= (val[in[k]] & 1) << k;
                }
                o[0] = v;
            }
            case NIBBLES -> {
                o[0] = val[in[0]] & 15;
                o[1] = val[in[0]] >> 4;
            }
            case BYTE -> o[0] = val[in[0]] & 15 | (val[in[1]] & 15) << 4;
            case SPLIT16 -> {
                o[0] = val[in[0]] & 255;
                o[1] = val[in[0]] >> 8;
            }
            case MERGE16 -> o[0] = val[in[0]] & 255 | (val[in[1]] & 255) << 8;
            case LATCH -> {
                if (val[in[1]] != 0) {
                    c.s = 0;
                } else if (val[in[0]] != 0) {
                    c.s = 1;
                }
                o[0] = c.s;
            }
            case DFF -> {
                if (rising(c, val[in[1]])) {
                    c.s = c.s & 1 | (val[in[0]] & 1) << 1;
                }
                o[0] = c.s >> 1;
                o[1] = o[0] ^ 1;
            }
            case TOGGLE -> {
                if (rising(c, val[in[0]])) {
                    c.s ^= 2;
                }
                if (val[in[1]] != 0) {
                    c.s &= 1;
                }
                o[0] = c.s >> 1;
            }
            case REG8, REG16 -> {
                if (rising(c, val[in[2]]) && val[in[1]] != 0) {
                    c.s = c.s & 1 | val[in[0]] << 1;
                }
                if (val[in[3]] != 0) {
                    c.s &= 1;
                }
                o[0] = c.s >> 1;
            }
            case COUNTER8, COUNTER16 -> {
                int q = c.s >> 1, last = c.outMask[0];
                if (rising(c, val[in[2]])) {
                    q = val[in[3]] != 0 ? val[in[0]] : val[in[1]] != 0 ? q + 1 & last : q;
                }
                if (val[in[4]] != 0) {
                    q = 0;
                }
                c.s = c.s & 1 | q << 1;
                o[0] = q;
                o[1] = q == last ? 1 : 0;
            }
            case ROM -> {
                int a = val[in[0]] | (val[in[1]] & 15) << 8;
                o[0] = a < c.part.data.length ? c.part.data[a] & 255 : 0;
            }
            case RAM -> {
                int a = val[in[0]] | (val[in[1]] & 15) << 8;
                if (rising(c, val[in[4]]) && val[in[3]] != 0) {
                    c.mem[a] = (byte) val[in[2]];
                }
                o[0] = c.mem[a] & 255;
            }
            case ROM16 -> {
                int a = val[in[0]] * 2;
                byte[] d = c.part.data;
                o[0] = a + 1 < d.length ? (d[a] & 255) << 8 | d[a + 1] & 255 : 0;
            }
            case RAM16 -> {
                int a = val[in[0]] * 2;
                if (rising(c, val[in[3]]) && val[in[2]] != 0) {
                    c.mem[a] = (byte) (val[in[1]] >> 8);
                    c.mem[a + 1] = (byte) val[in[1]];
                }
                o[0] = (c.mem[a] & 255) << 8 | c.mem[a + 1] & 255;
            }
            case FLAG_REG -> {
                if (rising(c, val[in[5]]) && val[in[4]] != 0) {
                    int f = (val[in[0]] & 1) | (val[in[1]] & 1) << 1 | (val[in[2]] & 1) << 2 | (val[in[3]] & 1) << 3;
                    c.s = c.s & 1 | f << 1;
                }
                if (val[in[6]] != 0) {
                    c.s &= 1;
                }
                o[0] = c.s >> 1 & 15;
            }
            case REG_FILE -> {
                if (rising(c, val[in[5]]) && val[in[4]] != 0) {
                    c.mem[val[in[2]] & 3] = (byte) val[in[3]];
                }
                if (val[in[6]] != 0) {
                    Arrays.fill(c.mem, (byte) 0);
                }
                o[0] = c.mem[val[in[0]] & 3] & 255;
                o[1] = c.mem[val[in[1]] & 3] & 255;
            }
            case STACK8 -> {
                int sp = Math.min(16, c.s >> 1 & 31);
                if (rising(c, val[in[3]])) {
                    if (val[in[1]] != 0 && sp < 16) {
                        c.mem[sp++] = (byte) val[in[0]];
                    } else if (val[in[2]] != 0 && sp > 0) {
                        sp--;
                    }
                }
                if (val[in[4]] != 0) {
                    sp = 0;
                }
                c.s = c.s & 1 | sp << 1;
                o[0] = sp > 0 ? c.mem[sp - 1] & 255 : 0;
                o[1] = sp == 0 ? 1 : 0;
                o[2] = sp == 16 ? 1 : 0;
            }
            case ADD8, ADD16 -> {
                int v = val[in[0]] + val[in[1]] + (val[in[2]] & 1);
                o[0] = v & c.outMask[0];
                o[1] = v > c.outMask[0] ? 1 : 0;
            }
            case ALU8, ALU16 -> alu(c);
            case ALU8_PRO -> aluPro(c);
            case CONTROL_UNIT -> controlUnit(c);
            case CMP8, CMP16 -> {
                o[0] = val[in[0]] < val[in[1]] ? 1 : 0;
                o[1] = val[in[0]] == val[in[1]] ? 1 : 0;
                o[2] = val[in[0]] > val[in[1]] ? 1 : 0;
            }
            case DEC4 -> {
                int v = val[in[1]] != 0 ? 1 << (val[in[0]] & 15) : 0;
                o[0] = v & 255;
                o[1] = v >> 8;
            }
            case THRESHOLD -> o[0] = val[in[0]] >= (c.part.param & 255) ? 1 : 0;
            case HYSTERESIS -> {
                if (boot && startsOn(c)) {
                    c.s = 1;
                } else if (val[in[0]] >= (c.part.param >> 8 & 255)) {
                    c.s = 1;
                } else if (val[in[0]] <= (c.part.param & 255)) {
                    c.s = 0;
                }
                o[0] = c.s;
            }
            case PULSE -> {
                if (rising(c, val[in[0]])) {
                    c.s = 1 | Math.max(1, c.part.param) << 1;
                }
                o[0] = c.s >> 1 > 0 ? 1 : 0;
            }
            case CONST1 -> o[0] = c.part.param & 1;
            case CONST8, CONST16 -> o[0] = c.part.param & c.outMask[0];
            case SWITCH, DIAL -> o[0] = c.s;
            case BUTTON -> o[0] = c.s > 0 ? 1 : 0;
            case TERMINAL -> {
                if (rising(c, val[in[1]])) {
                    print(c, val[in[0]]);
                }
                if (val[in[2]] != 0 && !boot) {
                    print(c, 12);
                }
            }
            case MSG_OUT -> {
                if (rising(c, val[in[1]])) {
                    mail.send(new Mail.Packet(c.part.param & 15, val[in[0]], null));
                }
            }
            case CODE_OUT -> {
                if (rising(c, val[in[0]]) && !mcus.isEmpty()) {
                    mail.send(new Mail.Packet(c.part.param & 15, 0, mcus.getFirst().program()));
                }
            }
            case PIXELS -> {
                if (rising(c, val[in[3]])) {
                    int i = (val[in[1]] % PIXELS) * PIXELS + val[in[0]] % PIXELS;
                    int bit = 1 << (i & 7);
                    c.mem[i >> 3] = (byte) (val[in[2]] != 0 ? c.mem[i >> 3] | bit : c.mem[i >> 3] & ~bit);
                    screenVersion++;
                }
                if (val[in[4]] != 0 && !boot) {
                    Arrays.fill(c.mem, (byte) 0);
                    screenVersion++;
                }
            }
            case PICTURE16 -> {
                if (rising(c, val[in[2]])) {
                    int dots = c.picture.write(val[in[1]], val[in[0]]);
                    painted += dots;
                    evals += dots >> 4;
                    if (val[in[1]] == PictureChip.GO && val[in[0]] == PictureChip.SHOW) {
                        screenVersion++;
                    }
                }
            }

            default -> System.arraycopy(c.outVal, 0, o, 0, o.length);
        }
    }

    private boolean rising(Cell c, int level) {
        boolean edge = level != 0 && (c.s & 1) == 0;
        c.s = c.s & ~1 | (level != 0 ? 1 : 0);
        return edge && !boot;
    }

    private void alu(Cell c) {
        int a = val[c.in[0]];
        int b = val[c.in[1]];
        int all = c.outMask[0];
        int v = switch (val[c.in[2]] & 15) {
            case 0 -> a + b;
            case 1 -> a - b;
            case 2 -> a & b;
            case 3 -> a | b;
            case 4 -> a ^ b;
            case 5 -> a ^ all;
            case 6 -> a << 1;
            case 7 -> a >> 1 | (a & 1) * (all + 1);
            case 8 -> b;
            case 9 -> a;
            case 10 -> a * b;
            case 11 -> b == 0 ? all * 2 + 1 : a / b;
            case 12 -> b == 0 ? a : a % b;
            case 13 -> a + 1;
            case 14 -> a - 1;
            default -> 0;
        };
        c.next[0] = v & all;
        c.next[1] = (v & ~all) != 0 ? 1 : 0;
        c.next[2] = (v & all) == 0 ? 1 : 0;
    }

    private void aluPro(Cell c) {
        int a = val[c.in[0]] & 255;
        int b = val[c.in[1]] & 255;
        int op = val[c.in[2]] & 15;
        int ci = val[c.in[3]] & 1;
        int res;
        int carry = 0;
        int overflow = 0;
        switch (op) {
            case 0 -> {
                res = a + b;
                carry = res > 255 ? 1 : 0;
                overflow = ((~(a ^ b) & (a ^ res)) >> 7) & 1;
            }
            case 1 -> {
                res = a + b + ci;
                carry = res > 255 ? 1 : 0;
                overflow = ((~(a ^ b) & (a ^ res)) >> 7) & 1;
            }
            case 2 -> {
                res = a - b;
                carry = a < b ? 1 : 0;
                overflow = (((a ^ b) & (a ^ res)) >> 7) & 1;
            }
            case 3 -> {
                res = a - b - ci;
                carry = a < b + ci ? 1 : 0;
                overflow = (((a ^ b) & (a ^ res)) >> 7) & 1;
            }
            case 4 -> res = a & b;
            case 5 -> res = a | b;
            case 6 -> res = a ^ b;
            case 7 -> res = a ^ 255;
            case 8 -> {
                carry = (a >> 7) & 1;
                res = a << 1;
            }
            case 9 -> {
                carry = a & 1;
                res = a >>> 1;
            }
            case 10 -> {
                carry = a & 1;
                res = (a >>> 1) | (a & 0x80);
            }
            case 11 -> {
                carry = (a >> 7) & 1;
                res = (a << 1) | ci;
            }
            case 12 -> {
                res = a + 1;
                carry = res > 255 ? 1 : 0;
                overflow = (a == 0x7F) ? 1 : 0;
            }
            case 13 -> {
                res = a - 1;
                carry = a == 0 ? 1 : 0;
                overflow = (a == 0x80) ? 1 : 0;
            }
            case 14 -> res = b;
            default -> {
                res = a - b;
                carry = a < b ? 1 : 0;
                overflow = (((a ^ b) & (a ^ res)) >> 7) & 1;
            }
        }
        int y = res & 255;
        c.next[0] = y;
        c.next[1] = y == 0 ? 1 : 0;
        c.next[2] = carry;
        c.next[3] = (y >> 7) & 1;
        c.next[4] = overflow;
    }

    private void controlUnit(Cell c) {
        int op = val[c.in[0]] & 255;
        int flags = val[c.in[1]] & 15;
        boolean clk = rising(c, val[c.in[2]]);
        boolean rst = val[c.in[3]] != 0;
        boolean halted = (c.s & 2) != 0;
        if (rst) {
            halted = false;
            c.s &= ~2;
        }
        int kind = (op >> 4) & 15;
        int aluOp = op & 15;
        if (clk && kind == 15) {
            halted = true;
            c.s |= 2;
        }
        int rwe = 0, mwe = 0, pcld = 0, imm = 0, out = 0;
        if (!halted) {
            switch (kind) {
                case 1 -> {
                    rwe = 1;
                    imm = 1;
                }
                case 2 -> rwe = 1;
                case 3 -> mwe = 1;
                case 4 -> pcld = 1;
                case 5 -> pcld = flags & 1;
                case 6 -> pcld = (flags >> 1) & 1;
                case 7 -> pcld = (flags >> 2) & 1;
                case 8 -> pcld = (flags >> 3) & 1;
                case 9 -> out = 1;
                default -> {
                }
            }
        }
        c.next[0] = aluOp;
        c.next[1] = rwe;
        c.next[2] = mwe;
        c.next[3] = pcld;
        c.next[4] = imm;
        c.next[5] = out;
        c.next[6] = halted ? 1 : 0;
    }

    private void print(Cell c, int ch) {
        screenVersion++;
        c.s = c.s & 1 | print(c.mem, c.s >> 1, ch) << 1;
    }

    static int print(byte[] mem, int at, int ch) {
        switch (ch) {
            case 0 -> {
            }
            case 8 -> {
                if (at > 0) {
                    mem[--at] = 0;
                }
            }
            case 10, 13 -> at = (at / COLS + 1) * COLS;
            case 12 -> {
                Arrays.fill(mem, (byte) 0);
                at = 0;
            }
            default -> {
                if (at >= mem.length) {
                    at = scroll(mem, at);
                }
                mem[at++] = (byte) ch;
            }
        }
        return at > mem.length ? scroll(mem, at) : at;
    }

    private static int scroll(byte[] mem, int at) {
        System.arraycopy(mem, COLS, mem, 0, mem.length - COLS);
        Arrays.fill(mem, mem.length - COLS, mem.length, (byte) 0);
        return at - COLS;
    }

    // ##storage

    public byte[] save() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(buffer))) {
            out.writeInt(netlist.nets);
            out.writeInt(cells.size());
            for (int i = 0; i < netlist.nets; i++) {
                if (netlist.width[i] > 8) {
                    out.writeShort(val[i]);
                } else {
                    out.writeByte(val[i]);
                }
                out.writeByte(flag[i]);
            }
            for (Cell c : cells) {
                out.writeInt(c.s);
                for (int k = 0; k < c.out.length; k++) {
                    if (c.outMask[k] > 255) {
                        out.writeInt(c.outVal[k]);
                    } else {
                        out.writeShort(c.out(k) | ((c.outVal[k] & FLOAT) != 0 ? SAVED_FLOAT : 0));
                    }
                }
                if (c.op == Op.RAM16) {
                    int used = c.mem.length;
                    while (used > 0 && c.mem[used - 1] == 0) {
                        used--;
                    }
                    out.writeInt(used);
                    out.write(c.mem, 0, used);
                } else if (c.mem != null) {
                    out.write(c.mem);
                }
                if (c.picture != null) {
                    c.picture.save(out);
                }
                if (c.mcu != null) {
                    for (int v : c.mcu.s) {
                        out.writeInt(v);
                    }
                    c.mcu.saveMemory(out);
                }
            }
            saveLink(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return buffer.toByteArray();
    }

    private void saveLink(DataOutputStream out) throws IOException {
        boolean any = reprogrammed() || Arrays.stream(course.target).anyMatch(v -> v != 0);
        for (int i = 0; i < Mail.CHANNELS; i++) {
            any |= mail.waiting(i) > 0 || mail.hasProgram(i);
        }
        if (!any) {
            return;
        }

        boolean wide = false;
        for (int i = 0; i < Mail.CHANNELS; i++) {
            wide |= mail.line(i).stream().anyMatch(v -> v > 255);
        }
        out.writeByte(wide ? 2 : 1);
        for (int v : course.target) {
            out.writeByte(v);
        }
        for (int i = 0; i < Mail.CHANNELS; i++) {
            List<Integer> line = mail.line(i);
            out.writeByte(line.size());
            for (int v : line) {
                if (wide) {
                    out.writeShort(v);
                } else {
                    out.writeByte(v);
                }
            }
            bytes(out, mail.program(i));
        }
        for (Cell c : mcus) {
            bytes(out, c.sent);
        }
    }

    private void loadLink(DataInputStream in) throws IOException {
        mail.clear();
        Arrays.fill(course.target, 0);
        for (Cell c : mcus) {
            c.sent = null;
        }
        int kind = in.read();
        if (kind != 1 && kind != 2) {
            return;
        }
        for (int i = 0; i < course.target.length; i++) {
            course.target[i] = in.readUnsignedByte();
        }
        for (int i = 0; i < Mail.CHANNELS; i++) {
            for (int n = in.readUnsignedByte(); n > 0; n--) {
                mail.deliver(new Mail.Packet(i, kind == 2 ? in.readUnsignedShort() : in.readUnsignedByte(), null));
            }
            byte[] program = bytes(in);
            if (program != null) {
                mail.deliver(new Mail.Packet(i, 0, program));
            }
        }
        for (Cell c : mcus) {
            c.sent = bytes(in);
        }
    }

    private static void bytes(DataOutputStream out, byte[] data) throws IOException {
        out.writeShort(data == null ? 0xFFFF : data.length);
        if (data != null) {
            out.write(data);
        }
    }

    private static byte[] bytes(DataInputStream in) throws IOException {
        int n = in.readUnsignedShort();
        if (n == 0xFFFF) {
            return null;
        }
        byte[] data = new byte[n];
        in.readFully(data);
        return data;
    }

    public boolean load(byte[] data) {
        try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(data)))) {
            if (in.readInt() != netlist.nets || in.readInt() != cells.size()) {
                return false;
            }
            for (int i = 0; i < netlist.nets; i++) {
                val[i] = (netlist.width[i] > 8 ? in.readUnsignedShort() : in.readUnsignedByte()) & fits[i];
                flag[i] = in.readByte();
            }
            for (Cell c : cells) {
                c.s = in.readInt();
                if (c.op == Op.TERMINAL) {
                    c.s = c.s & 1 | Math.clamp(c.s >> 1, 0, COLS * ROWS) << 1;
                } else if (c.op == Op.KEYBOARD) {
                    c.s = Math.clamp(c.s >> 8, 0, KEYS) << 8;
                }
                for (int k = 0; k < c.outVal.length; k++) {
                    if (c.outMask[k] > 255) {
                        c.outVal[k] = in.readInt() & (FLOAT | c.outMask[k]);
                    } else {
                        int saved = in.readUnsignedShort();
                        c.outVal[k] = saved & 255 | ((saved & SAVED_FLOAT) != 0 ? FLOAT : 0);
                    }
                    c.next[k] = c.outVal[k];
                }
                if (c.op == Op.RAM16) {
                    int used = in.readInt();
                    Arrays.fill(c.mem, (byte) 0);
                    in.readFully(c.mem, 0, used);
                } else if (c.mem != null) {
                    in.readFully(c.mem);
                }
                if (c.picture != null) {
                    c.picture.load(in);
                }
                if (c.mcu != null) {
                    for (int k = 0; k < c.mcu.s.length; k++) {
                        c.mcu.s[k] = in.readInt();
                    }
                    c.mcu.loadMemory(in);
                    c.mcu.sanitize();
                }
            }
            loadLink(in);
            if (analog != null) {
                analog.sanitize();
                for (Cell c : cells) {
                    for (int k = 0; k < c.out.length; k++) {
                        if (driverCell[c.out[k]] == null) {
                            change(c.out[k], c.out(k), c.outVal[k] >> 16);
                        } else {
                            resolve(c.out[k]);
                        }
                    }
                }
            }
            wake();
            screenVersion++;
            return true;
        } catch (IOException | RuntimeException e) {
            reset();
            return false;
        }
    }

    public static int[] rectangles(byte[] picture) {
        int n = PIXELS;
        BitSet left = BitSet.valueOf(picture);
        List<Integer> out = new ArrayList<>();
        for (int i = left.nextSetBit(0); i >= 0 && i < n * n; i = left.nextSetBit(i)) {
            int x = i % n, y = i / n, w = Math.min(left.nextClearBit(i) - i, n - x), h = 1;
            while (y + h < n && left.nextClearBit(i + h * n) >= i + h * n + w) {
                h++;
            }
            for (int r = 0; r < h; r++) {
                left.clear(i + r * n, i + r * n + w);
            }
            out.add(x | y << 8 | w << 16 | h << 24);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    public static List<String> lines(byte[] memory) {
        List<String> lines = new ArrayList<>();
        for (int y = 0; y < ROWS; y++) {
            StringBuilder b = new StringBuilder(COLS);
            for (int x = 0; x < COLS; x++) {
                int ch = memory[y * COLS + x] & 255;
                b.append(ch < 32 ? ' ' : (char) ch);
            }
            lines.add(b.toString().stripTrailing());
        }
        return lines;
    }
}

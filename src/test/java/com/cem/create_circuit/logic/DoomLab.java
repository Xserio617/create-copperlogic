package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays a game without a board around it: the processor, the picture chip, the keys and the clock as on {@link DoomBoard}.
 * As a program it takes the game, the folder with cartridges and a list of things to do; see {@link #main}.
 */
final class DoomLab {

    final Mcu16 mcu = new Mcu16(new Mail(), new Course());
    final PictureChip chip;
    final byte[] code;
    final int steps;
    private final int[] lines;
    /** The command of the program that each line belongs to, and how often each was busy in the last picture. */
    private final String[] owner;
    private Map<String, Integer> busy = new HashMap<>();
    Map<String, Integer> lastBusy = busy;
    private final Map<String, Integer> names = new HashMap<>();
    private final int[] r = new int[32];
    private int value;
    /** What IN0 and IN1 say. */
    int keys, time;
    /** Of the picture that is being drawn. */
    private int commands, all;
    /** Of the last picture that was shown: commands, dots of the view, all dots. */
    int pictures, lastCommands, lastSeen, lastAll, worst;
    final List<Integer> sounds = new ArrayList<>();

    DoomLab(String source, PictureChip.Art art) {
        Wrench.Result result = Wrench.compile(source, true);
        if (!result.ok()) {
            String[] lines = source.split("\n", -1);
            int at = result.errorLine();
            throw new IllegalArgumentException("line " + at + ": " + result.error() + "\n" + (at > 0 && at <= lines.length ? lines[at - 1] : ""));
        }
        code = result.code();
        lines = result.lines();
        String[] text = source.split("\n", -1);
        owner = new String[text.length + 1];
        String in = "main";
        for (int i = 0; i < text.length; i++) {
            in = text[i].startsWith("define ") ? text[i].split("\\s+")[1] : in;
            owner[i + 1] = in;
        }
        steps = (code[2] & 255) << 8 | code[3] & 255;
        result.memory().forEach(s -> names.put(s.name(), s.address()));
        chip = new PictureChip(art);
    }

    private int address(String name) {
        int bracket = name.indexOf('[');
        Integer at = names.get(bracket < 0 ? name : name.substring(0, bracket));
        if (at == null) {
            throw new IllegalArgumentException("no variable " + name);
        }
        return bracket < 0 ? at : at + Integer.parseInt(name.substring(bracket + 1, name.length() - 1));
    }

    int get(String name) {
        return mcu.value(address(name));
    }

    /** Changes places of RAM, as if the game had done it: name, value, name, value. */
    void set(Object... pairs) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            mcu.saveMemory(new DataOutputStream(out));
            byte[] old = out.toByteArray();
            ByteBuffer b = ByteBuffer.allocate(4 + Mcu16.ROOM * 2).put(old).putInt(0, Mcu16.ROOM);
            for (int i = 0; i < pairs.length; i += 2) {
                b.putShort(4 + address((String) pairs[i]) * 2, ((Number) pairs[i + 1]).shortValue());
            }
            mcu.loadMemory(new DataInputStream(new ByteArrayInputStream(b.array())));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void key(String name, boolean down) {
        int bit = 1 << DoomBoard.KEYS.indexOf(name);
        keys = down ? keys | bit : keys & ~bit;
    }

    /** One tick of the game; gives true if a picture was shown in it. */
    boolean tick() {
        time++;
        int before = pictures, painted = 0;
        for (int budget = Sim.MAX_INSTRUCTIONS_16; budget > 0 && painted <= Sim.PAINT_LIMIT; budget--) {
            painted += step();
        }
        return pictures > before;
    }

    private int step() {
        // the clock rises in every second tick, where the counter goes on
        int clock = (time & 1) == 0 ? 0 : 1, painted = 0;
        busy.merge(owner[Math.clamp(lines[Math.min(mcu.s[Mcu16.PC], lines.length - 1)], 0, owner.length - 1)], 1, Integer::sum);
        mcu.run(code, 1, keys | clock << DoomBoard.CLOCK, time + 1 >> 1);
        commands++;
        if (mcu.outPort == 0) {
            value = mcu.outValue;
        } else if (mcu.outPort == 1) {
            sounds.add(mcu.outValue);
        } else if (mcu.outPort == 2) {
            int reg = mcu.outValue & 31;
            r[reg] = value;
            int before = chip.covered();
            painted = chip.write(reg, value);
            if (reg == PictureChip.GO) {
                all += painted;
                if (value == PictureChip.SHOW) {
                    pictures++;
                    lastCommands = commands;
                    lastSeen = before;
                    lastAll = all;
                    lastBusy = busy;
                    busy = new HashMap<>();
                    worst = Math.max(worst, commands);
                    commands = all = 0;
                }
            }
        }
        mcu.outPort = -1;
        return painted;
    }

    /** Goes on until the next picture is there. */
    void picture() {
        int ticks = 0;
        while (!tick()) {
            if (++ticks > 60) {
                throw new IllegalStateException("no picture");
            }
        }
    }

    static void write(byte[] frame, File to, int size) throws IOException {
        BufferedImage image = new BufferedImage(PictureChip.WIDTH * size, PictureChip.HEIGHT * size, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int t = PictureChip.tone(frame, x / size, y / size);
                image.setRGB(x, y, t * 17 << 16 | t * 12 << 8 | t * 4);
            }
        }
        ImageIO.write(image, "png", to);
    }

    /**
     * {@code game cartridges name out [do...]}; what to do: {@code +key -key =variable:value ?variable @room,x,y,degrees 12} (ticks)
     * and {@code !picture}.
     */
    public static void main(String[] args) throws IOException {
        DoomLab lab = new DoomLab(Files.readString(Path.of(args[0])).replace("\r\n", "\n"), Cartridge.read(Path.of(args[1]), args[2]));
        System.out.println("commands in the program: " + lab.steps + " of " + Mcu16.MAX_STEPS);
        new File(args[3]).mkdirs();
        long commands = 0;
        int ticks = 0, pictures = 0;
        for (int i = 4; i < args.length; i++) {
            String what = args[i].substring(1);
            switch (args[i].charAt(0)) {
                case '+' -> lab.key(what, true);
                case '-' -> lab.key(what, false);
                case '=' -> lab.set(what.split(":")[0], Integer.parseInt(what.split(":")[1]));
                case '@' -> {
                    int[] to = Arrays.stream(what.split(",")).mapToInt(Integer::parseInt).toArray();
                    int z = lab.get("floor_now[" + to[0] + "]");
                    lab.set("room", to[0], "x", to[1] * 16, "y", to[2] * 16, "angle", to[3] * 65536 / 360, "z", z, "eye", z + 41);
                }
                case '?' -> System.out.println(what + " = " + (short) lab.get(what));
                case '!' -> {
                    lab.picture();
                    lab.picture();
                    write(lab.chip.front(), new File(args[3], what + ".png"), 1);
                    System.out.printf("%s: %d commands, %d of 6720 dots of the view, %d in all%n", what, lab.lastCommands, lab.lastSeen, lab.lastAll);
                }
                default -> {
                    for (int n = Integer.parseInt(args[i]); n > 0; n--) {
                        ticks++;
                        if (lab.tick()) {
                            commands += lab.lastCommands;
                            pictures++;
                        }
                    }
                }
            }
        }
        if (pictures > 0) {
            System.out.printf("%d pictures in %d ticks (%.1f a second), %d commands on average, %d at most%n",
                    pictures, ticks, pictures * 20.0 / ticks, commands / pictures, lab.worst);
        }
    }
}

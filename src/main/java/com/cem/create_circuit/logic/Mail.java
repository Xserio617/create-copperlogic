package com.cem.create_circuit.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** What boards on one Ribbon Cable send each other: numbers that wait in line, and whole programs. */
public final class Mail {

    /** {@code program} is null for a number. */
    public record Packet(int channel, int value, byte[] program) {
    }

    public static final int CHANNELS = 16, ROOM = 64;
    private static final int MOST = 64;

    private final List<Deque<Integer>> waiting = new ArrayList<>();
    private final byte[][] programs = new byte[CHANNELS][];
    private final List<Packet> out = new ArrayList<>();
    /** What was handed out in this tick, so that all parts on a channel get the same. */
    private final int[] taken = new int[CHANNELS];

    private boolean echo;

    /** On practice boards one board plays both sides and hears itself. */
    public void echo() {
        echo = true;
    }

    Mail() {
        for (int i = 0; i < CHANNELS; i++) {
            waiting.add(new ArrayDeque<>());
        }
        clear();
    }

    void clear() {
        waiting.forEach(Deque::clear);
        Arrays.fill(programs, null);
        out.clear();
        Arrays.fill(taken, -1);
    }

    void tick() {
        Arrays.fill(taken, -1);
    }

    /** Something came along the cable; a full line drops it. */
    public void deliver(Packet p) {
        int channel = p.channel() & CHANNELS - 1;
        if (p.program() != null) {
            programs[channel] = p.program();
        } else if (waiting.get(channel).size() < ROOM) {
            waiting.get(channel).add(p.value() & 255);
        }
    }

    /** Everything sent since the last call. */
    public List<Packet> takeSent() {
        if (out.isEmpty()) {
            return List.of();
        }
        List<Packet> sent = List.copyOf(out);
        out.clear();
        return sent;
    }

    void send(Packet p) {
        if (echo) {
            deliver(p);
        } else if (out.size() < MOST) {
            out.add(p);
        }
    }

    int waiting(int channel) {
        return waiting.get(channel & CHANNELS - 1).size();
    }

    /** The oldest number, or -1. */
    int take(int channel) {
        Integer v = waiting.get(channel & CHANNELS - 1).poll();
        return v == null ? -1 : v;
    }

    /** Like {@link #take}, for parts. */
    int share(int channel) {
        channel &= CHANNELS - 1;
        if (taken[channel] < 0) {
            taken[channel] = take(channel);
        }
        return taken[channel];
    }

    boolean hasProgram(int channel) {
        return programs[channel & CHANNELS - 1] != null;
    }

    byte[] program(int channel) {
        return programs[channel & CHANNELS - 1];
    }

    void forget(int channel) {
        programs[channel & CHANNELS - 1] = null;
    }

    List<Integer> line(int channel) {
        return List.copyOf(waiting.get(channel));
    }
}

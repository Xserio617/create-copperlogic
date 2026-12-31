package com.cem.create_circuit.logic.wrench;

import java.util.List;
import java.util.Set;

/** The tree the parser builds and the code generator walks. */
final class Node {

    private Node() {
    }

    sealed interface Expr permits Num, Var, Source, Op, Not, Index, Result, Line {
    }

    record Num(int value) implements Expr {
    }

    record Var(String name, int line) implements Expr {
    }

    /** A value from outside: input0, input1, key, random, volts, battery or watts. */
    record Source(String name) implements Expr {
    }

    record Op(String op, Expr a, Expr b) implements Expr {
    }

    record Not(Expr a) implements Expr {
    }

    /** One place of a list or a table. */
    record Index(String name, Expr at, int line) implements Expr {
    }

    /** The oldest number that came along the cable, or how many wait. */
    record Line(int channel, boolean count) implements Expr {
    }

    /** What a defined command returns. */
    record Result(Call call) implements Expr {
    }

    /** One piece of a print: text, a number, a letter code or the end of the line. */
    record Item(String text, Expr value, boolean letter) {
    }

    sealed interface Body permits Assign, Put, Output, Print, If, While, Repeat, For, Break,
            Wait, Power, Stop, Call, Return, Send, Go {
    }

    record Stmt(int line, Body body) {
    }

    record Assign(String name, Expr value) implements Body {
    }

    /** Stores a value in one place of a list. */
    record Put(String name, Expr at, Expr value) implements Body {
    }

    record Output(int port, Expr value) implements Body {
    }

    record Print(List<Item> items) implements Body {
    }

    record If(Expr condition, List<Stmt> yes, List<Stmt> no) implements Body {
    }

    /** {@code forever} is a while whose condition is 1. */
    record While(Expr condition, List<Stmt> body) implements Body {
    }

    record Repeat(Expr count, List<Stmt> body) implements Body {
    }

    /** Counts from one value to another, both included; {@code step} is null for 1. */
    record For(String name, Expr from, Expr to, Expr step, boolean down, List<Stmt> body) implements Body {
    }

    record Break() implements Body {
    }

    record Wait(Expr count, boolean seconds) implements Body {
    }

    /** Switches the electric machines next to the board. */
    record Power(boolean on) implements Body {
    }

    record Stop() implements Body {
    }

    record Call(String name, List<Expr> args, int line) implements Body {
    }

    /** Sends a number to the other boards on the cable. */
    record Send(int channel, Expr value) implements Body {
    }

    /** Sets the place that distance, left, right, above and below are about. */
    record Go(int x, int y, int z) implements Body {
    }

    /** {@code value} is null when the command only ends early. */
    record Return(Expr value) implements Body {
    }

    /** {@code big} names those of {@code takes} that are big numbers. */
    record Define(String name, List<String> takes, Set<String> big, int line, List<Stmt> body) {
    }

    /** Room for {@code size} values that can change. */
    record Room(String name, int size, int line) {
    }

    /** A name for numbers up to 65535. */
    record Big(String name, int line) {
    }

    /** Fixed values, kept beside the program instead of in RAM. */
    record Table(String name, List<Integer> values, int line) {
    }

    record Program(List<Stmt> main, List<Define> defines, List<Room> lists, List<Table> tables, List<Big> bigs,
                   List<Library.Import> imports) {
    }

    /** {@code message} is {@code key:detail}; the key is a translation suffix. */
    static final class Problem extends RuntimeException {
        final int line;

        Problem(int line, String message) {
            super(message, null, false, false);
            this.line = line;
        }
    }
}

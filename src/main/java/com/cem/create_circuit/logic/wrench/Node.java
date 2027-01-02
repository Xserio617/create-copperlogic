package com.cem.create_circuit.logic.wrench;

import java.util.List;
import java.util.Set;

final class Node {

    private Node() {
    }

    sealed interface Expr permits Num, Var, Source, Op, Not, Index, Result, Line {
    }

    record Num(int value) implements Expr {
    }

    record Var(String name, int line) implements Expr {
    }

    record Source(String name) implements Expr {
    }

    record Op(String op, Expr a, Expr b) implements Expr {
    }

    record Not(Expr a) implements Expr {
    }

    record Index(String name, Expr at, int line) implements Expr {
    }

    record Line(int channel, boolean count) implements Expr {
    }

    record Result(Call call) implements Expr {
    }

    record Item(String text, Expr value, boolean letter) {
    }

    sealed interface Body permits Assign, Put, Output, Print, If, While, Repeat, For, Break,
            Wait, Power, Stop, Call, Return, Send, Go {
    }

    record Stmt(int line, Body body) {
    }

    record Assign(String name, Expr value) implements Body {
    }

    record Put(String name, Expr at, Expr value) implements Body {
    }

    record Output(int port, Expr value) implements Body {
    }

    record Print(List<Item> items) implements Body {
    }

    record If(Expr condition, List<Stmt> yes, List<Stmt> no) implements Body {
    }

    record While(Expr condition, List<Stmt> body) implements Body {
    }

    record Repeat(Expr count, List<Stmt> body) implements Body {
    }

    record For(String name, Expr from, Expr to, Expr step, boolean down, List<Stmt> body) implements Body {
    }

    record Break() implements Body {
    }

    record Wait(Expr count, boolean seconds) implements Body {
    }

    record Power(boolean on) implements Body {
    }

    record Stop() implements Body {
    }

    record Call(String name, List<Expr> args, int line) implements Body {
    }

    record Send(int channel, Expr value) implements Body {
    }

    record Go(int x, int y, int z) implements Body {
    }

    record Return(Expr value) implements Body {
    }

    record Define(String name, List<String> takes, Set<String> big, int line, List<Stmt> body) {
    }

    record Room(String name, int size, int line) {
    }

    record Big(String name, int line) {
    }

    record Table(String name, List<Integer> values, int line) {
    }

    record Program(List<Stmt> main, List<Define> defines, List<Room> lists, List<Table> tables, List<Big> bigs,
                   List<Library.Import> imports) {
    }

    static final class Problem extends RuntimeException {
        final int line;

        Problem(int line, String message) {
            super(message, null, false, false);
            this.line = line;
        }
    }
}

package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Messages and programs between boards, and the way to a place. */
final class LinkTest {

    private static Sim board(String wrench, String... parts) {
        Draft d = new Draft("Link", 1, Examples.SOURCE);
        if (wrench != null) {
            Examples.wrench(d.add("mcu", 2, 2), wrench);
        }
        int y = 14;
        for (String type : parts) {
            d.add(type, 2, y).param(4);
            y += 5;
        }
        return new Sim(Compiler.compile(d.design, Examples.SOURCE));
    }

    private static Sim.Cell cell(Sim sim, String type) {
        return sim.cells().stream().filter(c -> c.type().equals(type)).findFirst().orElseThrow();
    }

    private static void run(Sim sim, int ticks) {
        for (int i = 0; i < ticks; i++) {
            sim.tick();
        }
    }

    @Test
    void messagesWaitInLine() {
        Sim from = board("send 4, 10\nsend 4, 20\nsend 5, 99\nsend 4, 30\n"), to = board(null, "msg_in");
        run(from, 2);
        var sent = from.mail().takeSent();
        assertEquals(4, sent.size());
        sent.forEach(to.mail()::deliver);
        int[] seen = new int[3];
        for (int i = 0; i < 3; i++) {
            to.tick();
            seen[i] = cell(to, "msg_in").out(0);
            assertEquals(1, cell(to, "msg_in").out(1));
            to.tick();
            assertEquals(0, cell(to, "msg_in").out(1));
        }
        assertArrayEquals(new int[]{10, 20, 30}, seen);
        assertEquals(1, to.mail().waiting(5));
    }

    @Test
    void programsReadAndCountMessages() {
        Sim to = board("forever\nif waiting(3) > 1\noutput 0 = receive(3)\noutput 1 = receive(3)\noutput 2 = receive(3)\nend\nwait\nend\n");
        to.mail().deliver(new Mail.Packet(3, 7, null));
        run(to, 5);
        assertEquals(0, cell(to, "mcu").out(0));
        to.mail().deliver(new Mail.Packet(3, 8, null));
        run(to, 3);
        assertEquals(7, cell(to, "mcu").out(0));
        assertEquals(8, cell(to, "mcu").out(1));
        assertEquals(0, cell(to, "mcu").out(2));
    }

    @Test
    void aFullLineDropsWhatIsNew() {
        Sim to = board(null, "msg_in");
        for (int i = 0; i < 100; i++) {
            to.mail().deliver(new Mail.Packet(4, i, null));
        }
        assertEquals(Mail.ROOM, to.mail().waiting(4));
        assertEquals(0, to.mail().take(4));
    }

    @Test
    void aProgramFromTheCableOutlastsAPowerCutAndASave() {
        Sim from = board("output 0 = 42\n", "code_out"), to = board("output 0 = 1\n", "code_in", "msg_in");
        run(to, 2);
        assertEquals(1, cell(to, "mcu").out(0));
        from.mail().send(new Mail.Packet(4, 0, cell(from, "mcu").program()));
        from.mail().takeSent().forEach(to.mail()::deliver);
        to.mail().deliver(new Mail.Packet(9, 77, null));
        run(to, 2);
        assertEquals(42, cell(to, "mcu").out(0));
        assertEquals(1, cell(to, "code_in").out(0));
        run(to, 12);
        assertEquals(0, cell(to, "code_in").out(0));

        Sim again = board("output 0 = 1\n", "code_in", "msg_in");
        assertTrue(again.load(to.save()));
        assertEquals(77, again.mail().take(9));
        again.reset();
        run(again, 2);
        assertTrue(again.reprogrammed());
        assertEquals(42, cell(again, "mcu").out(0));
        assertFalse(from.reprogrammed());
    }

    @Test
    void theWayToAPlace() {
        Sim sim = board("go(100, 80, -300)\noutput 0 = distance\noutput 1 = right\noutput 2 = above\n");
        sim.course().at(100.5, 70.5, -100.5, 180); // looks north, the place is straight ahead
        run(sim, 2);
        assertEquals(199, cell(sim, "mcu").out(0), 1);
        assertEquals(0, cell(sim, "mcu").out(1));
        assertEquals(10, cell(sim, "mcu").out(2));

        Course c = sim.course();
        c.at(100.5, 90.5, -100.5, 90); // looks west: north is to the right
        assertEquals(90, c.read(Course.RIGHT));
        assertEquals(0, c.read(Course.LEFT));
        assertEquals(10, c.read(Course.BELOW));
        assertEquals(0, c.read(Course.ABOVE));
        assertEquals(64, c.read(Course.HEADING));
        c.at(100.5, 90.5, -100.5, -90); // looks east
        assertEquals(90, c.read(Course.LEFT));
        c.moves(12.4, -20, 7);
        assertEquals(12, c.read(Course.SPEED));
        assertEquals(0, c.read(Course.NOSE_UP));
        assertEquals(20, c.read(Course.NOSE_DOWN));
        assertEquals(0, c.read(Course.LEAN_LEFT));
        assertEquals(7, c.read(Course.LEAN_RIGHT));
        c.at(-300, 0, 0, 0);
        assertEquals(-300, (short) (c.read(Course.PLACE) | c.read(Course.PLACE + 1) << 8));
        assertEquals(255, c.read(Course.DISTANCE));
    }

    @Test
    void aVehicleKnowsHowItMoves() {
        Sim sim = board("output 0 = speed\noutput 1 = nose_up + nose_down\noutput 2 = lean_left\n");
        sim.course().moves(9, 15, -30);
        run(sim, 2);
        assertEquals(9, cell(sim, "mcu").out(0));
        assertEquals(15, cell(sim, "mcu").out(1));
        assertEquals(30, cell(sim, "mcu").out(2));
    }

    @Test
    void ownNamesWinOverTheNewWords() {
        for (String ok : new String[]{"left = 3\noutput 0 = left\n", "send = 1\ngo = send\n", "define send x\noutput 0 = x\nend\nsend 5\n",
                "define receive x\nreturn x\nend\noutput 0 = receive(300 - 299)\n".replace("300 - 299", "1"), "distance = 9\nwaiting = distance\n"}) {
            assertNotNull(Wrench.compile(ok).code(), ok);
        }
        Sim sim = board("left = 3\noutput 0 = left\n");
        run(sim, 2);
        assertEquals(3, cell(sim, "mcu").out(0));
        assertTrue(Wrench.compile("go 1, 2\n").error() != null);
        assertTrue(Wrench.compile("go 1, 2, 40000\n").error().startsWith("place:"));
        assertTrue(Wrench.compile("send 16, 1\n").error().startsWith("port:"));
    }

    @Test
    void longProgramsFromTheCableAreSavedWhole() {
        Sim to = board("output 0 = 1\n", "code_in", "msg_in"), again = board("output 0 = 1\n", "code_in", "msg_in");
        byte[] program = new byte[Design.MAX_DATA];
        java.util.Arrays.fill(program, (byte) 5);
        to.mail().deliver(new Mail.Packet(2, 0, program));
        to.mail().deliver(new Mail.Packet(9, 77, null));
        assertTrue(again.load(to.save()));
        assertArrayEquals(program, again.mail().program(2));
        assertEquals(77, again.mail().take(9));
    }
}
